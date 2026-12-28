package net.dungeonhub.mojang.connection

import com.google.gson.JsonParser
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.runBlocking
import net.dungeonhub.cache.memory.HashMapCache
import net.dungeonhub.exception.PlayerNotFoundException
import net.dungeonhub.mojang.entity.Player
import net.dungeonhub.mojang.entity.toPlayer
import net.dungeonhub.provider.HttpClientProvider
import org.slf4j.LoggerFactory
import java.io.IOException
import java.time.Instant
import java.util.*

object MojangConnection {
    private const val EXPIRATION_TIME: Long = 60 * 60 * 3
    private val logger = LoggerFactory.getLogger(MojangConnection::class.java)

    val cache = HashMapCache<Player, UUID> { it.id }

    @Throws(PlayerNotFoundException::class)
    fun getUUIDByName(name: String): UUID {
        val cachedEntry = cache.retrieveAllElements().filter { playerElement ->
            if (playerElement.timeAdded.isBefore(Instant.now().minusSeconds(EXPIRATION_TIME))) {
                cache.invalidateEntry(playerElement.value.id)
                return@filter false
            }

            playerElement.value.name.equals(name, ignoreCase = true)
        }.findFirst().orElse(null)

        if (cachedEntry != null) {
            return cachedEntry.value.id
        }

        val player = fetchPlayer("https://api.minecraftservices.com/minecraft/profile/lookup/name/$name")
            ?: throw PlayerNotFoundException(name)
        cache.store(player)
        return player.id
    }

    @Throws(PlayerNotFoundException::class)
    fun getNameByUUID(uuid: UUID): String {
        val cachedEntry = cache.retrieveAllElements().filter { playerElement ->
            if (playerElement.timeAdded.isBefore(Instant.now().minusSeconds(EXPIRATION_TIME))) {
                cache.invalidateEntry(playerElement.value.id)
                return@filter false
            }

            playerElement.value.id == uuid
        }.findFirst().orElse(null)

        if (cachedEntry != null) {
            return cachedEntry.value.name
        }

        val player = fetchPlayer("https://api.minecraftservices.com/minecraft/profile/lookup/$uuid")
            ?: throw PlayerNotFoundException(uuid)
        cache.store(player)
        return player.name
    }

    private fun fetchPlayer(url: String): Player? {
        return try {
            runBlocking {
                val response = HttpClientProvider.httpClient.get(url)
                if (response.status.isSuccess()) {
                    JsonParser.parseString(response.bodyAsText()).asJsonObject.toPlayer()
                } else {
                    null
                }
            }
        } catch (exception: IOException) {
            logger.error(null, exception)
            null
        } catch (exception: NullPointerException) {
            logger.error(null, exception)
            null
        }
    }

    fun UUID.fetchMinecraftName(): String {
        return getNameByUUID(this)
    }
}
