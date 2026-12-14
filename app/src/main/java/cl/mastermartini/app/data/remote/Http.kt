package cl.mastermartini.app.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

/**
 * Token de sesión (JWT) del usuario actual. Lo entrega el servidor al iniciar sesión, lo guarda
 * SettingsStore y lo lee [AuthInterceptor]. Es null si no hay sesión con el servidor (p. ej. entró sin conexión).
 */
object SessionToken {
    @Volatile
    var value: String? = null
}

/** Agrega "Authorization: Bearer <token>" a cada solicitud cuando hay sesión con el servidor. */
class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = SessionToken.value
        val request = if (token.isNullOrBlank()) chain.request()
        else chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        return chain.proceed(request)
    }
}

/** Cliente HTTP compartido por todos los accesos a los microservicios. */
object Http {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor())
            .build()
    }
}
