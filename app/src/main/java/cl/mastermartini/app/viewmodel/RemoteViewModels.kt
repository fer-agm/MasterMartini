package cl.mastermartini.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mastermartini.app.data.remote.ContactMessage
import cl.mastermartini.app.data.remote.ContentRemoteRepository
import cl.mastermartini.app.data.remote.DessertIdea
import cl.mastermartini.app.data.remote.RemoteRepository
import cl.mastermartini.app.data.remote.UserRemoteRepository
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** Los tres estados posibles de cualquier pantalla que carga datos de la red. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
}

/** Una sola instancia de acceso a la red para toda la app. */
object Remote {
    val repo: RemoteRepository by lazy { RemoteRepository.create() }
    val users: UserRemoteRepository by lazy { UserRemoteRepository.create() }
    val content: ContentRemoteRepository by lazy { ContentRemoteRepository.create() }
}

internal fun Throwable.friendlyMessage(): String = when (this) {
    is HttpException -> "El servidor respondió con un error (${code()})."
    is IOException -> "Sin conexión con el servidor. Revisa tu internet o que el servicio esté encendido."
    else -> "No se pudo completar la operación."
}

/** Pantalla "Ideas del mundo": consume la API externa TheMealDB. */
class IdeasViewModel(private val repo: RemoteRepository = Remote.repo) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<DessertIdea>>>(UiState.Loading)
    val state: StateFlow<UiState<List<DessertIdea>>> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            repo.dessertIdeas().fold(
                onSuccess = { _state.value = UiState.Success(it) },
                onFailure = { _state.value = UiState.Error(it.friendlyMessage()) }
            )
        }
    }
}

/** Formulario de contacto + bandeja de mensajes (Marketing): consume el microservicio Spring Boot. */
class ContactSyncViewModel(private val repo: RemoteRepository = Remote.repo) : ViewModel() {
    var sending by mutableStateOf(false); private set

    private val _messages = MutableStateFlow<UiState<List<ContactMessage>>>(UiState.Loading)
    val messages: StateFlow<UiState<List<ContactMessage>>> = _messages.asStateFlow()

    fun send(name: String, email: String, message: String, onResult: (Boolean) -> Unit) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            val ok = repo.sendContactMessage(name.trim(), email.trim(), message.trim()).isSuccess
            sending = false
            onResult(ok)
        }
    }

    fun refresh() {
        _messages.value = UiState.Loading
        viewModelScope.launch {
            repo.contactMessages().fold(
                onSuccess = { _messages.value = UiState.Success(it) },
                onFailure = { _messages.value = UiState.Error(it.friendlyMessage()) }
            )
        }
    }
}
