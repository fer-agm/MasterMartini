package cl.mastermartini.app.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Único punto de acceso a la red. Todas las funciones devuelven Result para que
 * la interfaz decida cómo mostrar el error (nunca lanzan excepciones hacia la UI).
 */
class RemoteRepository(
    private val dessertApi: DessertApi,
    private val contactApi: ContactApi
) {
    /** Postres del mundo desde la API externa TheMealDB. */
    suspend fun dessertIdeas(): Result<List<DessertIdea>> = safe {
        dessertApi.byCategory("Dessert").meals.orEmpty().mapNotNull { m ->
            val id = m.idMeal?.takeIf { it.isNotBlank() }
            val title = m.strMeal?.takeIf { it.isNotBlank() }
            if (id == null || title == null) null else DessertIdea(id, title, m.strMealThumb.orEmpty())
        }
    }

    /** Envía el formulario de contacto al microservicio Spring Boot. */
    suspend fun sendContactMessage(name: String, email: String, message: String): Result<ContactMessage> = safe {
        contactApi.send(ContactMessageRequest(name, email, message)).toDomain()
    }

    /** Lista los mensajes recibidos por el microservicio (los más nuevos primero). */
    suspend fun contactMessages(): Result<List<ContactMessage>> = safe {
        contactApi.list().map { it.toDomain() }
    }

    private fun ContactMessageDto.toDomain() = ContactMessage(
        id = id ?: 0L, name = name.orEmpty(), email = email.orEmpty(),
        message = message.orEmpty(), createdAt = createdAt.orEmpty()
    )

    private suspend fun <T> safe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e                       // no tragarse la cancelación de corrutinas
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        fun create(
            dessertBaseUrl: String = RemoteConfig.DESSERT_API_URL,
            contactBaseUrl: String = RemoteConfig.CONTACT_SERVICE_URL
        ): RemoteRepository {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            fun retrofit(base: String) = Retrofit.Builder()
                .baseUrl(base).client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            return RemoteRepository(
                retrofit(dessertBaseUrl).create(DessertApi::class.java),
                retrofit(contactBaseUrl).create(ContactApi::class.java)
            )
        }
    }
}
