package com.jjapps.screener

import com.jjapps.screener.data.network.ApiResult
import com.jjapps.screener.data.network.BasicCredentials
import com.jjapps.screener.data.network.NetworkErrorCode
import com.jjapps.screener.data.network.OkHttpScreenerApiClient
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ScreenerApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var api: OkHttpScreenerApiClient
    private val creds = BasicCredentials("alice", "s3cr3t")

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = OkHttpScreenerApiClient(
            baseUrl = server.url("/").toString(),
            client = OkHttpClient(),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun readResource(name: String): String {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream(name))
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    @Test
    fun `fetchApp sends Basic auth header and parses fixture on 200 JSON`() = runTest {
        val fixture = readResource("app.json")
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json; charset=utf-8")
                .setBody(fixture),
        )

        val result = api.fetchApp(creds)
        val recorded = server.takeRequest()

        assertEquals("GET", recorded.method)
        assertEquals("/api/app", recorded.path)
        assertEquals("Basic YWxpY2U6czNjcjN0", recorded.getHeader("Authorization"))
        assertTrue(result is ApiResult.Success)
        val success = result as ApiResult.Success
        assertEquals(1, success.data.version)
        assertEquals("Mensual largo", success.data.largo?.titulo)
        assertEquals("Mensual corto", success.data.corto?.titulo)
        assertEquals(fixture, success.rawJson)
    }

    @Test
    fun `fetchApp returns Unauthorized on 401`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setHeader("WWW-Authenticate", "Basic realm=\"Screen USA\""),
        )

        val result = api.fetchApp(creds)
        assertEquals(ApiResult.Unauthorized, result)
    }

    @Test
    fun `fetchApp returns Forbidden on 403`() = runTest {
        server.enqueue(MockResponse().setResponseCode(403))

        val result = api.fetchApp(creds)
        assertEquals(ApiResult.Forbidden, result)
    }

    @Test
    fun `fetchApp returns NotFound on 404`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))

        val result = api.fetchApp(creds)
        assertEquals(ApiResult.NotFound, result)
    }

    @Test
    fun `fetchApp treats 502 HTML as NetworkError`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(502)
                .setHeader("Content-Type", "text/html")
                .setBody("<html><body>502 Bad Gateway</body></html>"),
        )

        val result = api.fetchApp(creds)
        assertTrue(result is ApiResult.NetworkError)
        assertEquals(NetworkErrorCode.HTTP_ERROR, (result as ApiResult.NetworkError).code)
        assertEquals(502, result.httpCode)
    }

    @Test
    fun `fetchApp treats 200 HTML instead of JSON as NetworkError`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/html; charset=utf-8")
                .setBody("<html><body>Login page</body></html>"),
        )

        val result = api.fetchApp(creds)
        assertTrue(result is ApiResult.NetworkError)
        assertEquals(NetworkErrorCode.NON_JSON, (result as ApiResult.NetworkError).code)
    }

    @Test
    fun `fetchApp treats JSON missing version as NetworkError`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"generado":"2026-12-02T05:48:03+00:00","largo":null,"corto":null,"detalle":"sin version"}"""),
        )

        val result = api.fetchApp(creds)
        assertTrue(result is ApiResult.NetworkError)
        assertEquals(NetworkErrorCode.INVALID_JSON, (result as ApiResult.NetworkError).code)
    }

    @Test
    fun `fetchApp parses 200 with null largo and corto and preserves detalle`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"version":1,"generado":"2026-12-02T05:48:03+00:00","largo":null,"corto":null,"detalle":"aún no hay barridos guardados"}"""),
        )

        val result = api.fetchApp(creds)
        assertTrue(result is ApiResult.Success)
        val payload = (result as ApiResult.Success).data
        assertNull(payload.largo)
        assertNull(payload.corto)
        assertEquals("aún no hay barridos guardados", payload.detalle)
    }

    @Test
    fun `triggerRefresh posts and parses 202 lanzado`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(202)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"estado":"lanzado","detalle":"Barrido iniciado"}"""),
        )

        val result = api.triggerRefresh(creds)
        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/refresh", recorded.path)
        assertTrue(result is ApiResult.Success)
        assertEquals("lanzado", (result as ApiResult.Success).data.estado)
    }

    @Test
    fun `fetchStatus parses status json`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(readResource("status.json")),
        )

        val result = api.fetchStatus(creds)
        val recorded = server.takeRequest()
        assertEquals("GET", recorded.method)
        assertEquals("/api/status", recorded.path)
        assertTrue(result is ApiResult.Success)
        assertEquals("idle", (result as ApiResult.Success).data.estado)
    }
}
