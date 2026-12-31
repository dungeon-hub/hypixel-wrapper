package net.dungeonhub.hypixel.entities.inventory.items.id

import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem

data class ExternalSkyblockItemId(
    override val name: String,
    override val apiName: String,
    override val itemClass: (SkyblockItem) -> SkyblockItem,
    val category: String,
    val aliases: List<String> = emptyList()
) : KnownSkyblockItemId {
    override fun toString(): String = name
}
