package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Accessory

class CatacombsGobbler(raw: NBTCompound) : Accessory(raw) {
    val gobbler: Int?
        get() = extraAttributes.getInt("gobbler", -1).takeIf { it != -1 }
}
