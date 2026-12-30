package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Armor

open class HelixArmor(raw: NBTCompound) : Armor(raw) {
    val abilityScrolls: List<String>
        get() = extraAttributes.getList("ability_scroll")?.map { it.toString() } ?: emptyList()

    val favoriteTrunkSkin: Int?
        get() = extraAttributes.getInt("favorite_trunk", -1).takeIf { it != -1 }
}
