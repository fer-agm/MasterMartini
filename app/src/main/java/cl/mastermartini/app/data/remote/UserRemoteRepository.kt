package cl.mastermartini.app.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class UserRemoteRepository(private val api: UserApi) {
    suspend fun register(name: String, email: String, password: String, role: String, phone: String,
                         rut: String, businessType: String, businessSize: String, accessCode: String): Result<UserDto> =
        safe { api.register(RegisterRequestDto(name, email, password, role, phone, rut, businessType, businessSize, accessCode)) }

    suspend fun login(email: String, password: String): Result<UserDto> =
        safe { api.login(LoginRequestDto(email, password)) }

    suspend fun clients(): Result<List<UserDto>> = safe { api.list("CLIENT") }

    suspend fun saveQuiz(id: Long, answers: String): Result<UserDto> = safe { api.saveQuiz(id, QuizRequestDto(answers)) }

    private suspend fun <T> safe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) { throw e }
    catch (e: Exception) { Result.failure(e) }

    companion object {
        fun create(baseUrl: String = RemoteConfig.CONTACT_SERVICE_URL): UserRemoteRepository {
            val retrofit = Retrofit.Builder().baseUrl(baseUrl).client(Http.client)
                .addConverterFactory(GsonConverterFactory.create()).build()
            return UserRemoteRepository(retrofit.create(UserApi::class.java))
        }
    }
}
