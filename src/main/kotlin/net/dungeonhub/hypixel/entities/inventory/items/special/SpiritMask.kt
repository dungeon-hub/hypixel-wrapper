package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Armor

class SpiritMask(raw: NBTCompound) : Armor(raw) {
    val favoriteWisp: Int?
        get() = extraAttributes.getInt("favorite_wisp", -1).takeIf { it != -1 }
}
