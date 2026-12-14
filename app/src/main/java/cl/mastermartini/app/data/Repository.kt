package cl.mastermartini.app.data

import androidx.room.withTransaction
import cl.mastermartini.app.data.remote.ContentRemoteRepository
import cl.mastermartini.app.data.remote.PostDto
import cl.mastermartini.app.data.remote.PostRequestDto
import cl.mastermartini.app.data.remote.RecipeDto
import cl.mastermartini.app.data.remote.RecipeRequestDto
import cl.mastermartini.app.data.remote.SessionToken
import cl.mastermartini.app.data.remote.UserDto
import cl.mastermartini.app.data.remote.UserRemoteRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException

sealed interface AuthResult {
    /** [token] es el JWT del servidor; null si se entró sin conexión con una cuenta ya guardada en el teléfono. */
    data class Ok(val user: UserEntity, val token: String?) : AuthResult
    /** [retryable]: el fallo fue de conexión, así que tiene sentido ofrecer "Reintentar". */
    data class Failed(val message: String, val retryable: Boolean = false) : AuthResult
}

/** Resultado de crear/editar/borrar una receta o publicación en el servidor. */
sealed interface Outcome {
    data object Done : Outcome
    data class Failed(val message: String) : Outcome
}

private const val NO_CONNECTION =
    "No hay conexión con el servidor. Revisa tu WiFi y que el servicio de Master Martini esté encendido."

/**
 * Usuarios -> martini-contact-service. Recetas y publicaciones -> martini-content-service.
 * Room funciona como copia local: se lee siempre desde ahí (la pantalla se actualiza sola)
 * y [syncContent] la deja igual a lo que hay en el servidor.
 */
class Repository(
    private val db: AppDatabase,
    private val remote: UserRemoteRepository,
    private val content: ContentRemoteRepository
) {
    /** Evita que una sincronización y una escritura se pisen (p. ej. que reaparezca algo recién borrado). */
    private val contentLock = Mutex()

    /** PBKDF2 es lento a propósito: se calcula fuera del hilo principal. */
    private suspend fun localHash(pass: String): String = withContext(Dispatchers.Default) { PasswordHasher.hash(pass) }

    // ───────────────────────── USUARIOS ─────────────────────────

    suspend fun login(email: String, pass: String): AuthResult {
        val mail = email.trim().lowercase()
        return remote.login(mail, pass).fold(
            onSuccess = { dto -> AuthResult.Ok(cacheUser(dto, localHash(pass)), dto.token) },
            onFailure = { e ->
                when {
                    e is HttpException && e.code() == 401 -> AuthResult.Failed("Correo o contraseña incorrectos")
                    e is IOException -> localLogin(mail, pass)
                    else -> AuthResult.Failed("No se pudo iniciar sesión. Intenta de nuevo.", retryable = true)
                }
            })
    }

    /** Sin conexión solo entran cuentas que ya iniciaron sesión en este teléfono (queda sin token: modo solo lectura). */
    private suspend fun localLogin(email: String, pass: String): AuthResult {
        val u = db.users().byEmail(email)
        val matches = u != null && withContext(Dispatchers.Default) {
            PasswordHasher.verify(pass, u.passwordHash) || PasswordHasher.matchesLegacy(u.email, pass, u.passwordHash)
        }
        if (u == null || !matches) return AuthResult.Failed(NO_CONNECTION, retryable = true)
        if (PasswordHasher.isLegacy(u.passwordHash)) db.users().upsert(u.copy(passwordHash = localHash(pass)))   // migra a PBKDF2 con sal
        return AuthResult.Ok(u, null)
    }

    suspend fun register(u: UserEntity, plainPassword: String, accessCode: String): AuthResult {
        val email = u.email.trim().lowercase()
        return remote.register(u.name, email, plainPassword, u.role, u.phone, u.rut, u.businessType, u.businessSize, accessCode)
            .fold(
                onSuccess = { dto -> AuthResult.Ok(cacheUser(dto, localHash(plainPassword)), dto.token) },
                onFailure = { e ->
                    when {
                        e is HttpException && e.code() == 409 -> AuthResult.Failed("Ese correo ya está registrado")
                        e is HttpException && e.code() == 403 -> AuthResult.Failed("Código de acceso incorrecto")
                        e is HttpException && e.code() == 400 -> AuthResult.Failed("Revisa los datos ingresados")
                        e is IOException -> AuthResult.Failed(NO_CONNECTION, retryable = true)
                        else -> AuthResult.Failed("No se pudo crear la cuenta. Intenta de nuevo.", retryable = true)
                    }
                })
    }

    /** Guarda en Room al usuario que devolvió el servidor, usando el id DEL SERVIDOR y conservando la foto local. */
    private suspend fun cacheUser(dto: UserDto, localHash: String): UserEntity {
        val id = requireNotNull(dto.id) { "El servidor no devolvió id" }
        val entity = UserEntity(
            id = id, name = dto.name.orEmpty(), email = dto.email.orEmpty(), passwordHash = localHash,
            role = dto.role.orEmpty(), phone = dto.phone.orEmpty(), rut = dto.rut.orEmpty(),
            businessType = dto.businessType.orEmpty(), businessSize = dto.businessSize.orEmpty(),
            photoPath = db.users().byId(id)?.photoPath, quizAnswers = dto.quizAnswers.orEmpty())
        db.users().upsert(entity)
        return entity
    }

    /** Panel de Marketing: trae todos los clientes de la base central a Room (la pantalla ya observa Room). */
    suspend fun refreshClients(): Result<Unit> = remote.clients().map { list ->
        val keep = mutableListOf<Long>()
        for (dto in list) {
            val id = dto.id ?: continue
            keep += id
            val old = db.users().byId(id)
            db.users().upsert(UserEntity(
                id = id, name = dto.name.orEmpty(), email = dto.email.orEmpty(),
                passwordHash = old?.passwordHash.orEmpty(),
                role = dto.role.orEmpty(), phone = dto.phone.orEmpty(), rut = dto.rut.orEmpty(),
                businessType = dto.businessType.orEmpty(), businessSize = dto.businessSize.orEmpty(),
                photoPath = old?.photoPath, quizAnswers = dto.quizAnswers.orEmpty()))
        }
        db.users().deleteClientsNotIn(keep)
    }

    suspend fun saveQuiz(id: Long, answers: String): Result<*> {
        db.users().saveQuiz(id, answers)
        return remote.saveQuiz(id, answers)
    }

    fun observeUser(id: Long) = db.users().observe(id)
    fun observeClients() = db.users().observeClients()
    suspend fun savePhoto(id: Long, path: String?) = db.users().savePhoto(id, path)

    // ───────────────────── RECETAS Y FEED (microservicio de contenido) ─────────────────────

    fun observeRecipes() = db.recipes().observeAll()
    fun observeRecipe(id: Long) = db.recipes().observe(id)
    fun observePosts() = db.posts().observeAll()

    /**
     * Deja Room igual al servidor: inserta/actualiza lo que llegó y borra lo que ya no existe
     * (eliminado desde otro dispositivo). Si el servidor no responde, Room queda como estaba.
     * Sin token (sesión abierta sin conexión) no se consulta: hay que iniciar sesión de nuevo.
     */
    suspend fun syncContent(): Result<Unit> = contentLock.withLock {
        if (SessionToken.value.isNullOrBlank()) {
            Result.failure<Unit>(IOException("Sesión sin conexión con el servidor"))
        } else {
            val recipes = content.recipes()
            val posts = content.posts()
            val failure = recipes.exceptionOrNull() ?: posts.exceptionOrNull()
            if (failure != null) Result.failure<Unit>(failure)
            else try {
                db.withTransaction {
                    applyRecipes(recipes.getOrThrow())
                    applyPosts(posts.getOrThrow())
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure<Unit>(e)
            }
        }
    }

    private suspend fun applyRecipes(list: List<RecipeDto>) {
        val entities = list.mapNotNull { it.toEntity() }
        db.recipes().upsertAll(entities)
        val keep = entities.map { it.id }.toSet()
        db.recipes().ids().filterNot { it in keep }.forEach { removeRecipeLocally(it) }
    }

    private suspend fun applyPosts(list: List<PostDto>) {
        val entities = list.mapNotNull { it.toEntity() }
        db.posts().upsertAll(entities)
        val keep = entities.map { it.id }.toSet()
        db.posts().ids().filterNot { it in keep }.forEach { db.posts().delete(it) }
    }

    private suspend fun removeRecipeLocally(id: Long) {
        db.favorites().deleteForRecipe(id)
        db.recipes().delete(id)
    }

    // Las escrituras no llevan al usuario: el servidor lo identifica por el token (y de ahí saca el autor y el rol).

    suspend fun addRecipe(r: RecipeEntity): Outcome = contentLock.withLock {
        content.createRecipe(r.toRequest()).fold(
            onSuccess = { dto -> dto.toEntity()?.let { db.recipes().upsert(it) }; Outcome.Done },
            onFailure = { Outcome.Failed(it.writeError("guardar la receta")) })
    }

    suspend fun updateRecipe(r: RecipeEntity): Outcome = contentLock.withLock {
        content.updateRecipe(r.id, r.toRequest()).fold(
            onSuccess = { dto -> dto.toEntity()?.let { db.recipes().upsert(it) }; Outcome.Done },
            onFailure = { Outcome.Failed(it.writeError("guardar los cambios")) })
    }

    suspend fun deleteRecipe(id: Long): Outcome = contentLock.withLock {
        content.deleteRecipe(id).fold(
            onSuccess = { removeRecipeLocally(id); Outcome.Done },
            onFailure = { e ->
                // 404 = ya la borró otro dispositivo: el resultado que se quería ya se cumplió
                if (e is HttpException && e.code() == 404) { removeRecipeLocally(id); Outcome.Done }
                else Outcome.Failed(e.writeError("eliminar la receta"))
            })
    }

    suspend fun addPost(p: PostEntity): Outcome = contentLock.withLock {
        content.createPost(p.toRequest()).fold(
            onSuccess = { dto -> dto.toEntity()?.let { db.posts().upsert(it) }; Outcome.Done },
            onFailure = { Outcome.Failed(it.writeError("publicar")) })
    }

    suspend fun updatePost(p: PostEntity): Outcome = contentLock.withLock {
        content.updatePost(p.id, p.toRequest()).fold(
            onSuccess = { dto -> dto.toEntity()?.let { db.posts().upsert(it) }; Outcome.Done },
            onFailure = { Outcome.Failed(it.writeError("guardar los cambios")) })
    }

    suspend fun deletePost(id: Long): Outcome = contentLock.withLock {
        content.deletePost(id).fold(
            onSuccess = { db.posts().delete(id); Outcome.Done },
            onFailure = { e ->
                if (e is HttpException && e.code() == 404) { db.posts().delete(id); Outcome.Done }
                else Outcome.Failed(e.writeError("eliminar la publicación"))
            })
    }

    private fun Throwable.writeError(what: String): String = when {
        this is HttpException && code() == 401 -> "Tu sesión expiró o se abrió sin conexión. Cierra sesión y vuelve a entrar para $what."
        this is HttpException && code() == 403 -> "No tienes permiso para $what."
        this is HttpException && code() == 404 -> "Ya no existe en el servidor (otro dispositivo pudo haberlo eliminado)."
        this is HttpException && code() == 400 -> "Los datos no son válidos. Revísalos e intenta de nuevo."
        this is IOException -> "Sin conexión con el servidor. No se pudo $what."
        else -> "No se pudo $what. Intenta de nuevo."
    }

    private fun RecipeEntity.toRequest() = RecipeRequestDto(
        title = title, category = category, description = description, ingredients = ingredients,
        steps = steps, videoUrl = videoUrl)

    private fun PostEntity.toRequest() = PostRequestDto(title = title, body = body, videoUrl = videoUrl)

    private fun RecipeDto.toEntity(): RecipeEntity? {
        val recipeId = this.id ?: return null
        val recipeTitle = this.title ?: return null
        return RecipeEntity(
            id = recipeId, title = recipeTitle, category = category.orEmpty(), description = description.orEmpty(),
            ingredients = ingredients.orEmpty(), steps = steps.orEmpty(), videoUrl = videoUrl.orEmpty(),
            authorId = authorId ?: 0L, authorName = authorName.orEmpty(),
            createdAt = createdAt ?: System.currentTimeMillis())
    }

    private fun PostDto.toEntity(): PostEntity? {
        val postId = this.id ?: return null
        val postTitle = this.title ?: return null
        return PostEntity(
            id = postId, title = postTitle, body = body.orEmpty(), videoUrl = videoUrl.orEmpty(),
            authorName = authorName.orEmpty(), createdAt = createdAt ?: System.currentTimeMillis())
    }

    // ───────────────────────── FAVORITOS (locales a cada dispositivo) ─────────────────────────

    fun observeFavorites(userId: Long): Flow<Set<Long>> = db.favorites().observe(userId).map { it.toSet() }
    suspend fun toggleFavorite(userId: Long, recipeId: Long, isFav: Boolean) {
        if (isFav) db.favorites().delete(userId, recipeId) else db.favorites().insert(FavoriteEntity(userId, recipeId))
    }

    // ───────────────────────── DATOS DE EJEMPLO (primer inicio sin conexión) ─────────────────────────

    suspend fun seedIfEmpty() {
        if (db.users().count() > 0) return
        fun u(name: String, email: String, pass: String, role: String, phone: String,
              rut: String = "", bt: String = "", bs: String = "", quiz: String = "") =
            UserEntity(name = name, email = email, passwordHash = PasswordHasher.hash(pass), role = role,
                phone = phone, rut = rut, businessType = bt, businessSize = bs, quizAnswers = quiz)

        val chefId = db.users().insert(u("Chef Demo", "chef@demo.cl", "Chef1234", "CHEF", "+56 9 1111 1111"))
        db.users().insert(u("Marketing Demo", "mkt@demo.cl", "Mkt12345", "MARKETING", "+56 9 2222 2222"))
        db.users().insert(u("Cliente Demo", "cliente@demo.cl", "Cliente123", "CLIENT", "+56 9 3333 3333",
            "12.345.678-5", "Panadería", "Pequeño"))
        db.users().insert(u("Ana Pastelera", "ana@demo.cl", "Cliente123", "CLIENT", "+56 9 4444 4444",
            "12.345.678-5", "Pastelería", "Mediano",
            "0:Videos técnicos|1:Chocolatería;Pastelería de vitrina|2:Intermedio|3:Cada semana|4:WhatsApp"))
        db.users().insert(u("Luis Heladero", "luis@demo.cl", "Cliente123", "CLIENT", "+56 9 5555 5555",
            "12.345.678-5", "Heladería", "Micro",
            "0:Recetas simples|1:Heladería|2:Estoy comenzando|3:Una vez al mes|4:Correo electrónico"))
        db.users().insert(u("Rosa Panadera", "rosa@demo.cl", "Cliente123", "CLIENT", "+56 9 6666 6666",
            "12.345.678-5", "Panadería", "Micro",
            "0:Cursos de especialidad|1:Bollería;Masas de hoja;Empanadas|2:Profesional|3:Cada 15 días|4:Llamada telefónica"))

        val coffeeBreakVideo = "https://www.youtube.com/watch?v=u-PrzOYszH4"
        val temptVideo = "https://www.youtube.com/watch?v=Wjja1iEHAks"
        val gallinaVideo = "https://www.youtube.com/watch?v=1pTyQObs0DE"
        db.recipes().insert(RecipeEntity(title = "Postre individual con sabor a chocolate, café y avellanas", category = "Chocolatería",
            description = "Master Martini y la chef Rita Busalacchi presentan Coffee Break elaborada con la crema 100% vegetal sin lactosa y chocolate con auténtico sabor a chocolate con leche.",
            ingredients = "100gr Agua\n34gr Chocolate Master Martini 22/24 MG\n25gr Azúcar Blanco\n2gr Pectina\n22gr Café Soluble\n110gr Jarabe de glucosa 42DE\n34gr Master Martini Plant Based Dual de avellanas",
            steps = "Poner todos los ingredientes a derretir a baño maría hasta llegar a ebulalción batiendo ligeramente. Hirviendo nos aseguramos que todos los olores de nuestra preparación se desarrollen y se mezclen, así como activamos la pectina, que nos dará la consistencia final y permitirá una estructura no líquida. Si quieres que quede líquida, puedes no agregarla\nUna vez que hierva, introduce la mezcla a una jarra y vierte una parte en un molde.\nDespués hay que hacer un merengue con aqua faba ???",
            videoUrl = coffeeBreakVideo, authorId = chefId, authorName = "Chef Demo"))


        db.recipes().insert(RecipeEntity(title = "Masa Quebrada de Avellanas", category = "Masas de hoja",
            description = "Master Martini y el chef Valerio Barralis presentan Tentación de Invierno elaborado con Caravella Gran Mora.",
            ingredients = "135gr Margarina Hoja Master Martini\nRalladura de una maranja\n56gr huevos\n38gr Polvo de avellanas.\n68gr Harina floja\n198gr harina floja",
            steps = "Son 17 minutos de vídeo",
            videoUrl = temptVideo, authorId = chefId, authorName = "Chef Demo"))


        db.posts().insert(PostEntity(title = "¡Bienvenidos a Master Martini!",
            body = "Aquí encontrarás recetas, videos técnicos y cursos para tu negocio gastronómico.",
            authorName = "Marketing Demo"))
        db.posts().insert(PostEntity(title = "Gallina de Chocolate con el chef Maurizio Frau",
            body = "Observa como el chef Maurizio Frau crea una gallina de chocolate a mano paso a paso.",
            videoUrl = gallinaVideo, authorName = "Marketing Demo"))
    }
}
