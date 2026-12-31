package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.PowderCoatableItem
import net.dungeonhub.hypixel.entities.inventory.items.id.DrillPartId
import net.dungeonhub.hypixel.entities.inventory.items.id.KnownSkyblockItemId
import net.dungeonhub.hypixel.entities.inventory.items.id.SkyblockItemId

open class Drill(raw: NBTCompound) : MiningTool(raw), PowderCoatableItem {
    val fuel: Int
        get() = extraAttributes.getInt("drill_fuel", 0)

    val polarvoid: Int
        get() = extraAttributes.getInt("polarvoid", 0)

    /**
     * @see DrillPartId
     */
    val upgradeModule: SkyblockItemId?
        get() = resolveDrillPart("drill_part_upgrade_module", "upgrade_module")

    /**
     * @see DrillPartId
     */
    val engine: SkyblockItemId?
        get() = resolveDrillPart("drill_part_engine", "engine")

    /**
     * @see DrillPartId
     */
    val fuelTank: SkyblockItemId?
        get() = resolveDrillPart("drill_part_fuel_tank", "fuel_tank")

    private fun resolveDrillPart(primaryKey: String, fallbackKey: String): SkyblockItemId? {
        val id = readDrillPartId(primaryKey) ?: readDrillPartId(fallbackKey)
        return id?.let { KnownSkyblockItemId.fromApiName(it.uppercase()) }
    }

    private fun readDrillPartId(key: String): String? {
        return when (val value = extraAttributes[key]) {
            is NBTCompound -> value.getString("id")
            is String -> value
            else -> null
        }
    }
}