package cl.mastermartini.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.mastermartini.app.data.remote.ContactMessage
import cl.mastermartini.app.nativeaccess.openUrl
import cl.mastermartini.app.viewmodel.ContactSyncViewModel
import cl.mastermartini.app.viewmodel.IdeasViewModel
import cl.mastermartini.app.viewmodel.UiState
import coil.compose.AsyncImage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ---------------------------------------------------------------------------
// Ideas del mundo  →  API externa (TheMealDB)
// ---------------------------------------------------------------------------
@Composable
fun IdeasScreen(vm: IdeasViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val ctx = LocalContext.current

    when (val s = state) {
        is UiState.Loading -> CenteredBox { CircularProgressIndicator() }
        is UiState.Error -> ErrorBox(s.message, onRetry = vm::load)
        is UiState.Success -> LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ideas de postres del mundo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Datos en vivo desde TheMealDB (API externa). Toca una idea para ver su receta completa.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (s.data.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text("No hay ideas disponibles por ahora.") }
            }
            items(s.data, key = { it.id }) { idea ->
                Card(Modifier.fillMaxWidth().clickable(onClickLabel = "Abrir ${idea.title}") { openUrl(ctx, idea.pageUrl) }) {
                    Column {
                        AsyncImage(
                            model = idea.imageUrl, contentDescription = idea.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                        )
                        Text(
                            idea.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Mensajes de contacto (Marketing)  →  microservicio Spring Boot
// ---------------------------------------------------------------------------
@Composable
fun MessagesScreen(vm: ContactSyncViewModel = viewModel()) {
    val state by vm.messages.collectAsState()
    LaunchedEffect(Unit) { vm.refresh() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mensajes de contacto", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Recibidos por el microservicio Spring Boot", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, "Actualizar mensajes") }
        }
        when (val s = state) {
            is UiState.Loading -> CenteredBox { CircularProgressIndicator() }
            is UiState.Error -> ErrorBox(s.message, onRetry = vm::refresh)
            is UiState.Success ->
                if (s.data.isEmpty()) CenteredBox { Text("Aún no hay mensajes.") }
                else LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) { items(s.data, key = { it.id }) { MessageCard(it) } }
        }
    }
}

@Composable
private fun MessageCard(m: ContactMessage) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(m.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(m.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Text(m.message, style = MaterialTheme.typography.bodyLarge)
            Text(prettyDate(m.createdAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())
private fun prettyDate(iso: String): String = runCatching { dateFormat.format(Instant.parse(iso)) }.getOrDefault(iso)

// ---------------------------------------------------------------------------
@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit) {
    CenteredBox {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onRetry) { Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Reintentar") }
        }
    }
}
