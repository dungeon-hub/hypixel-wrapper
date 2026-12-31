package net.dungeonhub.hypixel.entities.inventory.items

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.skyblock.dungeon.DungeonType
import net.dungeonhub.hypixel.entities.skyblock.dungeon.KnownDungeonType

//TODO should ItemWithAbility be moved somewhere else?
//TODO should this really contain tools as well? would be easy to abstract away
/**
 * Gear is used as an abstract class for weapons, armor, tools, fishing rods and equipment
 */
open class Gear(raw: NBTCompound) : SkyblockItem(raw), EnchantableItem, ReforgeableItem, ItemWithAbility, ItemWithGems,
    ItemWithAttributes, ItemWithRune {
    val dungeonItem: Boolean
        get() = extraAttributes.getByte("dungeon_item", 0) == 1.toByte()

    val starAmount: Int
        get() = extraAttributes.getInt("upgrade_level", 0)

    val dungeonSkillRequirement: Pair<DungeonType, Int>?
        get() = extraAttributes.getString("dungeon_skill_req")?.split(":")?.let {
            KnownDungeonType.fromApiName(it.first().lowercase()) to Integer.valueOf(it.last())
        }

    val baseStatBoost: Int?
        get() = extraAttributes.getInt("baseStatBoostPercentage", -1).takeIf { it != -1 }

    val boosters: List<String>?
        get() = extraAttributes.getList("boosters")?.map { it.toString() }

    val boosterTiers: Map<String, Int>
        get() = extraAttributes.getCompound("booster_tiers")?.mapValues { (_, value) ->
            (value as Number).toInt()
        } ?: emptyMap()

    val attributeMenuValue: Int?
        get() = extraAttributes.getInt("attributeMenuValue", -1).takeIf { it != -1 }

    val itemTier: Int?
        get() = extraAttributes.getInt("item_tier", -1).takeIf { it != -1 }

    /**
     * This is only present on some dungeon items
     */
    val itemDurability: Int?
        get() = extraAttributes.getInt("item_durability", -1).takeIf { it != -1 }

    val year: Int?
        get() = extraAttributes.getInt("year", 0).takeIf { it != 0 }
}