package net.dungeonhub.hypixel.entities.inventory.items.id

import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem
import org.slf4j.LoggerFactory

interface KnownSkyblockItemId : SkyblockItemId {
    val name: String
    override val apiName: String
    val itemClass: ((SkyblockItem) -> SkyblockItem)

    companion object {
        private val logger = LoggerFactory.getLogger(KnownSkyblockItemId::class.java)

        private val specializedEntries: List<KnownSkyblockItemId> = listOf(
            KnownAbilityScrollId.entries,
            KnownDyeId.entries,
            KnownEnrichmentId.entries,
            KnownPetItem.entries,
            KnownPetSkinId.entries,
            KnownRodPartId.entries,
            TrophyFishItemId.entries
        ).flatten()

        private val specializedByApiName: Map<String, KnownSkyblockItemId> =
            specializedEntries.associateBy { it.apiName }

        val entries: List<KnownSkyblockItemId> by lazy {
            ItemDataLoader.entries + specializedEntries
        }

        fun fromApiName(apiName: String): SkyblockItemId {
            ItemDataLoader.resolve(apiName)?.let { return it }
            specializedByApiName[apiName]?.let { return it }
            logger.warn("Unknown Skyblock item ID: {}", apiName)
            return UnknownSkyblockItemId(apiName)
        }
    }
}
