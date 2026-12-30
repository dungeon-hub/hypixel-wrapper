package net.dungeonhub

import net.dungeonhub.hypixel.entities.inventory.ItemStack
import net.dungeonhub.hypixel.entities.inventory.items.*
import net.dungeonhub.hypixel.entities.inventory.items.id.*
import net.dungeonhub.hypixel.entities.inventory.items.special.*
import net.dungeonhub.hypixel.entities.skyblock.KnownSkill
import net.dungeonhub.hypixel.entities.skyblock.currencies.KnownCurrencyTypes
import net.dungeonhub.hypixel.entities.skyblock.currencies.KnownEssenceType
import net.dungeonhub.hypixel.entities.skyblock.dungeon.KnownDungeonType
import net.dungeonhub.hypixel.entities.skyblock.pet.KnownPetType
import net.dungeonhub.hypixel.entities.skyblock.slayer.KnownSlayerType
import net.dungeonhub.service.TestHelper
import kotlin.test.Test
import kotlin.test.assertTrue

class TestUnknownTypeInventory {
    @Test
    fun reportUnknownTypes() {
        val profiles = TestHelper.readAllSkyblockProfiles().toList().flatten()
        val members = profiles.flatMap { it.currentMembers }
        val roots = members.flatMap { it.allItems }.flatMap { it.items }.filterNotNull() +
            TestHelper.readAllMuseumData().flatMap { it.museumData.values }.flatMap { it.allItems }
                .filterIsInstance<SkyblockItem>()
        val items = expandItems(roots).filterIsInstance<SkyblockItem>()

        val unknownItems = items.map { it.id }.filterIsInstance<UnknownSkyblockItemId>().map { it.apiName }.toSet()
        val unknownItemDetails = items.filter { it.id is UnknownSkyblockItemId }.map {
            "${(it.id as UnknownSkyblockItemId).apiName} | ${it.rawName} | attributes: ${it.extraAttributes.entries.joinToString { entry -> entry.key }}"
        }.toSet()
        val unknownCatalogItems = TestHelper.readItemList().map { it.get("id").asString }
            .filter { KnownSkyblockItemId.fromApiName(it) is UnknownSkyblockItemId }.toSet()
        val unknownSkills = members.mapNotNull { it.playerData.experience?.keys }.flatten()
            .filterIsInstance<KnownSkill.UnknownSkill>().map { it.apiName }.toSet()
        val unknownCurrencies = members.flatMap { it.currencies.keys }
            .filterIsInstance<KnownCurrencyTypes.UnknownCurrencyType>().map { it.apiName }.toSet()
        val unknownEssences = members.flatMap { it.essence.keys }
            .filterIsInstance<KnownEssenceType.UnknownEssenceType>().map { it.apiName }.toSet()
        val unknownDungeons = members.mapNotNull { it.dungeons?.dungeonTypes?.keys }.flatten()
            .filterIsInstance<KnownDungeonType.UnknownDungeonType>().map { it.apiName }.toSet()
        val unknownSlayers = members.mapNotNull { it.slayer?.slayerProgress?.keys }.flatten()
            .filterIsInstance<KnownSlayerType.UnknownSlayerType>().map { it.apiName }.toSet() +
            members.mapNotNull { it.slayer?.activeSlayerQuest?.type }
                .filterIsInstance<KnownSlayerType.UnknownSlayerType>().map { it.apiName }.toSet()

        val pets = members.flatMap { it.petsData?.pets.orEmpty() } +
            members.mapNotNull { it.riftData?.deadCats?.montezuma } +
            items.filterIsInstance<PetAsItem>().mapNotNull { it.petInfo }
        val unknownPetTypes = pets.map { it.type }.filterIsInstance<KnownPetType.UnknownPetType>().map { it.apiName }.toSet() +
            members.mapNotNull { it.petsData?.petCare?.petsSacrificed }.flatten()
                .filterIsInstance<KnownPetType.UnknownPetType>().map { it.apiName }.toSet()
        val unknownPetItems = pets.mapNotNull { it.heldItem }.filterIsInstance<KnownPetItem.UnknownPetItem>()
            .map { it.apiName }.toSet()
        val unknownPetSkins = pets.mapNotNull { it.skin }.filterIsInstance<KnownPetSkinId.UnknownPetSkinId>()
            .map { it.apiName }.toSet()

        val unknownEnchantments = items.filterIsInstance<EnchantableItem>().flatMap { it.enchantments.keys }
            .filterIsInstance<KnownEnchantment.UnknownEnchantment>().map { it.apiName }.toSet()
        val unknownEnchantmentDetails = items.flatMap { item ->
            if (item is EnchantableItem) {
                item.enchantments.keys.filterIsInstance<KnownEnchantment.UnknownEnchantment>().map {
                    "${it.apiName} | ${item.rawName}"
                }
            } else {
                emptyList()
            }
        }.toSet()

        val unknownNestedIds = items.flatMap { item ->
            buildList {
                when (item) {
                    is PersonalCompactor -> addAll(item.compactSlots)
                    is PersonalDeletor -> addAll(item.deletorSlots)
                    is Drill -> addAll(listOfNotNull(item.upgradeModule, item.engine, item.fuelTank))
                    is Sprayonator -> item.sprayItem?.let { add(it) }
                    is DittoBlob -> item.originalItemId?.let { add(it) }
                    is Potion -> item.lastIngredient?.let { add(it) }
                }
            }
        }.filterIsInstance<UnknownSkyblockItemId>().map { it.apiName }.toSet()
        val unknownRodParts = items.filterIsInstance<FishingRod>().flatMap { rod ->
            listOfNotNull(rod.line?.part, rod.hook?.part, rod.sinker?.part)
        }.filterIsInstance<KnownRodPartId.UnknownRodPartId>().map { it.apiName }.toSet()

        val report = buildString {
            fun section(name: String, values: Set<String>) {
                if (values.isNotEmpty()) append("$name (${values.size}): ${values.sorted()}\n")
            }
            section("Catalog item IDs", unknownCatalogItems)
            section("Item IDs", unknownItems)
            section("Unknown item details", unknownItemDetails)
            section("Nested item references", unknownNestedIds)
            section("Rod parts", unknownRodParts)
            section("Skills", unknownSkills)
            section("Currencies", unknownCurrencies)
            section("Essences", unknownEssences)
            section("Dungeons", unknownDungeons)
            section("Slayers", unknownSlayers)
            section("Pet types", unknownPetTypes)
            section("Pet items", unknownPetItems)
            section("Pet skins", unknownPetSkins)
            section("Enchantments", unknownEnchantments)
            section("Unknown enchantment details", unknownEnchantmentDetails)
        }

        assertTrue(report.isEmpty(), report)
    }

    private fun expandItems(roots: List<ItemStack?>): List<ItemStack> {
        val result = mutableListOf<ItemStack>()
        val queue = roots.toMutableList()
        var index = 0
        while (index < queue.size) {
            val item = queue[index++] ?: continue
            result.add(item)
            when (item) {
                is Backpack -> queue.addAll(item.backpackData?.items.orEmpty())
                is BasketOfSeeds -> queue.addAll(item.content)
                is NetherWartPouch -> queue.addAll(item.content)
                is NewYearCakeBag -> queue.addAll(item.newYearCakeBagData)
                is BuildersWand -> queue.addAll(item.buildersWandData)
                is BuildersRuler -> queue.addAll(item.buildersRulerData)
            }
        }
        return result
    }
}
