package net.dungeonhub.hypixel.entities.inventory.items.special

import me.nullicorn.nedit.type.NBTCompound
import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem
import net.dungeonhub.hypixel.entities.inventory.items.id.EnrichmentId
import net.dungeonhub.hypixel.entities.inventory.items.id.KnownEnrichmentId

open class JournalEntry(raw: NBTCompound) : SkyblockItem(raw) {
    val journalType: String?
        get() = extraAttributes.getString("dungeon_paper_id")

    val enrichment: EnrichmentId?
        get() = extraAttributes.getString("talisman_enrichment")?.let(KnownEnrichmentId::fromAppliedName)
}