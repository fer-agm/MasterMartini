package cl.mastermartini.app.data.remote

// ===== API externa: TheMealDB (https://www.themealdb.com/api.php) =====
data class MealsResponse(val meals: List<MealDto>?)
data class MealDto(val idMeal: String?, val strMeal: String?, val strMealThumb: String?)

// ===== Microservicio Spring Boot (martini-contact-service) =====
data class ContactMessageRequest(val name: String, val email: String, val message: String)
data class ContactMessageDto(
    val id: Long?, val name: String?, val email: String?, val message: String?, val createdAt: String?
)

// ===== Modelos que usa la app (ya limpios, sin nulos) =====
data class DessertIdea(val id: String, val title: String, val imageUrl: String) {
    val pageUrl: String get() = "https://www.themealdb.com/meal/$id"
}

data class ContactMessage(val id: Long, val name: String, val email: String, val message: String, val createdAt: String)
