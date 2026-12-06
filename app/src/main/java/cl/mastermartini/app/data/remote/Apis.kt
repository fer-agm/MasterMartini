package cl.mastermartini.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Direcciones base. Deben terminar en "/". */
object RemoteConfig {
    /** API externa pública y gratuita (no requiere clave). */
    const val DESSERT_API_URL = "https://www.themealdb.com/"

    /**
     * IP del computador donde corren los microservicios.
     *  - Emulador de Android Studio: "10.0.2.2"
     *  - Celular real: la IPv4 del WiFi del computador (ipconfig). Debe estar también en res/xml/network_security_config.xml
     */
    const val SERVER_HOST = "192.168.100.4"
//    wifi iphone
//    const val SERVER_HOST = "172.20.10.2"


    /** martini-contact-service: usuarios y mensajes de contacto. */
    const val CONTACT_SERVICE_URL = "http://$SERVER_HOST:8080/"

    /** martini-content-service: recetas y publicaciones (feed). */
    const val CONTENT_SERVICE_URL = "http://$SERVER_HOST:8081/"
}

interface DessertApi {
    @GET("api/json/v1/1/filter.php")
    suspend fun byCategory(@Query("c") category: String): MealsResponse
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

/** Recetas y feed. Las escrituras llevan quién las hace (el servidor aplica las reglas por rol). */
interface ContentApi {
    @GET("api/recipes") suspend fun recipes(): List<RecipeDto>
    @POST("api/recipes")
    suspend fun createRecipe(
        @Header("X-User-Id") userId: Long, @Header("X-User-Role") role: String, @Body body: RecipeRequestDto
    ): RecipeDto
    @PUT("api/recipes/{id}")
    suspend fun updateRecipe(
        @Path("id") id: Long, @Header("X-User-Id") userId: Long, @Header("X-User-Role") role: String,
        @Body body: RecipeRequestDto
    ): RecipeDto
    @DELETE("api/recipes/{id}")
    suspend fun deleteRecipe(@Path("id") id: Long, @Header("X-User-Id") userId: Long, @Header("X-User-Role") role: String)

    @GET("api/posts") suspend fun posts(): List<PostDto>
    @POST("api/posts")
    suspend fun createPost(
        @Header("X-User-Id") userId: Long, @Header("X-User-Role") role: String, @Body body: PostRequestDto
    ): PostDto
    @PUT("api/posts/{id}")
    suspend fun updatePost(
        @Path("id") id: Long, @Header("X-User-Id") userId: Long, @Header("X-User-Role") role: String,
        @Body body: PostRequestDto
    ): PostDto
    @DELETE("api/posts/{id}")
    suspend fun deletePost(@Path("id") id: Long, @Header("X-User-Id") userId: Long, @Header("X-User-Role") role: String)
}
