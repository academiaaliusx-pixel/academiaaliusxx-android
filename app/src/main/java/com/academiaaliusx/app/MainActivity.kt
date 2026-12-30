package com.academiaaliusx.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF07131D)
private val Panel = Color(0xFF122536)
private val Cyan = Color(0xFF35E6E0)
private val Muted = Color(0xFFA8B8C6)
private val Gold = Color(0xFFFFC857)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AaxRoot() }
    }
}

@Composable
private fun AaxRoot() {
    val context = LocalContext.current
    val api = remember { AaxApiClient() }
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf<JSONObject?>(null) }
    var authReady by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) }
    var game by remember { mutableStateOf("Beyblade X") }
    var tournaments by remember { mutableStateOf(JSONArray()) }
    var standings by remember { mutableStateOf(JSONArray()) }
    var teams by remember { mutableStateOf(JSONArray()) }
    var profile by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try { user = api.me().optJSONObject("user") }
        catch (e: Exception) { error = e.message ?: "No se pudo comprobar la sesión." }
        authReady = true
    }
    LaunchedEffect(selected, game, refresh, authReady, user?.optInt("id")) {
        if (!authReady) return@LaunchedEffect
        loading = true
        error = null
        try {
            when (selected) {
                1 -> tournaments = api.tournaments()
                2 -> standings = api.standings(game)
                3 -> teams = api.teams()
                4 -> profile = user?.let { api.profile(it.optString("nick")) }
            }
        } catch (e: Exception) { error = e.message ?: "No se han podido cargar los datos de AAX." }
        finally { loading = false }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Gold, background = Ink, surface = Panel)) {
        if (!authReady) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Cyan) }
        } else if (user == null) {
            LoginScreen(loading, error) { identifier, password ->
                scope.launch {
                    loading = true; error = null
                    try {
                        user = api.login(identifier, password).optJSONObject("user")
                        if (user == null) error = "El servidor no ha devuelto la sesión."
                        else { notice = "Sesión iniciada correctamente."; refresh++ }
                    } catch (e: Exception) { error = e.message ?: "No se pudo iniciar sesión." }
                    finally { loading = false }
                }
            }
        } else {
            Scaffold(
                containerColor = Ink,
                bottomBar = {
                    NavigationBar(containerColor = Panel) {
                        val labels = listOf("Inicio", "Torneos", "Ranking", "Equipos", "Perfil")
                        val icons = listOf(Icons.Filled.Home, Icons.Filled.EmojiEvents, Icons.Filled.EmojiEvents, Icons.Filled.Groups, Icons.Filled.Person)
                        labels.forEachIndexed { index, label ->
                            NavigationBarItem(selected == index, { selected = index; error = null; notice = null },
                                icon = { Icon(icons[index], contentDescription = label) }, label = { Text(label, fontSize = 10.sp) })
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    Header { refresh++ }
                    if (error != null) Notice(error!!, true) { error = null }
                    if (notice != null) Notice(notice!!, false) { notice = null }
                    when (selected) {
                        0 -> HomeScreen(user!!) { selected = it }
                        1 -> TournamentsScreen(tournaments, loading) { id, join ->
                            scope.launch {
                                loading = true
                                try { api.tournamentAction(join, id); notice = if (join) "Inscripción realizada." else "Inscripción cancelada."; refresh++ }
                                catch (e: Exception) { error = e.message ?: "No se pudo actualizar la inscripción." }
                                finally { loading = false }
                            }
                        }
                        2 -> RankingScreen(standings, game) { game = it }
                        3 -> TeamsScreen(teams, loading) { id, claim ->
                            scope.launch {
                                loading = true
                                try {
                                    if (claim) api.claimTeam(id) else api.requestTeam(id)
                                    notice = if (claim) "Equipo reclamado." else "Solicitud enviada al capitán."
                                    refresh++
                                } catch (e: Exception) { error = e.message ?: "No se pudo completar la acción." }
                                finally { loading = false }
                            }
                        }
                        else -> ProfileScreen(profile, user!!, loading, { nick ->
                            scope.launch {
                                loading = true
                                try {
                                    val result = api.rename(nick)
                                    user = result.optJSONObject("user") ?: user!!.put("nick", result.optString("nick", nick))
                                    notice = "Nombre actualizado."
                                    refresh++
                                } catch (e: Exception) { error = e.message ?: "No se pudo actualizar el perfil." }
                                finally { loading = false }
                            }
                        }) {
                            scope.launch { try { api.logout() } catch (_: Exception) { }; user = null; profile = null; error = null; notice = null }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onRefresh: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = Cyan, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) { Text("AAX", color = Ink, fontWeight = FontWeight.Black) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("ACADEMIA ALIUS X", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text("COMUNIDAD · JUEGO · COMPETICIÓN", color = Muted, fontSize = 9.sp)
        }
        IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, "Actualizar", tint = Cyan) }
    }
}

@Composable
private fun LoginScreen(loading: Boolean, error: String?, onLogin: (String, String) -> Unit) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("AAX", color = Cyan, fontWeight = FontWeight.Black, fontSize = 48.sp)
        Text("ACADEMIA ALIUS X", fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(8.dp))
        Text("Entra con la misma cuenta que utilizas en la web.", color = Muted)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(identifier, { identifier = it }, label = { Text("Usuario o correo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Contraseña") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error != null) { Spacer(Modifier.height(10.dp)); Text(error, color = Color(0xFFFF8B8B), fontSize = 12.sp) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onLogin(identifier, password) }, enabled = !loading && identifier.isNotBlank() && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Iniciar sesión")
        }
        Spacer(Modifier.height(12.dp))
        Text("Si aún no tienes cuenta, regístrate en academiaaliusx.com. El correo debe estar verificado.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun HomeScreen(user: JSONObject, navigate: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("TU UNIVERSO GAMER", color = Cyan, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Text("¡Bienvenido, ${user.optString("nick", "Jugador")}!", fontSize = 28.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text("Tu comunidad y tus competiciones, conectadas con AAX.", color = Muted)
        Spacer(Modifier.height(22.dp))
        HomeCard("Torneos", "Consulta competiciones e inscríbete.", Icons.Filled.EmojiEvents) { navigate(1) }
        HomeCard("Clasificación", "Puntos y resultados por juego.", Icons.Filled.EmojiEvents) { navigate(2) }
        HomeCard("Equipos", "Explora escuadras y solicita unirte.", Icons.Filled.Groups) { navigate(3) }
        HomeCard("Tu perfil", "Estadísticas y datos de tu cuenta.", Icons.Filled.Person) { navigate(4) }
        Spacer(Modifier.height(12.dp))
        Text("Información consultada desde la API de Academia Alius X.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun HomeCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Cyan, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp, bottom = 16.dp)) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Text(subtitle, color = Cyan, fontSize = 12.sp)
    }
}

@Composable
private fun TournamentsScreen(data: JSONArray, loading: Boolean, action: (Int, Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Heading("Torneos", "Competiciones de Academia Alius X")
        if (data.length() == 0 && !loading) Text("No hay torneos disponibles.", color = Muted)
        LazyColumn(contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(data.objects(), key = { it.optInt("id") }) { item ->
                val joined = item.optInt("joined") > 0
                val status = item.optString("status")
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.optString("name", "Torneo"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(item.optString("game"), color = Cyan, fontSize = 12.sp)
                        Text("Fecha: ${item.optString("date", "Por confirmar")}", color = Muted, fontSize = 12.sp)
                        Text("Participantes: ${item.optInt("n")}", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        if (status == "open") Button(onClick = { action(item.optInt("id"), !joined) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (joined) "Cancelar inscripción" else "Inscribirme")
                        } else Text(if (status == "done") "Finalizado" else "Inscripciones cerradas", color = Gold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingScreen(data: JSONArray, game: String, onGame: (String) -> Unit) {
    val games = listOf("Beyblade X", "Pokémon", "Inazuma Eleven", "Bakugan", "Yo-kai Watch")
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Heading("Clasificación", "Puntos y resultados oficiales")
        games.chunked(3).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                group.forEach { value -> FilterChip(selected = game == value, onClick = { onGame(value) }, label = { Text(value, fontSize = 10.sp) }) }
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(data.objects()) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.optString("rank", "•"), color = Gold, fontWeight = FontWeight.Black, modifier = Modifier.width(26.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.optString("display_nick", item.optString("nick")), fontWeight = FontWeight.Bold)
                            Text("Podios: ${item.optInt("wins")} · Victorias: ${item.optInt("match_wins")} · Derrotas: ${item.optInt("match_losses")}", color = Muted, fontSize = 10.sp)
                        }
                        Text("${item.optInt("pts")} pts", color = Cyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (data.length() == 0) Text("Todavía no hay resultados para este juego.", color = Muted)
    }
}

@Composable
private fun TeamsScreen(data: JSONArray, loading: Boolean, action: (Int, Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Heading("Equipos", "Escuadras de la comunidad AAX")
        if (data.length() == 0 && !loading) Text("No hay equipos disponibles.", color = Muted)
        LazyColumn(contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(data.objects(), key = { it.optInt("id") }) { team ->
                val claimable = team.optInt("claimable") == 1
                val recruiting = team.optInt("recruiting") == 1
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(team.optString("tag", "AAX"), color = Cyan, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(team.optString("name", "Equipo"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(team.optString("game"), color = Muted, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(team.optString("description", "Comunidad AAX"), color = Muted, fontSize = 12.sp)
                        Text("Capitán: ${team.optString("captain", if (claimable) "Vacante" else "Por confirmar")} · Miembros: ${team.optInt("size")}", color = Muted, fontSize = 11.sp)
                        if (claimable || recruiting) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { action(team.optInt("id"), claimable) }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (claimable) "Reclamar equipo" else "Solicitar unirme")
                            }
                        } else Text("Reclutamiento cerrado", color = Gold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(profile: JSONObject?, user: JSONObject, loading: Boolean, rename: (String) -> Unit, logout: () -> Unit) {
    var nick by remember(user.optString("nick")) { mutableStateOf(user.optString("nick")) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Heading("Tu perfil", "Cuenta compartida con la web AAX")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(user.optString("nick", "Jugador"), fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("Rol: ${user.optString("role", "player")}", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(nick, { nick = it.take(20) }, label = { Text("Nombre principal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(onClick = { rename(nick) }, enabled = !loading && nick.trim().length in 3..20 && nick.trim() != user.optString("nick"), modifier = Modifier.fillMaxWidth()) { Text("Guardar nombre") }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Estadísticas", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        val stats = profile?.optJSONArray("games") ?: JSONArray()
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stats.objects()) { stat ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(stat.optString("game"), color = Cyan, fontWeight = FontWeight.Bold)
                        Text("${stat.optInt("pts")} puntos · puesto ${stat.optInt("rank")}", fontWeight = FontWeight.SemiBold)
                        Text("${stat.optInt("wins")} victorias · ${stat.optInt("losses")} derrotas · ${stat.optDouble("win_pct")} % victorias", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        if (profile == null && loading) CircularProgressIndicator(color = Cyan)
        OutlinedButton(onClick = logout, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Notice(message: String, isError: Boolean, dismiss: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = if (isError) Color(0xFF4A2028) else Color(0xFF123D3B)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, modifier = Modifier.weight(1f), fontSize = 12.sp)
            TextButton(onClick = dismiss) { Text("Cerrar") }
        }
    }
}

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }
