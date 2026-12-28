package net.dungeonhub.hypixel.client

import com.google.gson.JsonElement
import com.google.gson.JsonSyntaxException
import io.ktor.http.URLBuilder
import net.dungeonhub.hypixel.client.resources.ResourceApiClient
import net.dungeonhub.hypixel.client.responses.ApiResponse
import net.dungeonhub.hypixel.client.responses.DataOrigin
import net.dungeonhub.hypixel.client.responses.Successful
import net.dungeonhub.hypixel.client.responses.Unavailable
import net.dungeonhub.hypixel.connection.HypixelConnection
import net.dungeonhub.hypixel.entities.bingo.CurrentBingoEvent
import net.dungeonhub.hypixel.entities.bingo.SkyblockBingoData
import net.dungeonhub.hypixel.entities.bingo.toCurrentBingoEvent
import net.dungeonhub.hypixel.entities.bingo.toSkyblockBingoData
import net.dungeonhub.hypixel.entities.guild.Guild
import net.dungeonhub.hypixel.entities.guild.toGuild
import net.dungeonhub.hypixel.entities.player.HypixelPlayer
import net.dungeonhub.hypixel.entities.player.toHypixelPlayer
import net.dungeonhub.hypixel.entities.skyblock.SkyblockProfiles
import net.dungeonhub.hypixel.entities.skyblock.toSkyblockProfile
import net.dungeonhub.hypixel.entities.status.PlayerSession
import net.dungeonhub.hypixel.entities.status.toPlayerSession
import net.dungeonhub.provider.GsonProvider
import net.dungeonhub.provider.getAsJsonArrayOrNull
import net.dungeonhub.provider.getAsJsonObjectOrNull
import net.dungeonhub.provider.getAsJsonPrimitiveOrNull
import org.slf4j.LoggerFactory
import java.util.*
import java.util.concurrent.CompletionException

object RestApiClient : ApiClient, ResourceApiClient {
    const val API_PREFIX = "https://api.hypixel.net/v2/"

    private val logger = LoggerFactory.getLogger(RestApiClient::class.java)

    private fun buildUrl(path: String, vararg queryParameters: Pair<String, String>): String {
        return URLBuilder(API_PREFIX + path).apply {
            queryParameters.forEach { (name, value) ->
                parameters.append(name, value)
            }
        }.build().toString()
    }

    override fun getPlayerData(uuid: UUID): ApiResponse<HypixelPlayer> {
        val url = buildUrl("player", "uuid" to uuid.toString())
        return makeAuthenticatedRequest(url) { json ->
            json.getAsJsonObjectOrNull("player")?.takeIf { player ->
                player.getAsJsonPrimitiveOrNull("uuid") != null
            }?.toHypixelPlayer()
        }
    }

    override fun getSession(uuid: UUID): ApiResponse<PlayerSession> {
        val url = buildUrl("status", "uuid" to uuid.toString())
        return makeAuthenticatedRequest(url) { json ->
            json.getAsJsonObjectOrNull("session")?.toPlayerSession(uuid)
        }
    }

    override fun getSkyblockProfiles(uuid: UUID): ApiResponse<SkyblockProfiles> {
        val url = buildUrl("skyblock/profiles", "uuid" to uuid.toString())
        return makeAuthenticatedRequest(url) { json ->
            json.getAsJsonArrayOrNull("profiles")?.map {
                it.toSkyblockProfile()
            }?.let { profiles ->
                SkyblockProfiles(uuid, profiles)
            }
        }
    }

    override fun getGuild(name: String): ApiResponse<Guild> {
        val url = buildUrl("guild", "name" to name)
        return makeAuthenticatedRequest(url) { json ->
            json.getAsJsonObjectOrNull("guild")?.toGuild()
        }
    }

    override fun getPlayerGuild(uuid: UUID): ApiResponse<Guild> {
        val url = buildUrl("guild", "player" to uuid.toString())
        return makeAuthenticatedRequest(url) { json ->
            json.getAsJsonObjectOrNull("guild")?.toGuild(uuid)
        }
    }

    override fun getBingoData(uuid: UUID): ApiResponse<SkyblockBingoData> {
        val url = buildUrl("skyblock/bingo", "uuid" to uuid.toString())
        return makeAuthenticatedRequest(url) { json ->
            json.toSkyblockBingoData(uuid)
        }
    }

    override fun getCurrentBingoEvent(): CurrentBingoEvent? {
        val url = buildUrl("resources/skyblock/bingo")
        return try {
            val response = HypixelConnection.makeRequest(url).join()
            if (response.statusCode != 200 || response.body.isNullOrBlank()) return null
            val jsonElement = GsonProvider.gson.fromJson(response.body, JsonElement::class.java)
            if (!jsonElement.isJsonObject) return null
            jsonElement.asJsonObject.toCurrentBingoEvent()
        } catch (e: CompletionException) {
            logger.warn("Failed to fetch current bingo event: {}", e.cause?.message ?: e.message)
            null
        } catch (e: JsonSyntaxException) {
            logger.warn("Malformed JSON in bingo event response: {}", e.message)
            null
        }
    }

    private fun <T> makeAuthenticatedRequest(url: String, parse: (com.google.gson.JsonObject) -> T?): ApiResponse<T> {
        return try {
            val response = HypixelConnection.makeAuthenticatedRequest(url).join()
            if (response.statusCode != 200 || response.body.isNullOrBlank()) return Unavailable()
            val jsonElement = GsonProvider.gson.fromJson(response.body, JsonElement::class.java)
            if (!jsonElement.isJsonObject) return Unavailable()
            val jsonObject = jsonElement.asJsonObject
            if (jsonObject.getAsJsonPrimitiveOrNull("success")?.asBoolean != true) return Unavailable()
            parse(jsonObject)?.let { Successful(it, DataOrigin.RestApi) } ?: Unavailable()
        } catch (e: CompletionException) {
            logger.warn("Failed to perform authenticated request to {}: {}", url, e.cause?.message ?: e.message)
            Unavailable()
        } catch (e: JsonSyntaxException) {
            logger.warn("Malformed JSON from {}: {}", url, e.message)
            Unavailable()
        } catch (e: ClassCastException) {
            logger.warn("Unexpected JSON structure from {}: {}", url, e.message)
            Unavailable()
        }
    }
}