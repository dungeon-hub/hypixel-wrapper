package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.FarmingItem
import net.dungeonhub.hypixel.entities.inventory.items.Sword

open class ForagingTool(raw: NBTCompound) : Sword(raw), FarmingItem {
    val logsCut: Int?
        get() = extraAttributes.getInt("logs_cut", -1).takeIf { it != -1 }

    val absorbLogsChopped: Int?
        get() = extraAttributes.getInt("absorb_logs_chopped", -1).takeIf { it != -1 }
}
