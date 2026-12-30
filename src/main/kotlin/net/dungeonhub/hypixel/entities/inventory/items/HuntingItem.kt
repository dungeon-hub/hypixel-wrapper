package net.dungeonhub.hypixel.entities.inventory.items

interface HuntingItem : SkyblockItemFactory {
    val toolkitType: String?
        get() = extraAttributes.getString("toolkit_type")
}
