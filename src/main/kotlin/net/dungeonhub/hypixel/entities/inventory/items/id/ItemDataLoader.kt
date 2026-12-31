package net.dungeonhub.hypixel.entities.inventory.items.id

import org.slf4j.LoggerFactory
import org.yaml.snakeyaml.Yaml
import java.io.InputStream

object ItemDataLoader {
    private val logger = LoggerFactory.getLogger(ItemDataLoader::class.java)
    private const val DEFAULT_RESOURCE_PATH = "/skyblock_items.yaml"

    val entries: List<ExternalSkyblockItemId>
    val byApiName: Map<String, ExternalSkyblockItemId>
    val byCategory: Map<String, List<ExternalSkyblockItemId>>

    init {
        val loaded = loadFromResource(DEFAULT_RESOURCE_PATH)
        entries = loaded
        val apiMap = HashMap<String, ExternalSkyblockItemId>(loaded.size * 2)
        for (entry in loaded) {
            apiMap[entry.apiName] = entry
            for (alias in entry.aliases) {
                apiMap.putIfAbsent(alias, entry)
            }
        }
        byApiName = apiMap
        byCategory = loaded.groupBy { it.category }
    }

    fun resolve(apiName: String): ExternalSkyblockItemId? = byApiName[apiName]

    internal fun loadFromResource(resourcePath: String = DEFAULT_RESOURCE_PATH): List<ExternalSkyblockItemId> {
        val stream = ItemDataLoader::class.java.getResourceAsStream(resourcePath)
            ?: run {
                logger.warn("Could not find {} on classpath; external item mappings will be empty", resourcePath)
                return emptyList()
            }
        return stream.use { loadFromStream(it) }
    }

    @Suppress("UNCHECKED_CAST")
    internal fun loadFromStream(stream: InputStream): List<ExternalSkyblockItemId> {
        val root = Yaml().load<Map<String, List<Map<String, Any?>>>>(stream) ?: return emptyList()
        val result = mutableListOf<ExternalSkyblockItemId>()

        for ((category, rawItems) in root) {
            for (rawItem in rawItems) {
                val id = rawItem["id"]?.toString()
                if (id.isNullOrBlank()) {
                    logger.warn("Skipping entry with missing 'id' in category '{}'", category)
                    continue
                }
                val displayName = rawItem["display_name"]?.toString() ?: id
                val className = rawItem["class"]?.toString()
                val aliases = (rawItem["aliases"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                result.add(
                    ExternalSkyblockItemId(
                        name = displayName,
                        apiName = id,
                        itemClass = SkyblockItemClassRegistry.resolve(className),
                        category = category,
                        aliases = aliases
                    )
                )
            }
        }

        return result
    }
}
