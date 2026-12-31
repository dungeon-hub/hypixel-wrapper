package net.dungeonhub

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.client.CacheApiClient
import net.dungeonhub.hypixel.client.RestApiClient
import net.dungeonhub.hypixel.client.responses.Unavailable
import net.dungeonhub.hypixel.connection.HypixelApiConnection
import net.dungeonhub.hypixel.entities.inventory.GemstoneQuality
import net.dungeonhub.hypixel.entities.inventory.ItemStack
import net.dungeonhub.hypixel.entities.inventory.SkyblockRarity
import net.dungeonhub.hypixel.entities.inventory.items.*
import net.dungeonhub.hypixel.entities.inventory.items.id.*
import net.dungeonhub.hypixel.entities.inventory.items.special.*
import net.dungeonhub.hypixel.entities.skyblock.*
import net.dungeonhub.hypixel.entities.skyblock.KnownSkill.AdditionalSkillData
import net.dungeonhub.hypixel.entities.skyblock.currencies.KnownCurrencyTypes
import net.dungeonhub.hypixel.entities.skyblock.currencies.KnownEssenceType
import net.dungeonhub.hypixel.entities.skyblock.dungeon.KnownDungeonType
import net.dungeonhub.hypixel.entities.skyblock.misc.MemberPlayerData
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

                            val level = member.playerData.calculateLevel(skill, skillExperience.value)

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
    fun testForagingLevelCap() {
        val experience = mutableMapOf<Skill, Double>(KnownSkill.Foraging to Double.MAX_VALUE)

        val defaultCap = MemberPlayerData(experience, null, null)
        assertEquals(50, defaultCap.calculateLevel(KnownSkill.Foraging, Double.MAX_VALUE))
        assertEquals(50.0, defaultCap.skillAverage)

        val member = GsonProvider.gson.fromJson(
            """
                {
                  "39642ffca7fb4d24a1d4916f4cad1d98": {
                    "profile": {},
                    "player_data": {
                      "experience": {
                        "SKILL_FORAGING": 1000000000,
                        "SKILL_FORAGING_extra_level_cap": 2
                      }
                    }
                  }
                }
            """.trimIndent(),
            JsonObject::class.java
        ).loadProfileMembers().single() as CurrentMember
        val playerData = member.playerData
        val parsedExperience = playerData.experience!!

        assertEquals(2.0, playerData.additionalExperience?.get(AdditionalSkillData.ForagingExtraLevelCap))
        assertFalse(parsedExperience.containsKey(AdditionalSkillData.ForagingExtraLevelCap))

        val foragingExperience = parsedExperience.getValue(KnownSkill.Foraging)
        assertEquals(1_000_000_000.0, foragingExperience)
        assertEquals(52, playerData.calculateLevel(KnownSkill.Foraging, foragingExperience))
        assertEquals(52.0, playerData.skillAverage)

        val excessiveCap = MemberPlayerData(
            experience,
            null,
            null,
            mutableMapOf(AdditionalSkillData.ForagingExtraLevelCap to 100.0)
        )
        assertEquals(KnownSkill.Foraging.maxLevel, excessiveCap.calculateLevel(KnownSkill.Foraging, Double.MAX_VALUE))
        assertEquals(KnownSkill.Foraging.maxLevel.toDouble(), excessiveCap.skillAverage)
    }

    // TODO: Re-enable these real-profile checks once the API reports correct Foraging cap data.
    // @Test
    // fun testRealProfileForagingLevels() {
    //     val queries = listOf(
    //         Triple(
    //             "91821440-2b71-4cdb-8364-611c3e435e4b.json",
    //             "a43758cc-5e08-4959-ba43-4cf1fc656c29",
    //             "91821440-2b71-4cdb-8364-611c3e435e4b"
    //         ) to 57,
    //         Triple(
    //             "39642ffc-a7fb-4d24-a1d4-916f4cad1d98.json",
    //             "529bddd9-3d7a-4277-9fe7-4e6aae86813d",
    //             "39642ffc-a7fb-4d24-a1d4-916f4cad1d98"
    //         ) to 56,
    //         Triple(
    //             "39642ffc-a7fb-4d24-a1d4-916f4cad1d98.json",
    //             "529bddd9-3d7a-4277-9fe7-4e6aae86813d",
    //             "a210a5e3-3483-48b1-b410-34bece86d0a1"
    //         ) to 54
    //     )
    //
    //     for ((query, expectedLevel) in queries) {
    //         val (file, profileId, memberId) = query
    //         val profiles = GsonProvider.gson.fromJson(TestHelper.readFile("full-profiles/$file"), JsonArray::class.java)
    //             .map { it.toSkyblockProfile() }
    //         val member = profiles.first { it.profileId == UUID.fromString(profileId) }
    //             .getCurrentMember(UUID.fromString(memberId))!!
    //         val experience = member.playerData.experience!![KnownSkill.Foraging]!!
    //
    //         assertEquals(expectedLevel, member.playerData.calculateLevel(KnownSkill.Foraging, experience))
    //     }
    // }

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

                        member.loadout?.allItems?.forEach { checkItems(it.items.filterNotNull()) }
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
        fun checkDrillPart(item: Drill, primaryKey: String, fallbackKey: String, actual: SkyblockItemId?) {
            val expectedId = listOf(primaryKey, fallbackKey).firstNotNullOfOrNull { key ->
                when (val value = item.extraAttributes[key]) {
                    is NBTCompound -> value.getString("id")
                    is String -> value
                    else -> null
                }
            }

            if (expectedId == null) {
                assertNull(actual)
            } else {
                assertEquals(expectedId.uppercase(), actual?.apiName)
                assertIs<DrillPartId>(actual)
            }
        }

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
                    assertDoesNotThrow { item.boosterTiers }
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
                } else if (item is HelixArmor) {
                    assertNotNull(item.abilityScrolls)
                } else {
                    assertTrue("Item ${item.id.apiName} has ability_scroll, but the wrapper doesn't acknowledge that!") {
                        !item.extraAttributes.contains("ability_scroll")
                    }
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
                    checkDrillPart(item, "drill_part_upgrade_module", "upgrade_module", item.upgradeModule)
                    checkDrillPart(item, "drill_part_engine", "engine", item.engine)
                    checkDrillPart(item, "drill_part_fuel_tank", "fuel_tank", item.fuelTank)
                }

                if (item is Sprayonator) {
                    assertDoesNotThrow { item.sprayItem }
                    assertIsNot<UnknownSkyblockItemId>(item.sprayItem)
                }

                if (item is KuudraTeethPlaque) {
                    assertDoesNotThrow { item.rarity }
                }

                if (item is CatacombsGobbler) {
                    val gobbler = item.extraAttributes.getCompound("gobbler")
                    when {
                        gobbler == null -> assertNull(item.gobblerRarity)
                        gobbler.getInt("rarity", -1) == 4 -> assertEquals(SkyblockRarity.Epic, item.gobblerRarity)
                    }
                }

                if (item is RiftEquipment) {
                    assertDoesNotThrow { item.riftTimecharms }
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
    fun testLoadoutParsing() {
        val loadouts = TestHelper.readAllSkyblockProfiles().toList().flatten()
            .flatMap { it.currentMembers }
            .mapNotNull { it.loadout }

        assertTrue("Expected at least one member with loadout data in the test profiles") {
            loadouts.isNotEmpty()
        }
        assertTrue("Expected at least one parsed loadout armor set with items") {
            loadouts.any { loadout ->
                loadout.armor.values.any { set ->
                    set.allItems.any { content -> content.items.any { it != null } }
                }
            }
        }
        assertTrue("Expected at least one parsed loadout equipment set with items") {
            loadouts.any { loadout ->
                loadout.equipment.values.any { set ->
                    set.allItems.any { content -> content.items.any { it != null } }
                }
            }
        }
        assertTrue("Expected at least one named loadout") { loadouts.any { it.loadouts.isNotEmpty() } }
        assertTrue("Expected at least one equipped armor set index") { loadouts.any { it.equippedArmorSet != null } }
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
            UUID.fromString("92d940ad-10e8-4d9d-a795-adcf5fd6b0c6") to SkyblockRarity.Legendary,
            UUID.fromString("0425ae3e-3be4-4761-81e0-45be04ad2606") to SkyblockRarity.Uncommon,
            UUID.fromString("48126a72-f7cf-4fc7-b906-b31c991ce589") to SkyblockRarity.Legendary,
            // TODO: Re-enable this check once a bingo profile is available in the test data again (expected Legendary)
            // UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98") to SkyblockRarity.Legendary,
        )
        val seenOwners = Collections.synchronizedSet(mutableSetOf<UUID>())

        TestHelper.runParallel {
            TestHelper.readAllSkyblockProfileObjects().forEach {
                assertDoesNotThrow { it.bingoRank }

                if (bingoRanks.containsKey(it.owner)) {
                    seenOwners.add(it.owner)
                    assertEquals(bingoRanks[it.owner], it.bingoRank)
                }
            }
        }

        assertEquals(bingoRanks.keys, seenOwners, "Some expected owners were not found in the test data")
    }

    companion object {
        private val nullResponseClient: RestApiClient
            get() {
                val client = spy(RestApiClient)
                doReturn(Unavailable()).whenever(client).getSkyblockProfiles(any())
                return client
            }

        val nonExistentItems = listOf(
            // These are unobtainable :(
            AdminItemId.AdminLavaRod,
            AdminItemId.AdminsWarmSweater,
            ArmorItemId.BootsOfTheStars,
            AdminItemId.BowOfTheUniverse,
            AdminItemId.EnchantedClockAdmin,
            AccessoryItemId.EternalCrystal,
            AdminItemId.FerocitySword150,
            AdminItemId.FerocitySword50,
            AdminItemId.GiantPileOfCash,
            ArmorItemId.HelmetOfTheStars,
            AdminItemId.Kindred,
            ArmorItemId.PotatoCrown,
            ArmorItemId.ShimmersparkleChestplate,
            MementoItemId.ShinyRelic,
            AdminItemId.SwordOfTheMultiverse,
            AdminItemId.SwordOfTheStars9000,
            AdminItemId.SwordOfTheUniverse,
            AdminItemId.Voodoo,
            RiftItemId.RemoteTimeChamberRemote,
            WandItemId.HellstormWand,
            VanillaItemId.MinecartWithCommandBlock,
            AdminItemId.SwordOfLiveReloading,
            AdminItemId.HelmetOfLiveReloading,
            WeaponItemId.GiantsEyeSword,
            MiscItemId.KuudraWashingMachine,
            MiscItemId.DragonEgg,
            ArmorItemId.BoopfishHelmet,
            AdminItemId.FestiveFrisbee,
            MiscItemId.HostageCompass,
            DisplayItemId.MinosHunterChestplate,
            DisplayItemId.SeaWalkerChestplate,
            KnownPetItem.AllSkillsExpEpic,
            DisplayItemId.DeadgehogHelmet,
            AccessoryItemId.LuckTalisman,
            ArmorItemId.NetheriteHelmet,
            DisplayItemId.CatacombsPass0,
            DisplayItemId.CatacombsPass1,
            DisplayItemId.CatacombsPass2,
            DisplayItemId.CatacombsPass3,
            DisplayItemId.CatacombsPass4,
            DisplayItemId.CatacombsPass5,
            DisplayItemId.CatacombsPass6,
            DisplayItemId.CatacombsPass7,
            DisplayItemId.CatacombsPass8,
            DisplayItemId.CatacombsPass9,
            DisplayItemId.CatacombsPass10,
            DisplayItemId.MushroomCollection,
            DisplayItemId.CancelParkour,
            DisplayItemId.ExplosiveShotAbility,
            AdminItemId.TreeHook,
            AdminItemId.NeurotoxinNeedle,
            KnownPetSkinId.OrangeSheepSkin,
            DisplayItemId.MediumPotionBag,
            KnownPetItem.FarmingExpLegendary,
            AdminItemId.DashingBoots,
            AccessoryItemId.BingoHeirloom,
            AdminItemId.LargeRunesSack,
            AdminItemId.MediumRunesSack,
            AdminItemId.SmallRunesSack,
            ArmorItemId.CryptWitherlordHelmet,
            ArmorItemId.CryptWitherlordChestplate,
            ArmorItemId.CryptWitherlordLeggings,
            ArmorItemId.CryptWitherlordBoots,
            DisplayItemId.CancelRace,
            DisplayItemId.GemstoneCollection,
            DisplayItemId.KeyX,
            MementoItemId.CoinsOnFire,
            MiscItemId.BlackGreaterBackpack,
            MiscItemId.BlackLargeBackpack,
            MiscItemId.BlackMediumBackpack,
            MiscItemId.BlackSmallBackpack,
            MiscItemId.BlueGreaterBackpack,
            MiscItemId.BlueLargeBackpack,
            MiscItemId.BlueMediumBackpack,
            MiscItemId.BlueSmallBackpack,
            MiscItemId.BrownGreaterBackpack,
            MiscItemId.BrownLargeBackpack,
            MiscItemId.BrownMediumBackpack,
            MiscItemId.BrownSmallBackpack,
            MiscItemId.CyanGreaterBackpack,
            MiscItemId.CyanLargeBackpack,
            MiscItemId.CyanMediumBackpack,
            MiscItemId.CyanSmallBackpack,
            MiscItemId.GreenGreaterBackpack,
            MiscItemId.GreenLargeBackpack,
            MiscItemId.GreenMediumBackpack,
            MiscItemId.GreenSmallBackpack,
            MiscItemId.GreyGreaterBackpack,
            MiscItemId.GreyLargeBackpack,
            MiscItemId.GreyMediumBackpack,
            MiscItemId.GreySmallBackpack,
            MiscItemId.LightBlueGreaterBackpack,
            MiscItemId.LightBlueLargeBackpack,
            MiscItemId.LightBlueMediumBackpack,
            MiscItemId.LightBlueSmallBackpack,
            MiscItemId.LightGreyGreaterBackpack,
            MiscItemId.LightGreyLargeBackpack,
            MiscItemId.LightGreyMediumBackpack,
            MiscItemId.LightGreySmallBackpack,
            MiscItemId.LimeGreaterBackpack,
            MiscItemId.LimeLargeBackpack,
            MiscItemId.LimeMediumBackpack,
            MiscItemId.LimeSmallBackpack,
            MiscItemId.MagentaGreaterBackpack,
            MiscItemId.MagentaLargeBackpack,
            MiscItemId.MagentaMediumBackpack,
            MiscItemId.MagentaSmallBackpack,
            MiscItemId.OrangeGreaterBackpack,
            MiscItemId.OrangeLargeBackpack,
            MiscItemId.OrangeMediumBackpack,
            MiscItemId.OrangeSmallBackpack,
            MiscItemId.PinkGreaterBackpack,
            MiscItemId.PinkLargeBackpack,
            MiscItemId.PinkMediumBackpack,
            MiscItemId.PinkSmallBackpack,
            MiscItemId.PurpleGreaterBackpack,
            MiscItemId.PurpleLargeBackpack,
            MiscItemId.PurpleMediumBackpack,
            MiscItemId.PurpleSmallBackpack,
            MiscItemId.RedGreaterBackpack,
            MiscItemId.RedLargeBackpack,
            MiscItemId.RedMediumBackpack,
            MiscItemId.RedSmallBackpack,
            MiscItemId.WhiteGreaterBackpack,
            MiscItemId.WhiteLargeBackpack,
            MiscItemId.WhiteMediumBackpack,
            MiscItemId.WhiteSmallBackpack,
            MiscItemId.YellowGreaterBackpack,
            MiscItemId.YellowLargeBackpack,
            MiscItemId.YellowMediumBackpack,
            MiscItemId.YellowSmallBackpack,
            AdminItemId.TalismanOfSpace,
            AdminItemId.FairySoulsPamphlet,
            AdminItemId.IronAlloy,
            AdminItemId.OverchewedDetritus,
            AdminItemId.TNTCharge,
            CosmeticItemId.HappyEmojiMinionSkin,
            CosmeticItemId.MilkAndCookies,
            DisplayItemId.AmethystCrystal,
            DisplayItemId.LeaveChallenge,
            DisplayItemId.KeyA,
            DisplayItemId.KeyB,
            DisplayItemId.KeyC,
            DisplayItemId.KeyD,
            DisplayItemId.KeyF,
            DisplayItemId.KeyFragment,
            DisplayItemId.KeyS,
            DisplayItemId.LargeTalismanBag,
            DisplayItemId.SmallTalismanBag,
            DisplayItemId.MithrilPowderTier1,
            DisplayItemId.MithrilPowderTier2,
            DisplayItemId.MithrilPowderTier3,
            DisplayItemId.GemstonePowderTier1,
            DisplayItemId.GemstonePowderTier2,
            DisplayItemId.GemstonePowderTier3,
            DisplayItemId.VanguardChestplate,
            DisplayItemId.EmperorHead,
            DisplayItemId.WarriorDungeonAbility1,
            DisplayItemId.HealerDungeonAbility3,
            DisplayItemId.SeaArcherHelmet,
            DisplayItemId.TopazCrystal,
            DisplayItemId.DungeonBossKey,
            DisplayItemId.SwappablePreview,
            DisplayItemId.HauntAbility,
            DisplayItemId.WatcherChestplate,
            DisplayItemId.ResourceCrystal,
            DisplayItemId.RubyCrystal,
            AdminItemId.RandomFirework,
            DisplayItemId.MinosHunterBoots,
            CosmeticItemId.EnderMinionSkin,
            VanillaItemId.IronHorseArmor,
            MiscItemId.PortableBuilder,
            KnownAbilityScrollId.JadePowerScroll,
            KnownAbilityScrollId.TopazPowerScroll,
            MiscItemId.NetherIsland,
            KnownPetItem.ForagingExpUncommon,
            VanillaItemId.BlueBanner,
            VanillaItemId.BrownBanner,
            VanillaItemId.CyanBanner,
            VanillaItemId.GrayBanner,
            VanillaItemId.GreenBanner,
            VanillaItemId.LightBlueBanner,
            VanillaItemId.LightGrayBanner,
            VanillaItemId.LimeBanner,
            VanillaItemId.MagentaBanner,
            VanillaItemId.OrangeBanner,
            VanillaItemId.PinkBanner,
            VanillaItemId.PurpleBanner,
            VanillaItemId.RedBanner,
            VanillaItemId.WhiteBanner,
            VanillaItemId.YellowBanner,
            DisplayItemId.SkeletonLordBow,
            AdminItemId.PerfectHopper,
            AdminItemId.BoxOfBoosterCookies,
            AdminItemId.GiantFlesh,
            AdminItemId.GiantTheFish,
            AdminItemId.PetSatchel,
            AdminItemId.TitaniumAlloy,
            AdminItemId.RedSheepSkin,
            AdminItemId.RottenApple,
            AdminItemId.FireSoul,
            AdminItemId.LightGraySheepSkin,
            AdminItemId.GreenSheepSkin,
            AdminItemId.YellowSheepSkin,
            AdminItemId.BlueSheepSkin,
            AdminItemId.MagentaSheepSkin,
            KnownPetSkinId.GraySheepSkin,
            AdminItemId.EmptySodaCan,
            AdminItemId.RingOfSpace,
            AdminItemId.ArtifactOfSpace,
            AdminItemId.WandofRecall,
            AdminItemId.GhastChestplate,
            AdminItemId.GhastLeggings,
            AdminItemId.GhastBoots,
            AdminItemId.MasterSkullTierEight,
            AdminItemId.MasterSkullTierNine,
            AdminItemId.MasterSkullTierTen,
            BuggedItemId.BoneMeal2,
            BuggedItemId.EnchantedCarrotOnAStick2,
            AdminItemId.EndermanHat,
            AdminItemId.CompassTalisman,
            AdminItemId.BrokenHandle,
            AdminItemId.EpeeDePatrice,
            AdminItemId.ChewedPieceOfGum,
            AdminItemId.BlueCandy,
            AdminItemId.GreaterStorageUpgrade,
            AdminItemId.PolymorphWand,
            AdminItemId.RedCrossPotion,
            AdminItemId.FairyFlute,
            AdminItemId.JarOfPickles,
            AdminItemId.MusicDiscRevenge,
            AdminItemId.DirtyRug,
            AdminItemId.MagmaBucketUpgrade,
            AdminItemId.ClownTheFish,
            AdminItemId.MoldyBread,
            AdminItemId.GrizzlyPaw,
            AdminItemId.FairyWingsCharm,
            AdminItemId.ElectricWand,
            AdminItemId.Firestone,
            AdminItemId.BottleOfNightmare,
            AdminItemId.EnchantedBeef,
            AdminItemId.VenomousSword,
            AdminItemId.BigSpringBoots,
            AdminItemId.BiggerSpringBoots,
            AdminItemId.Hammer,
            AdminItemId.AimingBow,
            AdminItemId.MithrilTech,
            AdminItemId.MiningIsland,
            AdminItemId.EnchantedGriffinFeather,
            AdminItemId.FreshSpringWater,
            AdminItemId.RandomBook,
            AdminItemId.BarnIsland,
            AdminItemId.HarvestingSword,
            AdminItemId.OldBoot,
            AdminItemId.IncorrectSnubfinDolphinSkin,
            AdminItemId.FireFlowerTool,
            AdminItemId.FakeGoldRing,
            AdminItemId.CottonCandy,
            AdminItemId.TravelScrollToTheBlazeFarm,
            AdminItemId.AutowandSleeve,
            AdminItemId.TravelScrollToDragontail,
            AdminItemId.TravelScrollToTheKuudraPassage,
            AdminItemId.TravelScrollToScarleton,
            AdminItemId.OrganicBrownMushroom,
            AdminItemId.OrganicCactus,
            AdminItemId.OrganicCarrot,
            AdminItemId.OrganicCocoaBeans,
            AdminItemId.OrganicEgg,
            AdminItemId.OrganicMelon,
            AdminItemId.OrganicMilk,
            AdminItemId.OrganicMushroom,
            AdminItemId.OrganicNetherWart,
            AdminItemId.OrganicPotato,
            AdminItemId.OrganicPumpkin,
            AdminItemId.OrganicRedMushroom,
            AdminItemId.OrganicSugarCane,
            AdminItemId.OrganicWheat,
            AdminItemId.OrganicWool,
            AdminItemId.Copper,
            AdminItemId.Fertilizer,
            AdminItemId.GatewayWand,
            AdminItemId.ArgofayTrinket,
            AdminItemId.TestVampireChestplate,
            AdminItemId.TestRiftWand,
            AdminItemId.DraconicBlade,
            AdminItemId.SeismicWaveStick,
            AdminItemId.MagicalStaff,
            AdminItemId.DiamondRefinery,
            AdminItemId.SpellbookTest,
            DisplayItemId.BossSpiritBow,
            DisplayItemId.DungeonRedSupportOrb,
            DisplayItemId.GhostAxeAbility,
            DisplayItemId.HarvestingUpgrade,
            DisplayItemId.HorsemansScythe,
            DisplayItemId.MediumTalismanBag,
            DisplayItemId.PurchaseRevivePerk,
            DisplayItemId.ReviveDeadPerk,
            DisplayItemId.ReviveFinalKillPerk,
            DisplayItemId.ReviveStoneOrb,
            DisplayItemId.SapphireCrystal,
            DisplayItemId.ThrowingAxeAbility,
            DisplayItemId.UnknownItem,
            DisplayItemId.VanguardBoots,
            DisplayItemId.VanguardLeggings,
            DisplayItemId.WatcherBoots,
            CosmeticItemId.SlothMinionSkin,
            DisplayItemId.JadeCrystal,
            DisplayItemId.CitrineCrystal,
            DisplayItemId.AquamarineCrystal,
            DisplayItemId.OpalCrystal,
            DisplayItemId.PeridotCrystal,
            DisplayItemId.OnyxCrystal,
            DisplayItemId.MasterCatacombsPass0,
            DisplayItemId.MasterCatacombsPass1,
            DisplayItemId.MasterCatacombsPass2,
            DisplayItemId.MasterCatacombsPass3,
            DisplayItemId.MasterCatacombsPass4,
            DisplayItemId.MasterCatacombsPass5,
            DisplayItemId.MasterCatacombsPass6,
            DisplayItemId.MasterCatacombsPass7,
            DisplayItemId.MasterCatacombsPass8,
            DisplayItemId.MasterCatacombsPass9,
            DisplayItemId.MasterCatacombsPass10,
            DisplayItemId.EmperorRobes,
            DisplayItemId.EmperorLeggings,
            DisplayItemId.EmperorShoes,
            DisplayItemId.HealerDungeonAbility1,
            DisplayItemId.HealerDungeonAbility2,
            DisplayItemId.SeaWalkerHelmet,
            DisplayItemId.SeaWalkerLeggings,
            DisplayItemId.SeaWalkerBoots,
            DisplayItemId.HealingCircle,
            DisplayItemId.MaxorEnergyCrystal,
            DisplayItemId.ArcherDungeonAbility1,
            DisplayItemId.ArcherDungeonAbility2,
            DisplayItemId.ArcherUltimateAbility,
            DisplayItemId.MageDungeonAbility2,
            DisplayItemId.MageDungeonAbility3,
            DisplayItemId.TankDungeonAbility1,
            DisplayItemId.TankDungeonAbility2,
            DisplayItemId.RagnarokAbility,
            DisplayItemId.FullFairyControl,
            DisplayItemId.CastleOfStone,
            DisplayItemId.WaterHydraChestplate,
            DisplayItemId.WaterHydraLeggings,
            DisplayItemId.DungeonNormalKey,
            DisplayItemId.WaterHydraBoots,
            DisplayItemId.WishUltimate,
            DisplayItemId.MinosHunterHelmet,
            DisplayItemId.MinosHunterLeggings,
            DisplayItemId.VanguardHelmet,
            DisplayItemId.WatcherEye,
            DisplayItemId.DungeonBlueSupportOrb,
            DisplayItemId.DungeonGreenSupportOrb,
            DisplayItemId.CancelWizardmanRace,
            DisplayItemId.ElleFuelCell,
            DisplayItemId.ElleSupplies,
            DisplayItemId.MiniatureNuke,
            DisplayItemId.WatcherLeggings,
            DisplayItemId.MiningCore,
            MiscItemId.HalfEatenProteinBar,
            MiscItemId.EnchantedClownfishIncorrect,
            KnownPetItem.MiningExpEpic,
            KnownPetItem.MiningExpLegendary,
            KnownPetItem.FishingExpLegendary,
            KnownPetItem.CombatExpLegendary,
            KnownPetItem.ForagingExpLegendary,
            KnownPetItem.AllSkillsExpUncommon,
            KnownPetItem.AllSkillsExpRare,
            KnownPetItem.AllSkillsExpLegendary,
            KnownPetItem.BigTeethUncommon,
            KnownPetItem.BigTeethRare,
            KnownPetItem.BigTeethEpic,
            KnownPetItem.BigTeethLegendary,
            KnownPetItem.IronClawsUncommon,
            KnownPetItem.IronClawsRare,
            KnownPetItem.IronClawsEpic,
            KnownPetItem.IronClawsLegendary,
            KnownPetItem.HardenedScalesRare,
            KnownPetItem.HardenedScalesEpic,
            KnownPetItem.HardenedScalesLegendary,
            KnownPetItem.SharpenedClawsUncommon,
            KnownPetItem.SharpenedClawsRare,
            KnownPetItem.SharpenedClawsEpic,
            KnownPetItem.SharpenedClawsLegendary,
            VanillaItemId.CoalOre,
            VanillaItemId.DiamondHorseArmor,
            VanillaItemId.CreeperSkull,

            // These are quite impossible to find
            ArmorItemId.BurningHollowHelmet,
            ArmorItemId.FieryFervorBoots,
            ArmorItemId.FieryFervorChestplate,
            ArmorItemId.FieryHollowHelmet,
            CosmeticItemId.GoldenDanteStatue,
            ArmorItemId.HotFervorHelmet,
            ArmorItemId.HotHollowHelmet,
            VanillaItemId.EmptyMap,
            RiftItemId.PreDigestionFish,
            WeaponItemId.TimeShuriken,
            MiscItemId.CarnivalDartTube,
            MiscItemId.ChunkOfTheMoon,
            MiscItemId.EnchantedMushroomSoup,
            MiscItemId.FlowerMaelstrom,
            MiscItemId.FramedVolcanicStonefish,
            RiftTimecharmId.ChickenNEggTimecharm,
            MiscItemId.LetterOfRecommendation,
            MiscItemId.VeryOfficialYellowRockOfLove,
            DungeonItemId.WizardsCrystal,
            ToolItemId.GameFixer,
            ToolItemId.BingoLavaRod,
            ToolItemId.CarnivalRod,
            ToolItemId.EllesLavaRod,
            ToolItemId.CarnivalShovel,
            ToolItemId.EllesPickaxe,
            RiftItemId.HotDog,
            RiftItemId.AgaricusSoup,
            PowerStoneId.HornsOfTorment,
            DungeonItemId.ReviveStone,
            MiscItemId.SkeletonTheFish,
            MiscItemId.MegaJerryBox,

            // Fairly hard to find, might do at some point
            ReforgeStoneId.BlackDiamond,
            ReforgeStoneId.FullJawFangingKit,
            ReforgeStoneId.PresumedGallonOfRedPaint,
            ReforgeStoneId.RustyAnchor,
            MiscItemId.AvariciousChalice,
            MiscItemId.Beacon4,
            MiscItemId.BirchForestBiomeStick,
            MiscItemId.ChillTheFish1,
            MiscItemId.ClayMinionXIIUpgradeStone,
            MiscItemId.DeadBushOfLove,
            PotionItemId.BitterIcedTea,
            PotionItemId.RedThornleafTea,
            PotionItemId.ScarletonPremium,
            MiscItemId.BrownMushroomDecoration,
            MiscItemId.BerryBushDecoration,
            MiscItemId.EccentricPaintingBundle,
            MiscItemId.EnchantedBookBundleVicious,
            MiscItemId.EnchantedBookBundleBigBrain,
            MiscItemId.EnchantedBookBundleChimera,
            MiscItemId.EnchantedBookBundlePrismatic,
            MiscItemId.EnchantedBookBundleTransylvanian,
            KnownEnrichmentId.IntelligenceEnrichment,
            KnownEnrichmentId.DefenseEnrichment,
            KnownEnrichmentId.HealthEnrichment,
            MiscItemId.FishingMinionXIIUpgradeStone,
            MiscItemId.LegendaryGriffinUpgradeStone,
            MiscItemId.Kloonboat,
            MiscItemId.MaddoxsPhoneNumber,
            MiscItemId.MushroomWartsStew,
            MiscItemId.MyceliumDust,
            MiscItemId.PerfectlyCutDiamond,
            MiscItemId.PotatoWarSilverMedal,
            KnownAbilityScrollId.RubyPowerScroll,
            KnownAbilityScrollId.AmethystPowerScroll,
            MiscItemId.QualityMap,
            KnownPetItem.RadioactiveVial,
            MiscItemId.ReaperPepper,
            MiscItemId.SecretGiftForJuliette,
            MiscItemId.SealsTreatBag,
            MiscItemId.SolarPanel,
            MiscItemId.SoulflowEngine,
            MiscItemId.StewTheFish,
            MiscItemId.StonePlatform,
            MiscItemId.TeleporterPill,
            MiscItemId.TheArtOfPeace,
            MiscItemId.WeatherNode,
            MiscItemId.WispUpgradeStoneEpic,
            MiscItemId.WispUpgradeStoneLegendary,
            MiscItemId.PortalToTheCastle,
            MiscItemId.PortalToTheDarkAuction,
            MiscItemId.PortalToTheCrypts,
            MiscItemId.PortalToTheMuseum,
            MiscItemId.PortalToTheBarn,
            MiscItemId.PortalToMushroomIsland,
            MiscItemId.PortalToTheTrappersDen,
            MiscItemId.PortalToTheForge,
            MiscItemId.PortalToTheCrystalHollows,
            MiscItemId.PortalToTheTopOfTheNest,
            MiscItemId.PortalToArachnesSanctuary,
            MiscItemId.PortalToTheDragonsNest,
            MiscItemId.PortalToTheVoidSepulture,
            MiscItemId.PortalToTheWasteland,
            MiscItemId.PortalToDragontail,
            MiscItemId.PortalToScarleton,
            MiscItemId.PortalToTheSmolderingTomb,
            MiscItemId.PortalToTheWizardTower,
            MiscItemId.PortalToTheDwarvenBaseCamp,
            MiscItemId.PortalToTheRift,
            KnownPetItem.AllSkillsExpSuperBoost,
            KnownPetItem.BiggerTeeth,
            KnownPetItem.GoldClaws,
            KnownPetItem.HardenedScalesCommon,
            KnownPetItem.HardenedScalesUncommon,
            KnownPetItem.SharpenedClawsCommon,
            KnownPetItem.SerratedClaws,
            KnownPetItem.Bubblegum,
            KnownPetItem.TierBoost,
            KnownPetItem.FourEyedFish,
            MinionItemId.AcaciaMinion3,
            MinionItemId.AcaciaMinion5,
            MinionItemId.AcaciaMinion7,
            MinionItemId.BirchMinion3,
            MinionItemId.BlazeMinion3,
            MinionItemId.BlazeMinion4,
            MinionItemId.CactusMinion2,
            MinionItemId.CactusMinion5,
            MinionItemId.CarrotMinion2,
            MinionItemId.CarrotMinion6,
            MinionItemId.CarrotMinion10,
            MinionItemId.CaveSpiderMinion2,
            MinionItemId.CaveSpiderMinion3,
            MinionItemId.ChickenMinion6,
            MinionItemId.ChickenMinion7,
            MinionItemId.ClayMinion2,
            MinionItemId.ClayMinion3,
            MinionItemId.ClayMinion4,
            MinionItemId.CocoaBeansMinion6,
            MinionItemId.CowMinion6,
            MinionItemId.CreeperMinion2,
            MinionItemId.CreeperMinion3,
            MinionItemId.DarkOakMinion3,
            MinionItemId.EmeraldMinion2,
            MinionItemId.EndStoneMinion1,
            MinionItemId.EndStoneMinion2,
            MinionItemId.EndStoneMinion3,
            MinionItemId.EndStoneMinion7,
            MinionItemId.EndermanMinion9,
            MinionItemId.FlowerMinion2,
            MinionItemId.FlowerMinion4,
            MinionItemId.FlowerMinion5,
            MinionItemId.FlowerMinion6,
            MinionItemId.FlowerMinion7,
            MinionItemId.FlowerMinion8,
            MinionItemId.FlowerMinion9,
            MinionItemId.FlowerMinion10,
            MinionItemId.GhastMinion1,
            MinionItemId.GhastMinion4,
            MinionItemId.GhastMinion5,
            MinionItemId.GlowstoneMinion2,
            MinionItemId.GlowstoneMinion3,
            MinionItemId.GlowstoneMinion4,
            MinionItemId.GlowstoneMinion5,
            MinionItemId.GlowstoneMinion7,
            MinionItemId.GravelMinion1,
            MinionItemId.GravelMinion2,
            MinionItemId.HardStoneMinion3,
            MinionItemId.HardStoneMinion7,
            MinionItemId.HardStoneMinion10,
            MinionItemId.IceMinion2,
            MinionItemId.IceMinion3,
            MinionItemId.IceMinion6,
            MinionItemId.InfernoMinion4,
            MinionItemId.InfernoMinion7,
            MinionItemId.InfernoMinion9,
            MinionItemId.InfernoMinion10,
            MinionItemId.IronMinion2,
            MinionItemId.MagmaCubeMinion2,
            MinionItemId.MagmaCubeMinion4,
            MinionItemId.MelonMinion6,
            MinionItemId.MushroomMinion3,
            MinionItemId.MyceliumMinion6,
            MinionItemId.MyceliumMinion11,
            MinionItemId.NetherWartMinion2,
            MinionItemId.NetherWartMinion6,
            MinionItemId.OakMinion2,
            MinionItemId.ObsidianMinion5,
            MinionItemId.PigMinion2,
            MinionItemId.PotatoMinion2,
            MinionItemId.PumpkinMinion2,
            MinionItemId.PumpkinMinion5,
            MinionItemId.QuartzMinion1,
            MinionItemId.RabbitMinion3,
            MinionItemId.RedSandMinion4,
            MinionItemId.RedSandMinion9,
            MinionItemId.RedstoneMinion2,
            MinionItemId.RevenantMinion2,
            MinionItemId.RevenantMinion11,
            MinionItemId.SandMinion2,
            MinionItemId.SandMinion3,
            MinionItemId.SheepMinion2,
            MinionItemId.SkeletonMinion2,
            MinionItemId.SlimeMinion2,
            MinionItemId.SnowMinion4,
            MinionItemId.SnowMinion6,
            MinionItemId.SpruceMinion5,
            MinionItemId.SugarCaneMinion8,
            MinionItemId.TarantulaMinion8,
            MinionItemId.TarantulaMinion10,
            MinionItemId.VampireMinion2,
            MinionItemId.VampireMinion3,
            MinionItemId.VampireMinion8,
            MinionItemId.VampireMinion9,
            MinionItemId.VoidlingMinion6,
            MinionItemId.VoidlingMinion10,
            MinionItemId.ZombieMinion1,
            MinionItemId.InfernoFuelGlowstoneDust,
            MinionItemId.InfernoFuelNetherWart,
            MinionItemId.InfernoFuelBlazeRod,
            MinionItemId.InfernoHeavyMagmaCream,
            MinionItemId.InfernoHeavyGlowstoneDust,
            MinionItemId.InfernoHeavyNetherWart,
            MinionItemId.InfernoHeavyBlazeRod,
            MinionItemId.InfernoHeavyCrudeGabagool,
            MinionItemId.InfernoHypergolicMagmaCream,
            MinionItemId.InfernoHypergolicGlowstoneDust,
            MinionItemId.InfernoHypergolicNetherWart,
            MinionItemId.InfernoHypergolicBlazeRod,
            CosmeticItemId.Bookcase,
            CosmeticItemId.CoconutDrink,
            CosmeticItemId.EggPaintingStation,
            CosmeticItemId.ExtraLargeNutcracker,
            CosmeticItemId.Fireplace,
            KnownPetSkinId.HeonzoDoggoWolfSkin,
            CosmeticItemId.MediumShelves,
            CosmeticItemId.TenthAnniversaryPodiumBestMemeRunnerUp,
            CosmeticItemId.TenthAnniversaryPodiumBestMemeSecond,
            CosmeticItemId.TenthAnniversaryPodiumBestMemeThird,
            CosmeticItemId.TenthAnniversaryPodiumFanArtFirst,
            CosmeticItemId.TenthAnniversaryPodiumFanArtRunnerUp,
            CosmeticItemId.TenthAnniversaryPodiumFanArtSecond,
            CosmeticItemId.TenthAnniversaryPodiumFanArtThird,
            CosmeticItemId.TenthAnniversaryPodiumFavoriteMemoryFirst,
            CosmeticItemId.TenthAnniversaryPodiumFavoriteMemoryRunnerUp,
            CosmeticItemId.TenthAnniversaryPodiumFavoriteMemorySecond,
            CosmeticItemId.TenthAnniversaryPodiumFavoriteMemoryThird,
            CosmeticItemId.TenthAnniversaryPodiumNoteBlockFirst,
            CosmeticItemId.TenthAnniversaryPodiumNoteBlockRunnerUp,
            CosmeticItemId.TenthAnniversaryPodiumNoteBlockSecond,
            CosmeticItemId.TenthAnniversaryPodiumNoteBlockThird,
            CosmeticItemId.Totem,
            CosmeticItemId.WeaponRackPlus,
            CosmeticItemId.WishingWell,
            GemstoneItemId.RoughOpalGemstone,
            GemstoneItemId.FlawedOpalGemstone,
            GemstoneItemId.FineOpalGemstone,
            GemstoneItemId.RoughAquamarineGemstone,
            GemstoneItemId.FlawedAquamarineGemstone,
            GemstoneItemId.FlawedOnyxGemstone,
            ArmorItemId.PerfectChestplateTier2,
            ArmorItemId.PerfectChestplateTier3,
            ArmorItemId.PerfectHelmetTier4,
            ArmorItemId.PerfectLeggingsTier4,
            ArmorItemId.PerfectChestplateTier5,
            ArmorItemId.PerfectLeggingsTier5,
            ArmorItemId.PerfectBootsTier5,
            ArmorItemId.PerfectChestplateTier6,
            ArmorItemId.PerfectLeggingsTier6,
            ArmorItemId.PerfectHelmetTier7,
            ArmorItemId.PerfectBootsTier7,
            ArmorItemId.PerfectHelmetTier8,
            ArmorItemId.PerfectChestplateTier8,
            ArmorItemId.PerfectLeggingsTier8,
            ArmorItemId.PerfectBootsTier8,
            ArmorItemId.PerfectHelmetTier9,
            ArmorItemId.PerfectChestplateTier9,
            ArmorItemId.PerfectLeggingsTier9,
            ArmorItemId.PerfectBootsTier9,
            ArmorItemId.PerfectHelmetTier10,
            ArmorItemId.PerfectLeggingsTier10,
            ArmorItemId.PerfectBootsTier10,
            ArmorItemId.PerfectHelmetTier11,
            ArmorItemId.PerfectChestplateTier11,
            ArmorItemId.PerfectLeggingsTier11,
            ArmorItemId.PerfectBootsTier11,
            MiscItemId.EnchantedBookBundleCounterStrike,
            MiscItemId.PortableWoolWeaver,
            VanillaItemId.ClayBrick,
            WeaponItemId.Cutlass,
            KnownDyeId.BrickRedDye,
            KnownDyeId.ByzantiumDye,
            KnownDyeId.CeladonDye,
            KnownDyeId.EmeraldDye,
            KnownDyeId.FlameDye,
            KnownDyeId.FossilDye,
            KnownDyeId.JadeDye,
            KnownDyeId.MidnightDye,
            KnownDyeId.PeriwinkleDye,
            MiscItemId.TravelScrollToDarkAuction,
            MiscItemId.TravelScrollToMushroomIsland,
            MiscItemId.TravelScrollToTheGoldMine,
            MiscItemId.TravelScrollToTheCrystalHollows,
            MiscItemId.TravelScrollToArachnesSanctuary,
            MiscItemId.TravelScrollToTheSmolderingTomb,
            MiscItemId.TravelScrollToTheDwarvenBaseCamp,
            KnownPetSkinId.BullheadMegalodon,
            CosmeticItemId.HamBarnSkin,
            CosmeticItemId.CountsManorBarnSkin,
            KnownPetSkinId.BrownSheepSkin,
            KnownPetSkinId.AquaSheepSkin,
            DisplayItemId.Thunderstorm,
            DisplayItemId.FallenStarChestplate,
            DisplayItemId.FallenStarLeggings,
            DisplayItemId.FallenStarBoots,
            DisplayItemId.CryptSkullKey,
            DisplayItemId.GoldenKey,
            DisplayItemId.TheWatchersHead,
            DisplayItemId.PopUpWallAbility,
            DisplayItemId.AmberCrystal,
            VanillaItemId.ArmorStand,
            VanillaItemId.BookAndQuill,
            VanillaItemId.FireworkStar,
            VanillaItemId.VanillaNetherStar,
            VanillaItemId.WitherSkeletonSkull,
            VanillaItemId.ZombieSkull,
            BuggedItemId.NullMap3,
            VanillaItemId.SpawnEgg,
            AccessoryItemId.JunkTalisman,
            CosmeticItemId.BunnyCabinet,
            CosmeticItemId.BunnyTV,
            MiscItemId.BronzeShipEngine,
            MiscItemId.BronzeShipHelm,
            MiscItemId.BronzeShipHull,
            MiscItemId.OctopusTendril,
            MiscItemId.OldLeatherBoot,
            MiscItemId.RustyCoin,
            MiscItemId.SeveredPincer,
            MiscItemId.SingedPowder,
            MiscItemId.TravelScrollToTheBayou,
            KnownPetItem.BurntTexts,
            KnownPetItem.ScuttlerShell,
            MiscItemId.BrokenRadar,
            KnownRodPartId.ChumSinker,
            KnownRodPartId.FestiveSinker,
            KnownRodPartId.PrismarineSinker,
            KnownRodPartId.TitanLine,
            MiscItemId.TitanoboaShed,
            MiscItemId.BayouWaterOrb,
            MiscItemId.HotspotWaterOrb,
            CosmeticItemId.ButterflyBarnSkin,
            CosmeticItemId.FlowerPotBarnSkin,
            MiscItemId.AlligatorSkin,
            MiscItemId.BlueRing,
            MiscItemId.ChainOfTheEndTimes,
            MiscItemId.GoldBottleCap,
            MiscItemId.PortalToTheBackwaterBayou,
            KnownPetSkinId.MyceliyumBurgerMooshroomCowSkin,
            KnownPetSkinId.HollowRockSkin,
            AccessoryItemId.EmperorRing,
            AccessoryItemId.MediumFishBowl,
            AccessoryItemId.MoongladeTalisman,
            AccessoryItemId.PressureRing,
            AccessoryItemId.PressureTalisman,
            AccessoryItemId.RespirationRing,
            AccessoryItemId.RespirationTalisman,
            AccessoryItemId.SmallFishBowl,
            AccessoryItemId.SoulCampfireTalisman10,
            AccessoryItemId.SoulCampfireTalisman11,
            AccessoryItemId.SoulCampfireTalisman12,
            AccessoryItemId.SoulCampfireTalisman13,
            AccessoryItemId.SoulCampfireTalisman14,
            AccessoryItemId.SoulCampfireTalisman15,
            AccessoryItemId.SoulCampfireTalisman16,
            AccessoryItemId.SoulCampfireTalisman17,
            AccessoryItemId.SoulCampfireTalisman18,
            AccessoryItemId.SoulCampfireTalisman19,
            AccessoryItemId.SoulCampfireTalisman2,
            AccessoryItemId.SoulCampfireTalisman21,
            AccessoryItemId.SoulCampfireTalisman22,
            AccessoryItemId.SoulCampfireTalisman25,
            AccessoryItemId.SoulCampfireTalisman26,
            AccessoryItemId.SoulCampfireTalisman27,
            AccessoryItemId.SoulCampfireTalisman28,
            AccessoryItemId.SoulCampfireTalisman4,
            AccessoryItemId.SoulCampfireTalisman5,
            AccessoryItemId.SoulCampfireTalisman6,
            AccessoryItemId.SoulCampfireTalisman7,
            AccessoryItemId.SoulCampfireTalisman8,
            AccessoryItemId.SoulCampfireTalisman9,
            ArmorItemId.CanopyChestplate,
            ConsumableItemId.WoodenBait,
            CosmeticItemId.BeachsideResortBarnSkin,
            CosmeticItemId.LovelyPicnicBarnSkin,
            CosmeticItemId.PatioBench,
            CosmeticItemId.PatioFirePit,
            CosmeticItemId.PatioSideTable,
            CosmeticItemId.PatioSofa,
            CosmeticItemId.PatioStool,
            CosmeticItemId.PinaCooladaBarnSkin,
            CosmeticItemId.SixthAnniversaryBarnSkin,
            DeployableItemId.MediumPocketBlackHole,
            KnownPetItem.GiantFrogTreat,
            KnownPetItem.LargeFrogTreat,
            KnownPetItem.MediumFrogTreat,
            KnownPetItem.SmallFrogTreat,
            MiscItemId.BerryTheFish,
            MiscItemId.BubblesOfAir,
            MiscItemId.Candycomb,
            MiscItemId.CritterBall,
            MiscItemId.EnchantedTenderWood,
            MiscItemId.EnchantedVinesap,
            MiscItemId.ExaltedLushlilacBonbon,
            MiscItemId.FightingBooster,
            MiscItemId.Figstone,
            MiscItemId.FishTheFish,
            MiscItemId.Flexbone,
            MiscItemId.Foraging2TravelScroll,
            MiscItemId.ForagingFortuneBooster,
            MiscItemId.HarpoonLauncher,
            ConsumableItemId.HuntingToolkit,
            MiscItemId.LargeScaffolding,
            MiscItemId.LuckBooster,
            MiscItemId.Lushlilac,
            MiscItemId.LushlilacBonbon,
            MiscItemId.MediumScaffolding,
            MiscItemId.MurkwaterLochPortal,
            MiscItemId.MurkwaterTravelScroll,
            MiscItemId.Oceandy,
            MiscItemId.PrimeLushlilacBonbon,
            MiscItemId.RainbowFeather,
            MiscItemId.SeaLumies,
            MiscItemId.Shiniest,
            MiscItemId.Syphoner,
            MiscItemId.TinyScaffolding,
            MiscItemId.WetBook,
            MiscItemId.WetWater,
            MiscItemId.WildBerry,
            ReforgeStoneId.MangroveGem,
            ReforgeStoneId.MoongladeJewel,
            ToolItemId.ApexPraedator,
            ToolItemId.CursusFerae,
            ToolItemId.DecentAxe,
            ToolItemId.FullTreeAxe,
            ToolItemId.RetiaForta,
            ToolItemId.RetiaMeliora,
            ToolItemId.RetiaRobusta,
            ToolItemId.RetiaSuprema,
            ToolItemId.SweepAxe,
            ToolItemId.TurboFishingNet,
            ToolItemId.VenatorGenesis,
            WeaponItemId.Tormentor,
            KnownPetItem.HephaestusRelic,
            KnownPetItem.HephaestusRemedies,
            KnownPetItem.LotusCrown,
            KnownRodPartId.TrophyLine,
            KnownPetItem.UnalloyedSpeed,
            KnownPetSkinId.IceFairySubzeroWispSkin,
            MiscItemId.HelixLog,
            MiscItemId.RarefinderGardenChip,
            KnownPetSkinId.BabyJadeDragonSkin,
            KnownPetSkinId.BurningHedgehogSkin,
            KnownPetSkinId.ChickPinkChickenSkin,
            KnownPetSkinId.PetalRoseDragonSkin,
            ConsumableItemId.BowlOfFreshAir,
            ConsumableItemId.BoxOfFishingBaitBasic,
            ConsumableItemId.BoxOfFishingBaitCarrot,
            ConsumableItemId.BoxOfFishingBaitCommon,
            ConsumableItemId.BoxOfFishingBaitEpic,
            ConsumableItemId.BoxOfFishingBaitFish,
            ConsumableItemId.BoxOfFishingBaitIce,
            CosmeticItemId.BalloonCart,
            CosmeticItemId.BlackCatPlushie,
            MinionItemId.AcaciaMinion12,
            MinionItemId.BirchMinion12,
            MiscItemId.AccessoryEnrichment,
            MiscItemId.Aggourdian,
            MiscItemId.AllInAloeFragment,
            MiscItemId.AnomalyDetector,
            MiscItemId.BagOfSeeds,
            MiscItemId.Botroot,
            MixinItemId.BlendedFishMixin,
            MixinItemId.BlizzardBottle,
            VanillaItemId.Barrier,
            ConsumableItemId.BoxOfFishingBaitLegendary,
            ConsumableItemId.BoxOfFishingBaitMythic,
            ConsumableItemId.BoxOfFishingBaitRare,
            ConsumableItemId.BoxOfFishingBaitSpooky,
            ConsumableItemId.BoxOfFishingBaitUncommon,
            ConsumableItemId.BoxOfFishingBaitWhale,
            CosmeticItemId.BunnyPlush,
            CosmeticItemId.CarrotBed,
            CosmeticItemId.CarrotBedsideTable,
            CosmeticItemId.CarrotBench,
            CosmeticItemId.CarrotTable,
            MiscItemId.BreadBowl,
            MiscItemId.BrittlePowder,
            MiscItemId.BuzzybeesFantabulousDiscoDestination,
            MiscItemId.CactusFlower,
            MiscItemId.CagedWisp,
            MiscItemId.CaneKnot,
            MiscItemId.CarrotZest,
            MiscItemId.EmptyCarrotColoredVinylSet,
            MiscItemId.FrogspawnBucket,
            CollectionItemId.CompactedMoonflower,
            CollectionItemId.CompactedSunflower,
            CollectionItemId.CompactedWildRose,
            CollectionItemId.CondensedLilyPad,
            MinionItemId.CodGenerator1,
            MinionItemId.CodGenerator10,
            MinionItemId.CodGenerator11,
            MinionItemId.CodGenerator2,
            MinionItemId.CodGenerator3,
            MinionItemId.CodGenerator4,
            MinionItemId.CodGenerator5,
            MinionItemId.CodGenerator6,
            MinionItemId.CodGenerator7,
            MinionItemId.CodGenerator8,
            MinionItemId.CodGenerator9,
            MiscItemId.CocoaNet,
            MiscItemId.CommemorativeMasonJar,
            MiscItemId.ConsolePanel,
            MixinItemId.CelestialMasonJar,
            VanillaItemId.BlockOfCopper,
            MinionItemId.CopperGenerator1,
            MinionItemId.CopperGenerator2,
            MinionItemId.CopperGenerator3,
            MinionItemId.CopperGenerator4,
            MinionItemId.CopperGenerator5,
            MinionItemId.CopperGenerator6,
            MinionItemId.CopperGenerator7,
            MinionItemId.CopperGenerator8,
            MinionItemId.CopperGenerator9,
            MinionItemId.CopperGenerator10,
            MinionItemId.CopperGenerator11,
            MinionItemId.DarkOakMinion12,
            MiscItemId.Cornucopia,
            MiscItemId.CornucopiaCrystal,
            MiscItemId.CrunchyBug,
            MiscItemId.CrystalizedMoonlight,
            MiscItemId.Dayswitch,
            MiscItemId.DeadPlant,
            VanillaItemId.CopperIngot,
            VanillaItemId.CopperOre,
            CollectionItemId.EnchantedCookedPufferfish,
            CollectionItemId.EnchantedCookedRabbit,
            CollectionItemId.EnchantedCookedTropicalFish,
            CollectionItemId.EnchantedCopperBlock,
            CollectionItemId.EnchantedCopperIngot,
            CollectionItemId.EnchantedGlass,
            CollectionItemId.EnchantedHelixLog,
            CollectionItemId.EnchantedHoneycombBlock,
            CollectionItemId.EnchantedInkPuddle,
            CollectionItemId.EnchantedMoonflower,
            CollectionItemId.EnchantedRubyVeilshroom,
            ConsumableItemId.DivineGift,
            ConsumableItemId.DragonEggInABox,
            CosmeticItemId.Dollhouse,
            MiscItemId.Deepfries,
            MiscItemId.DesignerCoffeeBeans,
            MiscItemId.DirtyFingernails,
            MiscItemId.DistantEcho,
            MiscItemId.EnchantedBookBundleIceCold,
            MiscItemId.EnchantedBookBundlePower,
            CollectionItemId.EnchantedSunflower,
            CollectionItemId.EnchantedWildRose,
            ConsumableItemId.FarmingToolkit,
            ConsumableItemId.FesteringMaggot,
            ConsumableItemId.FilledRosewaterFlask,
            ConsumableItemId.FinnsFocaccia,
            CosmeticItemId.EpochCakeExpired,
            CosmeticItemId.EpochCakeHephaestus,
            CosmeticItemId.EpochCakeSevenSeas,
            MiscItemId.EnchantedTurboGourd,
            MiscItemId.EndstoneIdol,
            MiscItemId.EtherealVine,
            MiscItemId.EverRegeneratingHeart,
            MiscItemId.FactionRabbit,
            MiscItemId.Feastfungus,
            MiscItemId.FireInABottle,
            MiscItemId.FlavorPackedFish,
            MiscItemId.FloralGelatin,
            MiscItemId.ForestsFavor,
            MiscItemId.FragrancedBrownMushroomPaste,
            MiscItemId.Frogcoin,
            MiscItemId.FrogLegs,
            MiscItemId.FrozenScute,
            MiscItemId.FunnyBone,
            MiscItemId.GelatinousGloop,
            MiscItemId.GiantAndesiteChunk,
            MiscItemId.GiantCopperEngine,
            MiscItemId.GiantHoneyDipper,
            MiscItemId.GiantIronEngine,
            MiscItemId.GiantPigEar,
            MiscItemId.AcaciaMinionXIIUpgradeStone,
            MiscItemId.BirchMinionXIIUpgradeStone,
            MiscItemId.DarkOakMinionXIIUpgradeStone,
            MiscItemId.JungleMinionXIIUpgradeStone,
            MiscItemId.LilyPadMinionXIIUpgradeStone,
            MiscItemId.OakMinionXIIUpgradeStone,
            MiscItemId.RevenantMinionXIIUpgradeStone,
            MiscItemId.SpruceMinionXIIUpgradeStone,
            MiscItemId.SvenMinionXIIUpgradeStone,
            MiscItemId.TarantulaMinionXIIUpgradeStone,
            ConsumableItemId.HephaestusLuckyDip,
            CosmeticItemId.GiantTeddyBear,
            CosmeticItemId.HolidayFireplace,
            CosmeticItemId.Hopscotch,
            MiscItemId.GiantSealPlushie,
            MiscItemId.GiantWitchCauldron,
            MiscItemId.GlaciatedBrains,
            MiscItemId.GlisteningScale,
            MiscItemId.GorfTheFish,
            MiscItemId.GreenhouseBlueprint,
            MiscItemId.Helianthus,
            MiscItemId.HephaestusAnvil,
            MiscItemId.HydraHeart,
            MiscItemId.InfernoFragment,
            MiscItemId.InfestedDJSet,
            MiscItemId.InkSplat,
            MiscItemId.JacobsParticipationMedal,
            MiscItemId.Jawbreaker,
            MiscItemId.MythicGriffinUpgradeStone,
            MixinItemId.HotspotTonicMixin,
            CosmeticItemId.LemonadeStand,
            MinionItemId.JungleMinion12,
            MinionItemId.LilyPadMinion1,
            MinionItemId.LilyPadMinion2,
            MinionItemId.LilyPadMinion10,
            MinionItemId.LilyPadMinion11,
            MinionItemId.LilyPadMinion12,
            MiscItemId.Jelly,
            MiscItemId.JuicyNozzle,
            MiscItemId.KuudraTentacle,
            MiscItemId.LapisLegacyDisc,
            MiscItemId.LargeAndesiteChunk,
            MiscItemId.LargeCopperEngine,
            MiscItemId.LargeHoneyDipper,
            MiscItemId.LargeIronEngine,
            MiscItemId.LargePigEar,
            MiscItemId.LargeSealPlushie,
            MiscItemId.LargeWitchCauldron,
            MiscItemId.LazulianBrain,
            MiscItemId.LeechSucker,
            CollectionItemId.DiamondLotus,
            CollectionItemId.GoldLotus,
            CollectionItemId.Lotus,
            CollectionItemId.SilverLotus,
            ConsumableItemId.LiquidTuning,
            ConsumableItemId.MagmaUrchinBundle,
            MinionItemId.LilyPadMinion3,
            MinionItemId.LilyPadMinion4,
            MinionItemId.LilyPadMinion5,
            MinionItemId.LilyPadMinion6,
            MinionItemId.LilyPadMinion7,
            MinionItemId.LilyPadMinion8,
            MinionItemId.LilyPadMinion9,
            MiscItemId.LimeGem,
            MiscItemId.LittlefootFluff,
            MiscItemId.LotusWaterOrb,
            MiscItemId.LushLilyPad,
            MiscItemId.MantiCore,
            MiscItemId.MediumAndesiteChunk,
            KnownPetItem.MagicForPetsInAHurry,
            ConsumableItemId.MoundOfSeagrass,
            ConsumableItemId.NothingInABottle,
            CosmeticItemId.MiniatureGreenhouseSkin,
            CosmeticItemId.PenguinBed,
            MinionItemId.OakMinion12,
            MiscItemId.MediumCopperEngine,
            MiscItemId.MediumHoneyDipper,
            MiscItemId.MediumIronEngine,
            MiscItemId.MediumPigEar,
            MiscItemId.MediumSealPlushie,
            MiscItemId.MediumWitchCauldron,
            MiscItemId.MelonJuice,
            MiscItemId.MiriaPrize,
            MiscItemId.MythTheFish,
            MiscItemId.NatureSpirit,
            MiscItemId.NeverMeltIce,
            MiscItemId.Nightswitch,
            MiscItemId.NotVeryMoldyBread,
            MiscItemId.OrangeGem,
            MixinItemId.MelonJuiceMixin,
            ConsumableItemId.PetSizedCupcake,
            ConsumableItemId.PoignantCarrotBait,
            CosmeticItemId.PenguinChair,
            CosmeticItemId.PenguinCoffeeTable,
            CosmeticItemId.PenguinDresser,
            CosmeticItemId.PenguinPlushie,
            MinionItemId.PufferfishMinion1,
            MinionItemId.PufferfishMinion2,
            MinionItemId.PufferfishMinion10,
            MinionItemId.PufferfishMinion11,
            MinionItemId.PufferfishMinion12,
            MiscItemId.PixieDust,
            MiscItemId.PocketSizedIgloo,
            MiscItemId.PointyEye,
            MiscItemId.PottedCactus,
            MiscItemId.PricklyCreeper,
            MiscItemId.PricklyKiss,
            MiscItemId.PrimordialEye,
            MiscItemId.PrinceCrownJewel,
            MixinItemId.PigBrainMixin,
            ConsumableItemId.RefractivePaintPalette,
            ConsumableItemId.RngJuice,
            CosmeticItemId.ReadingNook,
            CosmeticItemId.RockingReindeer,
            MinionItemId.PufferfishMinion3,
            MinionItemId.PufferfishMinion4,
            MinionItemId.PufferfishMinion5,
            MinionItemId.PufferfishMinion6,
            MinionItemId.PufferfishMinion7,
            MinionItemId.PufferfishMinion8,
            MinionItemId.PufferfishMinion9,
            MiscItemId.PurpleGem,
            MiscItemId.QuestCookie,
            MiscItemId.ReinforcedNetting,
            MiscItemId.RevenantFragment,
            MiscItemId.ReverseReforgeStoneCore,
            MiscItemId.RibbitTheFish,
            VanillaItemId.RawCopper,
            VanillaItemId.RawGold,
            VanillaItemId.RawIron,
            CollectionItemId.RubyVeilshroom,
            ConsumableItemId.RosewaterFlask,
            CosmeticItemId.SalemFireplace,
            CosmeticItemId.SalemLargeSofa,
            CosmeticItemId.SalemSmallSofa,
            MinionItemId.SalmonGenerator1,
            MinionItemId.SalmonGenerator2,
            MinionItemId.SalmonGenerator3,
            MinionItemId.SalmonGenerator4,
            MinionItemId.SalmonGenerator5,
            MinionItemId.SalmonGenerator6,
            MinionItemId.SalmonGenerator7,
            MinionItemId.SalmonGenerator8,
            MinionItemId.SalmonGenerator9,
            MinionItemId.SalmonGenerator10,
            MinionItemId.SalmonGenerator12,
            MiscItemId.RottedLeaf,
            MiscItemId.RoyalJelly,
            MiscItemId.SaltedSunflowerSeeds,
            MixinItemId.ScathaInABottle,
            ConsumableItemId.SkeletonKeychain,
            CosmeticItemId.SparklingPodium,
            MiscItemId.ScottsContactBakedInBread,
            MiscItemId.SeaBrine,
            MiscItemId.SearedEscargot,
            MiscItemId.SeveredHand,
            MiscItemId.ShieldDust,
            MiscItemId.ShiningCoin,
            MiscItemId.SlayerPromotion,
            MiscItemId.SmallAndesiteChunk,
            MiscItemId.SmallCopperEngine,
            MiscItemId.SmallHoneyDipper,
            MiscItemId.SmallIronEngine,
            MiscItemId.SmallPigEar,
            MiscItemId.SmallSealPlushie,
            MiscItemId.SmallWitchCauldron,
            MiscItemId.SmolderingEmbers,
            MiscItemId.SoggySkull,
            MiscItemId.SoothingIncense,
            MiscItemId.SoulOfTheOmega,
            CosmeticItemId.Sprinkler,
            MinionItemId.SpongeGenerator1,
            MinionItemId.SpongeGenerator2,
            MinionItemId.SpongeGenerator3,
            MinionItemId.SpongeGenerator4,
            MinionItemId.SpongeGenerator5,
            MinionItemId.SpongeGenerator6,
            MinionItemId.SpongeGenerator7,
            MinionItemId.SpongeGenerator8,
            MinionItemId.SpongeGenerator9,
            MinionItemId.SpongeGenerator10,
            MinionItemId.SpongeGenerator12,
            MinionItemId.SpruceMinion12,
            MinionItemId.SquidMinion1,
            MinionItemId.SquidMinion2,
            MinionItemId.SquidMinion10,
            MinionItemId.SquidMinion11,
            MinionItemId.SquidMinion12,
            MiscItemId.SpellSoot,
            MiscItemId.SpiderEgg,
            MinionItemId.SquidMinion3,
            MinionItemId.SquidMinion4,
            MinionItemId.SquidMinion5,
            MinionItemId.SquidMinion6,
            MinionItemId.SquidMinion7,
            MinionItemId.SquidMinion8,
            MinionItemId.SquidMinion9,
            MinionItemId.SunflowerGenerator1,
            MinionItemId.SunflowerGenerator2,
            MinionItemId.SunflowerGenerator3,
            MinionItemId.SunflowerGenerator4,
            MinionItemId.SunflowerGenerator5,
            MinionItemId.SunflowerGenerator6,
            MinionItemId.SunflowerGenerator7,
            MinionItemId.SunflowerGenerator8,
            MinionItemId.SunflowerGenerator10,
            MinionItemId.SunflowerGenerator11,
            MiscItemId.StrongWolfCatalyst,
            MiscItemId.SublimeSilk,
            MiscItemId.Sundial,
            MinionItemId.SunflowerGenerator9,
            MinionItemId.SvenMinion1,
            MinionItemId.SvenMinion2,
            MinionItemId.SvenMinion3,
            MinionItemId.SvenMinion4,
            MinionItemId.SvenMinion5,
            MinionItemId.SvenMinion6,
            MinionItemId.SvenMinion7,
            MinionItemId.SvenMinion8,
            MinionItemId.SvenMinion9,
            MinionItemId.SvenMinion10,
            MinionItemId.SvenMinion11,
            MinionItemId.SvenMinion12,
            MinionItemId.TarantulaMinion12,
            MiscItemId.SvenFragment,
            MiscItemId.TarantulaCatalyst,
            MiscItemId.TarantulaFragment,
            MiscItemId.SuperJacobSystem,
            MiscItemId.SuperScorcher,
            MiscItemId.SuperScrubber,
            CosmeticItemId.ToyBox,
            CosmeticItemId.TurtleSandbox,
            MinionItemId.TropicalFishGenerator1,
            MinionItemId.TropicalFishGenerator2,
            MinionItemId.TropicalFishGenerator3,
            MinionItemId.TropicalFishGenerator4,
            MinionItemId.TropicalFishGenerator6,
            MinionItemId.TropicalFishGenerator7,
            MinionItemId.TropicalFishGenerator8,
            MinionItemId.TropicalFishGenerator9,
            MinionItemId.TropicalFishGenerator10,
            MinionItemId.TropicalFishGenerator11,
            MinionItemId.TropicalFishGenerator12,
            MiscItemId.TurboGourd,
            MiscItemId.UnfinishedBusiness,
            MiscItemId.UnluckyDoubloon,
            MiscItemId.TedsContactBakedInBread,
            MiscItemId.ThornyVines,
            MiscItemId.TradeToken,
            MiscItemId.TrunkPolish,
            ConsumableItemId.VeryMoldyBread,
            CosmeticItemId.VampireBed,
            CosmeticItemId.VampireCandelabra,
            CosmeticItemId.VampireSofa,
            CosmeticItemId.VampireTable,
            CosmeticItemId.VampireThrone,
            CosmeticItemId.WitchsBelongings,
            MiscItemId.FireflyInTheHoleVinyl,
            MiscItemId.ImagineDragonfliesVinyl,
            MiscItemId.PrayForMeVinyl,
            MiscItemId.VerminPestTrap,
            MiscItemId.VialOfSpringWater,
            MiscItemId.VibrantCoral,
            MiscItemId.VoidOoze,
            MiscItemId.VoidgloomFragment,
            MiscItemId.WalkerScute,
            MiscItemId.WarmedFlakes,
            MiscItemId.WaterHyacinth,
            MiscItemId.WaterbourneLice,
            MiscItemId.WholesaleWheat,
            MiscItemId.WitherScrollInABottle,
            MiscItemId.Wriggleworm,
            MiscItemId.YogiBerry,
            AccessoryItemId.AccretionRing,
            AccessoryItemId.AnguishRing,
            AccessoryItemId.ApplicantStatement,
            AccessoryItemId.BaitTalisman,
            ConsumableItemId.BeeSaliva,
            CosmeticItemId.ApothejerryMinionSkin,
            CosmeticItemId.BananaMonkeyMinionSkin,
            ItemSackId.BeginnerForagingSack,
            MiscItemId.AllInAloe,
            MiscItemId.AquamasterX,
            MiscItemId.Ashwreath,
            DisplayItemId.AxePreview,
            KnownPetItem.BarrelOfRiches,
            ToolItemId.ArchaicSpade,
            WeaponItemId.BasicChickenAxe,
            WeaponItemId.BasicCowAxe,
            WeaponItemId.BasicMushroomCowAxe,
            WeaponItemId.BasicPigAxe,
            WeaponItemId.BasicRabbitAxe,
            WeaponItemId.BasicSheepAxe,
            AccessoryItemId.BioanalysisRing,
            ArmorItemId.ChallengerBoots,
            ArmorItemId.ChallengerChestplate,
            ArmorItemId.ChallengerHelmet,
            ArmorItemId.ChallengerLeggings,
            ConsumableItemId.BehemothPotOfHoneycomb,
            ConsumableItemId.BrainFood,
            CosmeticItemId.BotanicalGreenhouseSkin,
            EquipmentItemId.BloodInjector,
            EquipmentItemId.ChallengerBelt,
            EquipmentItemId.ChallengerBracelet,
            EquipmentItemId.ChallengerCloak,
            EquipmentItemId.ChallengerNecklace,
            ItemSackId.BeginnerHusbandrySack,
            MiscItemId.Blastberry,
            MiscItemId.BrineTonic,
            MiscItemId.Cheesebite,
            ReforgeStoneId.BladeOil,
            ReforgeStoneId.BloomingThorns,
            ToolItemId.CactusKnife2,
            AccessoryItemId.CopperRing,
            ArmorItemId.CopperBoots,
            ArmorItemId.CopperChestplate,
            ArmorItemId.CopperHelmet,
            ArmorItemId.CopperLeggings,
            ConsumableItemId.CommonBait,
            KnownPetItem.Contraband,
            KnownRodPartId.CodSinker,
            MiscItemId.Chloronite,
            MiscItemId.Chocoberry,
            MiscItemId.Choconut,
            MiscItemId.ChorusFruit,
            MiscItemId.Cindershade,
            MiscItemId.Coalroot,
            ToolItemId.CocoChopper2,
            ToolItemId.CopperAxe,
            ToolItemId.CopperHoe,
            ToolItemId.CopperPickaxe,
            ToolItemId.CopperSpade,
            WeaponItemId.CopperSword,
            AccessoryItemId.CopperTalisman,
            AccessoryItemId.EmeraldTalisman,
            AccessoryItemId.EthologistArtifact,
            AccessoryItemId.ExperienceRing,
            ArmorItemId.CrownOfAvariceCelebration,
            CosmeticItemId.CountryGreenhouseSkin,
            ItemSackId.DiamondTrophyFishingSack,
            MiscItemId.Creambloom,
            MiscItemId.CritterCapsule,
            MiscItemId.CropshotGardenChip,
            MiscItemId.Devourer,
            MiscItemId.DoNotEatShroom,
            MiscItemId.Duskbloom,
            MiscItemId.Dustgrain,
            MiscItemId.EvergreenGardenChip,
            KnownPetItem.EndlessBushel,
            PowerStoneId.DiamondFlesh,
            ReforgeStoneId.CrossguardPolish,
            ReforgeStoneId.DaedalusNotes,
            KnownRodPartId.EpicHook,
            AccessoryItemId.FishAffinityArtifact,
            AccessoryItemId.FishAffinityRelic,
            AccessoryItemId.FishAffinityRing,
            AccessoryItemId.FourLeafClover,
            AccessoryItemId.FreshlyBakedArtifact,
            AccessoryItemId.FreshlyBakedRelic,
            AccessoryItemId.FreshlyBakedRing,
            AccessoryItemId.FreshlyBakedTalisman,
            ArmorItemId.Froggles,
            ArmorItemId.FrogglesSilver,
            ConsumableItemId.FeastBurger,
            ConsumableItemId.FungalTipJar,
            CosmeticItemId.FastFoodBarnSkin,
            CosmeticItemId.FishyPenguinMinionSkin,
            MiscItemId.FightingBoosterUncommon,
            MiscItemId.Fleshtrap,
            MiscItemId.ForagingFortuneBoosterUncommon,
            MiscItemId.ForagingWisdomBoosterUncommon,
            KnownAbilityScrollId.FrogsSpiritScroll,
            ReforgeStoneId.ExtremelyMildAdhesive,
            AccessoryItemId.GratitudeRing,
            AccessoryItemId.GratitudeTalisman,
            CosmeticItemId.GingerbreadVillageBarnSkin,
            CosmeticItemId.GlacitePalaceGreenhouseSkin,
            CosmeticItemId.HarvestBarnSkin,
            CosmeticItemId.HarvestGreenhouseSkin,
            ItemSackId.GoldTrophyFishingSack,
            MiscItemId.GiantSlothClaw,
            MiscItemId.Glasscorn,
            MiscItemId.Gloomgourd,
            MiscItemId.GlowingMushroomCavePortal,
            MiscItemId.GlowingMushroomCaveTravelScroll,
            MiscItemId.Godseed,
            KnownPetItem.Grungle,
            KnownPetItem.GuardianSpiritStone,
            ReforgeStoneId.GeometricOddity,
            ReforgeStoneId.GordianKnot,
            ReforgeStoneId.Hashbrown,
            ToolItemId.FungiCutter2,
            ToolItemId.GiganticFishingNet,
            AccessoryItemId.HasteTalisman,
            AccessoryItemId.KuudrasKidney,
            AccessoryItemId.KuudrasLung,
            ArmorItemId.HighClassArchfiendHelmet,
            ConsumableItemId.IsopodHusk,
            CosmeticItemId.HeadlessMinionSkin,
            CosmeticItemId.IceKnightMinionSkin,
            CosmeticItemId.JellyGreenhouseSkin,
            CosmeticItemId.JerryNewYear26,
            DeployableItemId.LargePocketBlackHole,
            MiscItemId.HuntingWisdomBoosterCommon,
            MiscItemId.HuntingWisdomBoosterUncommon,
            MiscItemId.HydroCanTurbo2000,
            MiscItemId.HydroCanUltra3000,
            MiscItemId.HyperchargeGardenChip,
            KnownPetItem.HephaestusPlushie,
            KnownPetItem.HephaestusShelmet,
            KnownPetItem.HephaestusSouvenir,
            KnownPetItem.HephaestusUrn,
            ToolItemId.Icebreaker,
            AccessoryItemId.LumberjackRing,
            CosmeticItemId.MoonGreenhouseSkin,
            DeployableItemId.MithrilLantern,
            ItemSackId.MediumBaitSack,
            MiscItemId.LargeSlothClaw,
            MiscItemId.Lonelily,
            MiscItemId.LotusAtollPortal,
            MiscItemId.LotusAtollTravelScroll,
            MiscItemId.LuckBoosterUncommon,
            MiscItemId.MagicJellybean,
            MiscItemId.MasterfulCritterCapsule,
            MiscItemId.MechamindGardenChip,
            MiscItemId.MediumDolphinCharm,
            MiscItemId.MediumSlothClaw,
            KnownPetItem.MiningOffCamera,
            ReforgeStoneId.LivingAlloy,
            ReforgeStoneId.Marshroom,
            ReforgeStoneId.Moonstone,
            ReforgeStoneId.MorningDew,
            KnownRodPartId.LotusSinker,
            AccessoryItemId.PowderOfOne,
            ArmorItemId.PrimordialBoots,
            ArmorItemId.PrimordialChestplate,
            ArmorItemId.PrimordialLeggings,
            ConsumableItemId.MythicBait,
            ConsumableItemId.RareBait,
            CosmeticItemId.OrchardGreenhouseSkin,
            CosmeticItemId.PolarBearMinionSkin,
            MiscItemId.Noctilume,
            MiscItemId.OverdriveGardenChip,
            MiscItemId.Phantomleaf,
            MiscItemId.PlantBoyAdvance,
            MiscItemId.Puffercloud,
            MiscItemId.TravelScrollToSoulCave,
            MiscItemId.TravelScrollToSpiritCave,
            KnownPetItem.RedstoneRepulsor,
            ReforgeStoneId.OverpricedDrink,
            ReforgeStoneId.OxidizingSubstance,
            KnownRodPartId.RareHook,
            WeaponItemId.PoltergeistPitchfork,
            AccessoryItemId.SpikedRing,
            AccessoryItemId.SpikedTalisman,
            CosmeticItemId.RobotMinionSkin,
            CosmeticItemId.SafariBarnSkin,
            EquipmentItemId.SparklingAmulet,
            MiscItemId.PortalToTheRestlessCave,
            MiscItemId.PortalToTheSoulCave,
            MiscItemId.PortalToTheSpiritCave,
            MiscItemId.Scourroot,
            MiscItemId.Shadevine,
            MiscItemId.Shellfruit,
            MiscItemId.SmallSlothClaw,
            MiscItemId.Snoozling,
            MiscItemId.Soggybud,
            MiscItemId.SowledgeGardenChip,
            MiscItemId.TravelScrollToRestlessCave,
            KnownPetItem.RubberSnorkel,
            KnownPetItem.SnakeEyes,
            ReforgeStoneId.ShriveledCornea,
            ReforgeStoneId.Slimerald,
            ArmorItemId.UpgradedFinalDestinationBoots,
            ArmorItemId.UpgradedFinalDestinationChestplate,
            ArmorItemId.UpgradedFinalDestinationHelmet,
            ArmorItemId.UpgradedFinalDestinationLeggings,
            ArmorItemId.UpgradedPrimordialBoots,
            ArmorItemId.UpgradedPrimordialChestplate,
            ArmorItemId.UpgradedPrimordialHelmet,
            ArmorItemId.UpgradedPrimordialLeggings,
            ArmorItemId.UpgradedReaperBoots,
            ArmorItemId.UpgradedReaperChestplate,
            ArmorItemId.UpgradedReaperLeggings,
            ArmorItemId.UpgradedReaperMask,
            EquipmentItemId.UpgradedAnnihilationCloak,
            WeaponItemId.UpgradedAtomsplitKatana,
            WeaponItemId.UpgradedAxeOfTheShredded,
            WeaponItemId.UpgradedDeathripperDagger,
            WeaponItemId.UpgradedMosquitoBow,
            WeaponItemId.UpgradedPoochSword,
            WeaponItemId.UpgradedPyrochaosDagger,
            WeaponItemId.UpgradedSting,
            ArmorItemId.SunflowerHead,
            ArmorItemId.UpgradedWardenHelmet,
            ArmorItemId.UpgradedWolfhoundBoots,
            ArmorItemId.UpgradedWolfhoundChestplate,
            ArmorItemId.UpgradedWolfhoundHelmet,
            ArmorItemId.UpgradedWolfhoundLeggings,
            CosmeticItemId.StationBarnSkin,
            CosmeticItemId.StationGreenhouseSkin,
            EquipmentItemId.UpgradedThePrimordial,
            EquipmentItemId.UpgradedVengefulMonarchGloves,
            MiscItemId.Startlevine,
            MiscItemId.StoplightPetal,
            MiscItemId.SweepBoosterUncommon,
            MiscItemId.SynthesisGardenChip,
            PowerStoneId.SunflowerButter,
            ReforgeStoneId.Sunstone,
            ToolItemId.StrandedTreecapitator,
            ToolItemId.TheoreticalHoeSunflower1,
            WeaponItemId.TarantulaFang,
            WeaponItemId.UpgradedTerminator,
            AccessoryItemId.TorrhusTalisman,
            ConsumableItemId.UncommonBait,
            CosmeticItemId.ThreeStoneJerriesBarnSkin,
            CosmeticItemId.TurkeyBarnSkin,
            MiscItemId.PortalToTheCritterSafariEntrance,
            MiscItemId.PortalToTheTorrhusCanyon,
            MiscItemId.PortalToTheTorrhusSprings,
            MiscItemId.Thornshade,
            MiscItemId.Thunderling,
            MiscItemId.Timestalk,
            MiscItemId.TravelScrollToCritterSafariEntrance,
            MiscItemId.TravelScrollToTorrhusCanyon,
            MiscItemId.TravelScrollToTorrhusSprings,
            MiscItemId.Turtlellini,
            MiscItemId.TutorialGardenChip,
            MiscItemId.Veilshroom,
            KnownRodPartId.UncommonHook,
            ToolItemId.TheoreticalHoeSunflower2,
            ToolItemId.TheoreticalHoeWildRose1,
            ToolItemId.TheoreticalHoeWildRose2,
            AccessoryItemId.WeatheredPocketLightningRod,
            ArmorItemId.WolfhoundBoots,
            ArmorItemId.WolfhoundChestplate,
            ArmorItemId.WolfhoundHelmet,
            ArmorItemId.WolfhoundLeggings,
            CosmeticItemId.YachtBarnSkin,
            CosmeticItemId.ZombieEyeMinionSkin,
            EquipmentItemId.VengefulMonarchGloves,
            MiscItemId.Witherbloom,
            MiscItemId.Zombud,
            KnownPetItem.WindingIvy,
            ReforgeStoneId.WatermensEncyclopedia,
            WandItemId.WolfRepellent,
            CosmeticItemId.ThunderBikerBlack,
            CosmeticItemId.ThunderBikerTeal,
        )
    }
}
