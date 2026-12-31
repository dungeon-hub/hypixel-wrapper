package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Armor

class PrecursorEye(raw: NBTCompound) : Armor(raw) {
    val favoriteOculusSkin: Int?
        get() = extraAttributes.getInt("favorite_oculus", -1).takeIf { it != -1 }
}
