@file:OptIn(ExperimentalMaterial3Api::class)

package cl.mastermartini.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import cl.mastermartini.app.data.UserEntity
import cl.mastermartini.app.ui.components.LocalHaptics
import cl.mastermartini.app.ui.screens.*
import cl.mastermartini.app.ui.theme.MartiniTheme
import cl.mastermartini.app.viewmodel.*
import kotlinx.coroutines.delay



class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings: SettingsViewModel = viewModel()
            val prefs by settings.prefs.collectAsState()
            MartiniTheme(prefs) {
                CompositionLocalProvider(LocalHaptics provides prefs.haptics) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { AppRoot(settings) }
                }
            }
        }
    }
}

@Composable
private fun AppRoot(settings: SettingsViewModel) {
    val auth: AuthViewModel = viewModel()
    val session by auth.session.collectAsState()
    when (val s = session) {
        Session.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        Session.Out -> AuthNav(auth)
        is Session.In -> MainNav(s.user, auth, settings)
    }
}

@Composable
private fun AuthNav(auth: AuthViewModel) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "login", enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
        composable("login") { LoginScreen(auth) { auth.clearError(); nav.navigate("register") } }
        composable("register") { RegisterScreen(auth) { auth.clearError(); nav.popBackStack() } }
    }
}

/** Cada cuánto consultan los dispositivos al servidor por cambios (recetas, feed, clientes). */
private const val SYNC_INTERVAL_MS = 10_000L

/** Ejecuta [action] ahora y luego cada [intervalMs] mientras la app esté visible; se detiene al ir a segundo plano. */
@Composable
private fun PollWhileStarted(intervalMs: Long, action: suspend () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val current by rememberUpdatedState(action)
    LaunchedEffect(owner, intervalMs) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                current()
                delay(intervalMs)
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

/* Elegir entre construcción y croissant para el módulo de recetas!! */
private val tabs = listOf(
    Tab("feed", "Inicio", Icons.Filled.Home),
//    Tab("courses","Cursos", Icons.Filled.BakeryDining),
//    Tab("courses","Cursos", Icons.Filled.Construction),
    Tab("recipes", "Recetas", Icons.Filled.RestaurantMenu),
    Tab("profile", "Perfil", Icons.Filled.Person),
    Tab("accessibility", "Accesibilidad", Icons.Filled.Accessibility)
)

private fun titleFor(route: String?) = when {
    route == null -> ""
    route.startsWith("recipe/") -> "Receta"
    route.startsWith("recipe_edit/") -> "Editar receta"
    route.startsWith("post_edit/") -> "Editar publicación"
    else -> when (route) {
        "feed" -> "Master Martini";"ideas"->"Ideas del mundo";"messages"->"Mensajes recibidos" ; "recipes" -> "Recetas"; "profile" -> "Mi perfil"
        "accessibility" -> "Accesibilidad"; "recipe_form" -> "Nueva receta"; "post_form" -> "Nueva publicación"
        "quiz" -> "Encuesta de intereses"; "contact" -> "Contacto"; "dashboard" -> "Panel de segmentación"
        //"courses" -> "Cursos"
        else -> ""
    }
}
fun openWhatsApp(
    context: Context,
    phone: String,
    message: String = "Hola Master Martini, tengo una consulta..."
) {
    val number = phone.filter { it.isDigit() }
    val text = Uri.encode(message)
    val urls = listOf(
        "https://api.whatsapp.com/send?phone=$number&text=$text",
        "https://wa.me/$number?text=$text"
    )

    for (url in urls) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            return
        } catch (_: ActivityNotFoundException) {
        }
    }

    Toast.makeText(context, "No se pudo abrir WhatsApp en este dispositivo", Toast.LENGTH_SHORT).show()
}


@Composable
private fun MainNav(user: UserEntity, auth: AuthViewModel, settings: SettingsViewModel) {
    val nav = rememberNavController()
    val content: ContentViewModel = viewModel()
    val profile: ProfileViewModel = viewModel()
    val prefs by settings.prefs.collectAsState()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isTab = tabs.any { it.route == route }

    // Recetas y feed: se actualizan solos desde el servidor en todos los dispositivos
    PollWhileStarted(SYNC_INTERVAL_MS) { content.sync() }

    // Errores al guardar/eliminar contra el servidor
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(content.notice) {
        content.notice?.let { snackbar.showSnackbar(it); content.consumeNotice() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(titleFor(route)) },
                navigationIcon = {
                    if (!isTab) IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                },
                actions = {
                    if (route == "recipes") IconButton(onClick = { nav.navigate("ideas") }) {
                        Icon(Icons.Filled.Lightbulb, "Ideas de postres del mundo")
                    }
                    if (user.role == "MARKETING" && route != "messages") IconButton(onClick = { nav.navigate("messages") }) {
                        Icon(Icons.Filled.Inbox, "Mensajes de contacto recibidos")
                    }
                    if (route != "contact") IconButton(onClick = { nav.navigate("contact") }) { Icon(Icons.Filled.SupportAgent, "Contacto de la marca") }
                }
            )
        },
        bottomBar = {
            if (isTab) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = { nav.navigate(t.route) { popUpTo("feed") { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(t.icon, null) }, label = { Text(t.label) }
                    )
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
        if (content.offline) Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
            Text("Sin conexión con el servidor · mostrando contenido guardado",
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer)
        }
        NavHost(nav, startDestination = "feed", modifier = Modifier.weight(1f).fillMaxWidth(),
            enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
            composable("feed") {
                FeedScreen(user, content,
                    onNewPost = { content.postForm.reset(); nav.navigate("post_form") },   // limpia restos de una edición
                    onEditPost = { id -> nav.navigate("post_edit/$id") },
                    onQuiz = { nav.navigate("quiz") })
            }
            composable("post_edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments!!.getLong("id")
                val posts by content.posts.collectAsState()
                posts.firstOrNull { it.id == id }?.let { PostFormScreen(user, content, editing = it) { nav.popBackStack() } }
            }
            composable("ideas") { IdeasScreen() }
            composable("messages") { MessagesScreen() }
            composable("recipes") { RecipesScreen(user, content, onOpen = { nav.navigate("recipe/$it") }, onNew = { content.recipeForm.reset(); nav.navigate("recipe_form") }) }
            composable("recipe/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments!!.getLong("id")
                RecipeDetailScreen(id, user, content, onEdit = { nav.navigate("recipe_edit/$id") }) { nav.popBackStack() }
            }
            composable("recipe_edit/{id}", arguments = listOf(navArgument("id") {type = NavType.LongType})) { entry ->
                val id = entry.arguments!!.getLong("id")
                val recipe by remember(id) { content.recipe(id) }.collectAsState(null)
                recipe?.let { RecipeFormScreen(user, content, editing = it) { nav.popBackStack() } }

            }
            composable("recipe_form") { RecipeFormScreen(user, content) { nav.popBackStack() } }
            composable("post_form") { PostFormScreen(user, content) { nav.popBackStack() } }
            composable("profile") {
                ProfileScreen(user, profile, onQuiz = { nav.navigate("quiz") }, onContact = { nav.navigate("contact") },
                    onDashboard = { nav.navigate("dashboard") }, onLogout = { auth.logout() })
            }
            composable("quiz") { QuizScreen(user, profile) { nav.popBackStack() } }
            composable("accessibility") { AccessibilityScreen(prefs, settings) }
         //   composable("contact") { ContactScreen(user, content,) }
            composable("dashboard") {
                PollWhileStarted(SYNC_INTERVAL_MS) { content.refreshClients() }
                DashboardScreen(content)
            }
            composable("contact") { ContactScreen(user, content, ::openWhatsApp) }

//            composable("courses") { CoursesScreen(content) }
        }
        }
    }
}
