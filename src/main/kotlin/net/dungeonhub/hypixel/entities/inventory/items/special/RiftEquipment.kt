package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Gear

class RiftEquipment(raw: NBTCompound) : Gear(raw) {
    val riftTimecharms: Int
        get() = extraAttributes.getInt("rift_timecharms", 0)
}
