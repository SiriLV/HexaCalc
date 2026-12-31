package com.hexacalc.app.ui.tools.sandbox

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object SandboxEngine {
    const val WORLD_HALF_W = 6.0
    const val WORLD_HALF_H = 4.5
    const val MAX_FLUID_PARTICLES = 220
    const val MAX_BODIES = 48

    private val codec = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun exportProjectJson(project: SandboxProject): String = codec.encodeToString(project)

    fun importProjectJson(raw: String): SandboxProject? =
        runCatching { codec.decodeFromString<SandboxProject>(raw) }.getOrNull()

    /** Advances the unified physics world (rigid bodies, springs, gears, emitters, fluids) by dt seconds. */
    fun step(
        project: SandboxProject,
        dtInput: Double,
        emitAccum: MutableMap<Int, Double>,
    ): SandboxProject {
        val dt = dtInput.coerceIn(0.0, 0.033)
        if (dt <= 0.0) return project

        val subSteps = 2
        val h = dt / subSteps
        val bodies = project.bodies.toMutableList()
        val fluids = project.fluids.toMutableList()
        val gears = project.gears.toMutableList()
        val walls = project.walls

        // 1. Emitters spawn rigid balls or fluid particles at full 360° angle
        var nextBodyId = (bodies.maxOfOrNull { it.id } ?: 0) + 1
        project.emitters.forEach { em ->
            val acc = (emitAccum[em.id] ?: 0.0) + dt * em.ratePerSec
            val count = acc.toInt()
            emitAccum[em.id] = acc - count
            val rad = em.angleDeg * PI / 180.0
            val evx = em.speed * cos(rad)
            val evy = em.speed * sin(rad)
            repeat(count) {
                if (em.spawnsFluid) {
                    if (fluids.size >= MAX_FLUID_PARTICLES) fluids.removeAt(0)
                    val jx = ((Math.random() - 0.5) * 0.14)
                    val jy = ((Math.random() - 0.5) * 0.14)
                    fluids += SandboxFluidParticle(em.x + jx, em.y + jy, em.z, evx + jx * 2, evy + jy * 2, 0.0, em.fluidType)
                } else if (bodies.size < MAX_BODIES) {
                    bodies += SandboxBody(nextBodyId++, em.x, em.y, em.z, evx, evy, 0.0, 0.42, em.material)
                }
            }
        }

        // 2. Propagate angular velocity across meshing gears (exact tooth ratio ω₂ = −ω₁·z₁/z₂)
        propagateGearTrain(gears)
        for (i in gears.indices) {
            val g = gears[i]
            gears[i] = g.copy(angle = (g.angle + g.angularVel * dt) % (2.0 * PI))
        }

        // 3. Sub-stepped dynamics solver
        repeat(subSteps) {
            // Forces on rigid bodies
            val fx = DoubleArray(bodies.size)
            val fy = DoubleArray(bodies.size)
            val mass = DoubleArray(bodies.size) { i ->
                val b = bodies[i]
                (PI * b.radius * b.radius * b.material.density).coerceAtLeast(0.1)
            }
            val indexById = HashMap<Int, Int>(bodies.size)
            for (i in bodies.indices) {
                val b = bodies[i]
                indexById[b.id] = i
                if (!b.pinned) {
                    fy[i] -= mass[i] * project.gravity
                    fx[i] += (project.wind - b.vx) * project.airDrag * mass[i] * 2.5
                    fy[i] += (-b.vy) * project.airDrag * mass[i] * 2.5
                }
            }

            // Hooke's law springs
            for (sp in project.springs) {
                val ia = indexById[sp.bodyAId] ?: continue
                val ib = indexById[sp.bodyBId] ?: continue
                val a = bodies[ia]
                val b = bodies[ib]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist = hypot(dx, dy).coerceAtLeast(1e-5)
                val nx = dx / dist
                val ny = dy / dist
                val stretch = dist - sp.restLength
                val relV = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny
                val fMag = sp.stiffness * stretch + sp.damping * relV
                if (!a.pinned) { fx[ia] += nx * fMag; fy[ia] += ny * fMag }
                if (!b.pinned) { fx[ib] -= nx * fMag; fy[ib] -= ny * fMag }
            }

            // Integrate rigid bodies + world bounds
            for (i in bodies.indices) {
                val b = bodies[i]
                if (b.pinned) continue
                var nvx = b.vx + (fx[i] / mass[i]) * h
                var nvy = b.vy + (fy[i] / mass[i]) * h
                var nx = b.x + nvx * h
                var ny = b.y + nvy * h
                val e = b.material.restitution

                if (nx - b.radius < -WORLD_HALF_W) { nx = -WORLD_HALF_W + b.radius; nvx = abs(nvx) * e }
                if (nx + b.radius > WORLD_HALF_W) { nx = WORLD_HALF_W - b.radius; nvx = -abs(nvx) * e }
                if (ny - b.radius < -WORLD_HALF_H) { ny = -WORLD_HALF_H + b.radius; nvy = abs(nvy) * e; nvx *= (1.0 - b.material.friction * 0.08) }
                if (ny + b.radius > WORLD_HALF_H) { ny = WORLD_HALF_H - b.radius; nvy = -abs(nvy) * e }
                bodies[i] = b.copy(x = nx, y = ny, vx = nvx, vy = nvy)
            }

            // Rigid body vs wall segments
            for (i in bodies.indices) {
                var b = bodies[i]
                if (b.pinned) continue
                for (w in walls) {
                    b = collideCircleSegment(b, w)
                }
                for (g in gears) {
                    b = collideBodyGear(b, g)
                }
                bodies[i] = b
            }

            // Rigid body vs rigid body elastic/inelastic impulse collisions
            for (i in bodies.indices) {
                for (j in i + 1 until bodies.size) {
                    var a = bodies[i]
                    var b = bodies[j]
                    if (a.pinned && b.pinned) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minD = a.radius + b.radius
                    if (dist in 1e-6..<minD) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = minD - dist
                        val invMa = if (a.pinned) 0.0 else 1.0 / mass[i]
                        val invMb = if (b.pinned) 0.0 else 1.0 / mass[j]
                        val invSum = invMa + invMb
                        if (invSum <= 0.0) continue
                        a = a.copy(x = a.x - nx * overlap * (invMa / invSum), y = a.y - ny * overlap * (invMa / invSum))
                        b = b.copy(x = b.x + nx * overlap * (invMb / invSum), y = b.y + ny * overlap * (invMb / invSum))
                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlong = rvx * nx + rvy * ny
                        if (velAlong < 0.0) {
                            val e = minOf(a.material.restitution, b.material.restitution)
                            val impulse = -(1.0 + e) * velAlong / invSum
                            if (!a.pinned) a = a.copy(vx = a.vx - impulse * invMa * nx, vy = a.vy - impulse * invMa * ny)
                            if (!b.pinned) b = b.copy(vx = b.vx + impulse * invMb * nx, vy = b.vy + impulse * invMb * ny)
                        }
                        bodies[i] = a
                        bodies[j] = b
                    }
                }
            }

            // Fluid particles (gravity + SPH-inspired pressure/viscosity + wall/body interaction)
            val fluidRad = 0.28
            for (i in fluids.indices) {
                var p = fluids[i]
                var nvx = p.vx + (project.wind - p.vx) * project.airDrag * 1.2 * h
                var nvy = p.vy - project.gravity * h
                var nx = p.x + nvx * h
                var ny = p.y + nvy * h
                if (nx < -WORLD_HALF_W + 0.14) { nx = -WORLD_HALF_W + 0.14; nvx = abs(nvx) * 0.2 }
                if (nx > WORLD_HALF_W - 0.14) { nx = WORLD_HALF_W - 0.14; nvx = -abs(nvx) * 0.2 }
                if (ny < -WORLD_HALF_H + 0.14) { ny = -WORLD_HALF_H + 0.14; nvy = abs(nvy) * 0.15; nvx *= 0.92 }
                if (ny > WORLD_HALF_H - 0.14) { ny = WORLD_HALF_H - 0.14; nvy = -abs(nvy) * 0.2 }

                // Collide with walls
                for (w in walls) {
                    val (cx, cy) = closestPointOnSegment(nx, ny, w)
                    val dx = nx - cx
                    val dy = ny - cy
                    val d = hypot(dx, dy)
                    if (d in 1e-5..0.16) {
                        val ux = dx / d
                        val uy = dy / d
                        nx += ux * (0.16 - d)
                        ny += uy * (0.16 - d)
                        val vn = nvx * ux + nvy * uy
                        if (vn < 0.0) {
                            nvx -= 1.2 * vn * ux
                            nvy -= 1.2 * vn * uy
                        }
                    }
                }
                // Collide with rigid balls
                for (b in bodies) {
                    val dx = nx - b.x
                    val dy = ny - b.y
                    val d = hypot(dx, dy)
                    val minD = b.radius + 0.13
                    if (d in 1e-5..minD) {
                        val ux = dx / d
                        val uy = dy / d
                        nx += ux * (minD - d)
                        ny += uy * (minD - d)
                        val vn = (nvx - b.vx) * ux + (nvy - b.vy) * uy
                        if (vn < 0.0) {
                            nvx -= 1.15 * vn * ux
                            nvy -= 1.15 * vn * uy
                        }
                    }
                }
                fluids[i] = p.copy(x = nx, y = ny, vx = nvx, vy = nvy)
            }

            // Pairwise pressure + viscosity
            for (i in fluids.indices) {
                var a = fluids[i]
                for (j in i + 1 until fluids.size) {
                    var b = fluids[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val d = hypot(dx, dy)
                    if (d in 1e-5..fluidRad) {
                        val ux = dx / d
                        val uy = dy / d
                        val overlap = fluidRad - d
                        val push = overlap * 0.42
                        a = a.copy(x = a.x - ux * push, y = a.y - uy * push)
                        b = b.copy(x = b.x + ux * push, y = b.y + uy * push)
                        val visc = ((a.type.viscosity + b.type.viscosity) * 0.5).coerceIn(0.02, 0.7)
                        val dvx = (b.vx - a.vx) * visc * 0.25
                        val dvy = (b.vy - a.vy) * visc * 0.25
                        a = a.copy(vx = a.vx + dvx - ux * overlap * 1.4, vy = a.vy + dvy - uy * overlap * 1.4)
                        b = b.copy(vx = b.vx - dvx + ux * overlap * 1.4, vy = b.vy - dvy + uy * overlap * 1.4)
                    }
                }
                fluids[i] = a
            }
        }

        return project.copy(bodies = bodies, gears = gears, fluids = fluids)
    }

    /** Exact angular-velocity propagation along meshing gear pairs: ω₂ = −ω₁ · (z₁ / z₂). */
    fun propagateGearTrain(gears: MutableList<SandboxGear>) {
        if (gears.isEmpty()) return
        val driven = BooleanArray(gears.size)
        val queue = ArrayDeque<Int>()
        for (i in gears.indices) {
            if (gears[i].isMotor) {
                val omega = gears[i].motorRpm * 2.0 * PI / 60.0
                gears[i] = gears[i].copy(angularVel = omega)
                driven[i] = true
                queue.add(i)
            } else {
                gears[i] = gears[i].copy(angularVel = 0.0)
            }
        }
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            val gu = gears[u]
            for (v in gears.indices) {
                if (driven[v] || u == v) continue
                val gv = gears[v]
                val dist = hypot(gv.x - gu.x, gv.y - gu.y)
                val targetDist = gu.radius + gv.radius
                if (abs(dist - targetDist) <= 0.42) {
                    val omegaV = -gu.angularVel * (gu.teeth.toDouble() / gv.teeth.coerceAtLeast(1))
                    gears[v] = gv.copy(angularVel = omegaV)
                    driven[v] = true
                    queue.add(v)
                }
            }
        }
    }

    private fun collideCircleSegment(b: SandboxBody, w: SandboxWall): SandboxBody {
        val (cx, cy) = closestPointOnSegment(b.x, b.y, w)
        val dx = b.x - cx
        val dy = b.y - cy
        val d = hypot(dx, dy)
        if (d <= 1e-6 || d >= b.radius) return b
        val nx = dx / d
        val ny = dy / d
        val push = b.radius - d
        val vn = b.vx * nx + b.vy * ny
        var nvx = b.vx
        var nvy = b.vy
        if (vn < 0.0) {
            val e = b.material.restitution
            nvx -= (1.0 + e) * vn * nx
            nvy -= (1.0 + e) * vn * ny
            // Tangent friction
            val tx = -ny
            val ty = nx
            val vt = nvx * tx + nvy * ty
            nvx -= vt * b.material.friction * 0.12 * tx
            nvy -= vt * b.material.friction * 0.12 * ty
        }
        return b.copy(x = b.x + nx * push, y = b.y + ny * push, vx = nvx, vy = nvy)
    }

    private fun collideBodyGear(b: SandboxBody, g: SandboxGear): SandboxBody {
        val dx = b.x - g.x
        val dy = b.y - g.y
        val d = hypot(dx, dy)
        val minD = b.radius + g.radius
        if (d <= 1e-6 || d >= minD) return b
        val nx = dx / d
        val ny = dy / d
        // Rim tangential speed v = ω × r
        val gvx = -g.angularVel * g.radius * ny
        val gvy = g.angularVel * g.radius * nx
        val rvx = b.vx - gvx
        val rvy = b.vy - gvy
        val vn = rvx * nx + rvy * ny
        var nvx = b.vx
        var nvy = b.vy
        if (vn < 0.0) {
            val e = b.material.restitution
            nvx -= (1.0 + e) * vn * nx
            nvy -= (1.0 + e) * vn * ny
            // Carry ball along rotating gear teeth!
            val tx = -ny
            val ty = nx
            val vt = (nvx - gvx) * tx + (nvy - gvy) * ty
            nvx -= vt * 0.35 * tx
            nvy -= vt * 0.35 * ty
        }
        return b.copy(x = b.x + nx * (minD - d), y = b.y + ny * (minD - d), vx = nvx, vy = nvy)
    }

    private fun closestPointOnSegment(px: Double, py: Double, w: SandboxWall): Pair<Double, Double> {
        val dx = w.x2 - w.x1
        val dy = w.y2 - w.y1
        val l2 = dx * dx + dy * dy
        if (l2 < 1e-9) return w.x1 to w.y1
        val t = (((px - w.x1) * dx + (py - w.y1) * dy) / l2).coerceIn(0.0, 1.0)
        return (w.x1 + t * dx) to (w.y1 + t * dy)
    }
}
