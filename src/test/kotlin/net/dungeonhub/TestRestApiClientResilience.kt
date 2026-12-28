package net.dungeonhub

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import net.dungeonhub.hypixel.client.RestApiClient
import net.dungeonhub.hypixel.connection.HypixelConnection
import net.dungeonhub.provider.HttpClientProvider
import net.dungeonhub.service.TestHelper.toMockClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.assertDoesNotThrow
import java.io.IOException
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TestRestApiClientResilience {

    private val testUuid = UUID.fromString("39642ffc-a7fb-4d24-a1d4-916f4cad1d98")

    @BeforeEach
    fun setUp() {
        HypixelConnection.apiKey = "test-api-key"
        mockkObject(HttpClientProvider)
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    // --- IOException / timeout ---

    @Test
    fun testGetPlayerDataReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        assertNull(RestApiClient.getPlayerData(testUuid).valueOrNull)
    }

    @Test
    fun testGetSkyblockProfilesReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        val result = RestApiClient.getSkyblockProfiles(testUuid).valueOrNull
        assertNull(result)
    }

    @Test
    fun testGetSessionReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        assertNull(RestApiClient.getSession(testUuid).valueOrNull)
    }

    @Test
    fun testGetGuildReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        assertNull(RestApiClient.getGuild("DungeonHub").valueOrNull)
    }

    @Test
    fun testGetPlayerGuildReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        assertNull(RestApiClient.getPlayerGuild(testUuid).valueOrNull)
    }

    @Test
    fun testGetBingoDataReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        assertNull(RestApiClient.getBingoData(testUuid).valueOrNull)
    }

    @Test
    fun testGetCurrentBingoEventReturnsNullOnIOException() {
        mockHttpClientThrows(IOException("simulated timeout"))
        assertNull(RestApiClient.getCurrentBingoEvent())
    }

    // --- HTTP 522 (CDN error / Hypixel down) ---

    @Test
    fun testGetPlayerDataReturnsNullOn522() {
        mockHttpClientReturns("Bad Gateway".toMockClient(code = 522, contentType = "text/plain"))
        assertNull(RestApiClient.getPlayerData(testUuid).valueOrNull)
    }

    @Test
    fun testGetSkyblockProfilesReturnsNullOn522() {
        mockHttpClientReturns("Bad Gateway".toMockClient(code = 522, contentType = "text/plain"))
        assertNull(RestApiClient.getSkyblockProfiles(testUuid).valueOrNull)
    }

    @Test
    fun testGetSessionReturnsNullOn522() {
        mockHttpClientReturns("Bad Gateway".toMockClient(code = 522, contentType = "text/plain"))
        assertNull(RestApiClient.getSession(testUuid).valueOrNull)
    }

    @Test
    fun testGetGuildReturnsNullOn522() {
        mockHttpClientReturns("Bad Gateway".toMockClient(code = 522, contentType = "text/plain"))
        assertNull(RestApiClient.getGuild("DungeonHub").valueOrNull)
    }

    @Test
    fun testGetBingoDataReturnsNullOn522() {
        mockHttpClientReturns("Bad Gateway".toMockClient(code = 522, contentType = "text/plain"))
        assertNull(RestApiClient.getBingoData(testUuid).valueOrNull)
    }

    // --- Malformed and unsuccessful 200 responses ---

    @Test
    fun testGetPlayerDataReturnsNullWhenPlayerIsArray() {
        mockHttpClientReturns("""{"success":true,"player":[]}""".toMockClient())
        assertNull(RestApiClient.getPlayerData(testUuid).valueOrNull)
    }

    @Test
    fun testGetPlayerDataReturnsNullWhenUuidIsArray() {
        mockHttpClientReturns("""{"success":true,"player":{"uuid":[]}}""".toMockClient())
        assertNull(RestApiClient.getPlayerData(testUuid).valueOrNull)
    }

    @Test
    fun testGetSkyblockProfilesReturnsNullWhenUnsuccessful() {
        mockHttpClientReturns("""{"success":false,"profiles":[]}""".toMockClient())
        assertNull(RestApiClient.getSkyblockProfiles(testUuid).valueOrNull)
    }

    @Test
    fun testGetSkyblockProfilesAcceptsEmptyProfilesWhenSuccessful() {
        mockHttpClientReturns("""{"success":true,"profiles":[]}""".toMockClient())
        val profiles = RestApiClient.getSkyblockProfiles(testUuid).valueOrNull
        assertNotNull(profiles)
        assertEquals(0, profiles.profiles.size)
    }

    // --- Missing rate-limit headers on 200 ---

    @Test
    fun testMakeAuthenticatedRequestDoesNotThrowOnMissingRateLimitHeaders() {
        // A 200 response with no RateLimit-* headers previously caused NPE in createRateLimitResponse;
        // the fix makes it return null instead. The method should complete without throwing.
        mockHttpClientReturns("""{"success":true,"session":{"online":false}}""".toMockClient(code = 200))
        assertDoesNotThrow { RestApiClient.getSession(testUuid) }
    }

    // --- Helpers ---

    private fun mockHttpClientThrows(exception: Exception) {
        every { HttpClientProvider.httpClient }.returns(
            HttpClient(
                MockEngine {
                    throw exception
                }
            )
        )
    }

    private fun mockHttpClientReturns(client: HttpClient) {
        every { HttpClientProvider.httpClient }.returns(client)
    }
}
