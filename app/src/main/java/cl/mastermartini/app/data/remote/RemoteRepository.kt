package cl.mastermartini.app.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Acceso al formulario de contacto (martini-contact-service). Todas las funciones devuelven Result
 * para que la interfaz decida cómo mostrar el error (nunca lanzan excepciones hacia la UI).
 */
class RemoteRepository(private val contactApi: ContactApi) {

    /** Envía el formulario de contacto al microservicio Spring Boot. */
    suspend fun sendContactMessage(name: String, email: String, message: String): Result<ContactMessage> = safe {
        contactApi.send(ContactMessageRequest(name, email, message)).toDomain()
    }

    /** Lista los mensajes recibidos por el microservicio (los más nuevos primero). Solo Marketing. */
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
        fun create(contactBaseUrl: String = RemoteConfig.CONTACT_SERVICE_URL): RemoteRepository {
            val retrofit = Retrofit.Builder()
                .baseUrl(contactBaseUrl).client(Http.client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            return RemoteRepository(retrofit.create(ContactApi::class.java))
        }
    }
}
