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
import androidx.compose.foundation.horizontalScroll
import org.json.JSONObject
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.cancelAndJoin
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

    // Tirtir APK-yada horeba loo rakibay
    override fun onResume() {
        super.onResume()
        cacheDir.listFiles { f -> f.name.endsWith(".apk") }?.forEach { f ->
            runCatching {
                val apk = packageManager.getPackageArchiveInfo(f.path, 0)!!
                val installed = packageManager.getPackageInfo(apk.packageName, 0)
                if (installed.versionName == apk.versionName && installed.lastUpdateTime >= f.lastModified()) f.delete()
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
data class Cat(val name: String, val icon: ImageVector, val color: Color)
val Cats = listOf(
    Cat("Ciyaaro", Icons.Filled.SportsEsports, Color(0xFFE09B00)), Cat("Apps", Icons.Filled.Apps, Color(0xFF12A36B)),
    Cat("Fiidiyow", Icons.Filled.SmartDisplay, Color(0xFFE5202A)), Cat("Musiig", Icons.Filled.MusicNote, Color(0xFF8B2FD0)),
    Cat("Barasho", Icons.Filled.MenuBook, Color(0xFF1565E8)), Cat("Qalab", Icons.Filled.Build, Color(0xFF0C7FB0)))
private val images = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()

@Composable
fun remoteImage(path: String): Bitmap? {
    val bmp by produceState<Bitmap?>(images[path], path) {
        if (value == null && path.isNotEmpty()) value = withContext(Dispatchers.IO) {
            runCatching { java.net.URL(publicUrl(path)).openStream().use { BitmapFactory.decodeStream(it) } }
                .getOrNull()?.also { images[path] = it }
        }
    }
    return bmp
}

@Composable
fun AppIcon(app: AppItem, size: Int) {
    val bmp = remoteImage(app.icon)
    val m = Modifier.size(size.dp).clip(RoundedCornerShape((size / 5).dp))
    val b = bmp
    if (b != null) Image(b.asImageBitmap(), app.name, m) else Icon(Icons.Filled.Android, app.name, m, tint = Green)
}

@Composable
fun Home(api: Api, install: (File) -> Unit, logout: () -> Unit) {
    val ctx = LocalContext.current
    val ui = remember { ctx.getSharedPreferences("ui", Context.MODE_PRIVATE) }
    var night by remember { mutableStateOf(ui.getBoolean("night", false)) }
    var notify by remember { mutableStateOf(ui.getBoolean("notify", true)) }
    var stars by remember { mutableStateOf(ui.getInt("stars", 0)) }
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var status by remember { mutableStateOf("") }
    var screen by remember { mutableStateOf("home") }
    var filter by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf<String?>(null) }
    var current by remember { mutableStateOf<AppItem?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var ready by remember { mutableStateOf<File?>(null) }
    var readyPkg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val admin = api.email.equals(ADMIN, true)

    suspend fun load() {
        status = "Waa la soo rarayaa..."
        runCatching { withContext(Dispatchers.IO) { api.list() } }
            .onSuccess { apps = it; status = if (it.isEmpty()) "Weli app ma jiro" else "" }
            .onFailure { status = it.message ?: "Khalad" }
    }
    fun go(to: String) { screen = to; filter = null; query = null; scope.launch { drawer.close() } }
    fun detail(a: AppItem) { current = a; status = ""; screen = "detail" }
    fun download(app: AppItem) {
        val old = job
        current = app; paused = false; ready = null; status = ""; screen = "loading"
        progress = if (app.size > 0) File(ctx.cacheDir, app.path + ".part").length().toFloat() / app.size else 0f
        job = scope.launch {
            old?.cancelAndJoin()
            try {
                ready = withContext(Dispatchers.IO) { api.download(app) { ensureActive(); progress = it } }
                screen = "done"
                readyPkg = ctx.packageManager.getPackageArchiveInfo(ready!!.path, 0)?.packageName
                withContext(Dispatchers.IO) { runCatching { api.count(app.id) } }
                install(ready!!)
                if (notify) Toast.makeText(ctx, "${app.name} waa diyaar", Toast.LENGTH_LONG).show()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                status = e.message ?: "Khalad"; screen = "detail"
            }
        }
    }
    fun open(file: File) {
        val pkg = ctx.packageManager.getPackageArchiveInfo(file.path, 0)?.packageName
        val start = pkg?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
        if (start != null) ctx.startActivity(start) else install(file)
    }
    fun back() {
        if (screen == "loading") job?.cancel()
        screen = when (screen) { "loading", "done" -> "detail"; else -> "home" }
        filter = null; query = null
    }
    LaunchedEffect(Unit) { load() }
    BackHandler(drawer.isOpen || screen != "home" || filter != null || query != null) {
        if (drawer.isOpen) scope.launch { drawer.close() } else back()
    }

    MaterialTheme(colorScheme = if (night) darkColorScheme(primary = Blue, background = Color(0xFF0B1020))
        else lightColorScheme(primary = Navy, background = Color.White)) {
    ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen, drawerContent = {
        ModalDrawerSheet(Modifier.width(280.dp)) {
            Column(Modifier.fillMaxWidth().background(Navy).padding(20.dp)) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(64.dp))
                Text("KaydApp", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(api.email, color = Color.White, fontSize = 13.sp)
            }
            if (admin) Line(Icons.Filled.Upload, "Upload APK") { go("upload") }
            Line(Icons.Filled.Info, "About") { go("about") }
            Line(Icons.Filled.Logout, "Sign out") { logout() }
        }
    }) {
        val dark = screen == "loading" || screen == "done" || screen == "about"
        val fg = if (dark) Color.White else MaterialTheme.colorScheme.onBackground
        Surface(color = if (dark) Navy else MaterialTheme.colorScheme.background, contentColor = fg) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val root = screen == "home" && filter == null && query == null
                IconButton({ if (root) scope.launch { drawer.open() } else back() }) {
                    Icon(if (root) Icons.Filled.Menu else Icons.Filled.ArrowBackIosNew, "Menu", tint = fg)
                }
                if (root) Image(painterResource(R.drawable.logo), null, Modifier.size(34.dp).padding(end = 6.dp))
                val title = filter ?: mapOf("home" to "KaydApp", "cats" to "Qaybaha", "downloads" to "Soo Degso",
                    "settings" to "Settings", "upload" to "Upload APK", "news" to "Ogeysiisyada",
                    "detail" to "App Faahfaahin", "loading" to "Soo Degsiga...")[screen] ?: ""
                Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (screen == "home" || screen == "cats") IconButton({ screen = "home"; query = "" }) { Icon(Icons.Filled.Search, "Raadi", tint = fg) }
                if (screen == "home") IconButton({ screen = "news"; scope.launch { load() } }) { Icon(Icons.Filled.Notifications, "Ogeysiis", tint = fg) }
                val shared = current
                if (screen == "detail" && shared != null) IconButton({
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "${shared.name}: ${shared.url}"), "La wadaag"))
                }) { Icon(Icons.Filled.Share, "La wadaag", tint = fg) }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (status.isNotEmpty()) Text(status, color = Color.Gray)
                val app = current
                when (screen) {
                    "home" -> {
                        val q = query
                        if (q != null) OutlinedTextField(q, { query = it }, Modifier.fillMaxWidth(), label = { Text("Raadi app") }, singleLine = true)
                        if (filter == null && q == null) {
                            Row(Modifier.fillMaxWidth().background(Navy, RoundedCornerShape(20.dp)).padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Soo Degso\nAPK-yada", color = Color.White, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                                    Text("Apps-ka aad rabto, hal meel!", color = Color.White, fontSize = 13.sp)
                                }
                                Box(contentAlignment = Alignment.BottomStart) {
                                    Icon(Icons.Filled.Android, null, Modifier.size(100.dp), tint = Lime)
                                    Icon(Icons.Filled.Download, null, Modifier.size(44.dp).background(Blue, RoundedCornerShape(22.dp)).padding(8.dp), tint = Color.White)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Qaybaha", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                TextButton({ screen = "cats" }) { Text("Dhammaan ›", color = Green) }
                            }
                            Cats.chunked(3).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { c ->
                                        Column(Modifier.weight(1f).background(c.color.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                                            .clickable { filter = c.name }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(c.icon, null, Modifier.size(34.dp), tint = c.color)
                                            Text(c.name, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        apps.filter { (filter == null || it.category == filter) && it.name.contains(q ?: "", true) }
                            .forEach { AppRow(it, "%.1f MB".format(it.size / 1048576.0)) { detail(it) } }
                    }
                    "news" -> apps.take(10).forEach { AppRow(it, "Cusub") { detail(it) } }
                    "cats" -> Cats.forEach { c ->
                        Card(Modifier.fillMaxWidth()) {
                            Line(c.icon, c.name, "${apps.count { it.category == c.name }} Apps ›", c.color) { filter = c.name; screen = "home" }
                        }
                    }
                    "detail" -> if (app != null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app, 100)
                            Column(Modifier.padding(start = 16.dp)) {
                                Text(app.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text(app.category, color = Blue)
                                Text("Soo geliyay: ${app.uploader}", fontSize = 13.sp)
                                Text("⬇ ${app.downloads} jeer", fontSize = 13.sp)
                            }
                        }
                        if (app.shots.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            app.shots.forEach { p ->
                                remoteImage(p)?.let { Image(it.asImageBitmap(), "Screenshot", Modifier.height(280.dp).clip(RoundedCornerShape(12.dp))) }
                            }
                        }
                        Text("Sharaxaad", Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold)
                        Text(app.description, Modifier.fillMaxWidth())
                        Text("Cabbir: %.1f MB".format(app.size / 1048576.0), Modifier.fillMaxWidth())
                        if (app.version.isNotEmpty()) Text("Nooca: ${app.version}", Modifier.fillMaxWidth())
                        Big("⬇  Soo Degso APK", Green) { download(app) }
                    }
                    "loading" -> if (app != null) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { progress }, Modifier.size(200.dp), color = Lime,
                                trackColor = Cream, strokeWidth = 18.dp)
                            Text("${(progress * 100).toInt()}%", fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(if (paused) "Waa la hakiyay" else "Faylka ayaa la soo dejinayaa...")
                        Text("(%.0f / %.0f MB)".format(progress * app.size / 1048576.0, app.size / 1048576.0))
                        Big(if (paused) "▶  Sii wad" else "⏸  Hakiso", Color.White, Navy) {
                            if (paused) download(app) else { job?.cancel(); paused = true }
                        }
                    }
                    "done" -> {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.size(120.dp), tint = Lime)
                        Text("Si guul leh loo\nsoo dejiyay!", fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                        Text("${app?.name} APK waa diyaar", color = Lime)
                        Big("Fur App", Lime, Navy) {
                            val start = readyPkg?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
                            if (start != null) ctx.startActivity(start)
                            else ready?.takeIf { it.exists() }?.let(install)
                        }
                    }
                    "downloads" -> {
                        val saved = apps.filter { File(ctx.cacheDir, it.path).exists() }
                        if (saved.isEmpty()) Text("Weli waxba ma soo dejin")
                        saved.forEach { AppRow(it, "Fur") { open(File(ctx.cacheDir, it.path)) } }
                    }
                    "settings" -> {
                        Line(Icons.Filled.Language, "Luqadda", "Soomaali") {}
                        Line(Icons.Filled.DarkMode, "Muugaal", if (night) "Madow ›" else "Iftiin ›") {
                            night = !night; ui.edit().putBoolean("night", night).apply()
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { Line(Icons.Filled.Notifications, "Ogeysiis") {} }
                            Switch(notify, { notify = it; ui.edit().putBoolean("notify", it).apply() })
                        }
                        Line(Icons.Filled.Shield, "Ammaan", "›") {
                            ctx.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                        }
                        Line(Icons.Filled.Info, "Ku Saabsan KaydApp", "›") { screen = "about" }
                        Line(Icons.Filled.Star, "Qiimee App-ka") {}
                        Row { (1..5).forEach { n ->
                            IconButton({ stars = n; ui.edit().putInt("stars", n).apply() }) {
                                Icon(Icons.Filled.Star, "$n", tint = if (n <= stars) Color(0xFFF5B301) else Color.LightGray)
                            }
                        } }
                    }
                    "about" -> {
                        Image(painterResource(R.drawable.logo), null, Modifier.size(130.dp))
                        Text("KaydApp", fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text("Soo Degso APK-yada\nVersion 1.4.0\n© 2026 KaydApp")
                        Text("App casri ah oo kaa caawinaya download-ka APK-yada.",
                            Modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(16.dp), color = Navy)
                        Big("Nabad & Kalsooni", Blue) { back() }
                    }
                    "upload" -> if (admin) Upload(api) { name ->
                        scope.launch {
                            load(); screen = "home"
                            apps.firstOrNull { it.name == name }?.let { detail(it) }
                        }
                    }
                }
            }
            if (!dark && screen != "upload") NavigationBar {
                listOf(Triple("home", Icons.Filled.Home, "Home"), Triple("cats", Icons.Filled.GridView, "Qaybaha"),
                    Triple("downloads", Icons.Filled.Download, "Soo Degso"), Triple("settings", Icons.Filled.Settings, "Settings"))
                    .forEach { (k, icon, label) ->
                        NavigationBarItem(selected = screen == k, onClick = { go(k) }, icon = { Icon(icon, label) }, label = { Text(label) })
                    }
            }
        }
        }
    }
    }
}

@Composable
fun AppRow(app: AppItem, end: String, click: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = click)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app, 52)
            Text(app.name, Modifier.weight(1f).padding(start = 12.dp), fontWeight = FontWeight.Bold)
            Text(end, color = Blue)
        }
    }
}

@Composable
fun Line(icon: ImageVector, label: String, end: String = "", tint: Color = Blue, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(28.dp), tint = tint)
        Text(label, Modifier.weight(1f).padding(start = 16.dp), fontWeight = FontWeight.Bold)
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

private fun png(b: Bitmap): ByteArray = java.io.ByteArrayOutputStream()
    .also { Bitmap.createScaledBitmap(b, 192, 192, true).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

@Composable
fun Step(n: Int, title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${"①②③④⑤"[n - 1]}  $title", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

private fun bytes(b: Bitmap, w: Int, h: Int, format: Bitmap.CompressFormat): ByteArray = java.io.ByteArrayOutputStream()
    .also { Bitmap.createScaledBitmap(b, w, h, true).compress(format, 85, it) }.toByteArray()

private fun decode(ctx: Context, uri: Uri): Bitmap? = runCatching {
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
}.getOrNull()

@Composable
fun Upload(api: Api, view: (String) -> Unit) {
    val ctx = LocalContext.current
    var picked by remember { mutableStateOf<Uri?>(null) }
    var apkInfo by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf<Bitmap?>(null) }
    var shots by remember { mutableStateOf(emptyList<Bitmap>()) }
    var name by remember { mutableStateOf("") }
    var short by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("Android") }
    var desc by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Apps") }
    var busy by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var published by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf(0f) }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            picked = uri
            scope.launch {
                busy = true
                runCatching {
                    withContext(Dispatchers.IO) {
                        val tmp = File(ctx.cacheDir, "pick.tmp")
                        ctx.contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { i.copyTo(it) } }
                        val pm = ctx.packageManager
                        val info = pm.getPackageArchiveInfo(tmp.path, 0)!!
                        val a = info.applicationInfo!!
                        a.sourceDir = tmp.path; a.publicSourceDir = tmp.path
                        val label = a.loadLabel(pm).toString()
                        val image = a.loadIcon(pm).toBitmap(512, 512)
                        val mb = "%.1f MB".format(tmp.length() / 1048576.0)
                        tmp.delete()
                        Pair(Triple(label, info.versionName ?: "", mb), image)
                    }
                }.onSuccess { (t, image) ->
                    if (name.isBlank()) name = t.first
                    version = t.second; apkInfo = t.third; icon = image; msg = ""
                }.onFailure { apkInfo = ""; msg = "Xogta APK lama akhrin karo, icon dooro" }
                busy = false
            }
        }
    }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) icon = decode(ctx, uri)
    }
    val shotPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        scope.launch {
            val added = withContext(Dispatchers.IO) { uris.mapNotNull { decode(ctx, it) } }
            shots = (shots + added).take(6)
        }
    }

    if (published) {
        Icon(Icons.Filled.CheckCircle, null, Modifier.size(110.dp), tint = Green)
        Text("Published!", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Green)
        Text("$name si guul leh ayaa loo daabacay.")
        Big("View App", Navy) { view(name.trim()) }
        return
    }
    if (publishing) {
        Text("Publishing Progress", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(12.dp), color = Green)
        Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold)
        listOf("Uploading files...", "Processing app...", "Publishing to store...").forEachIndexed { n, t ->
            Text((if (n < step) "✅ " else if (n == step) "⏳ " else "○ ") + t, Modifier.fillMaxWidth())
        }
        return
    }

    Step(1, "App Information") {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("App Name") })
        OutlinedTextField(short, { short = it }, Modifier.fillMaxWidth(), label = { Text("Short Name") })
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf("Android", "iOS").forEach { p ->
                RadioButton(selected = platform == p, onClick = { platform = p })
                Text("$p app", Modifier.padding(end = 16.dp))
            }
        }
        OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text("Sharaxaad") })
        OutlinedTextField(version, { version = it }, Modifier.fillMaxWidth(), label = { Text("Nooca (version)") })
        Cats.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c -> FilterChip(selected = cat == c.name, onClick = { cat = c.name }, label = { Text(c.name) }) }
            }
        }
    }
    Step(2, "Upload Icon") {
        icon?.let { Image(it.asImageBitmap(), "Icon", Modifier.size(110.dp).clip(RoundedCornerShape(22.dp))) }
        OutlinedButton({ iconPicker.launch("image/*") }) { Text(if (icon == null) "Choose Icon" else "Change Icon") }
    }
    Step(3, "Upload Screenshots") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            shots.forEach { b -> Image(b.asImageBitmap(), "Screenshot", Modifier.height(140.dp).clickable { shots = shots - b }) }
        }
        if (shots.isNotEmpty()) Text("${shots.size} sawir (riix si aad u saarto)", fontSize = 13.sp)
        OutlinedButton({ shotPicker.launch("image/*") }) { Text("+ Add More") }
    }
    Step(4, "Upload APK") {
        Button({ if (!busy) apkPicker.launch("application/vnd.android.package-archive") }) { Text("Choose File") }
        if (busy) Text("Waa la akhrinayaa...")
        else if (picked != null) Text("✅ APK waa la doortay $apkInfo", color = Green)
    }
    if (msg.isNotEmpty()) Text(msg, color = Color.Red)
    Step(5, "Publish App") {
        Big("🚀  Publish App", Green) {
            val uri = picked
            if (busy || uri == null || name.isBlank()) msg = "Geli App Name, dooro APK"
            else {
                publishing = true; msg = ""; progress = 0f; step = 0
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val meta = JSONObject().put("name", name.trim()).put("short_name", short.trim())
                                .put("platform", platform).put("description", desc.trim())
                                .put("version", version.trim()).put("category", cat)
                            api.publish(uri, meta, icon?.let { bytes(it, 512, 512, Bitmap.CompressFormat.PNG) },
                                shots.map { bytes(it, 540, 540 * it.height / it.width, Bitmap.CompressFormat.JPEG) },
                                { step = it }) { progress = it }
                        }
                    }.onSuccess { published = true }.onFailure { msg = it.message ?: "Khalad" }
                    publishing = false
                }
            }
        }
    }
}
