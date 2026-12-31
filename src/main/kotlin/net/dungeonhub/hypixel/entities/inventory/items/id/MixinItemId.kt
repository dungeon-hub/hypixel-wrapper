package net.dungeonhub.hypixel.entities.inventory.items.id

import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem

enum class MixinItemId(override val apiName: String, override val itemClass: ((SkyblockItem) -> SkyblockItem)) :
    KnownSkyblockItemId {
    BlendedFishMixin("BLENDED_FISH_MIXIN"),
    BlizzardBottle("BLIZZARD_BOTTLE"),
    CelestialMasonJar("CELESTIAL_MASON_JAR"),
    DeepterrorMixin("DEEPTERROR_MIXIN"),
    EndPortalFumes("END_PORTAL_FUMES_MIXIN"),
    GabagoeyMixin("GABAGOEY_MIXIN"),
    GlowingMushMixin("MUSHED_MUSHROOM_MIXIN"),
    HotChocolateMixin("HOT_CHOCOLATE_MIXIN"),
    HotspotTonicMixin("HOTSPOT_TONIC_MIXIN"),
    MelonJuiceMixin("MELON_JUICE_MIXIN"),
    PigBrainMixin("PIG_BRAIN_MIXIN"),
    ScathaInABottle("SCATHA_IN_A_BOTTLE"),
    SpiderEggMixin("SPIDER_EGG_MIXIN"),
    WolfFurMixin("WOLF_FUR_MIXIN"),
    ZombieBrainMixin("ZOMBIE_BRAIN_MIXIN");

    constructor(apiName: String) : this(apiName, { it })
}
