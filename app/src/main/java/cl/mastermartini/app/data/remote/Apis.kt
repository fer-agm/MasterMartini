package cl.mastermartini.app.data.remote

import cl.mastermartini.app.BuildConfig
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Direcciones base. Deben terminar en "/". */
object RemoteConfig {
    /**
     * Host del computador donde corren los microservicios. NO se edita aquí: sale de la propiedad
     * `serverHost` de gradle.properties (emulador: 10.0.2.2; celular real: la IP del computador en el WiFi).
     * El mismo valor se usa para permitir HTTP hacia ese host (ver app/build.gradle.kts).
     */
    val SERVER_HOST: String = BuildConfig.SERVER_HOST

    /** martini-contact-service: usuarios, inicio de sesión y mensajes de contacto. */
    val CONTACT_SERVICE_URL: String = "http://$SERVER_HOST:8080/"

    /** martini-content-service: recetas y publicaciones (feed). */
    val CONTENT_SERVICE_URL: String = "http://$SERVER_HOST:8081/"
}

interface ContactApi {
    @POST("api/contact-messages")
    suspend fun send(@Body body: ContactMessageRequest): ContactMessageDto

    @GET("api/contact-messages")
    suspend fun list(): List<ContactMessageDto>
}

interface UserApi {
    @POST("api/users/register") suspend fun register(@Body body: RegisterRequestDto): UserDto
    @POST("api/users/login") suspend fun login(@Body body: LoginRequestDto): UserDto
    @GET("api/users") suspend fun list(@Query("role") role: String?): List<UserDto>
    @PUT("api/users/{id}/quiz") suspend fun saveQuiz(@Path("id") id: Long, @Body body: QuizRequestDto): UserDto
}

/**
 * Recetas y feed. La identidad (quién escribe) viaja en el token JWT que agrega AuthInterceptor:
 * el servidor ya no confía en lo que declare la app.
 */
interface ContentApi {
    @GET("api/recipes") suspend fun recipes(): List<RecipeDto>
    @POST("api/recipes") suspend fun createRecipe(@Body body: RecipeRequestDto): RecipeDto
    @PUT("api/recipes/{id}") suspend fun updateRecipe(@Path("id") id: Long, @Body body: RecipeRequestDto): RecipeDto
    @DELETE("api/recipes/{id}") suspend fun deleteRecipe(@Path("id") id: Long)

    @GET("api/posts") suspend fun posts(): List<PostDto>
    @POST("api/posts") suspend fun createPost(@Body body: PostRequestDto): PostDto
    @PUT("api/posts/{id}") suspend fun updatePost(@Path("id") id: Long, @Body body: PostRequestDto): PostDto
    @DELETE("api/posts/{id}") suspend fun deletePost(@Path("id") id: Long)
}
