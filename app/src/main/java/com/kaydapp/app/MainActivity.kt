package com.kaydapp.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

val Navy = Color(0xFF04133D)
val Blue = Color(0xFF0A84FF)
val Green = Color(0xFF1FA51A)
val Cream = Color(0xFFFEF5E0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val api = Api(applicationContext)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Green, background = Cream)) {
                Surface(Modifier.fillMaxSize(), color = Cream) {
                    var logged by remember { mutableStateOf(false) }
                    var starting by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        logged = withContext(Dispatchers.IO) { runCatching { api.restore() }.getOrDefault(false) }
                        starting = false
                    }
                    Box(Modifier.safeDrawingPadding()) {
                        when {
                            starting -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                            logged -> Home(api, ::install) { api.logout(); logged = false }
                            else -> Login(api) { logged = true }
                        }
                    }
                }
            }
        }
    }

    private fun install(file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, "Oggolow rakibidda, kadib mar kale riix", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        startActivity(Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}

@Composable
fun Brand(size: Int) {
    Image(painterResource(R.drawable.logo), "KaydApp", Modifier.size(size.dp))
    Row {
        Text("Kayd", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
        Text("App", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Blue)
    }
    Text("Soo Degso APK-yada", color = Navy, fontWeight = FontWeight.Bold)
}

@Composable
fun Login(api: Api, done: () -> Unit) {
    var mail by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var signup by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Brand(130)
        Text(if (signup) "Samee Akoon" else "Ku Soo Dhawoow", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Navy)
        OutlinedTextField(mail, { mail = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
            shape = RoundedCornerShape(18.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true,
            shape = RoundedCornerShape(18.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton({ show = !show }) { Text(if (show) "Qari" else "Muuji") } })
        Button({
            busy = true; msg = ""
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        if (signup) api.signUp(mail.trim(), pass) else { api.login(mail.trim(), pass); true }
                    }
                }.onSuccess {
                    if (it) done() else { msg = "Email-kaaga ka xaqiiji link-ga, kadib Login"; signup = false }
                }.onFailure { msg = it.message ?: "Khalad" }
                busy = false
            }
        }, Modifier.fillMaxWidth().height(56.dp), enabled = !busy && mail.isNotBlank() && pass.length >= 6,
            shape = RoundedCornerShape(18.dp)) { Text(if (busy) "Sug..." else if (signup) "Sign Up" else "Login", fontSize = 18.sp) }
        if (msg.isNotEmpty()) Text(msg, color = Color(0xFFB00020))
        TextButton({ signup = !signup; msg = "" }) {
            Text(if (signup) "Akoon ma leedahay? Login" else "Akoon ma lihid? Sign Up", color = Green, fontWeight = FontWeight.Bold)
        }
    }
}

val Lime = Color(0xFF8EF000)
val Cats = listOf("Ciyaaro" to "🎮", "Apps" to "🔷", "Fiidiyow" to "▶️", "Musiig" to "🎵", "Barasho" to "📘", "Qalab" to "🔧")
val Tints = listOf(0xFFFFEFA8, 0xFFCFF7DC, 0xFFFFD9D9, 0xFFEBDCFF, 0xFFD6E6FF, 0xFFCDF1FA)

@Composable
fun Home(api: Api, install: (File) -> Unit, logout: () -> Unit) {
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var status by remember { mutableStateOf("") }
    var screen by remember { mutableStateOf("home") }
    var filter by remember { mutableStateOf<String?>(null) }
    var current by remember { mutableStateOf<AppItem?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var job by remember { mutableStateOf<Job?>(null) }
    var ready by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val admin = api.email.equals(ADMIN, true)

    suspend fun load() {
        status = "Waa la soo rarayaa..."
        runCatching { withContext(Dispatchers.IO) { api.list() } }
            .onSuccess { apps = it; status = if (it.isEmpty()) "Weli app ma jiro" else "" }
            .onFailure { status = it.message ?: "Khalad" }
    }
    fun go(to: String) { screen = to; filter = null; scope.launch { drawer.close() } }
    fun download(app: AppItem) {
        current = app; progress = 0f; ready = null; status = ""; screen = "loading"
        job = scope.launch {
            try {
                ready = withContext(Dispatchers.IO) { api.download(app) { ensureActive(); progress = it } }
                screen = "done"
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                status = e.message ?: "Khalad"; screen = "detail"
            }
        }
    }
    fun back() {
        if (screen == "loading") job?.cancel()
        screen = if (screen == "loading" || screen == "done") "detail" else "home"
        filter = null
    }
    LaunchedEffect(Unit) { load() }
    BackHandler(drawer.isOpen || screen != "home" || filter != null) {
        if (drawer.isOpen) scope.launch { drawer.close() } else back()
    }

    ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen, drawerContent = {
        ModalDrawerSheet(Modifier.width(280.dp)) {
            Column(Modifier.fillMaxWidth().background(Navy).padding(20.dp)) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(64.dp))
                Text("KaydApp", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(api.email, color = Color.White, fontSize = 13.sp)
            }
            if (admin) Line("⬆️", "Upload APK") { go("upload") }
            Line("ℹ️", "About") { go("about") }
            Line("🚪", "Sign out") { logout() }
        }
    }) {
        val dark = screen == "loading" || screen == "done" || screen == "about"
        Column(Modifier.fillMaxSize().background(if (dark) Navy else Color.White)) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val root = screen == "home" && filter == null
                TextButton({ if (root) scope.launch { drawer.open() } else back() }) {
                    Text(if (root) "☰" else "‹", fontSize = 28.sp, color = if (dark) Color.White else Navy)
                }
                val title = filter ?: mapOf("home" to "KaydApp", "cats" to "Qaybaha", "downloads" to "Soo Degso",
                    "settings" to "Settings", "about" to "Ku Saabsan", "upload" to "Upload APK",
                    "detail" to "App Faahfaahin", "loading" to "Soo Degsiga...")[screen] ?: ""
                Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (dark) Color.White else Navy)
                if (screen == "home") TextButton({ scope.launch { load() } }) { Text("🔄", fontSize = 20.sp) }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (status.isNotEmpty()) Text(status, color = Color.Gray)
                val app = current
                when (screen) {
                    "home" -> {
                        if (filter == null) {
                            Row(Modifier.fillMaxWidth().background(Navy, RoundedCornerShape(20.dp)).padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Soo Degso\nAPK-yada", color = Color.White, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                                    Text("Apps-ka aad rabto, hal meel!", color = Color.White, fontSize = 13.sp)
                                }
                                Image(painterResource(R.drawable.logo), null, Modifier.size(90.dp))
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Qaybaha", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                TextButton({ screen = "cats" }) { Text("Dhammaan ›", color = Green) }
                            }
                            Cats.chunked(3).forEachIndexed { r, row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEachIndexed { i, c ->
                                        Column(Modifier.weight(1f).background(Color(Tints[r * 3 + i]), RoundedCornerShape(16.dp))
                                            .clickable { filter = c.first }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(c.second, fontSize = 28.sp); Text(c.first, color = Navy, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        apps.filter { filter == null || it.category == filter }.forEach { a ->
                            Line("📦", a.name, "%.1f MB ›".format(a.size / 1048576.0)) { current = a; status = ""; screen = "detail" }
                        }
                    }
                    "cats" -> Cats.forEach { c ->
                        Line(c.second, c.first, "${apps.count { it.category == c.first }} Apps ›") { filter = c.first; screen = "home" }
                    }
                    "detail" -> if (app != null) {
                        Text("📦", fontSize = 72.sp)
                        Text(app.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Navy)
                        Text(app.category, color = Blue)
                        Text("Sharaxaad\n" + app.description, Modifier.fillMaxWidth())
                        Text("Cabbir: %.1f MB".format(app.size / 1048576.0), Modifier.fillMaxWidth())
                        Big("⬇  Soo Degso APK", Green) { download(app) }
                    }
                    "loading" -> {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { progress }, Modifier.size(200.dp), color = Lime,
                                trackColor = Cream, strokeWidth = 18.dp)
                            Text("${(progress * 100).toInt()}%", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Faylka ayaa la soo dejinayaa...", color = Color.White)
                        Big("✕  Jooji", Color.White, Navy) { back() }
                    }
                    "done" -> {
                        Text("✅", fontSize = 90.sp)
                        Text("Si guul leh loo\nsoo dejiyay!", color = Color.White, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                        Text("${app?.name} APK waa diyaar", color = Lime)
                        Big("Rakib App", Lime, Navy) { ready?.let(install) }
                    }
                    "downloads" -> {
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        val saved = apps.map { it to File(ctx.cacheDir, it.path) }.filter { it.second.exists() }
                        if (saved.isEmpty()) Text("Weli waxba ma soo dejin")
                        saved.forEach { (a, file) -> Line("📦", a.name, "Rakib ›") { install(file) } }
                    }
                    "settings" -> {
                        Line("🌐", "Luqadda", "Soomaali") {}
                        Line("ℹ️", "Ku Saabsan KaydApp", "›") { screen = "about" }
                    }
                    "about" -> {
                        Image(painterResource(R.drawable.logo), null, Modifier.size(130.dp))
                        Text("KaydApp", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text("Soo Degso APK-yada\nVersion 1.2.0\n© 2026 KaydApp", color = Color.White)
                        Text("App casri ah oo kaa caawinaya download-ka APK-yada.",
                            Modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(16.dp), color = Navy)
                    }
                    "upload" -> if (admin) Upload(api) { scope.launch { load() }; screen = "home" }
                }
            }
            if (!dark && screen != "upload") NavigationBar(containerColor = Color.White) {
                listOf(Triple("home", "🏠", "Home"), Triple("cats", "🔳", "Qaybaha"),
                    Triple("downloads", "⬇️", "Soo Degso"), Triple("settings", "⚙️", "Settings")).forEach { (k, icon, label) ->
                    NavigationBarItem(selected = screen == k, onClick = { go(k) }, icon = { Text(icon, fontSize = 20.sp) }, label = { Text(label) })
                }
            }
        }
    }
}

@Composable
fun Line(icon: String, label: String, end: String = "", click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 26.sp)
        Text(label, Modifier.weight(1f).padding(start = 16.dp), fontWeight = FontWeight.Bold, color = Navy)
        Text(end, color = Blue)
    }
}

@Composable
fun Big(label: String, color: Color, text: Color = Color.White, click: () -> Unit) {
    Button(click, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = text)) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Upload(api: Api, done: () -> Unit) {
    var picked by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Apps") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked = it }
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Magaca app-ka") })
    OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text("Sharaxaad") })
    Cats.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { c -> FilterChip(selected = cat == c.first, onClick = { cat = c.first }, label = { Text(c.first) }) }
        }
    }
    OutlinedButton({ picker.launch("application/vnd.android.package-archive") }) {
        Text(if (picked == null) "Dooro APK" else "APK waa la doortay ✓")
    }
    if (busy) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    if (msg.isNotEmpty()) Text(msg, color = Color.Red)
    Button({
        busy = true; msg = ""
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { api.upload(picked!!, name.trim(), desc.trim(), cat) { progress = it } } }
                .onSuccess { done() }.onFailure { msg = it.message ?: "Khalad" }
            busy = false
        }
    }, enabled = !busy && picked != null && name.isNotBlank()) { Text("Soo geli") }
}
