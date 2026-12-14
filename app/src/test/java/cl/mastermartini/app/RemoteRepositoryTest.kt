package cl.mastermartini.app

import cl.mastermartini.app.data.remote.RemoteRepository
import cl.mastermartini.app.data.remote.SessionToken
import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/**
 * Prueba la capa de red SIN internet: un servidor falso (MockWebServer) responde
 * como lo haría el microservicio Spring Boot (martini-contact-service).
 */
class RemoteRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: RemoteRepository

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
        repo = RemoteRepository.create(contactBaseUrl = server.url("/").toString())
        SessionToken.value = null
    }

    @After fun tearDown() {
        SessionToken.value = null
        server.shutdown()
    }

    private fun json(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    @Test fun sendContactMessagePostsJsonAndParsesReply() {
        server.enqueue(json(
            """{"id":7,"name":"Ana Pérez","email":"ana@correo.cl","message":"Quiero cotizar harina","createdAt":"2026-11-27T15:04:05Z"}""",
            code = 201))
        val result = runBlocking { repo.sendContactMessage("Ana Pérez", "ana@correo.cl", "Quiero cotizar harina") }

        assertTrue(result.isSuccess)
        assertEquals(7L, result.getOrThrow().id)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/contact-messages", request.path)
        assertTrue(request.getHeader("Content-Type")!!.contains("application/json"))
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"email\":\"ana@correo.cl\""))
        assertTrue(body.contains("\"message\":\"Quiero cotizar harina\""))
    }

    @Test fun sendContactMessageValidationErrorIsFailure() {
        server.enqueue(json("""{"error":"Datos inválidos"}""", code = 400))
        val result = runBlocking { repo.sendContactMessage("An", "mal", "corto") }
        assertTrue(result.isFailure)
        assertEquals(400, (result.exceptionOrNull() as HttpException).code())
    }

    @Test fun contactMessagesParsesList() {
        server.enqueue(json("""[
            {"id":2,"name":"Luis","email":"luis@correo.cl","message":"Segundo mensaje","createdAt":"2026-11-27T16:00:00Z"},
            {"id":1,"name":"Ana","email":"ana@correo.cl","message":"Primer mensaje","createdAt":"2026-11-27T15:00:00Z"}]"""))
        val list = runBlocking { repo.contactMessages() }.getOrThrow()

        assertEquals(2, list.size)
        assertEquals(2L, list[0].id)              // el servicio los entrega del más nuevo al más antiguo
        assertEquals("Luis", list[0].name)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/contact-messages", request.path)
    }

    @Test fun inboxIsForbiddenForNonMarketingUsers() {
        server.enqueue(json("""{"error":"No tienes permiso para esta acción"}""", code = 403))
        val result = runBlocking { repo.contactMessages() }
        assertTrue(result.isFailure)
        assertEquals(403, (result.exceptionOrNull() as HttpException).code())
    }

    @Test fun serverDownBecomesIoFailure() {
        val offline = RemoteRepository.create(contactBaseUrl = "http://localhost:1/")
        val result = runBlocking { offline.contactMessages() }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // ---------- Token de sesión (JWT) ----------
    @Test fun sessionTokenIsSentAsBearerHeader() {
        SessionToken.value = "abc.def.ghi"
        server.enqueue(json("[]"))
        runBlocking { repo.contactMessages() }
        assertEquals("Bearer abc.def.ghi", server.takeRequest().getHeader("Authorization"))
    }

    @Test fun noTokenMeansNoAuthorizationHeader() {
        SessionToken.value = null
        server.enqueue(json("[]"))
        runBlocking { repo.contactMessages() }
        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test fun unauthorizedIsReportedAs401() {
        SessionToken.value = "vencido"
        server.enqueue(json("""{"error":"Sesión inválida o expirada"}""", code = 401))
        val result = runBlocking { repo.contactMessages() }
        assertEquals(401, (result.exceptionOrNull() as HttpException).code())
    }
}
