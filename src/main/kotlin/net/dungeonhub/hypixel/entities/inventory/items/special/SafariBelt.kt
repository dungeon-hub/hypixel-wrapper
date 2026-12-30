package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.SkyblockRarity
import net.dungeonhub.hypixel.entities.inventory.items.Gear

class SafariBelt(raw: NBTCompound) : Gear(raw) {
    val upgradedRarity: SkyblockRarity?
        get() = extraAttributes.getString("upgraded_rarity")?.let { SkyblockRarity.fromApiName(it) }
}