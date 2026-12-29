package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Gear

class RiftEquipment(raw: NBTCompound) : Gear(raw) {
    val riftTimecharms: List<String>?
        get() = extraAttributes.getList("rift_timecharms")?.map { it.toString() }
}
