package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.Deployable
import net.dungeonhub.hypixel.entities.inventory.items.HuntingItem

class HuntingDeployable(raw: NBTCompound) : Deployable(raw), HuntingItem
