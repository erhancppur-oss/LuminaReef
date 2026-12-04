package com.maximasoft.luminareef.domain.model

/** One decoration placed in a tank. Coordinates are fractions of the tank (0..1), y = anchor point. */
data class PlacedDecor(
    val uid: Long,
    val kindId: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val flip: Boolean = false,
    /** Draw order; higher is closer to the glass. */
    val z: Float = 0.5f,
)

/** One creature living in a tank. [seed] makes every koi/betta pattern unique. */
data class TankFish(
    val uid: Long,
    val speciesId: String,
    val seed: Int,
    val name: String = "",
)

data class Aquarium(
    val id: Long = 0,
    val name: String,
    val substrateId: String = "sand",
    val waterId: String = "lagoon",
    val fish: List<TankFish> = emptyList(),
    val decor: List<PlacedDecor> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val thumbPath: String? = null,
) {
    companion object {
        const val MAX_FISH = 40
        const val MAX_DECOR = 40

        /** The tank every new player starts with: already pretty, so the first second feels magical. */
        fun starter(name: String): Aquarium {
            var uid = 1L
            fun d(k: String, x: Float, y: Float, s: Float = 1f, z: Float = 0.5f, flip: Boolean = false) =
                PlacedDecor(uid++, k, x, y, s, flip, z)
            val decor = listOf(
                d("kelp", 0.07f, 0.93f, 1.05f, 0.2f),
                d("kelp", 0.9f, 0.92f, 0.85f, 0.25f, flip = true),
                d("rock_arch", 0.72f, 0.94f, 1f, 0.3f),
                d("sea_fan", 0.58f, 0.93f, 0.9f, 0.35f),
                d("rock_stack", 0.82f, 0.96f, 1f, 0.45f),
                d("eelgrass", 0.22f, 0.96f, 0.9f, 0.55f),
                d("fern", 0.34f, 0.97f, 1f, 0.6f),
                d("rock_round", 0.43f, 0.975f, 1f, 0.7f),
                d("coral_branch", 0.64f, 0.975f, 0.9f, 0.65f),
                d("moss_ball", 0.53f, 0.985f, 1f, 0.85f),
                d("air_stone", 0.15f, 0.985f, 1f, 0.9f),
                d("shells", 0.48f, 0.995f, 0.8f, 0.95f),
                d("lily", 0.3f, 0.05f, 1f, 0.5f),
            )
            var f = 100L
            val fish = buildList {
                repeat(2) { add(TankFish(f++, "goldfish", (f * 7919).toInt())) }
                add(TankFish(f++, "clown", 4242))
                repeat(6) { add(TankFish(f++, "neon", (f * 7919).toInt())) }
                repeat(3) { add(TankFish(f++, "guppy", (f * 7919).toInt())) }
            }
            return Aquarium(name = name, fish = fish, decor = decor)
        }
    }
}

/** A saved sound mix: sound id -> volume 0..1. */
data class SoundMix(
    val id: Long = 0,
    val name: String,
    val layers: Map<String, Float>,
    val builtIn: Boolean = false,
)

enum class TimeOfDay { AUTO, DAY, SUNSET, NIGHT }
enum class Weather { CLEAR, RAIN, STORM, SNOW, RAYS }
enum class FpsMode { SMOOTH, BALANCED, SAVER }
enum class Season { NONE, SPRING, SUMMER, AUTUMN, WINTER }
