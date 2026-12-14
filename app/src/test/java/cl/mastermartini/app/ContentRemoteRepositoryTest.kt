package cl.mastermartini.app

import cl.mastermartini.app.data.remote.ContentRemoteRepository
import cl.mastermartini.app.data.remote.PostRequestDto
import cl.mastermartini.app.data.remote.RecipeRequestDto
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
 * Prueba la conexión con martini-content-service (recetas y feed) SIN servidor real:
 * MockWebServer responde como lo haría el microservicio Spring Boot.
 */
class ContentRemoteRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: ContentRemoteRepository

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
        repo = ContentRemoteRepository.create(server.url("/").toString())
        SessionToken.value = "token.de.prueba"
    }

    @After fun tearDown() {
        SessionToken.value = null
        server.shutdown()
    }

    private fun json(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    private val recipeRequest = RecipeRequestDto(
        title = "Brownie", category = "Chocolatería", description = "Un brownie húmedo",
        ingredients = "200gr chocolate", steps = "Derretir y mezclar", videoUrl = "")

    @Test fun recipesAreMappedAndCarryTheToken() {
        server.enqueue(json("""[
            {"id":2,"title":"Masa quebrada","category":"Masas de hoja","description":"d","ingredients":"i","steps":"s",
             "videoUrl":"","authorId":1,"authorName":"Chef Demo","createdAt":1700000000000},
            {"id":1,"title":"Brownie","category":"Chocolatería","description":"d","ingredients":"i","steps":"s",
             "videoUrl":"https://www.youtube.com/watch?v=u-PrzOYszH4","authorId":1,"authorName":"Chef Demo","createdAt":1600000000000}]"""))

        val list = runBlocking { repo.recipes() }.getOrThrow()

        assertEquals(2, list.size)
        assertEquals(2L, list[0].id)
        assertEquals("Masa quebrada", list[0].title)
        assertEquals(1700000000000L, list[0].createdAt)
        val req = server.takeRequest()
        assertEquals("/api/recipes", req.path)
        assertEquals("Bearer token.de.prueba", req.getHeader("Authorization"))
    }

    @Test fun postsAreMapped() {
        server.enqueue(json("""[{"id":7,"title":"Novedad","body":"Mensaje largo","videoUrl":"","authorName":"Marketing Demo","createdAt":1}]"""))
        val list = runBlocking { repo.posts() }.getOrThrow()
        assertEquals(1, list.size)
        assertEquals("Novedad", list[0].title)
        assertEquals("/api/posts", server.takeRequest().path)
    }

    @Test fun createRecipeSendsBodyWithoutAuthorOrIdentityHeaders() {
        server.enqueue(json("""{"id":9,"title":"Brownie","category":"Chocolatería","description":"d","ingredients":"i",
            "steps":"s","videoUrl":"","authorId":2,"authorName":"Chef Demo","createdAt":5}""", 201))

        val created = runBlocking { repo.createRecipe(recipeRequest) }.getOrThrow()

        assertEquals(9L, created.id)
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/api/recipes", req.path)
        assertNull(req.getHeader("X-User-Id"))            // la identidad va en el token, no en cabeceras declaradas
        assertNull(req.getHeader("X-User-Role"))
        val body = req.body.readUtf8()
        assertTrue(body.contains("\"title\":\"Brownie\""))
        assertFalse(body.contains("authorName"))          // el autor lo define el servidor
    }

    @Test fun forbiddenIsReportedAsHttpException() {
        server.enqueue(json("""{"error":"Los clientes no pueden crear recetas"}""", 403))
        val result = runBlocking { repo.createRecipe(recipeRequest) }
        assertTrue(result.isFailure)
        val e = result.exceptionOrNull()
        assertTrue(e is HttpException)
        assertEquals(403, (e as HttpException).code())
    }

    @Test fun expiredTokenIsReportedAs401() {
        server.enqueue(json("""{"error":"Sesión inválida o expirada"}""", 401))
        val e = runBlocking { repo.recipes() }.exceptionOrNull()
        assertEquals(401, (e as HttpException).code())
    }

    @Test fun updateUsesPutWithId() {
        server.enqueue(json("""{"id":4,"title":"Editado","category":"c","description":"d","ingredients":"i","steps":"s",
            "videoUrl":"","authorId":2,"authorName":"Chef Demo","createdAt":5}"""))
        runBlocking { repo.updateRecipe(4L, recipeRequest) }.getOrThrow()
        val req = server.takeRequest()
        assertEquals("PUT", req.method)
        assertEquals("/api/recipes/4", req.path)
    }

    @Test fun deleteWorksWithEmpty204Response() {
        server.enqueue(MockResponse().setResponseCode(204))
        val result = runBlocking { repo.deleteRecipe(4L) }
        assertTrue(result.isSuccess)
        val req = server.takeRequest()
        assertEquals("DELETE", req.method)
        assertEquals("/api/recipes/4", req.path)
    }

    @Test fun deleteOfMissingRecipeIs404() {
        server.enqueue(json("""{"error":"Receta no encontrada"}""", 404))
        val e = runBlocking { repo.deleteRecipe(99L) }.exceptionOrNull()
        assertTrue(e is HttpException)
        assertEquals(404, (e as HttpException).code())
    }

    @Test fun createPostAndDeletePost() {
        server.enqueue(json("""{"id":3,"title":"Hola","body":"Mensaje de prueba","videoUrl":"","authorName":"Marketing Demo","createdAt":1}""", 201))
        server.enqueue(MockResponse().setResponseCode(204))

        val created = runBlocking { repo.createPost(PostRequestDto("Hola", "Mensaje de prueba", "")) }.getOrThrow()
        assertEquals(3L, created.id)
        assertTrue(runBlocking { repo.deletePost(3L) }.isSuccess)

        assertEquals("/api/posts", server.takeRequest().path)
        assertEquals("/api/posts/3", server.takeRequest().path)
    }

    @Test fun serverDownIsIOException() {
        server.shutdown()
        val e = runBlocking { repo.recipes() }.exceptionOrNull()
        assertTrue(e is IOException)
    }
}
