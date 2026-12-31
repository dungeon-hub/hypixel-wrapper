package net.dungeonhub.hypixel.entities.inventory.items

interface FarmingItem : SkyblockItemFactory {
    val farmedCultivating: Int?
        get() = extraAttributes.getInt("farmed_cultivating", -1).takeIf { it != -1 }

    val farmedCrops: Long?
        get() = extraAttributes.getLong("mined_crops", -1L).takeIf { it != -1L }

    val farmingForDummies: Int
        get() = extraAttributes.getInt("farming_for_dummies_count", 0)

    val levelableExperience: Double?
        get() = extraAttributes.getDouble("levelable_exp", -1.0).takeIf { it != -1.0 }

    val levelableLevel: Int?
        get() = extraAttributes.getInt("levelable_lvl", -1).takeIf { it != -1 }

    val levelableOverclocks: Int?
        get() = extraAttributes.getInt("levelable_overclocks", -1).takeIf { it != -1 }

    val toolkitType: String?
        get() = extraAttributes.getString("toolkit_type")
}
