package cl.mastermartini.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/** Direcciones base. Deben terminar en "/". */
object RemoteConfig {
    /** API externa pública y gratuita (no requiere clave). */
    const val DESSERT_API_URL = "https://www.themealdb.com/"

    const val CONTACT_SERVICE_URL = "http://10.0.2.2:8080/"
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
