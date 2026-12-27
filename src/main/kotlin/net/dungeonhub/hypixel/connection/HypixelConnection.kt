package net.dungeonhub.hypixel.connection

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import net.dungeonhub.exception.FailedToLoadException
import net.dungeonhub.provider.HttpClientProvider
import net.hypixel.api.HypixelAPI
import net.hypixel.api.http.HypixelHttpClient
import net.hypixel.api.http.HypixelHttpResponse
import net.hypixel.api.http.RateLimit
import net.hypixel.api.reply.StatusReply
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.io.IOException
import java.util.*
import java.util.concurrent.CompletableFuture

object HypixelConnection : HypixelHttpClient {
    var apiKey: String? = System.getenv("HYPIXEL_API_KEY")

    private val logger: Logger = LoggerFactory.getLogger(HypixelConnection::class.java)

    val hypixelApi: HypixelAPI = HypixelAPI(this)

    override fun makeRequest(url: String): CompletableFuture<HypixelHttpResponse> {
        return executeRequest(url, authenticated = false)
    }

    override fun makeAuthenticatedRequest(url: String): CompletableFuture<HypixelHttpResponse> {
        return executeRequest(url, authenticated = true)
    }

    private fun executeRequest(url: String, authenticated: Boolean): CompletableFuture<HypixelHttpResponse> {
        return CompletableFuture.supplyAsync {
            try {
                runBlocking {
                    val response = HttpClientProvider.httpClient.get(url) {
                        if (authenticated) {
                            header("API-Key", apiKey!!)
                        }
                    }
                    val rateLimit = if (authenticated) createRateLimitResponse(response) else null
                    HypixelHttpResponse(response.status.value, response.bodyAsText(), rateLimit)
                }
            } catch (ioException: IOException) {
                if (authenticated) {
                    logger.error("Error when performing authenticated hypixel request {}.", url, ioException)
                } else {
                    logger.error("Error when performing unauthenticated hypixel request")
                }
                throw FailedToLoadException("Hypixel request wasn't successful.")
            }
        }
    }

    override fun shutdown() {
        //not needed, happens separately
    }

    private fun createRateLimitResponse(response: HttpResponse): RateLimit? {
        if (response.status != HttpStatusCode.OK) {
            return null
        }

        val limit = response.headers["RateLimit-Limit"]?.toIntOrNull() ?: return null
        val remaining = response.headers["RateLimit-Remaining"]?.toIntOrNull() ?: return null
        val reset = response.headers["RateLimit-Reset"]?.toIntOrNull() ?: return null
        return RateLimit(limit, remaining, reset)
    }

    fun getOnlineStatus(uuid: UUID): StatusReply.Session {
        return hypixelApi.getStatus(uuid).join().session
    }
}
