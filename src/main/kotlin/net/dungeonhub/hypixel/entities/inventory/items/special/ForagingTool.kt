package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.FarmingItem
import net.dungeonhub.hypixel.entities.inventory.items.Sword

open class ForagingTool(raw: NBTCompound) : Sword(raw), FarmingItem
