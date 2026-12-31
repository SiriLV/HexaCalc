package com.hexacalc.app.ui.tools.sandbox

import kotlinx.serialization.Serializable

@Serializable
enum class SandboxMaterial(
    val density: Double,
    val restitution: Double,
    val friction: Double,
    val colorHex: Long,
    val nameEn: String,
    val nameRu: String,
) {
    STEEL(7.8, 0.45, 0.3, 0xFF78909C, "Steel", "Сталь"),
    WOOD(0.7, 0.35, 0.55, 0xFFA1887F, "Wood", "Дерево"),
    RUBBER(1.2, 0.90, 0.7, 0xFFFF7043, "Rubber", "Резина"),
    ICE(0.92, 0.25, 0.04, 0xFF4FC3F7, "Ice", "Лёд"),
    GOLD(19.3, 0.30, 0.35, 0xFFFFCA28, "Gold", "Золото"),
}

@Serializable
enum class FluidType(
    val viscosity: Double,
    val colorHex: Long,
    val nameEn: String,
    val nameRu: String,
) {
    WATER(0.08, 0xFF29B6F6, "Water", "Вода"),
    OIL(0.24, 0xFFD4E157, "Oil", "Масло"),
    HONEY(0.55, 0xFFFFB300, "Honey", "Мёд"),
    PLASMA(0.03, 0xFFAB47BC, "Plasma", "Плазма"),
}

@Serializable
data class SandboxBody(
    val id: Int,
    val x: Double,
    val y: Double,
    val z: Double = 0.0,
    val vx: Double = 0.0,
    val vy: Double = 0.0,
    val vz: Double = 0.0,
    val radius: Double = 0.55,
    val material: SandboxMaterial = SandboxMaterial.RUBBER,
    val pinned: Boolean = false,
)

@Serializable
data class SandboxWall(
    val id: Int,
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val z: Double = 0.0,
)

@Serializable
data class SandboxGear(
    val id: Int,
    val x: Double,
    val y: Double,
    val z: Double = 0.0,
    val teeth: Int = 12,
    val radius: Double = 1.2,
    val angle: Double = 0.0,
    val angularVel: Double = 0.0,
    val isMotor: Boolean = false,
    val motorRpm: Double = 24.0,
    val colorHex: Long = 0xFF7E57C2,
)

@Serializable
data class SandboxSpring(
    val id: Int,
    val bodyAId: Int,
    val bodyBId: Int,
    val restLength: Double = 2.6,
    val stiffness: Double = 28.0,
    val damping: Double = 0.65,
)

@Serializable
data class SandboxFluidParticle(
    val x: Double,
    val y: Double,
    val z: Double = 0.0,
    val vx: Double = 0.0,
    val vy: Double = 0.0,
    val vz: Double = 0.0,
    val type: FluidType = FluidType.WATER,
)

@Serializable
data class SandboxEmitter(
    val id: Int,
    val x: Double,
    val y: Double,
    val z: Double = 0.0,
    val angleDeg: Double = 45.0,
    val speed: Double = 8.0,
    val ratePerSec: Double = 8.0,
    val spawnsFluid: Boolean = true,
    val fluidType: FluidType = FluidType.WATER,
    val material: SandboxMaterial = SandboxMaterial.RUBBER,
)

@Serializable
data class SandboxProject(
    val version: Int = 1,
    val id: String,
    val name: String,
    val gravity: Double = 9.81,
    val wind: Double = 0.0,
    val airDrag: Double = 0.02,
    val bodies: List<SandboxBody> = emptyList(),
    val walls: List<SandboxWall> = emptyList(),
    val gears: List<SandboxGear> = emptyList(),
    val springs: List<SandboxSpring> = emptyList(),
    val fluids: List<SandboxFluidParticle> = emptyList(),
    val emitters: List<SandboxEmitter> = emptyList(),
)

object SandboxTemplates {
    fun gearTrain(): SandboxProject = SandboxProject(
        id = "tpl_gears",
        name = "Gear Train",
        gravity = 9.81,
        gears = listOf(
            SandboxGear(1, x = -2.4, y = 0.0, teeth = 10, radius = 1.0, isMotor = true, motorRpm = 24.0, colorHex = 0xFFFF8A33),
            SandboxGear(2, x = -0.05, y = 0.0, teeth = 14, radius = 1.38, colorHex = 0xFF7E57C2),
            SandboxGear(3, x = 2.08, y = 0.0, teeth = 8, radius = 0.78, colorHex = 0xFF26A69A),
        ),
        bodies = listOf(
            SandboxBody(1, x = -2.4, y = 3.2, radius = 0.45, material = SandboxMaterial.RUBBER),
            SandboxBody(2, x = 0.1, y = 3.6, radius = 0.5, material = SandboxMaterial.STEEL),
        ),
        walls = listOf(
            SandboxWall(1, -5.8, -4.0, 5.8, -4.0),
        ),
    )

    fun fluidFountain(): SandboxProject = SandboxProject(
        id = "tpl_fluid",
        name = "Fluid Basin",
        gravity = 9.81,
        emitters = listOf(
            SandboxEmitter(1, x = -3.6, y = 2.8, angleDeg = 22.0, speed = 7.2, ratePerSec = 18.0, spawnsFluid = true, fluidType = FluidType.WATER),
        ),
        walls = listOf(
            SandboxWall(1, -5.2, -3.8, 5.2, -3.8),
            SandboxWall(2, -5.2, -3.8, -5.2, 2.0),
            SandboxWall(3, 5.2, -3.8, 5.2, 2.0),
            SandboxWall(4, -2.2, 0.2, 1.8, -0.8),
        ),
        bodies = listOf(
            SandboxBody(1, x = 2.5, y = -2.0, radius = 0.65, material = SandboxMaterial.WOOD),
        ),
    )

    fun newtonsCradle(): SandboxProject = SandboxProject(
        id = "tpl_cradle",
        name = "Collisions & Cradle",
        gravity = 9.81,
        bodies = listOf(
            SandboxBody(1, -2.4, 3.0, pinned = true, radius = 0.28, material = SandboxMaterial.STEEL),
            SandboxBody(2, -1.2, 3.0, pinned = true, radius = 0.28, material = SandboxMaterial.STEEL),
            SandboxBody(3, 0.0, 3.0, pinned = true, radius = 0.28, material = SandboxMaterial.STEEL),
            SandboxBody(4, 1.2, 3.0, pinned = true, radius = 0.28, material = SandboxMaterial.STEEL),
            SandboxBody(5, -4.4, 1.8, radius = 0.58, material = SandboxMaterial.STEEL),
            SandboxBody(6, -1.2, -0.2, radius = 0.58, material = SandboxMaterial.STEEL),
            SandboxBody(7, 0.0, -0.2, radius = 0.58, material = SandboxMaterial.STEEL),
            SandboxBody(8, 1.2, -0.2, radius = 0.58, material = SandboxMaterial.STEEL),
        ),
        springs = listOf(
            SandboxSpring(1, 1, 5, restLength = 3.2, stiffness = 220.0, damping = 0.15),
            SandboxSpring(2, 2, 6, restLength = 3.2, stiffness = 220.0, damping = 0.15),
            SandboxSpring(3, 3, 7, restLength = 3.2, stiffness = 220.0, damping = 0.15),
            SandboxSpring(4, 4, 8, restLength = 3.2, stiffness = 220.0, damping = 0.15),
        ),
    )

    fun springOscillator(): SandboxProject = SandboxProject(
        id = "tpl_spring",
        name = "Spring Lab",
        gravity = 9.81,
        bodies = listOf(
            SandboxBody(1, 0.0, 3.2, pinned = true, radius = 0.32, material = SandboxMaterial.STEEL),
            SandboxBody(2, 1.6, 0.6, radius = 0.62, material = SandboxMaterial.GOLD),
            SandboxBody(3, -1.4, -1.5, radius = 0.52, material = SandboxMaterial.RUBBER),
        ),
        springs = listOf(
            SandboxSpring(1, 1, 2, restLength = 2.4, stiffness = 26.0, damping = 0.35),
            SandboxSpring(2, 2, 3, restLength = 2.2, stiffness = 22.0, damping = 0.35),
        ),
        walls = listOf(
            SandboxWall(1, -5.8, -4.0, 5.8, -4.0),
        ),
    )

    fun projectileLab(): SandboxProject = SandboxProject(
        id = "tpl_proj",
        name = "Ballistics Range",
        gravity = 9.81,
        wind = -1.5,
        emitters = listOf(
            SandboxEmitter(1, x = -4.6, y = -2.0, angleDeg = 52.0, speed = 11.5, ratePerSec = 0.8, spawnsFluid = false, material = SandboxMaterial.RUBBER),
        ),
        walls = listOf(
            SandboxWall(1, -5.8, -4.0, 5.8, -4.0),
            SandboxWall(2, 2.5, -4.0, 2.5, -1.4),
        ),
        bodies = listOf(
            SandboxBody(1, 4.0, -3.2, radius = 0.65, material = SandboxMaterial.WOOD),
            SandboxBody(2, 4.0, -1.9, radius = 0.5, material = SandboxMaterial.GOLD),
        ),
    )

    fun empty(): SandboxProject = SandboxProject(
        id = "tpl_empty",
        name = "Empty Lab",
        walls = listOf(SandboxWall(1, -5.8, -4.0, 5.8, -4.0)),
    )

    val all: List<SandboxProject> = listOf(
        gearTrain(),
        fluidFountain(),
        newtonsCradle(),
        springOscillator(),
        projectileLab(),
        empty(),
    )
}
