package cl.mastermartini.app

import android.app.Application
import android.content.Context
import cl.mastermartini.app.data.AppDatabase
import cl.mastermartini.app.data.Repository
import cl.mastermartini.app.data.SettingsStore
import cl.mastermartini.app.data.remote.SessionToken
import cl.mastermartini.app.viewmodel.Remote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AppContainer(ctx: Context) {
    val db = AppDatabase.build(ctx)
    // Una sola instancia de acceso a cada microservicio para toda la app
    val repo = Repository(db, Remote.users, Remote.content)
    val settings = SettingsStore(ctx)
}

class MartiniApp : Application() {
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Se lee el token guardado antes de que arranque la primera sincronización (lectura mínima y única)
        SessionToken.value = runBlocking { container.settings.prefs.first().token }
        CoroutineScope(Dispatchers.IO).launch { container.repo.seedIfEmpty() }
    }
}

val Application.container: AppContainer get() = (this as MartiniApp).container
