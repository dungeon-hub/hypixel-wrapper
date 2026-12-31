package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.FarmingItem
import net.dungeonhub.hypixel.entities.inventory.items.Gear
import net.dungeonhub.hypixel.entities.inventory.items.ItemWithCombatBooks
import net.dungeonhub.hypixel.entities.inventory.items.ItemWithHotPotatoBooks

/**
 * This class is for crop-farming tools.
 */
open class FarmingTool(raw: NBTCompound) : Gear(raw), FarmingItem, ItemWithHotPotatoBooks, ItemWithCombatBooks
