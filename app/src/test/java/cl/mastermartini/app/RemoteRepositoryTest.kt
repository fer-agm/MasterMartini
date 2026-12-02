package cl.mastermartini.app

import cl.mastermartini.app.data.remote.RemoteRepository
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
 * como lo harían TheMealDB y el microservicio Spring Boot.
 */
class RemoteRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: RemoteRepository

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
        val base = server.url("/").toString()
        repo = RemoteRepository.create(dessertBaseUrl = base, contactBaseUrl = base)
    }

    @After fun tearDown() { server.shutdown() }

    private fun json(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    // ---------- API externa (TheMealDB) ----------
    @Test fun dessertIdeasMapsMeals() {
        server.enqueue(json("""{"meals":[
            {"strMeal":"Apple Frangipan Tart","strMealThumb":"https://img/a.jpg","idMeal":"52768"},
            {"strMeal":"Banana Pancakes","strMealThumb":"https://img/b.jpg","idMeal":"52855"}]}"""))
        val result = runBlocking { repo.dessertIdeas() }

        assertTrue(result.isSuccess)
        val ideas = result.getOrThrow()
        assertEquals(2, ideas.size)
        assertEquals("Apple Frangipan Tart", ideas[0].title)
        assertEquals("52768", ideas[0].id)
        assertEquals("https://www.themealdb.com/meal/52768", ideas[0].pageUrl)
        assertEquals("/api/json/v1/1/filter.php?c=Dessert", server.takeRequest().path)
    }

    @Test fun dessertIdeasWithNullMealsIsEmptyList() {
        server.enqueue(json("""{"meals":null}"""))
        assertTrue(runBlocking { repo.dessertIdeas() }.getOrThrow().isEmpty())
    }

    @Test fun dessertIdeasSkipsIncompleteItems() {
        server.enqueue(json("""{"meals":[
            {"strMealThumb":"https://img/x.jpg","idMeal":"1"},
            {"strMeal":"Brownie","strMealThumb":"https://img/y.jpg","idMeal":"2"}]}"""))
        val ideas = runBlocking { repo.dessertIdeas() }.getOrThrow()
        assertEquals(1, ideas.size)
        assertEquals("Brownie", ideas[0].title)
    }

    @Test fun dessertIdeasHttpErrorBecomesFailure() {
        server.enqueue(json("{}", code = 500))
        val result = runBlocking { repo.dessertIdeas() }
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(500, (error as HttpException).code())
    }

    @Test fun dessertIdeasWithoutServerBecomesIoFailure() {
        val offline = RemoteRepository.create(dessertBaseUrl = "http://localhost:1/", contactBaseUrl = "http://localhost:1/")
        val result = runBlocking { offline.dessertIdeas() }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // ---------- Microservicio Spring Boot ----------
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
}
