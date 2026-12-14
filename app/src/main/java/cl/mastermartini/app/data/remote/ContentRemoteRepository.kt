package cl.mastermartini.app.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Acceso al microservicio de recetas y feed. Nunca lanza excepciones: devuelve Result. */
class ContentRemoteRepository(private val api: ContentApi) {

    suspend fun recipes(): Result<List<RecipeDto>> = safe { api.recipes() }
    suspend fun posts(): Result<List<PostDto>> = safe { api.posts() }

    suspend fun createRecipe(body: RecipeRequestDto): Result<RecipeDto> = safe { api.createRecipe(body) }
    suspend fun updateRecipe(id: Long, body: RecipeRequestDto): Result<RecipeDto> = safe { api.updateRecipe(id, body) }
    suspend fun deleteRecipe(id: Long): Result<Unit> = safe { api.deleteRecipe(id) }

    suspend fun createPost(body: PostRequestDto): Result<PostDto> = safe { api.createPost(body) }
    suspend fun updatePost(id: Long, body: PostRequestDto): Result<PostDto> = safe { api.updatePost(id, body) }
    suspend fun deletePost(id: Long): Result<Unit> = safe { api.deletePost(id) }

    private suspend fun <T> safe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        fun create(baseUrl: String = RemoteConfig.CONTENT_SERVICE_URL): ContentRemoteRepository {
            val retrofit = Retrofit.Builder().baseUrl(baseUrl).client(Http.client)
                .addConverterFactory(GsonConverterFactory.create()).build()
            return ContentRemoteRepository(retrofit.create(ContentApi::class.java))
        }
    }
}
