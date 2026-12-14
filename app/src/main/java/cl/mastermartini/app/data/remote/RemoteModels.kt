package cl.mastermartini.app.data.remote

// ===== Microservicio Spring Boot (martini-contact-service) =====
data class ContactMessageRequest(val name: String, val email: String, val message: String)
data class ContactMessageDto(
    val id: Long?, val name: String?, val email: String?, val message: String?, val createdAt: String?
)

// ===== Modelos que usa la app (ya limpios, sin nulos) =====
data class ContactMessage(val id: Long, val name: String, val email: String, val message: String, val createdAt: String)

// Usuarios e inicio de sesión. UserDto.token (JWT) solo viene en las respuestas de registro y login.
data class RegisterRequestDto(val name: String, val email: String, val password: String, val role: String,
                              val phone: String, val rut: String, val businessType: String, val businessSize: String, val accessCode: String)
data class LoginRequestDto(val email: String, val password: String)
data class QuizRequestDto(val answers: String)
data class UserDto(val id: Long?, val name: String?, val email: String?, val role: String?, val phone: String?,
                   val rut: String?, val businessType: String?, val businessSize: String?, val quizAnswers: String?,
                   val token: String? = null)

// ===== Microservicio de contenido (martini-content-service): recetas y feed =====
// El autor lo define el servidor a partir del token; por eso las solicitudes no lo incluyen.
data class RecipeDto(
    val id: Long?, val title: String?, val category: String?, val description: String?,
    val ingredients: String?, val steps: String?, val videoUrl: String?,
    val authorId: Long?, val authorName: String?, val createdAt: Long?
)
data class RecipeRequestDto(
    val title: String, val category: String, val description: String, val ingredients: String,
    val steps: String, val videoUrl: String
)
data class PostDto(
    val id: Long?, val title: String?, val body: String?, val videoUrl: String?,
    val authorName: String?, val createdAt: Long?
)
data class PostRequestDto(val title: String, val body: String, val videoUrl: String)
