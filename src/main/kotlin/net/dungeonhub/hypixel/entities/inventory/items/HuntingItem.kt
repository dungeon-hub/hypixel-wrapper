package net.dungeonhub.hypixel.entities.inventory.items

interface HuntingItem : SkyblockItemFactory {
    val toolkitType: String?
        get() = extraAttributes.getString("toolkit_type")

    val logsCut: Int?
        get() = extraAttributes.getInt("logs_cut", -1).takeIf { it != -1 }

    val absorbLogsChopped: Int?
        get() = extraAttributes.getInt("absorb_logs_chopped", -1).takeIf { it != -1 }

    val boosterTiers: Int?
        get() = extraAttributes.getInt("booster_tiers", -1).takeIf { it != -1 }
}
