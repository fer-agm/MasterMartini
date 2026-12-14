package cl.mastermartini.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.mastermartini.app.container
import cl.mastermartini.app.data.*
import cl.mastermartini.app.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import retrofit2.HttpException

sealed interface Session {
    data object Loading : Session
    data object Out : Session
    data class In(val user: UserEntity) : Session
}

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.container.repo
    private val settings = app.container.settings

    val loginForm = Forms.login()
    val registerForm = Forms.register()
    var error by mutableStateOf<String?>(null); private set
    /** true cuando el error fue de conexión: la pantalla muestra el botón "Reintentar". */
    var canRetry by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set

    @OptIn(ExperimentalCoroutinesApi::class)
    val session: StateFlow<Session> = settings.prefs.map { it.userId }.distinctUntilChanged()
        .flatMapLatest { id ->
            if (id < 0) flowOf<Session>(Session.Out)
            else repo.observeUser(id).map<UserEntity?, Session> { u -> if (u == null) Session.Out else Session.In(u) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Session.Loading)

    fun clearError() { error = null; canRetry = false }

    /** El inicio de sesión se valida en el servidor; sin conexión solo entran cuentas ya guardadas en este teléfono. */
    fun login(onInvalid: () -> Unit) {
        if (loading) return
        if (!loginForm.validateAll()) { onInvalid(); return }
        viewModelScope.launch {
            loading = true
            when (val r = repo.login(loginForm.value("email"), loginForm.value("password"))) {
                is AuthResult.Ok -> { error = null; canRetry = false; settings.setSession(r.user.id, r.token); loginForm.reset() }
                is AuthResult.Failed -> { error = r.message; canRetry = r.retryable; onInvalid() }
            }
            loading = false
        }
    }

    /** Crear una cuenta requiere el servidor: así todos los usuarios quedan en la base de datos central. */
    fun register(onInvalid: () -> Unit) {
        if (loading) return
        val f = registerForm
        if (!f.validateAll()) { onInvalid(); return }
        viewModelScope.launch {
            loading = true
            val role = f.value("role")
            val client = role == UserRole.CLIENT.name
            val result = repo.register(
                UserEntity(
                    name = f.value("name").trim(), email = f.value("email"), passwordHash = "",
                    role = role, phone = f.value("phone"),
                    rut = if (client) f.value("rut") else "",
                    businessType = if (client) f.value("businessType") else "",
                    businessSize = if (client) f.value("businessSize") else ""
                ),
                f.value("password"), f.value("code")
            )
            when (result) {
                is AuthResult.Ok -> { error = null; canRetry = false; settings.setSession(result.user.id, result.token); registerForm.reset() }
                is AuthResult.Failed -> { error = result.message; canRetry = result.retryable; onInvalid() }
            }
            loading = false
        }
    }

    fun logout() { viewModelScope.launch { settings.clearSession() } }

    /** El servidor rechazó el token (venció): se cierra la sesión y la pantalla de inicio avisa el motivo. */
    fun expireSession() {
        error = "Tu sesión expiró. Inicia sesión de nuevo."
        canRetry = false
        logout()
    }
}

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val s = app.container.settings
    val prefs: StateFlow<Prefs> = s.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, Prefs())
    fun setScale(v: Float) { viewModelScope.launch { s.setScale(v) } }
    fun setContrast(v: Boolean) { viewModelScope.launch { s.setContrast(v) } }
    fun setHaptics(v: Boolean) { viewModelScope.launch { s.setHaptics(v) } }
    fun resetAll() { viewModelScope.launch { s.setScale(1f); s.setContrast(false); s.setHaptics(true) } }
}

class ContentViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.container.repo
    private fun <T> Flow<T>.state(init: T) = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), init)

    val recipes = repo.observeRecipes().state(emptyList())
    val posts = repo.observePosts().state(emptyList())
    val clients = repo.observeClients().state(emptyList())

    val recipeForm = Forms.recipe()
    val postForm = Forms.post()
    val contactForm = Forms.contact()

    /** true cuando la última sincronización con el servidor falló: se muestra la copia guardada en el teléfono. */
    var offline by mutableStateOf(false); private set

    /** Mensaje para mostrar al usuario (Snackbar) cuando una escritura en el servidor falla. */
    var notice by mutableStateOf<String?>(null); private set
    fun consumeNotice() { notice = null }

    /** true si el servidor rechazó el token (sesión vencida): la pantalla principal cierra la sesión. */
    var unauthorized by mutableStateOf(false); private set
    fun clearUnauthorized() { unauthorized = false }

    private var busy = false

    /** Trae recetas y publicaciones del servidor. La pantalla la llama cada pocos segundos mientras está abierta. */
    suspend fun sync() {
        val result = repo.syncContent()
        offline = result.isFailure
        unauthorized = (result.exceptionOrNull() as? HttpException)?.code() == 401
    }

    /** Panel de Marketing: clientes de la base central. */
    suspend fun refreshClients() { repo.refreshClients() }

    fun recipe(id: Long) = repo.observeRecipe(id)
    fun favorites(userId: Long) = repo.observeFavorites(userId)
    fun toggleFavorite(userId: Long, recipeId: Long, isFav: Boolean) {
        viewModelScope.launch { repo.toggleFavorite(userId, recipeId, isFav) }
    }

    /** Ejecuta una escritura contra el servidor; si falla muestra el motivo y no cierra la pantalla. */
    private fun write(onInvalid: () -> Unit, onDone: () -> Unit, action: suspend () -> Outcome) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            when (val o = action()) {
                Outcome.Done -> onDone()
                is Outcome.Failed -> { notice = o.message; onInvalid() }
            }
            busy = false
        }
    }

    fun saveRecipe(user: UserEntity, onInvalid: () -> Unit, onDone: () -> Unit) {
        val f = recipeForm
        if (!f.validateAll()) { onInvalid(); return }
        write(onInvalid, { f.reset(); onDone() }) {
            repo.addRecipe(RecipeEntity(
                title = f.value("title").trim(), category = f.value("category"),
                description = f.value("description").trim(), ingredients = f.value("ingredients").trim(),
                steps = f.value("steps").trim(), videoUrl = f.value("videoUrl").trim(),
                authorId = user.id, authorName = user.name))
        }
    }

    fun prepareEdit(r: RecipeEntity) {
        val f = recipeForm
        f.reset()
        f.set("title", r.title)
        f.set("category", r.category)
        f.set("description", r.description)
        f.set("ingredients", r.ingredients)
        f.set("steps", r.steps)
        f.set("videoUrl", r.videoUrl)
    }

    fun updateRecipe(original: RecipeEntity, onInvalid: () -> Unit, onDone: () -> Unit) {
        val f = recipeForm
        if (!f.validateAll()) { onInvalid(); return }
        write(onInvalid, { f.reset(); onDone() }) {
            // copy() conserva id, autor y fecha de creación
            repo.updateRecipe(original.copy(
                title = f.value("title").trim(), category = f.value("category"),
                description = f.value("description").trim(), ingredients = f.value("ingredients").trim(),
                steps = f.value("steps").trim(), videoUrl = f.value("videoUrl").trim()))
        }
    }

    fun savePost(user: UserEntity, onInvalid: () -> Unit, onDone: () -> Unit) {
        val f = postForm
        if (!f.validateAll()) { onInvalid(); return }
        write(onInvalid, { f.reset(); onDone() }) {
            repo.addPost(PostEntity(title = f.value("title").trim(), body = f.value("body").trim(),
                videoUrl = f.value("videoUrl").trim(), authorName = user.name))
        }
    }

    fun prepareEditPost(p: PostEntity) {
        val f = postForm
        f.reset()
        f.set("title", p.title)
        f.set("body", p.body)
        f.set("videoUrl", p.videoUrl)
    }

    fun updatePost(original: PostEntity, onInvalid: () -> Unit, onDone: () -> Unit) {
        val f = postForm
        if (!f.validateAll()) { onInvalid(); return }
        write(onInvalid, { f.reset(); onDone() }) {
            // copy() conserva id, autor y fecha original
            repo.updatePost(original.copy(
                title = f.value("title").trim(), body = f.value("body").trim(),
                videoUrl = f.value("videoUrl").trim()))
        }
    }

    fun deleteRecipe(id: Long) {
        write(onInvalid = {}, onDone = {}) { repo.deleteRecipe(id) }
    }

    fun deletePost(id: Long) {
        write(onInvalid = {}, onDone = {}) { repo.deletePost(id) }
    }
}

class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.container.repo

    var step by mutableIntStateOf(0); private set
    val selected = mutableStateMapOf<Int, Set<Int>>()
    val canContinue: Boolean get() = selected[step].orEmpty().isNotEmpty()

    fun startQuiz() { step = 0; selected.clear() }
    fun toggle(opt: Int) {
        val cur = selected[step].orEmpty()
        selected[step] = if (QuizData.questions[step].multi) { if (opt in cur) cur - opt else cur + opt } else setOf(opt)
    }
    fun back() { if (step > 0) step-- }
    fun next(userId: Long, onDone: () -> Unit) {
        if (step < QuizData.questions.lastIndex) step++
        else viewModelScope.launch { repo.saveQuiz(userId, QuizData.encode(selected)); onDone() }
    }

    fun savePhoto(user: UserEntity, bmp: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(getApplication<Application>().filesDir, "profile_${user.id}_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            user.photoPath?.let { File(it).delete() }
            repo.savePhoto(user.id, file.absolutePath)
        }
    }
}
