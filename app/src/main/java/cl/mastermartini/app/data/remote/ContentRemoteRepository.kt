package cl.mastermartini.app.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Acceso al microservicio de recetas y feed. Nunca lanza excepciones: devuelve Result. */
class ContentRemoteRepository(private val api: ContentApi) {

    suspend fun recipes(): Result<List<RecipeDto>> = safe { api.recipes() }
    suspend fun posts(): Result<List<PostDto>> = safe { api.posts() }

    suspend fun createRecipe(userId: Long, role: String, body: RecipeRequestDto): Result<RecipeDto> =
        safe { api.createRecipe(userId, role, body) }

    suspend fun updateRecipe(id: Long, userId: Long, role: String, body: RecipeRequestDto): Result<RecipeDto> =
        safe { api.updateRecipe(id, userId, role, body) }

    suspend fun deleteRecipe(id: Long, userId: Long, role: String): Result<Unit> =
        safe { api.deleteRecipe(id, userId, role) }

    suspend fun createPost(userId: Long, role: String, body: PostRequestDto): Result<PostDto> =
        safe { api.createPost(userId, role, body) }

    suspend fun updatePost(id: Long, userId: Long, role: String, body: PostRequestDto): Result<PostDto> =
        safe { api.updatePost(id, userId, role, body) }

    suspend fun deletePost(id: Long, userId: Long, role: String): Result<Unit> =
        safe { api.deletePost(id, userId, role) }

    private suspend fun <T> safe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        fun create(baseUrl: String = RemoteConfig.CONTENT_SERVICE_URL): ContentRemoteRepository {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).build()
            val retrofit = Retrofit.Builder().baseUrl(baseUrl).client(client)
                .addConverterFactory(GsonConverterFactory.create()).build()
            return ContentRemoteRepository(retrofit.create(ContentApi::class.java))
        }
    }
}
