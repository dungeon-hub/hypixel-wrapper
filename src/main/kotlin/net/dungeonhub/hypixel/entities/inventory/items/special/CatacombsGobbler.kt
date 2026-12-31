package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.SkyblockRarity
import net.dungeonhub.hypixel.entities.inventory.items.Accessory

class CatacombsGobbler(raw: NBTCompound) : Accessory(raw) {
    val gobblerRarity: SkyblockRarity?
        get() = extraAttributes.getCompound("gobbler")?.getInt("rarity", -1)
            ?.takeIf { it != -1 }
            ?.let { rarity -> SkyblockRarity.entries.getOrNull(rarity - 1) }
}
