package com.hexacalc.app.ui.tools.projectile

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class ProjectilePoint(val t: Double, val x: Double, val y: Double, val vx: Double, val vy: Double) {
    val speed: Double get() = sqrt(vx * vx + vy * vy)
}

data class ProjectileResult(
    val points: List<ProjectilePoint>,
    val flightTime: Double,
    val range: Double,
    val minX: Double,
    val maxX: Double,
    val maxHeight: Double,
    val impactSpeed: Double,
    val optimalAngleDeg: Double,
    val bounceCount: Int,
)

data class PlanetPreset(val id: String, val nameEn: String, val nameRu: String, val gravity: Double, val airDensity: Double)
data class ObjectPreset(val id: String, val nameEn: String, val nameRu: String, val dragCoeff: Double, val massKg: Double, val areaM2: Double)

val PLANET_PRESETS = listOf(
    PlanetPreset("earth", "Earth", "Земля", 9.80665, 1.225),
    PlanetPreset("moon", "Moon", "Луна", 1.62, 0.0),
    PlanetPreset("mars", "Mars", "Марс", 3.721, 0.02),
    PlanetPreset("venus", "Venus", "Венера", 8.87, 65.0),
    PlanetPreset("jupiter", "Jupiter", "Юпитер", 24.79, 0.16),
)

val OBJECT_PRESETS = listOf(
    ObjectPreset("cannonball", "Iron Ball", "Ядро", 0.47, 5.0, 0.018),
    ObjectPreset("tennis", "Tennis Ball", "Теннисный мяч", 0.55, 0.058, 0.0034),
    ObjectPreset("football", "Soccer Ball", "Футбольный мяч", 0.25, 0.43, 0.038),
    ObjectPreset("shuttle", "Shuttlecock", "Волан", 0.65, 0.005, 0.0035),
)

object ProjectileMath {
    /** Full 360° RK4 ballistic simulation with wind, air drag, and optional ground bounces. */
    fun simulate(
        speed: Double,
        angleDeg: Double,
        height0: Double,
        gravity: Double,
        airDrag: Boolean,
        airDensity: Double = 1.225,
        dragCoeff: Double = 0.47,
        massKg: Double = 1.0,
        areaM2: Double = 0.01,
        windSpeed: Double = 0.0,
        restitution: Double = 0.0,
    ): ProjectileResult {
        val g = gravity.coerceAtLeast(0.1)
        val v0 = speed.coerceAtLeast(0.0)
        val y0 = height0.coerceAtLeast(0.0)
        val normAngle = ((angleDeg % 360.0) + 360.0) % 360.0
        val rad = normAngle * PI / 180.0
        val k = if (airDrag && massKg > 0.0 && airDensity > 0.0) {
            0.5 * airDensity * dragCoeff * areaM2 / massKg
        } else {
            0.0
        }
        val e = restitution.coerceIn(0.0, 0.95)

        val dt = 0.02
        val maxTime = 120.0
        var t = 0.0
        var x = 0.0
        var y = y0
        var vx = v0 * cos(rad)
        var vy = v0 * sin(rad)
        val points = mutableListOf(ProjectilePoint(0.0, x, y, vx, vy))
        var maxH = y
        var minX = x
        var maxX = x
        var bounces = 0

        fun accel(cvx: Double, cvy: Double): Pair<Double, Double> {
            val rvx = cvx - windSpeed
            val sp = sqrt(rvx * rvx + cvy * cvy)
            return (-k * sp * rvx) to (-g - k * sp * cvy)
        }

        while (t < maxTime && points.size < 6000) {
            // If launched straight down/horizontally from ground height 0 with no upward velocity
            if (y <= 0.0 && vy <= 0.0 && t == 0.0) {
                break
            }
            val (ax1, ay1) = accel(vx, vy)
            val vx2 = vx + ax1 * dt * 0.5
            val vy2 = vy + ay1 * dt * 0.5
            val (ax2, ay2) = accel(vx2, vy2)
            val vx3 = vx + ax2 * dt * 0.5
            val vy3 = vy + ay2 * dt * 0.5
            val (ax3, ay3) = accel(vx3, vy3)
            val vx4 = vx + ax3 * dt
            val vy4 = vy + ay3 * dt
            val (ax4, ay4) = accel(vx4, vy4)

            val nx = x + (dt / 6.0) * (vx + 2 * vx2 + 2 * vx3 + vx4)
            val ny = y + (dt / 6.0) * (vy + 2 * vy2 + 2 * vy3 + vy4)
            val nvx = vx + (dt / 6.0) * (ax1 + 2 * ax2 + 2 * ax3 + ax4)
            val nvy = vy + (dt / 6.0) * (ay1 + 2 * ay2 + 2 * ay3 + ay4)
            val nt = t + dt

            if (ny > maxH) maxH = ny
            if (nx < minX) minX = nx
            if (nx > maxX) maxX = nx

            if (ny <= 0.0 && nt > dt * 0.5) {
                val frac = if (y - ny != 0.0) (y / (y - ny)).coerceIn(0.0, 1.0) else 1.0
                val landT = t + dt * frac
                val landX = x + (nx - x) * frac
                val landVx = vx + (nvx - vx) * frac
                val landVy = vy + (nvy - vy) * frac
                if (landX < minX) minX = landX
                if (landX > maxX) maxX = landX
                points += ProjectilePoint(landT, landX, 0.0, landVx, landVy)
                if (e > 0.05 && abs(landVy) > 0.9 && bounces < 12) {
                    bounces++
                    t = landT
                    x = landX
                    y = 0.001
                    vx = landVx * 0.94
                    vy = abs(landVy) * e
                    continue
                }
                break
            }
            x = nx; y = ny; vx = nvx; vy = nvy; t = nt
            points += ProjectilePoint(t, x, y, vx, vy)
        }

        val last = points.last()
        val optAngle = if (v0 <= 0.0) 45.0 else {
            val s = sqrt((v0 * v0 + 2.0 * g * y0) / (2.0 * v0 * v0 + 2.0 * g * y0))
            (Math.toDegrees(atan2(s, sqrt((1.0 - s * s).coerceAtLeast(0.0))))).coerceIn(1.0, 45.0)
        }

        return ProjectileResult(
            points = points,
            flightTime = last.t,
            range = last.x,
            minX = minX,
            maxX = maxX,
            maxHeight = maxH,
            impactSpeed = last.speed,
            optimalAngleDeg = optAngle,
            bounceCount = bounces,
        )
    }

    fun sampleAtTime(result: ProjectileResult, t: Double): ProjectilePoint {
        val pts = result.points
        if (pts.isEmpty()) return ProjectilePoint(0.0, 0.0, 0.0, 0.0, 0.0)
        if (t <= 0.0) return pts.first()
        if (t >= result.flightTime) return pts.last()
        var lo = 0
        var hi = pts.lastIndex
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (pts[mid].t <= t) lo = mid else hi = mid
        }
        val a = pts[lo]
        val b = pts[hi]
        val span = (b.t - a.t).takeIf { it > 0.0 } ?: return a
        val f = ((t - a.t) / span).coerceIn(0.0, 1.0)
        return ProjectilePoint(
            t = t,
            x = a.x + (b.x - a.x) * f,
            y = a.y + (b.y - a.y) * f,
            vx = a.vx + (b.vx - a.vx) * f,
            vy = a.vy + (b.vy - a.vy) * f,
        )
    }
}
