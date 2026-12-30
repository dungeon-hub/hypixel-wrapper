package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Armor

class HelianthusArmor(raw: NBTCompound) : Armor(raw) {
    val favoriteFloralHelianthus: Int?
        get() = extraAttributes.getInt("favorite_floral_helianthus", -1).takeIf { it != -1 }

    val favoriteCropSkin: Int?
        get() = extraAttributes.getInt("favorite_crop", -1).takeIf { it != -1 }
}
