package net.dungeonhub.hypixel.entities.inventory

import com.google.gson.JsonObject
import net.dungeonhub.provider.getAsJsonObjectOrNull
import net.dungeonhub.provider.getAsJsonPrimitiveOrNull

class LoadoutArmorSet(
    val boots: InventoryContent?,
    val chestplate: InventoryContent?,
    val helmet: InventoryContent?,
    val leggings: InventoryContent?
) {
    val allItems: List<InventoryContent>
        get() = listOfNotNull(boots, chestplate, helmet, leggings)
}

class LoadoutEquipmentSet(
    val necklace: InventoryContent?,
    val cloak: InventoryContent?,
    val belt: InventoryContent?,
    val glovesOrBracelet: InventoryContent?
) {
    val allItems: List<InventoryContent>
        get() = listOfNotNull(necklace, cloak, belt, glovesOrBracelet)
}

class Loadout(
    val armor: Map<Int, LoadoutArmorSet>,
    val equipment: Map<Int, LoadoutEquipmentSet>,
    val loadouts: Map<Int, String>,
    val equippedArmorSet: Int?,
    val equippedEquipmentSet: Int?
) {
    val allItems: List<InventoryContent>
        get() = armor.values.flatMap { it.allItems } + equipment.values.flatMap { it.allItems }
}

fun JsonObject.toLoadoutArmorSet(): LoadoutArmorSet {
    return LoadoutArmorSet(
        getAsJsonObjectOrNull("BOOTS")?.toInventoryContentData(),
        getAsJsonObjectOrNull("CHESTPLATE")?.toInventoryContentData(),
        getAsJsonObjectOrNull("HELMET")?.toInventoryContentData(),
        getAsJsonObjectOrNull("LEGGINGS")?.toInventoryContentData()
    )
}

fun JsonObject.toLoadoutEquipmentSet(): LoadoutEquipmentSet {
    // EQUIPMENT_SLOT_1 = necklace, EQUIPMENT_SLOT_2 = cloak, EQUIPMENT_SLOT_3 = belt, EQUIPMENT_SLOT_4 = gloves/bracelet
    return LoadoutEquipmentSet(
        getAsJsonObjectOrNull("EQUIPMENT_SLOT_1")?.toInventoryContentData(),
        getAsJsonObjectOrNull("EQUIPMENT_SLOT_2")?.toInventoryContentData(),
        getAsJsonObjectOrNull("EQUIPMENT_SLOT_3")?.toInventoryContentData(),
        getAsJsonObjectOrNull("EQUIPMENT_SLOT_4")?.toInventoryContentData()
    )
}

fun JsonObject.toLoadoutData(): Loadout {
    return Loadout(
        getAsJsonObjectOrNull("armor")?.entrySet()
            ?.mapNotNull { (key, value) ->
                key.toIntOrNull()?.let { it to value.asJsonObject.toLoadoutArmorSet() }
            }?.toMap() ?: emptyMap(),
        getAsJsonObjectOrNull("equipment")?.entrySet()
            ?.mapNotNull { (key, value) ->
                key.toIntOrNull()?.let { it to value.asJsonObject.toLoadoutEquipmentSet() }
            }?.toMap() ?: emptyMap(),
        getAsJsonObjectOrNull("loadouts")?.entrySet()
            ?.mapNotNull { (key, value) ->
                key.toIntOrNull()?.let { index ->
                    value.asJsonObject.getAsJsonPrimitiveOrNull("name")?.asString?.let { index to it }
                }
            }?.toMap() ?: emptyMap(),
        getAsJsonObjectOrNull("armor")?.getAsJsonPrimitiveOrNull("equipped_set")?.asInt,
        getAsJsonObjectOrNull("equipment")?.getAsJsonPrimitiveOrNull("equipped_set")?.asInt
    )
}
