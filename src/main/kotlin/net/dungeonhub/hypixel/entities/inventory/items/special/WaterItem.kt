package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem

class WaterItem(raw: NBTCompound) : SkyblockItem(raw) {
    val waterLevel: Int?
        get() = extraAttributes.getInt("water_level", -1).takeIf { it != -1 }
}
