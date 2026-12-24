package com.maximasoft.luminareef.domain.model

import com.maximasoft.luminareef.R

/** Where in the water column a creature likes to be. */
enum class Zone { TOP, MID, BOTTOM, ANY }

/** How a creature moves; each one is simulated differently in [com.maximasoft.luminareef.render.AquaScene]. */
enum class SwimStyle { NORMAL, DART, GLIDE, HOVER, BOTTOM, DRIFT, VERTICAL }

enum class Rarity { COMMON, RARE, EPIC, LEGENDARY }

/**
 * How an item is unlocked.
 * - [level]: player level needed before it can be used or bought.
 * - [pearls]: price in pearls (0 = free once the level is reached).
 * - [premium]: only via a rewarded ad (one ad = one item, forever) or the Premium Pack.
 */
data class UnlockRule(val level: Int = 1, val pearls: Int = 0, val premium: Boolean = false) {
    val isStarter get() = level <= 1 && pearls == 0 && !premium

    companion object {
        val FREE = UnlockRule()
        fun level(l: Int) = UnlockRule(level = l)
        fun pearls(p: Int, l: Int = 1) = UnlockRule(level = l, pearls = p)
        val PREMIUM = UnlockRule(premium = true)
    }
}

/** Anything that can be unlocked shares this. */
interface Unlockable {
    val id: String
    val nameRes: Int
    val unlock: UnlockRule
}

data class Species(
    override val id: String,
    override val nameRes: Int,
    val factRes: Int,
    /** Body length as a fraction of the tank height. */
    val size: Float,
    /** Cruise speed in tank heights per second. */
    val speed: Float,
    val zone: Zone,
    val style: SwimStyle,
    val school: Boolean,
    /** Bioluminescent tint used in night mode (ARGB). */
    val glow: Long,
    /** 0..1 how strongly it glows at night. */
    val glowAmount: Float,
    val rarity: Rarity,
    override val unlock: UnlockRule,
    /** How many come in when you add one (schooling fish come as a small group). */
    val groupSize: Int = 1,
) : Unlockable

enum class DecorCategory { ROCKS, CORAL, ORNAMENT, PLANT }

/** Where the sprite is anchored. Floating plants hang from the water surface. */
enum class Anchor { FLOOR, SURFACE }

data class DecorKind(
    override val id: String,
    override val nameRes: Int,
    val category: DecorCategory,
    /** Default height as a fraction of the tank height. */
    val height: Float,
    /** Width / height of the art. */
    val aspect: Float,
    /** Sways with the current (plants, sea fans, anemones). */
    val sway: Float,
    val anchor: Anchor = Anchor.FLOOR,
    /** Emits bubbles (air stone, chest, wreck). */
    val bubbles: Boolean = false,
    /** Glows softly in night mode (ARGB, 0 = no glow). */
    val glow: Long = 0,
    override val unlock: UnlockRule = UnlockRule.FREE,
) : Unlockable

data class Substrate(
    override val id: String,
    override val nameRes: Int,
    val base: Long,
    val accent: Long,
    /** 0 = fine sand ripples, 1 = gravel, 2 = black sparkly sand, 3 = colorful pebbles, 4 = coral sand */
    val pattern: Int,
    override val unlock: UnlockRule = UnlockRule.FREE,
) : Unlockable

data class WaterStyle(
    override val id: String,
    override val nameRes: Int,
    val top: Long,
    val deep: Long,
    override val unlock: UnlockRule = UnlockRule.FREE,
) : Unlockable

enum class SoundGroup { NATURE, NOISE, MUSIC }

data class SoundKind(
    override val id: String,
    override val nameRes: Int,
    val group: SoundGroup,
    val icon: String,
    override val unlock: UnlockRule = UnlockRule.FREE,
) : Unlockable

object Catalog {

    val species: List<Species> = listOf(
        Species("goldfish", R.string.fish_goldfish, R.string.fact_goldfish, 0.115f, 0.07f, Zone.MID, SwimStyle.NORMAL, false, 0xFFFFB347, 0.6f, Rarity.COMMON, UnlockRule.FREE),
        Species("neon", R.string.fish_neon, R.string.fact_neon, 0.061f, 0.11f, Zone.MID, SwimStyle.NORMAL, true, 0xFF39E6FF, 1f, Rarity.COMMON, UnlockRule.FREE, groupSize = 6),
        Species("guppy", R.string.fish_guppy, R.string.fact_guppy, 0.068f, 0.09f, Zone.TOP, SwimStyle.NORMAL, true, 0xFFFF7BD5, 0.7f, Rarity.COMMON, UnlockRule.FREE, groupSize = 3),
        Species("danio", R.string.fish_danio, R.string.fact_danio, 0.061f, 0.16f, Zone.TOP, SwimStyle.DART, true, 0xFF9AD7FF, 0.6f, Rarity.COMMON, UnlockRule.level(2), groupSize = 5),
        Species("clown", R.string.fish_clown, R.string.fact_clown, 0.088f, 0.07f, Zone.MID, SwimStyle.HOVER, false, 0xFFFF8A3D, 0.7f, Rarity.COMMON, UnlockRule.level(2), groupSize = 2),
        Species("angel", R.string.fish_angel, R.string.fact_angel, 0.135f, 0.05f, Zone.MID, SwimStyle.GLIDE, false, 0xFFE8F4FF, 0.6f, Rarity.COMMON, UnlockRule.pearls(60, 2)),
        Species("betta", R.string.fish_betta, R.string.fact_betta, 0.115f, 0.045f, Zone.TOP, SwimStyle.GLIDE, false, 0xFF6F7BFF, 0.9f, Rarity.RARE, UnlockRule.pearls(90, 3)),
        Species("corydoras", R.string.fish_corydoras, R.string.fact_corydoras, 0.068f, 0.05f, Zone.BOTTOM, SwimStyle.BOTTOM, true, 0xFFD9C7A0, 0.4f, Rarity.COMMON, UnlockRule.level(3), groupSize = 3),
        Species("tang", R.string.fish_tang, R.string.fact_tang, 0.121f, 0.09f, Zone.MID, SwimStyle.NORMAL, false, 0xFF2F8BFF, 0.8f, Rarity.RARE, UnlockRule.pearls(120, 4)),
        Species("rainbow", R.string.fish_rainbow, R.string.fact_rainbow, 0.088f, 0.1f, Zone.MID, SwimStyle.NORMAL, true, 0xFF7CF7C8, 0.9f, Rarity.RARE, UnlockRule.pearls(100, 4), groupSize = 3),
        Species("koi", R.string.fish_koi, R.string.fact_koi, 0.203f, 0.045f, Zone.TOP, SwimStyle.GLIDE, false, 0xFFFFD2A6, 0.5f, Rarity.RARE, UnlockRule.pearls(150, 5)),
        Species("seahorse", R.string.fish_seahorse, R.string.fact_seahorse, 0.121f, 0.02f, Zone.MID, SwimStyle.VERTICAL, false, 0xFFFFC15E, 0.7f, Rarity.RARE, UnlockRule.pearls(140, 5)),
        Species("discus", R.string.fish_discus, R.string.fact_discus, 0.135f, 0.04f, Zone.MID, SwimStyle.GLIDE, false, 0xFFFF6B6B, 0.7f, Rarity.RARE, UnlockRule.pearls(160, 6)),
        Species("butterfly", R.string.fish_butterfly, R.string.fact_butterfly, 0.101f, 0.07f, Zone.MID, SwimStyle.NORMAL, false, 0xFFFFF27A, 0.7f, Rarity.RARE, UnlockRule.pearls(130, 6)),
        Species("puffer", R.string.fish_puffer, R.string.fact_puffer, 0.101f, 0.035f, Zone.MID, SwimStyle.HOVER, false, 0xFFE6FF8F, 0.6f, Rarity.EPIC, UnlockRule.pearls(220, 7)),
        Species("jelly", R.string.fish_jelly, R.string.fact_jelly, 0.149f, 0.015f, Zone.ANY, SwimStyle.DRIFT, false, 0xFFB79CFF, 1f, Rarity.EPIC, UnlockRule.pearls(240, 8)),
        Species("gramma", R.string.fish_gramma, R.string.fact_gramma, 0.074f, 0.08f, Zone.MID, SwimStyle.NORMAL, false, 0xFFC77DFF, 0.8f, Rarity.RARE, UnlockRule.pearls(110, 8)),
        Species("lion", R.string.fish_lion, R.string.fact_lion, 0.176f, 0.03f, Zone.MID, SwimStyle.GLIDE, false, 0xFFFF9E80, 0.6f, Rarity.EPIC, UnlockRule.PREMIUM),
        Species("mandarin", R.string.fish_mandarin, R.string.fact_mandarin, 0.081f, 0.04f, Zone.BOTTOM, SwimStyle.HOVER, false, 0xFF4DFFDF, 1f, Rarity.EPIC, UnlockRule.PREMIUM),
        Species("axolotl", R.string.fish_axolotl, R.string.fact_axolotl, 0.149f, 0.025f, Zone.BOTTOM, SwimStyle.BOTTOM, false, 0xFFFFB3D9, 0.8f, Rarity.EPIC, UnlockRule.PREMIUM),
        Species("lantern", R.string.fish_lantern, R.string.fact_lantern, 0.081f, 0.06f, Zone.ANY, SwimStyle.NORMAL, true, 0xFF66FFF0, 1f, Rarity.LEGENDARY, UnlockRule.PREMIUM, groupSize = 4),
        Species("spirit_koi", R.string.fish_spirit_koi, R.string.fact_spirit_koi, 0.203f, 0.04f, Zone.TOP, SwimStyle.GLIDE, false, 0xFFA8F0FF, 1f, Rarity.LEGENDARY, UnlockRule.PREMIUM),
    )

    val decor: List<DecorKind> = listOf(
        // rocks
        DecorKind("rock_round", R.string.decor_rock_round, DecorCategory.ROCKS, 0.12f, 1.4f, 0f),
        DecorKind("rock_stack", R.string.decor_rock_stack, DecorCategory.ROCKS, 0.2f, 0.75f, 0f),
        DecorKind("rock_arch", R.string.decor_rock_arch, DecorCategory.ROCKS, 0.2f, 1.5f, 0f, unlock = UnlockRule.level(2)),
        DecorKind("driftwood", R.string.decor_driftwood, DecorCategory.ROCKS, 0.16f, 2.2f, 0f, unlock = UnlockRule.pearls(40, 2)),
        DecorKind("shells", R.string.decor_shells, DecorCategory.ROCKS, 0.06f, 2f, 0f),
        // coral
        DecorKind("coral_branch", R.string.decor_coral_branch, DecorCategory.CORAL, 0.18f, 1f, 0.15f, glow = 0xFFFF7EB6),
        DecorKind("coral_brain", R.string.decor_coral_brain, DecorCategory.CORAL, 0.1f, 1.5f, 0f, glow = 0xFF9DFF8A, unlock = UnlockRule.level(2)),
        DecorKind("sea_fan", R.string.decor_sea_fan, DecorCategory.CORAL, 0.24f, 1f, 0.6f, glow = 0xFFFF6FD8, unlock = UnlockRule.pearls(60, 3)),
        DecorKind("anemone", R.string.decor_anemone, DecorCategory.CORAL, 0.12f, 1.2f, 1f, glow = 0xFFFFA8F5, unlock = UnlockRule.pearls(50, 2)),
        DecorKind("tube_coral", R.string.decor_tube_coral, DecorCategory.CORAL, 0.15f, 1f, 0.1f, glow = 0xFF7AF7FF, unlock = UnlockRule.pearls(80, 4)),
        // ornaments
        DecorKind("air_stone", R.string.decor_air_stone, DecorCategory.ORNAMENT, 0.04f, 1.6f, 0f, bubbles = true),
        DecorKind("chest", R.string.decor_chest, DecorCategory.ORNAMENT, 0.1f, 1.35f, 0f, bubbles = true, glow = 0xFFFFD45E, unlock = UnlockRule.level(2)),
        DecorKind("amphora", R.string.decor_amphora, DecorCategory.ORNAMENT, 0.14f, 0.7f, 0f, unlock = UnlockRule.pearls(40, 3)),
        DecorKind("castle", R.string.decor_castle, DecorCategory.ORNAMENT, 0.3f, 0.9f, 0f, glow = 0xFFFFE08A, unlock = UnlockRule.pearls(120, 4)),
        DecorKind("shipwreck", R.string.decor_shipwreck, DecorCategory.ORNAMENT, 0.24f, 1.9f, 0f, bubbles = true, glow = 0xFFFFC36B, unlock = UnlockRule.pearls(160, 5)),
        DecorKind("bridge", R.string.decor_bridge, DecorCategory.ORNAMENT, 0.16f, 2.2f, 0f, unlock = UnlockRule.pearls(90, 5)),
        DecorKind("diver", R.string.decor_diver, DecorCategory.ORNAMENT, 0.13f, 0.9f, 0f, bubbles = true, glow = 0xFF8AE8FF, unlock = UnlockRule.pearls(110, 6)),
        DecorKind("temple", R.string.decor_temple, DecorCategory.ORNAMENT, 0.26f, 1.1f, 0f, glow = 0xFF9BF6FF, unlock = UnlockRule.PREMIUM),
        DecorKind("lighthouse", R.string.decor_lighthouse, DecorCategory.ORNAMENT, 0.34f, 0.5f, 0f, glow = 0xFFFFF2A8, unlock = UnlockRule.PREMIUM),
        DecorKind("crystal", R.string.decor_crystal, DecorCategory.ORNAMENT, 0.14f, 0.9f, 0f, glow = 0xFFB28CFF, unlock = UnlockRule.PREMIUM),
        // plants
        DecorKind("kelp", R.string.decor_kelp, DecorCategory.PLANT, 0.55f, 0.32f, 1f),
        DecorKind("eelgrass", R.string.decor_eelgrass, DecorCategory.PLANT, 0.3f, 0.7f, 1f),
        DecorKind("fern", R.string.decor_fern, DecorCategory.PLANT, 0.18f, 1f, 0.6f, unlock = UnlockRule.level(2)),
        DecorKind("ludwigia", R.string.decor_ludwigia, DecorCategory.PLANT, 0.28f, 0.6f, 0.8f, unlock = UnlockRule.pearls(40, 2)),
        DecorKind("moss_ball", R.string.decor_moss_ball, DecorCategory.PLANT, 0.05f, 1f, 0f),
        DecorKind("lily", R.string.decor_lily, DecorCategory.PLANT, 0.09f, 2.4f, 0.4f, anchor = Anchor.SURFACE, unlock = UnlockRule.pearls(70, 3)),
        DecorKind("lotus", R.string.decor_lotus, DecorCategory.PLANT, 0.12f, 1.6f, 0.4f, anchor = Anchor.SURFACE, glow = 0xFFFFB8E6, unlock = UnlockRule.pearls(100, 5)),
        DecorKind("glow_grass", R.string.decor_glow_grass, DecorCategory.PLANT, 0.26f, 0.8f, 1f, glow = 0xFF6BFFB8, unlock = UnlockRule.PREMIUM),
    )

    val substrates: List<Substrate> = listOf(
        Substrate("sand", R.string.sub_sand, 0xFFE3CFA4, 0xFFC4A77A, 0),
        Substrate("gravel", R.string.sub_gravel, 0xFF9C9488, 0xFF6E665C, 1),
        Substrate("black_sand", R.string.sub_black_sand, 0xFF2A2A30, 0xFF52525E, 2, UnlockRule.level(2)),
        Substrate("pebbles", R.string.sub_pebbles, 0xFFB7A6D9, 0xFF6FC6C9, 3, UnlockRule.pearls(50, 3)),
        Substrate("coral_sand", R.string.sub_coral_sand, 0xFFF6E3DA, 0xFFE8B6A8, 4, UnlockRule.pearls(60, 4)),
        Substrate("volcanic", R.string.sub_volcanic, 0xFF3A2C2A, 0xFF8A3B24, 1, UnlockRule.pearls(70, 5)),
        Substrate("aragonite", R.string.sub_aragonite, 0xFFFFF6EA, 0xFFD9CDBA, 0, UnlockRule.pearls(50, 3)),
    )

    val waters: List<WaterStyle> = listOf(
        WaterStyle("lagoon", R.string.water_lagoon, 0xFF4FD1D9, 0xFF0B4F6C),
        WaterStyle("ocean", R.string.water_ocean, 0xFF3A8DDE, 0xFF071E46),
        WaterStyle("river", R.string.water_river, 0xFF6FCB9F, 0xFF0F3D33, UnlockRule.level(2)),
        WaterStyle("amazon", R.string.water_amazon, 0xFFC9A66B, 0xFF2B1A0C, UnlockRule.pearls(60, 3)),
        WaterStyle("coral_sea", R.string.water_coral_sea, 0xFF5FE0D0, 0xFF0D3A66, UnlockRule.pearls(70, 4)),
        WaterStyle("glacier", R.string.water_glacier, 0xFFB8ECF5, 0xFF1E4A6E, UnlockRule.pearls(80, 6)),
        WaterStyle("abyss", R.string.water_abyss, 0xFF3B2D8F, 0xFF05031A, UnlockRule.PREMIUM),
    )

    val sounds: List<SoundKind> = listOf(
        SoundKind("aquarium", R.string.snd_aquarium, SoundGroup.NATURE, "aquarium"),
        SoundKind("rain", R.string.snd_rain, SoundGroup.NATURE, "rain"),
        SoundKind("thunder", R.string.snd_thunder, SoundGroup.NATURE, "thunder"),
        SoundKind("bubbles", R.string.snd_bubbles, SoundGroup.NATURE, "bubbles"),
        SoundKind("ocean", R.string.snd_ocean, SoundGroup.NATURE, "ocean"),
        SoundKind("waterfall", R.string.snd_waterfall, SoundGroup.NATURE, "waterfall"),
        SoundKind("forest", R.string.snd_forest, SoundGroup.NATURE, "forest"),
        SoundKind("fire", R.string.snd_fire, SoundGroup.NATURE, "fire"),
        SoundKind("crickets", R.string.snd_crickets, SoundGroup.NATURE, "crickets", UnlockRule.level(2)),
        SoundKind("whales", R.string.snd_whales, SoundGroup.NATURE, "whales", UnlockRule.level(3)),
        SoundKind("white", R.string.snd_white, SoundGroup.NOISE, "white"),
        SoundKind("pink", R.string.snd_pink, SoundGroup.NOISE, "pink"),
        SoundKind("brown", R.string.snd_brown, SoundGroup.NOISE, "brown"),
        SoundKind("piano", R.string.snd_piano, SoundGroup.MUSIC, "piano"),
        SoundKind("ambient", R.string.snd_ambient, SoundGroup.MUSIC, "ambient"),
        SoundKind("lofi", R.string.snd_lofi, SoundGroup.MUSIC, "lofi", UnlockRule.level(3)),
        SoundKind("bowls", R.string.snd_bowls, SoundGroup.MUSIC, "bowls", UnlockRule.pearls(80, 3)),
        SoundKind("chimes", R.string.snd_chimes, SoundGroup.MUSIC, "chimes", UnlockRule.pearls(60, 2)),
        SoundKind("harp", R.string.snd_harp, SoundGroup.MUSIC, "harp", UnlockRule.PREMIUM),
    )

    private val all: Map<String, Unlockable> =
        (species + decor + substrates + waters + sounds).associateBy { it.id }

    fun speciesById(id: String) = species.firstOrNull { it.id == id }
    fun decorById(id: String) = decor.firstOrNull { it.id == id }
    fun substrateById(id: String) = substrates.firstOrNull { it.id == id } ?: substrates[0]
    fun waterById(id: String) = waters.firstOrNull { it.id == id } ?: waters[0]
    fun soundById(id: String) = sounds.firstOrNull { it.id == id }
    fun item(id: String) = all[id]
}
