package net.dungeonhub

import com.google.gson.JsonArray
import net.dungeonhub.hypixel.client.CacheApiClient
import net.dungeonhub.hypixel.client.RestApiClient
import net.dungeonhub.hypixel.connection.HypixelApiConnection
import net.dungeonhub.hypixel.entities.inventory.GemstoneQuality
import net.dungeonhub.hypixel.entities.inventory.ItemStack
import net.dungeonhub.hypixel.entities.inventory.SkyblockRarity
import net.dungeonhub.hypixel.entities.inventory.items.*
import net.dungeonhub.hypixel.entities.inventory.items.id.*
import net.dungeonhub.hypixel.entities.inventory.items.special.*
import net.dungeonhub.hypixel.entities.skyblock.*
import net.dungeonhub.hypixel.entities.skyblock.currencies.KnownCurrencyTypes
import net.dungeonhub.hypixel.entities.skyblock.currencies.KnownEssenceType
import net.dungeonhub.hypixel.entities.skyblock.dungeon.KnownDungeonType
import net.dungeonhub.hypixel.entities.skyblock.misc.ProfileGameMode
import net.dungeonhub.hypixel.entities.skyblock.misc.fromSkyblockTime
import net.dungeonhub.hypixel.entities.skyblock.pet.KnownPetType
import net.dungeonhub.hypixel.entities.skyblock.slayer.KnownSlayerType
import net.dungeonhub.provider.GsonProvider
import net.dungeonhub.service.SkyblockItemHelper
import net.dungeonhub.service.TestHelper
import net.dungeonhub.strategy.ApiClientStrategy
import org.junit.jupiter.api.assertDoesNotThrow
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.spy
import org.mockito.kotlin.whenever
import java.nio.file.Files
import java.nio.file.Paths
import java.time.Instant
import java.util.*
import kotlin.io.path.name
import kotlin.test.*

class TestSkyblockProfile {
    @Test
    fun testProfileNames() {
        val profileNames = mapOf(
            "c028e7cc-708f-4f53-b835-9c681c61cd1c" to "Pomegranate",
            "529bddd9-3d7a-4277-9fe7-4e6aae86813d" to "Blueberry"
        )

        val exampleProfile = TestHelper.readFile("example_skyblock_profiles.json")

        val profiles = GsonProvider.gson.fromJson(exampleProfile, JsonArray::class.java).asList()

        for (profileJson in profiles) {
            val profile = profileJson.toSkyblockProfile()

            assertNotNull(profile)

            assertEquals(profileNames[profile.profileId.toString()], profile.cuteName)
        }

        assertEquals(3, profiles.size)
    }

    @Test
    fun testSkyblockTimeConversion() {
        assertEquals(Instant.ofEpochSecond(1560275700L + 174463288), 174463288L.fromSkyblockTime())
    }

    @Test
    fun testProfileGameModes() {
        val fullProfilesJson = TestHelper.readFile("full-profiles/full_skyblock_profiles.json")

        val fullProfiles = GsonProvider.gson.fromJson(fullProfilesJson, JsonArray::class.java).asList()

        val parsedProfiles = fullProfiles.map { it.toSkyblockProfile() }
        assertEquals(4, parsedProfiles.size)
        assertEquals(3, parsedProfiles.filter { it.gameMode == ProfileGameMode.Default }.size)
        assertEquals(0, parsedProfiles.filter { it.gameMode == ProfileGameMode.Ironman }.size)
        assertEquals(1, parsedProfiles.filter { it.gameMode == ProfileGameMode.Bingo }.size)
    }

    @Test
    fun testFullProfile() {
        val profilesDirectory = javaClass.classLoader.getResource("full-profiles/")!!.toURI()

        TestHelper.runParallel {
            Files.list(Paths.get(profilesDirectory)).toList().stream().forEach { file ->
                val fullProfilesJson = TestHelper.readFile("full-profiles/${file.name}")

                val fullProfiles = GsonProvider.gson.fromJson(fullProfilesJson, JsonArray::class.java).asList()

                for (fullProfileJson in fullProfiles) {
                    val fullProfile = fullProfileJson.toSkyblockProfile()

                    assertNotNull(fullProfile)

                    assertNotNull(fullProfile.cuteName)
                }
            }
        }
    }

    @Test
    fun testMemberType() {
        val currentMembers = mapOf(
            "108e00ad-2477-4ebf-9b26-c6a4a08b0f78" to 3,
            "8f91bea5-89db-4e25-82ea-a0493de3e118" to 1,
            "529bddd9-3d7a-4277-9fe7-4e6aae86813d" to 3,
            "c028e7cc-708f-4f53-b835-9c681c61cd1c" to 3
        )

        val pastMembers = mapOf(
            "108e00ad-2477-4ebf-9b26-c6a4a08b0f78" to 6,
            "8f91bea5-89db-4e25-82ea-a0493de3e118" to 0,
            "529bddd9-3d7a-4277-9fe7-4e6aae86813d" to 10,
            "c028e7cc-708f-4f53-b835-9c681c61cd1c" to 4
        )

        val pendingMembers = mapOf(
            "108e00ad-2477-4ebf-9b26-c6a4a08b0f78" to 0,
            "8f91bea5-89db-4e25-82ea-a0493de3e118" to 0,
            "529bddd9-3d7a-4277-9fe7-4e6aae86813d" to 1,
            "c028e7cc-708f-4f53-b835-9c681c61cd1c" to 0
        )

        val fullProfilesJson = TestHelper.readFile("full-profiles/full_skyblock_profiles.json")

        val fullProfiles = GsonProvider.gson.fromJson(fullProfilesJson, JsonArray::class.java).asList()

        for (fullProfileJson in fullProfiles) {
            val fullProfile = fullProfileJson.toSkyblockProfile()

            assertEquals(currentMembers[fullProfile.profileId.toString()], fullProfile.currentMembers.size)
            assertEquals(
                pastMembers[fullProfile.profileId.toString()],
                fullProfile.members.filterIsInstance<PastMember>().size
            )
            assertEquals(
                pendingMembers[fullProfile.profileId.toString()],
                fullProfile.members.filterIsInstance<PendingMember>().size
            )
        }
    }

    @Test
    fun testSkillLevels() {
        //only check blueberry profile, as there the skill levels are known
        val profileToCheck = UUID.fromString("529bddd9-3d7a-4277-9fe7-4e6aae86813d")

        val memberToCheck = UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98")

        val levels = mapOf(
            KnownSkill.Alchemy to 50,
            KnownSkill.Carpentry to 50,
            KnownSkill.Combat to 60,
            KnownSkill.Enchanting to 60,
            KnownSkill.Farming to 60,
            KnownSkill.Fishing to 50,
            KnownSkill.Foraging to 43,
            KnownSkill.Mining to 60,
            KnownSkill.Runecrafting to 25,
            KnownSkill.Taming to 60,
            KnownSkill.Social to 16
        )

        val fullProfilesJson = TestHelper.readFile("full-profiles/full_skyblock_profiles.json")

        val fullProfiles = GsonProvider.gson.fromJson(fullProfilesJson, JsonArray::class.java).asList()

        var checkHappened = false

        for (fullProfileJson in fullProfiles) {
            val fullProfile = fullProfileJson.toSkyblockProfile()

            if (fullProfile.profileId == profileToCheck) {
                for (member in fullProfile.members) {
                    if (member.uuid == memberToCheck) {
                        checkHappened = true

                        assertTrue(member.playerData != null && member.playerData!!.experience != null)
                        assertTrue(member is CurrentMember)
                        assertNotNull(member.dungeons?.classAverage)

                        for (skillExperience in member.playerData.experience!!.entries) {
                            assertTrue(skillExperience.key is KnownSkill)

                            val skill = skillExperience.key as KnownSkill

                            val level = skill.calculateLevel(skillExperience.value)

                            assertEquals(levels[skill], level)
                        }

                        assertEquals(54.78, member.playerData.skillAverage)

                        assertEquals(43, member.dungeons.catacombsLevel)
                        assertEquals(37.0, member.dungeons.classAverage)
                    }
                }
            }
        }

        assertTrue(checkHappened)
    }

    @Test
    fun testMagicalPower() {
        val memberToCheck = UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98")

        val fullProfilesJson = TestHelper.readFile("full-profiles/full_skyblock_profiles.json")

        val fullProfiles = GsonProvider.gson.fromJson(fullProfilesJson, JsonArray::class.java).asList()

        val highestMagicalPower = fullProfiles.map { it.toSkyblockProfile() }
            .maxOf { it.getCurrentMember(memberToCheck)!!.accessoryBag?.highestMagicalPower ?: 0 }

        assertEquals(1469, highestMagicalPower)
    }

    @Test
    fun testFairySouls() {
        TestHelper.runParallel {
            TestHelper.readAllSkyblockProfiles().parallel().forEach { profiles ->
                profiles.parallelStream().forEach { profile ->
                    profile.members.filterIsInstance<CurrentMember>().forEach { member ->
                        if (member.fairySoulData != null) {
                            assertEquals(
                                member.fairySoulData.unspentSouls,
                                member.fairySoulData.totalCollected - member.fairySoulData.totalExchanged,
                                "Profile member ${member.uuid} on profile ${profile.cuteName} (${profile.profileId}) has an invalid count of fairy souls."
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun testNbtParsing() {
        val profileToCheck = UUID.fromString("529bddd9-3d7a-4277-9fe7-4e6aae86813d")

        val memberToCheck = UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98")

        val fullProfilesJson = TestHelper.readFile("full-profiles/full_skyblock_profiles.json")

        val fullProfiles =
            GsonProvider.gson.fromJson(fullProfilesJson, JsonArray::class.java).asList().map { it.toSkyblockProfile() }

        val member = fullProfiles.first { it.profileId == profileToCheck }.getCurrentMember(memberToCheck)

        assertNotNull(member)
        assertNotNull(member.inventory)
        assertNotNull(member.inventory.enderChestContent)
        assertNotNull(member.inventory.armor)
        assertNotNull(member.inventory.equipment)
        assertNotNull(member.inventory.personalVault)
        assertNotNull(member.inventory.equippedWardrobeSlot)
        assertNotNull(member.inventory.wardrobeContents)

        assertEquals(
            "Heroic Hyperion ✪✪✪✪✪➌",
            member.inventory.inventoryContents!!.items.filterNotNull().first().rawName
        )
        assertEquals("Abiphone XII Mega", member.inventory.inventoryContents.items.filterNotNull().last().rawName)
    }

    @Test
    fun testItemDataParsing() {
        TestHelper.runParallel {
            TestHelper.readAllSkyblockProfiles().parallel().forEach { profiles ->
                profiles.parallelStream().forEach { profile ->
                    profile.members.filterIsInstance<CurrentMember>().parallelStream().forEach { member ->
                        if (member.inventory != null) {
                            val inventory = member.inventory

                            checkItems(inventory.inventoryContents?.items?.filterNotNull() ?: emptyList())
                            checkItems(inventory.enderChestContent?.items?.filterNotNull() ?: emptyList())
                            inventory.backpackIcons.values.forEach { checkItems(it.items.filterNotNull()) }
                            inventory.bagContents.values.forEach { checkItems(it.items.filterNotNull()) }
                            checkItems(inventory.armor?.items?.filterNotNull() ?: emptyList())
                            checkItems(inventory.equipment?.items?.filterNotNull() ?: emptyList())
                            checkItems(inventory.personalVault?.items?.filterNotNull() ?: emptyList())
                            inventory.backpackContents.values.forEach { checkItems(it.items.filterNotNull()) }
                            checkItems(inventory.wardrobeContents?.items?.filterNotNull() ?: emptyList())
                        }
                    }
                }
            }
        }

        for (museum in TestHelper.readAllMuseumData()) {
            for (museumData in museum.museumData.values) {
                checkItems(museumData.allItems)
            }
        }
    }

    fun checkItems(items: List<ItemStack>) {
        for (item in items) {
            assertNotNull(item.tag)
            assertNotNull(item.name)
            assertNotNull(item.rawName)
            assertNotNull(item.extraAttributes)
            assertDoesNotThrow { item.lore }
            assertDoesNotThrow { item.durabilityLost }
            assertDoesNotThrow { item.count }

            if (item is SkyblockItem) {
                assertNotNull(item.id)
                assertIsNot<UnknownSkyblockItemId>(
                    item.id,
                    "Item " + item.rawName + "(" + item.id.apiName + ") isn't mapped"
                )

                if (item is Gear) {
                    assertTrue(item.runes.isEmpty() || item.runes.size == 1)
                    assertDoesNotThrow { item.dungeonSkillRequirement }
                }

                if (item is ItemWithGems) {
                    assertTrue(item.gems == null || item.gems!!.appliedGemstones.values.all {
                        GemstoneQuality.entries.contains(
                            it.gemstoneQuality
                        )
                    })
                }

                if (item is EnchantableItem) {
                    assertNotNull(item.enchantments)
                    item.enchantments.forEach {
                        assertIsNot<KnownEnchantment.UnknownEnchantment>(
                            it.key,
                            "Item ${item.id.apiName} has enchantments (${it.key.apiName}), but the wrapper doesn't acknowledge that!"
                        )
                    }
                } else {
                    assertTrue("Item ${item.id.apiName} has enchantments, but the wrapper doesn't acknowledge that!") {
                        !item.extraAttributes.contains(
                            "enchantments"
                        )
                    }
                }

                if (item is WitherBlade) {
                    assertNotNull(item.abilityScrolls)
                } else {
                    assertTrue { !item.extraAttributes.contains("ability_scroll") }
                }

                if (item is ItemWithAttributes) {
                    assertNotNull(item.attributes)
                } else {
                    assertTrue("Item ${item.id.apiName} has attributes, but the wrapper doesn't acknowledge that!") {
                        !item.extraAttributes.contains(
                            "attributes"
                        )
                    }
                }

                if (item is NewYearCakeBag) {
                    assertNotNull(item.newYearCakeBagData)
                    checkItems(item.newYearCakeBagData)
                }

                if (item is PersonalCompactor) {
                    item.compactSlots.forEach {
                        assertIsNot<UnknownSkyblockItemId>(
                            it,
                            "Unknown item ID in Personal Compactor: ${it.apiName}"
                        )
                    }
                }

                if (item is PersonalDeletor) {
                    item.deletorSlots.forEach {
                        assertIsNot<UnknownSkyblockItemId>(
                            it,
                            "Unknown item ID in Personal Compactor: ${it.apiName}"
                        )
                    }
                }

                if (item is BuildersWand) {
                    assertNotNull(item.buildersWandData)
                }

                if (item is BuildersRuler) {
                    assertNotNull(item.buildersRulerData)
                }

                if (item is SkinAppliable) {
                    assertIsNot<KnownDyeId.UnknownDyeId>(item.appliedDye, "Unknown dye ${item.appliedDye?.apiName}")
                    //TODO reenable once everything is mapped
                    //assertIsNot<UnknownSkinItemId>(item.appliedSkin)
                }

                if (item is BottleOfJyrre) {
                    assertDoesNotThrow { item.lastUpdated }
                    assertDoesNotThrow { item.secondsHeld }
                }

                if (item is JournalEntry) {
                    assertDoesNotThrow { item.journalType }
                }

                if (item is EditionItem) {
                    assertDoesNotThrow { item.recipientName }
                    assertDoesNotThrow { item.recipientUuid }
                    assertDoesNotThrow { item.dateObtained }
                    assertDoesNotThrow { item.edition }
                }

                if (item is CenturyMemento) {
                    assertDoesNotThrow { item.tickets }
                    assertDoesNotThrow { item.winningTeam }
                    assertDoesNotThrow { item.recipientTeam }
                    assertTrue { item.id.apiName.endsWith(item.recipientTeam) }
                }

                if (item is BingosSecretMemento) {
                    assertDoesNotThrow { item.goalName }
                    assertDoesNotThrow { item.bingoEvent }
                }

                if (item is PandorasBox) {
                    assertDoesNotThrow { item.pandoraRarity }
                }

                if (item is Drill) {
                    assertDoesNotThrow { item.upgradeModule }
                    assertIsNot<UnknownSkyblockItemId>(item.upgradeModule)
                    if (item.upgradeModule != null) {
                        val module = assertIs<ExternalSkyblockItemId>(item.upgradeModule)
                        assertEquals("drill_part", module.category)
                    }

                    assertDoesNotThrow { item.engine }
                    assertIsNot<UnknownSkyblockItemId>(item.engine)
                    if (item.engine != null) {
                        val engine = assertIs<ExternalSkyblockItemId>(item.engine)
                        assertEquals("drill_part", engine.category)
                    }

                    assertDoesNotThrow { item.fuelTank }
                    assertIsNot<UnknownSkyblockItemId>(item.fuelTank)
                    if (item.fuelTank != null) {
                        val tank = assertIs<ExternalSkyblockItemId>(item.fuelTank)
                        assertEquals("drill_part", tank.category)
                    }
                }

                if (item is Sprayonator) {
                    assertDoesNotThrow { item.sprayItem }
                    assertIsNot<UnknownSkyblockItemId>(item.sprayItem)
                }

                if (item is KuudraTeethPlaque) {
                    assertDoesNotThrow { item.rarity }
                }

                if (item is FishingTool) {
                    assertDoesNotThrow { item.lavaCreaturesKilled }
                }

                if (item is RaffleTicket) {
                    assertDoesNotThrow { item.raffleUUID }
                }

                if (item is Postcard) {
                    assertDoesNotThrow { item.minionTier }
                    assertNotNull(item.minionTier)
                    assertDoesNotThrow { item.minionType }
                    assertNotNull(item.minionType)
                }

                if (item is NecromancyItem) {
                    assertDoesNotThrow { item.souls }
                }

                if (item is Backpack) {
                    assertDoesNotThrow { item.backpackData?.items }
                    item.backpackData?.items?.let { checkItems(it.filterNotNull()) }
                }

                if (item is RefundBoosterCookie) {
                    assertDoesNotThrow { item.playerId }
                }

                if (item is BasketOfSeeds) {
                    assertDoesNotThrow { item.content }
                    checkItems(item.content.filterNotNull())
                }

                if (item is NetherWartPouch) {
                    assertDoesNotThrow { item.content }
                    checkItems(item.content.filterNotNull())
                }

                if (item is DittoBlob) {
                    assertDoesNotThrow { item.originalItemId }
                    assertIsNot<UnknownSkyblockItemId>(item.originalItemId)
                }

                if (item is TimeBagItem) {
                    assertDoesNotThrow { item.lastForceEvolvedTime }
                }

                if (item is FishingRod) {
                    assertDoesNotThrow { item.hook }
                    assertDoesNotThrow { item.line }
                    assertDoesNotThrow { item.sinker }
                }

                if (item is BucketOfDye) {
                    assertDoesNotThrow { item.donatedDye }
                    assertIsNot<KnownDyeId.UnknownDyeId>(item.donatedDye)
                }

                if (item is PetAsItem) {
                    assertDoesNotThrow { item.petInfo?.skin }
                    assertIsNot<KnownPetSkinId.UnknownPetSkinId>(item.petInfo?.skin)
                }

                if (item is ItemWithAbility) {
                    assertIsNot<KnownAbilityScrollId.UnknownAbilityScroll>(item.abilityScroll)
                }

                if (item is Accessory) {
                    assertIsNot<KnownEnrichmentId.UnknownEnrichment>(
                        item.enrichment,
                        "Unknown enrichment id ${item.enrichment?.appliedId}"
                    )
                }

                SkyblockItemHelper.checkFields(item)
            }
        }
    }

    @Test
    fun checkSkyblockMenuPresence() {
        TestHelper.runParallel {
            TestHelper.readAllSkyblockProfiles().parallel().forEach { profiles ->
                profiles.forEach { profile ->
                    profile.members.filterIsInstance<CurrentMember>().parallelStream().forEach { member ->
                        if (member.inventory != null && member.inventory.inventoryContents != null) {
                            val inventoryContent = member.inventory.inventoryContents.items

                            val skyblockMenu = inventoryContent[8]

                            if (skyblockMenu != null) {
                                //apparently some profiles still exist with this outdated item name :/
                                if (skyblockMenu.name == "§aSkyBlock Menu §7(Right Click)") {
                                    assertEquals("§aSkyBlock Menu §7(Right Click)", skyblockMenu.name)
                                    assertEquals("SkyBlock Menu (Right Click)", skyblockMenu.rawName)
                                } else if (skyblockMenu.name == "§bMagical Map") { //Dungeons Map
                                    assertEquals("§bMagical Map", skyblockMenu.name)
                                    assertEquals("Magical Map", skyblockMenu.rawName)
                                } else {
                                    assertEquals("§aSkyBlock Menu §7(Click)", skyblockMenu.name)
                                    assertEquals("SkyBlock Menu (Click)", skyblockMenu.rawName)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun testNullResponse() {
        val uuid = UUID.fromString("4f326809-7578-47e3-bd75-a21b9470d333")

        assertNull(nullResponseClient.fetchSkyblockProfiles(uuid))

        val profiles = nullResponseClient.getSkyblockProfiles(uuid).valueOrNull

        assertNull(profiles)
    }

    @Test
    fun testAllItemIds() {
        val allItems = TestHelper.readItemList()

        val allItemIds = allItems.map { it.getAsJsonPrimitive("id").asString }

        allItemIds.map { KnownSkyblockItemId.fromApiName(it) }.forEach { id ->
            assertIsNot<UnknownSkyblockItemId>(
                id,
                "Item ${id.apiName} has not been added to Skyblock item ID list",
            )
        }
    }

    @Test
    fun testAllItemsInTestData() {
        val duplicateSkyblockItemIds = HashSet<String>()
        val uniqueSkyblockItemIds = HashSet<String>()

        for (item in KnownSkyblockItemId.entries.map { it.apiName }) {
            if (!uniqueSkyblockItemIds.add(item)) {
                duplicateSkyblockItemIds.add(item)
            }
        }

        assertTrue("There are some skyblock item ids that were used multiple times: $duplicateSkyblockItemIds") {
            duplicateSkyblockItemIds.isEmpty() && uniqueSkyblockItemIds.size == KnownSkyblockItemId.entries.size
        }

        val duplicateSkyblockItemNames = HashSet<String>()
        val uniqueSkyblockItemNames = HashSet<String>()

        for (item in KnownSkyblockItemId.entries.map { it.name }) {
            if (!uniqueSkyblockItemNames.add(item)) {
                duplicateSkyblockItemNames.add(item)
            }
        }

        assertTrue("Some Skyblock item IDs were used multiple times in some enums: $duplicateSkyblockItemNames.") {
            duplicateSkyblockItemNames.isEmpty() && uniqueSkyblockItemNames.size == KnownSkyblockItemId.entries.size
        }

        val allInventorySkyblockItemIds =
            TestHelper.readAllSkyblockProfiles().parallel().flatMap { it.stream() }
                .flatMap { it.currentMembers.stream() }.flatMap { it.allItems.stream() }.flatMap { it.items.stream() }
                .filter { it is SkyblockItem }.map { (it as SkyblockItem).id }.filter { it !is UnknownSkyblockItemId }
                .distinct().toList()

        val allMuseumSkyblockItemIds =
            TestHelper.readAllMuseumData().flatMap { it.museumData.values }.flatMap { it.allItems }
                .filterIsInstance<SkyblockItem>().map { it.id }
                .filterNot { it is UnknownSkyblockItemId }.distinct()

        val allSkyblockItemIds = (allInventorySkyblockItemIds + allMuseumSkyblockItemIds).distinct()

        assertTrue(
            "Some (${KnownSkyblockItemId.entries.size - allSkyblockItemIds.size}/${KnownSkyblockItemId.entries.size}) Skyblock item(s) was/were never found in the test data: ${
                KnownSkyblockItemId.entries.filterNot { allSkyblockItemIds.contains(it) || nonExistentItems.contains(it) }
                    .map { "${it.name} (${it.apiName})" }
            }"
        ) {
            (allSkyblockItemIds + nonExistentItems).distinct().size == KnownSkyblockItemId.entries.size
        }

        assertFalse(
            "Some items that were ignored were actually found, so they don't have to be ignored anymore: ${
                allSkyblockItemIds.filter {
                    nonExistentItems.contains(
                        it
                    )
                }
            }"
        ) { allSkyblockItemIds.any { nonExistentItems.contains(it) } }
    }

    @Test
    fun testAllPetsInTestData() {
        TestHelper.runParallel {
            val allPetTypes = TestHelper.readAllSkyblockProfiles().parallel().flatMap { profiles ->
                profiles.parallelStream().flatMap { profile ->
                    (profile.members.filterIsInstance<CurrentMember>().mapNotNull { it.petsData?.pets }
                        .flatten() + profile.members.filterIsInstance<CurrentMember>()
                        .mapNotNull { it.riftData?.deadCats?.montezuma }).map { it.type }.stream()
                }
            }.distinct().toList()

            val missingPetTypes = KnownPetType.entries.filter { !allPetTypes.contains(it) }

            assertTrue(
                "Some pet types weren't included in the test data: ${missingPetTypes.map { it.apiName }}",
            ) { missingPetTypes.isEmpty() }
        }
    }

    @Test
    fun testKnownPetSkinIds() {
        KnownPetSkinId.entries.forEach {
            assertDoesNotThrow { it.appliedName }
            assertNotNull(it.appliedName)

            assertTrue { it.apiName.startsWith("PET_SKIN_") }
        }
    }

    @Test
    fun testNoInvalidDataTypes() {
        TestHelper.runParallel {
            TestHelper.readAllSkyblockProfiles().parallel().forEach { profiles ->
                profiles.parallelStream().forEach { profile ->
                    for (member in profile.members) {
                        member.slayer?.slayerProgress?.keys?.forEach {
                            assertIsNot<KnownSlayerType.UnknownSlayerType>(it)
                        }

                        assertIsNot<KnownSlayerType.UnknownSlayerType>(member.slayer?.activeSlayerQuest?.type)

                        member.playerData?.experience?.keys?.forEach {
                            assertIsNot<KnownSkill.UnknownSkill>(it)
                        }

                        if (member is CurrentMember) {
                            member.essence.keys.forEach {
                                assertIsNot<KnownEssenceType.UnknownEssenceType>(it)
                            }

                            member.currencies.keys.forEach {
                                assertIsNot<KnownCurrencyTypes.UnknownCurrencyType>(it)
                            }

                            member.dungeons?.dungeonTypes?.keys?.forEach {
                                assertIsNot<KnownDungeonType.UnknownDungeonType>(it)
                            }

                            member.petsData?.petCare?.petsSacrificed?.forEach { petType ->
                                assertIsNot<KnownPetType.UnknownPetType>(
                                    petType,
                                    "Pet ${petType.apiName} isn't recognized"
                                )
                            }

                            member.petsData?.pets?.forEach { pet ->
                                assertIsNot<KnownPetType.UnknownPetType>(
                                    pet.type,
                                    "Pet ${pet.type.apiName} isn't recognized"
                                )
                                assertIsNot<KnownPetItem.UnknownPetItem>(
                                    pet.heldItem,
                                    "Pet item ${pet.heldItem?.apiName} isn't recognized"
                                )
                                assertIsNot<KnownPetSkinId.UnknownPetSkinId>(
                                    pet.skin,
                                    "Pet skin ${pet.skin?.apiName} isn't recognized"
                                )
                            }

                            member.riftData?.deadCats?.montezuma?.let { pet ->
                                assertIsNot<KnownPetType.UnknownPetType>(
                                    pet.type,
                                    "Pet ${pet.type.apiName} isn't recognized"
                                )
                                assertIsNot<KnownPetItem.UnknownPetItem>(pet.heldItem)
                            }

                            member.playerStats?.auctions?.let { auctionStats ->
                                assertDoesNotThrow { auctionStats.totalBought }
                                if (auctionStats.totalBought.size > 1 /*sometimes it doesn't contain a total - why?*/ && auctionStats.totalBought.keys.any { it == null }) {
                                    assertEquals(1, auctionStats.totalBought.keys.count { it == null })
                                }

                                assertDoesNotThrow { auctionStats.totalSold }
                                if (auctionStats.totalSold.size > 1 && auctionStats.totalSold.keys.any { it == null }) {
                                    assertEquals(1, auctionStats.totalSold.keys.count { it == null })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun testSlayerLevel() {
        assertEquals(9, KnownSlayerType.Zombie.toLevel(100000000))
        assertEquals(0, KnownSlayerType.Zombie.toLevel(1))
        assertEquals(0, KnownSlayerType.Zombie.toLevel(0))
        assertEquals(1, KnownSlayerType.Zombie.toLevel(7))
        assertEquals(5, KnownSlayerType.Zombie.toLevel(5000))
        assertEquals(4, KnownSlayerType.Zombie.toLevel(4999))
    }

    @Test
    fun testStatsOverview() {
        val apiConnection = HypixelApiConnection(strategy = ApiClientStrategy.Cache)

        val uuid = UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98")
        val profile = TestHelper.readFullSkyblockProfile()

        (apiConnection.client as CacheApiClient).skyblockProfilesCache.store(SkyblockProfiles(uuid, profile))

        val statsOverview = apiConnection.getStatsOverview(uuid).valueOrNull

        assertNotNull(statsOverview)
        assertEquals("Blueberry", statsOverview.profileName)
        assertEquals(uuid, statsOverview.uuid)
        assertEquals(
            "\uD83D\uDDE1\uFE0F: Heroic Hyperion ✪✪✪✪✪➌\n" +
                    "\uD83C\uDFF9: Precise Terminator ✪✪✪✪✪➋ (Duplex 5)\n" +
                    "\uD83C\uDFF9: Hasty Terminator ✪✪✪✪✪➋ (Fatal Tempo 1)\n" +
                    "\uD83D\uDC09: [Lvl 200] Greg (Minos Relic)\n" +
                    "\uD83D\uDC09: [Lvl 181] Greg (Dwarf Turtle Shelmet)\n" +
                    "\n" +
                    "<:skyblock_level:1330399754181414994> Skyblock Level: 418.83\n" +
                    "<:diamond_sword:1330399391839686656> Skill Average: 54.78\n" +
                    "\uD83D\uDCAA Magical Power: 1469\n" +
                    "\n" +
                    "<:batphone:1330399234813329458> Slayers:\uD83E\uDDDF 9 \uD83D\uDD78\uFE0F 9 \uD83D\uDC3A 9 \uD83D\uDD2E 9 \uD83D\uDD25 9 \uD83E\uDE78 5\n" +
                    "<:redstone_key:1330398890725478510> Catacombs: 43 (Class Average 37)\n" +
                    "\n" +
                    "<:piggy_bank:1330399968221204560> Purse: 19.04m\n" +
                    "<:personal_bank:1330399998512468018> Bank: 400.72m", statsOverview.description
        )
    }

    @Test
    fun testBingoRankCalculation() {
        val bingoRanks = mapOf(
            UUID.fromString("c932b869-d479-4471-a36d-4ec6c1ef1fa2") to SkyblockRarity.Legendary,
            UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98") to SkyblockRarity.Legendary,
            UUID.fromString("92d940ad-10e8-4d9d-a795-adcf5fd6b0c6") to SkyblockRarity.Legendary,
            UUID.fromString("0425ae3e-3be4-4761-81e0-45be04ad2606") to SkyblockRarity.Uncommon,
            UUID.fromString("91821440-2b71-4cdb-8364-611c3e435e4b") to SkyblockRarity.Epic,
        )

        TestHelper.runParallel {
            TestHelper.readAllSkyblockProfileObjects().forEach {
                assertDoesNotThrow { it.bingoRank }

                if (bingoRanks.containsKey(it.owner)) {
                    assertEquals(bingoRanks[it.owner], it.bingoRank)
                }
            }
        }
    }

    companion object {
        private val nullResponseClient: RestApiClient
            get() {
                val client = spy(RestApiClient)
                doReturn(null).whenever(client).fetchSkyblockProfiles(any())
                return client
            }

        private val nonExistentItemNames = listOf(
            // These are unobtainable :(
            "AdminLavaRod",
            "AdminsWarmSweater",
            "BootsOfTheStars",
            "BowOfTheUniverse",
            "EnchantedClockAdmin",
            "EternalCrystal",
            "FerocitySword150",
            "FerocitySword50",
            "GiantPileOfCash",
            "HelmetOfTheStars",
            "Kindred",
            "PotatoCrown",
            "ShimmersparkleChestplate",
            "ShinyRelic",
            "SwordOfTheMultiverse",
            "SwordOfTheStars9000",
            "SwordOfTheUniverse",
            "Voodoo",
            "RemoteTimeChamberRemote",
            "HellstormWand",
            "MinecartWithCommandBlock",
            "SwordOfLiveReloading",
            "HelmetOfLiveReloading",
            "GiantsEyeSword",
            "KuudraWashingMachine",
            "DragonEgg",
            "BoopfishHelmet",
            "FestiveFrisbee",
            "HostageCompass",
            "MinosHunterChestplate",
            "SeaWalkerChestplate",
            "AllSkillsExpEpic",
            "DeadgehogHelmet",
            "LuckTalisman",
            "NetheriteHelmet",
            "CatacombsPass0",
            "CatacombsPass1",
            "CatacombsPass2",
            "CatacombsPass3",
            "CatacombsPass4",
            "CatacombsPass5",
            "CatacombsPass6",
            "CatacombsPass7",
            "CatacombsPass8",
            "CatacombsPass9",
            "CatacombsPass10",
            "MushroomCollection",
            "CancelParkour",
            "ExplosiveShotAbility",
            "TreeHook",
            "NeurotoxinNeedle",
            "OrangeSheepSkin",
            "MediumPotionBag",
            "FarmingExpLegendary",
            "DashingBoots",
            "BingoHeirloom",
            "LargeRunesSack",
            "MediumRunesSack",
            "SmallRunesSack",
            "CryptWitherlordHelmet",
            "CryptWitherlordChestplate",
            "CryptWitherlordLeggings",
            "CryptWitherlordBoots",
            "CancelRace",
            "GemstoneCollection",
            "KeyX",
            "CoinsOnFire",
            "BlackGreaterBackpack",
            "BlackLargeBackpack",
            "BlackMediumBackpack",
            "BlackSmallBackpack",
            "BlueGreaterBackpack",
            "BlueLargeBackpack",
            "BlueMediumBackpack",
            "BlueSmallBackpack",
            "BrownGreaterBackpack",
            "BrownLargeBackpack",
            "BrownMediumBackpack",
            "BrownSmallBackpack",
            "CyanGreaterBackpack",
            "CyanLargeBackpack",
            "CyanMediumBackpack",
            "CyanSmallBackpack",
            "GreenGreaterBackpack",
            "GreenLargeBackpack",
            "GreenMediumBackpack",
            "GreenSmallBackpack",
            "GreyGreaterBackpack",
            "GreyLargeBackpack",
            "GreyMediumBackpack",
            "GreySmallBackpack",
            "LightBlueGreaterBackpack",
            "LightBlueLargeBackpack",
            "LightBlueMediumBackpack",
            "LightBlueSmallBackpack",
            "LightGreyGreaterBackpack",
            "LightGreyLargeBackpack",
            "LightGreyMediumBackpack",
            "LightGreySmallBackpack",
            "LimeGreaterBackpack",
            "LimeLargeBackpack",
            "LimeMediumBackpack",
            "LimeSmallBackpack",
            "MagentaGreaterBackpack",
            "MagentaLargeBackpack",
            "MagentaMediumBackpack",
            "MagentaSmallBackpack",
            "OrangeGreaterBackpack",
            "OrangeLargeBackpack",
            "OrangeMediumBackpack",
            "OrangeSmallBackpack",
            "PinkGreaterBackpack",
            "PinkLargeBackpack",
            "PinkMediumBackpack",
            "PinkSmallBackpack",
            "PurpleGreaterBackpack",
            "PurpleLargeBackpack",
            "PurpleMediumBackpack",
            "PurpleSmallBackpack",
            "RedGreaterBackpack",
            "RedLargeBackpack",
            "RedMediumBackpack",
            "RedSmallBackpack",
            "WhiteGreaterBackpack",
            "WhiteLargeBackpack",
            "WhiteMediumBackpack",
            "WhiteSmallBackpack",
            "YellowGreaterBackpack",
            "YellowLargeBackpack",
            "YellowMediumBackpack",
            "YellowSmallBackpack",
            "TalismanOfSpace",
            "FairySoulsPamphlet",
            "IronAlloy",
            "OverchewedDetritus",
            "TNTCharge",
            "HappyEmojiMinionSkin",
            "MilkAndCookies",
            "AmethystCrystal",
            "LeaveChallenge",
            "KeyA",
            "KeyB",
            "KeyC",
            "KeyD",
            "KeyF",
            "KeyFragment",
            "KeyS",
            "LargeTalismanBag",
            "SmallTalismanBag",
            "MithrilPowderTier1",
            "MithrilPowderTier2",
            "MithrilPowderTier3",
            "GemstonePowderTier1",
            "GemstonePowderTier2",
            "GemstonePowderTier3",
            "VanguardChestplate",
            "EmperorHead",
            "WarriorDungeonAbility1",
            "HealerDungeonAbility3",
            "SeaArcherHelmet",
            "TopazCrystal",
            "DungeonBossKey",
            "SwappablePreview",
            "HauntAbility",
            "WatcherChestplate",
            "ResourceCrystal",
            "RubyCrystal",
            "RandomFirework",
            "MinosHunterBoots",
            "EnderMinionSkin",
            "IronHorseArmor",
            "PortableBuilder",
            "JadePowerScroll",
            "TopazPowerScroll",
            "NetherIsland",
            "ForagingExpUncommon",
            "BlueBanner",
            "BrownBanner",
            "CyanBanner",
            "GrayBanner",
            "GreenBanner",
            "LightBlueBanner",
            "LightGrayBanner",
            "LimeBanner",
            "MagentaBanner",
            "OrangeBanner",
            "PinkBanner",
            "PurpleBanner",
            "RedBanner",
            "WhiteBanner",
            "YellowBanner",
            "SkeletonLordBow",
            "PerfectHopper",
            "BoxOfBoosterCookies",
            "GiantFlesh",
            "GiantTheFish",
            "PetSatchel",
            "TitaniumAlloy",
            "RedSheepSkin",
            "RottenApple",
            "FireSoul",
            "LightGraySheepSkin",
            "GreenSheepSkin",
            "YellowSheepSkin",
            "BlueSheepSkin",
            "MagentaSheepSkin",
            "GraySheepSkin",
            "EmptySodaCan",
            "RingOfSpace",
            "ArtifactOfSpace",
            "WandofRecall",
            "GhastChestplate",
            "GhastLeggings",
            "GhastBoots",
            "MasterSkullTierEight",
            "MasterSkullTierNine",
            "MasterSkullTierTen",
            "BoneMeal2",
            "EnchantedCarrotOnAStick2",
            "EndermanHat",
            "CompassTalisman",
            "BrokenHandle",
            "EpeeDePatrice",
            "ChewedPieceOfGum",
            "BlueCandy",
            "GreaterStorageUpgrade",
            "PolymorphWand",
            "RedCrossPotion",
            "FairyFlute",
            "JarOfPickles",
            "MusicDiscRevenge",
            "DirtyRug",
            "MagmaBucketUpgrade",
            "ClownTheFish",
            "MoldyBread",
            "GrizzlyPaw",
            "FairyWingsCharm",
            "ElectricWand",
            "Firestone",
            "BottleOfNightmare",
            "EnchantedBeef",
            "VenomousSword",
            "BigSpringBoots",
            "BiggerSpringBoots",
            "Hammer",
            "AimingBow",
            "MithrilTech",
            "MiningIsland",
            "EnchantedGriffinFeather",
            "FreshSpringWater",
            "RandomBook",
            "BarnIsland",
            "HarvestingSword",
            "OldBoot",
            "IncorrectSnubfinDolphinSkin",
            "FireFlowerTool",
            "FakeGoldRing",
            "CottonCandy",
            "TravelScrollToTheBlazeFarm",
            "AutowandSleeve",
            "TravelScrollToDragontail",
            "TravelScrollToTheKuudraPassage",
            "TravelScrollToScarleton",
            "OrganicBrownMushroom",
            "OrganicCactus",
            "OrganicCarrot",
            "OrganicCocoaBeans",
            "OrganicEgg",
            "OrganicMelon",
            "OrganicMilk",
            "OrganicMushroom",
            "OrganicNetherWart",
            "OrganicPotato",
            "OrganicPumpkin",
            "OrganicRedMushroom",
            "OrganicSugarCane",
            "OrganicWheat",
            "OrganicWool",
            "Copper",
            "Fertilizer",
            "GatewayWand",
            "ArgofayTrinket",
            "TestVampireChestplate",
            "TestRiftWand",
            "DraconicBlade",
            "SeismicWaveStick",
            "MagicalStaff",
            "DiamondRefinery",
            "SpellbookTest",
            "BossSpiritBow",
            "DungeonRedSupportOrb",
            "GhostAxeAbility",
            "HarvestingUpgrade",
            "HorsemansScythe",
            "MediumTalismanBag",
            "PurchaseRevivePerk",
            "ReviveDeadPerk",
            "ReviveFinalKillPerk",
            "ReviveStoneOrb",
            "SapphireCrystal",
            "ThrowingAxeAbility",
            "UnknownItem",
            "VanguardBoots",
            "VanguardLeggings",
            "WatcherBoots",
            "SlothMinionSkin",
            "JadeCrystal",
            "CitrineCrystal",
            "AquamarineCrystal",
            "OpalCrystal",
            "PeridotCrystal",
            "OnyxCrystal",
            "MasterCatacombsPass0",
            "MasterCatacombsPass1",
            "MasterCatacombsPass2",
            "MasterCatacombsPass3",
            "MasterCatacombsPass4",
            "MasterCatacombsPass5",
            "MasterCatacombsPass6",
            "MasterCatacombsPass7",
            "MasterCatacombsPass8",
            "MasterCatacombsPass9",
            "MasterCatacombsPass10",
            "EmperorRobes",
            "EmperorLeggings",
            "EmperorShoes",
            "HealerDungeonAbility1",
            "HealerDungeonAbility2",
            "SeaWalkerHelmet",
            "SeaWalkerLeggings",
            "SeaWalkerBoots",
            "HealingCircle",
            "MaxorEnergyCrystal",
            "ArcherDungeonAbility1",
            "ArcherDungeonAbility2",
            "ArcherUltimateAbility",
            "MageDungeonAbility2",
            "MageDungeonAbility3",
            "TankDungeonAbility1",
            "TankDungeonAbility2",
            "RagnarokAbility",
            "FullFairyControl",
            "CastleOfStone",
            "WaterHydraChestplate",
            "WaterHydraLeggings",
            "DungeonNormalKey",
            "WaterHydraBoots",
            "WishUltimate",
            "MinosHunterHelmet",
            "MinosHunterLeggings",
            "VanguardHelmet",
            "WatcherEye",
            "DungeonBlueSupportOrb",
            "DungeonGreenSupportOrb",
            "CancelWizardmanRace",
            "ElleFuelCell",
            "ElleSupplies",
            "MiniatureNuke",
            "WatcherLeggings",
            "MiningCore",
            "HalfEatenProteinBar",
            "EnchantedClownfishIncorrect",
            "MiningExpEpic",
            "MiningExpLegendary",
            "FishingExpLegendary",
            "CombatExpLegendary",
            "ForagingExpRare",
            "ForagingExpLegendary",
            "AllSkillsExpUncommon",
            "AllSkillsExpRare",
            "AllSkillsExpLegendary",
            "BigTeethUncommon",
            "BigTeethRare",
            "BigTeethEpic",
            "BigTeethLegendary",
            "IronClawsUncommon",
            "IronClawsRare",
            "IronClawsEpic",
            "IronClawsLegendary",
            "HardenedScalesRare",
            "HardenedScalesEpic",
            "HardenedScalesLegendary",
            "SharpenedClawsUncommon",
            "SharpenedClawsRare",
            "SharpenedClawsEpic",
            "SharpenedClawsLegendary",
            "CoalOre",
            "DiamondHorseArmor",
            "CreeperSkull",

            // These are quite impossible to find
            "BurningHollowHelmet",
            "FieryFervorBoots",
            "FieryFervorChestplate",
            "FieryHollowHelmet",
            "GoldenDanteStatue",
            "HotFervorHelmet",
            "HotHollowHelmet",
            "EmptyMap",
            "PreDigestionFish",
            "TimeShuriken",
            "CarnivalDartTube",
            "ChunkOfTheMoon",
            "EnchantedMushroomSoup",
            "FlowerMaelstrom",
            "FramedVolcanicStonefish",
            "ChickenNEggTimecharm",
            "LetterOfRecommendation",
            "VeryOfficialYellowRockOfLove",
            "WizardsCrystal",
            "GameFixer",
            "BingoLavaRod",
            "CarnivalRod",
            "EllesLavaRod",
            "CarnivalShovel",
            "EllesPickaxe",
            "HotDog",
            "AgaricusSoup",
            "HornsOfTorment",
            "ReviveStone",
            "SkeletonTheFish",
            "MegaJerryBox",

            // Fairly hard to find, might do at some point
            "TungstenRegulator",
            "BlackDiamond",
            "FullJawFangingKit",
            "PresumedGallonOfRedPaint",
            "RustyAnchor",
            "AvariciousChalice",
            "Beacon4",
            "BirchForestBiomeStick",
            "ChillTheFish1",
            "ClayMinionXIIUpgradeStone",
            "DeadBushOfLove",
            "BitterIcedTea",
            "RedThornleafTea",
            "ScarletonPremium",
            "BrownMushroomDecoration",
            "BerryBushDecoration",
            "EccentricPaintingBundle",
            "EnchantedBookBundleVicious",
            "EnchantedBookBundleBigBrain",
            "EnchantedBookBundleChimera",
            "EnchantedBookBundlePrismatic",
            "EnchantedBookBundleTransylvanian",
            "IntelligenceEnrichment",
            "DefenseEnrichment",
            "HealthEnrichment",
            "FishingMinionXIIUpgradeStone",
            "LegendaryGriffinUpgradeStone",
            "Kloonboat",
            "MaddoxsPhoneNumber",
            "MushroomWartsStew",
            "MyceliumDust",
            "PerfectlyCutDiamond",
            "PotatoWarSilverMedal",
            "RubyPowerScroll",
            "AmethystPowerScroll",
            "QualityMap",
            "RadioactiveVial",
            "ReaperPepper",
            "SecretGiftForJuliette",
            "SealsTreatBag",
            "SolarPanel",
            "SoulflowEngine",
            "StewTheFish",
            "StonePlatform",
            "TeleporterPill",
            "TheArtOfPeace",
            "WeatherNode",
            "WispUpgradeStoneEpic",
            "WispUpgradeStoneLegendary",
            "PortalToTheCastle",
            "PortalToTheDarkAuction",
            "PortalToTheCrypts",
            "PortalToTheMuseum",
            "PortalToTheBarn",
            "PortalToMushroomIsland",
            "PortalToTheTrappersDen",
            "PortalToTheForge",
            "PortalToTheCrystalHollows",
            "PortalToTheTopOfTheNest",
            "PortalToArachnesSanctuary",
            "PortalToTheDragonsNest",
            "PortalToTheVoidSepulture",
            "PortalToTheWasteland",
            "PortalToDragontail",
            "PortalToScarleton",
            "PortalToTheSmolderingTomb",
            "PortalToTheWizardTower",
            "PortalToTheDwarvenBaseCamp",
            "PortalToTheRift",
            "AllSkillsExpSuperBoost",
            "BiggerTeeth",
            "GoldClaws",
            "HardenedScalesCommon",
            "HardenedScalesUncommon",
            "SharpenedClawsCommon",
            "SerratedClaws",
            "Bubblegum",
            "TierBoost",
            "FourEyedFish",
            "AcaciaMinion3",
            "AcaciaMinion5",
            "AcaciaMinion7",
            "BirchMinion1",
            "BirchMinion3",
            "BlazeMinion3",
            "BlazeMinion4",
            "CactusMinion2",
            "CactusMinion5",
            "CarrotMinion1",
            "CarrotMinion2",
            "CarrotMinion6",
            "CarrotMinion10",
            "CaveSpiderMinion2",
            "CaveSpiderMinion3",
            "ChickenMinion6",
            "ChickenMinion7",
            "ClayMinion2",
            "ClayMinion3",
            "ClayMinion4",
            "CocoaBeansMinion6",
            "CowMinion6",
            "CreeperMinion2",
            "CreeperMinion3",
            "DarkOakMinion3",
            "EmeraldMinion2",
            "EndStoneMinion1",
            "EndStoneMinion2",
            "EndStoneMinion3",
            "EndStoneMinion7",
            "EndermanMinion9",
            "FlowerMinion2",
            "FlowerMinion4",
            "FlowerMinion5",
            "FlowerMinion6",
            "FlowerMinion7",
            "FlowerMinion8",
            "FlowerMinion9",
            "FlowerMinion10",
            "GhastMinion1",
            "GhastMinion4",
            "GhastMinion5",
            "GlowstoneMinion2",
            "GlowstoneMinion3",
            "GlowstoneMinion4",
            "GlowstoneMinion5",
            "GlowstoneMinion7",
            "GravelMinion1",
            "GravelMinion2",
            "HardStoneMinion3",
            "HardStoneMinion7",
            "HardStoneMinion10",
            "IceMinion2",
            "IceMinion3",
            "IceMinion6",
            "InfernoMinion4",
            "InfernoMinion7",
            "InfernoMinion9",
            "InfernoMinion10",
            "IronMinion2",
            "MagmaCubeMinion2",
            "MagmaCubeMinion4",
            "MelonMinion6",
            "MushroomMinion3",
            "MyceliumMinion6",
            "MyceliumMinion11",
            "NetherWartMinion2",
            "NetherWartMinion6",
            "OakMinion2",
            "ObsidianMinion5",
            "PigMinion2",
            "PotatoMinion2",
            "PumpkinMinion2",
            "PumpkinMinion5",
            "QuartzMinion1",
            "RabbitMinion3",
            "RedSandMinion4",
            "RedSandMinion9",
            "RedstoneMinion2",
            "RevenantMinion2",
            "RevenantMinion11",
            "SandMinion2",
            "SandMinion3",
            "SheepMinion2",
            "SkeletonMinion2",
            "SlimeMinion2",
            "SnowMinion4",
            "SnowMinion6",
            "SnowMinion10",
            "SpruceMinion5",
            "SugarCaneMinion1",
            "SugarCaneMinion8",
            "TarantulaMinion8",
            "TarantulaMinion10",
            "VampireMinion2",
            "VampireMinion3",
            "VampireMinion8",
            "VampireMinion9",
            "VoidlingMinion6",
            "VoidlingMinion10",
            "ZombieMinion1",
            "InfernoFuelGlowstoneDust",
            "InfernoFuelNetherWart",
            "InfernoFuelBlazeRod",
            "InfernoHeavyMagmaCream",
            "InfernoHeavyGlowstoneDust",
            "InfernoHeavyNetherWart",
            "InfernoHeavyBlazeRod",
            "InfernoHeavyCrudeGabagool",
            "InfernoHypergolicMagmaCream",
            "InfernoHypergolicGlowstoneDust",
            "InfernoHypergolicNetherWart",
            "InfernoHypergolicBlazeRod",
            "Bookcase",
            "CoconutDrink",
            "EggPaintingStation",
            "ExtraLargeNutcracker",
            "Fireplace",
            "HeonzoDoggoWolfSkin",
            "MediumShelves",
            "TenthAnniversaryPodiumBestMemeRunnerUp",
            "TenthAnniversaryPodiumBestMemeSecond",
            "TenthAnniversaryPodiumBestMemeThird",
            "TenthAnniversaryPodiumFanArtFirst",
            "TenthAnniversaryPodiumFanArtRunnerUp",
            "TenthAnniversaryPodiumFanArtSecond",
            "TenthAnniversaryPodiumFanArtThird",
            "TenthAnniversaryPodiumFavoriteMemoryFirst",
            "TenthAnniversaryPodiumFavoriteMemoryRunnerUp",
            "TenthAnniversaryPodiumFavoriteMemorySecond",
            "TenthAnniversaryPodiumFavoriteMemoryThird",
            "TenthAnniversaryPodiumNoteBlockFirst",
            "TenthAnniversaryPodiumNoteBlockRunnerUp",
            "TenthAnniversaryPodiumNoteBlockSecond",
            "TenthAnniversaryPodiumNoteBlockThird",
            "Totem",
            "WeaponRackPlus",
            "WishingWell",
            "RoughOpalGemstone",
            "FlawedOpalGemstone",
            "FineOpalGemstone",
            "RoughAquamarineGemstone",
            "FlawedAquamarineGemstone",
            "FlawedOnyxGemstone",
            "PerfectChestplateTier2",
            "PerfectChestplateTier3",
            "PerfectHelmetTier4",
            "PerfectLeggingsTier4",
            "PerfectChestplateTier5",
            "PerfectLeggingsTier5",
            "PerfectBootsTier5",
            "PerfectChestplateTier6",
            "PerfectLeggingsTier6",
            "PerfectHelmetTier7",
            "PerfectBootsTier7",
            "PerfectHelmetTier8",
            "PerfectChestplateTier8",
            "PerfectLeggingsTier8",
            "PerfectBootsTier8",
            "PerfectHelmetTier9",
            "PerfectChestplateTier9",
            "PerfectLeggingsTier9",
            "PerfectBootsTier9",
            "PerfectHelmetTier10",
            "PerfectLeggingsTier10",
            "PerfectBootsTier10",
            "PerfectHelmetTier11",
            "PerfectChestplateTier11",
            "PerfectLeggingsTier11",
            "PerfectBootsTier11",
            "EnchantedBookBundleCounterStrike",
            "PortableWoolWeaver",
            "ClayBrick",
            "Cutlass",
            "BrickRedDye",
            "ByzantiumDye",
            "CeladonDye",
            "EmeraldDye",
            "FlameDye",
            "FossilDye",
            "JadeDye",
            "MatchaDye",
            "MidnightDye",
            "PeltDye",
            "PeriwinkleDye",
            "SangriaDye",
            "TravelScrollToDarkAuction",
            "TravelScrollToMushroomIsland",
            "TravelScrollToTheGoldMine",
            "TravelScrollToTheCrystalHollows",
            "TravelScrollToArachnesSanctuary",
            "TravelScrollToTheSmolderingTomb",
            "TravelScrollToTheDwarvenBaseCamp",
            "BullheadMegalodon",
            "HamBarnSkin",
            "CountsManorBarnSkin",
            "BrownSheepSkin",
            "AquaSheepSkin",
            "Thunderstorm",
            "FallenStarChestplate",
            "FallenStarLeggings",
            "FallenStarBoots",
            "CryptSkullKey",
            "GoldenKey",
            "TheWatchersHead",
            "PopUpWallAbility",
            "AmberCrystal",
            "ArmorStand",
            "BookAndQuill",
            "FireworkStar",
            "VanillaNetherStar",
            "WitherSkeletonSkull",
            "ZombieSkull",
            "NullMap3",
            "SpawnEgg",
            "JunkTalisman",
            "BunnyCabinet",
            "BunnyTV",
            "SpringBarnSkin",
            "BronzeBowl",
            "BronzeShipEngine",
            "BronzeShipHelm",
            "BronzeShipHull",
            "OctopusTendril",
            "OldLeatherBoot",
            "RustyCoin",
            "SeveredPincer",
            "SingedPowder",
            "TravelScrollToTheBayou",
            "BurntTexts",
            "ScuttlerShell",
            "BrokenRadar",
            "ChumSinker",
            "FestiveSinker",
            "PrismarineSinker",
            "TitanLine",
            "HalfEatenMushroom",
            "TitanoboaShed",
            "BayouWaterOrb",
            "HotspotWaterOrb",
            "ButterflyBarnSkin",
            "FlowerPotBarnSkin",
            "AlligatorSkin",
            "BlueRing",
            "ChainOfTheEndTimes",
            "GoldBottleCap",
            "PortalToTheBackwaterBayou",
            "TornCloth",
            "OasisDye",
            "SunsetDye",
            "MyceliyumBurgerMooshroomCowSkin",
            "HollowRockSkin",
            "IceFairySubzeroWispSkin"
        )

        val nonExistentItems: List<KnownSkyblockItemId> by lazy {
            val byName = KnownSkyblockItemId.entries.associateBy { it.name }
            nonExistentItemNames.map { name ->
                byName[name] ?: error("Unknown item name in nonExistentItems: $name")
            }
        }
    }
}