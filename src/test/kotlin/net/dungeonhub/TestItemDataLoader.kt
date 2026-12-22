package net.dungeonhub

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem
import net.dungeonhub.hypixel.entities.inventory.items.id.ExternalSkyblockItemId
import net.dungeonhub.hypixel.entities.inventory.items.id.ItemDataLoader
import net.dungeonhub.hypixel.entities.inventory.items.id.KnownSkyblockItemId
import net.dungeonhub.hypixel.entities.inventory.items.id.UnknownSkyblockItemId
import net.dungeonhub.hypixel.entities.inventory.items.special.Terminator
import net.dungeonhub.hypixel.entities.inventory.items.special.WitherBlade
import java.io.ByteArrayInputStream
import kotlin.test.*

class TestItemDataLoader {
    private fun fakeItemCompound(id: String): NBTCompound {
        val extraAttributes = NBTCompound().apply {
            put("id", id)
        }
        val tag = NBTCompound().apply {
            put("ExtraAttributes", extraAttributes)
        }
        return NBTCompound().apply {
            put("id", 276.toShort())
            put("Count", 1.toByte())
            put("Damage", 0.toShort())
            put("tag", tag)
        }
    }

    @Test
    fun testLoadsYamlEntriesAndCategories() {
        assertTrue(ItemDataLoader.entries.isNotEmpty(), "Expected skyblock_items.yaml entries to be loaded")
        assertTrue(ItemDataLoader.byCategory.containsKey("weapon"))
        assertTrue(ItemDataLoader.byCategory.containsKey("armor"))
        assertTrue(ItemDataLoader.byCategory.containsKey("drill_part"))
    }

    @Test
    fun testSpecialClassInstantiation() {
        val hyperion = SkyblockItem.fromNbtCompound(fakeItemCompound("HYPERION"))
        assertIs<WitherBlade>(hyperion)
        assertIs<ExternalSkyblockItemId>(hyperion.id)

        val terminator = SkyblockItem.fromNbtCompound(fakeItemCompound("TERMINATOR"))
        assertIs<Terminator>(terminator)
        assertEquals("TERMINATOR", terminator.id.apiName)
    }

    @Test
    fun testUnknownIdFallsBackToGenericSkyblockItem() {
        val unknownId = KnownSkyblockItemId.fromApiName("NON_EXISTENT_CUSTOM_ITEM_XYZ")
        assertIs<UnknownSkyblockItemId>(unknownId)
        assertEquals("NON_EXISTENT_CUSTOM_ITEM_XYZ", unknownId.apiName)

        val item = SkyblockItem.fromNbtCompound(fakeItemCompound("NON_EXISTENT_CUSTOM_ITEM_XYZ"))
        assertNotNull(item)
        assertEquals(SkyblockItem::class, item::class)
    }

    @Test
    fun testAliasesAndFallbackFromYamlStream() {
        val yaml = """
            swords:
              - id: WITHER_BLADE
                display_name: WitherBlade
                class: WitherBlade
                aliases:
                  - LEGACY_WITHER_BLADE
              - id: GENERIC_TEST_ITEM
                display_name: GenericTestItem
              - id: UNKNOWN_CLASS_ITEM
                display_name: UnknownClassItem
                class: NonExistentKotlinClass
        """.trimIndent()

        val loaded = ItemDataLoader.loadFromStream(ByteArrayInputStream(yaml.toByteArray()))
        assertEquals(3, loaded.size)

        val wither = loaded[0]
        assertEquals(listOf("LEGACY_WITHER_BLADE"), wither.aliases)
        assertIs<WitherBlade>(wither.itemClass(SkyblockItem(fakeItemCompound("WITHER_BLADE"))))

        val generic = loaded[1]
        val genericItem = generic.itemClass(SkyblockItem(fakeItemCompound("GENERIC_TEST_ITEM")))
        assertEquals(SkyblockItem::class, genericItem::class)

        val unknownClass = loaded[2]
        val fallbackItem = unknownClass.itemClass(SkyblockItem(fakeItemCompound("UNKNOWN_CLASS_ITEM")))
        assertEquals(SkyblockItem::class, fallbackItem::class)
    }
}
