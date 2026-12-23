package com.kaydapp.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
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

@Composable
fun Home(api: Api, install: (File) -> Unit, logout: () -> Unit) {
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var status by remember { mutableStateOf("Waa la soo rarayaa...") }
    var progress by remember { mutableStateOf<Float?>(null) }
    var picked by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked = it }

    suspend fun load() {
        runCatching { withContext(Dispatchers.IO) { api.list() } }
            .onSuccess { apps = it; status = if (it.isEmpty()) "Weli app ma jiro" else "" }
            .onFailure { status = it.message ?: "Khalad" }
    }
    fun work(block: suspend () -> Unit) {
        if (progress != null) return
        progress = 0f; status = ""
        scope.launch {
            runCatching { block() }.onFailure { status = it.message ?: "Khalad" }
            progress = null
        }
    }
    LaunchedEffect(Unit) { load() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Brand(80)
                Row {
                    TextButton({ scope.launch { load() } }) { Text("Cusboonaysii") }
                    TextButton(logout) { Text("Ka bax") }
                }
                progress?.let {
                    LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth())
                    Text("${(it * 100).toInt()}%")
                }
                if (status.isNotEmpty()) Text(status)
            }
        }
        if (api.email.equals(ADMIN, true)) item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Soo geli APK (Admin)", fontWeight = FontWeight.Bold)
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Magaca app-ka") })
                    OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text("Sharaxaad") })
                    OutlinedButton({ picker.launch("application/vnd.android.package-archive") }) {
                        Text(if (picked == null) "Dooro APK" else "APK waa la doortay ✓")
                    }
                    Button({
                        work {
                            withContext(Dispatchers.IO) { api.upload(picked!!, name.trim(), desc.trim()) { progress = it } }
                            picked = null; name = ""; desc = ""
                            load()
                        }
                    }, enabled = progress == null && picked != null && name.isNotBlank()) { Text("Soo geli") }
                }
            }
        }
        items(apps) { app ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp)) {
                    Text(app.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Navy)
                    if (app.description.isNotEmpty()) Text(app.description)
                    Text("%.1f MB".format(app.size / 1048576.0), color = Color.Gray)
                    Button({
                        work {
                            val f = withContext(Dispatchers.IO) { api.download(app) { progress = it } }
                            install(f)
                        }
                    }, Modifier.fillMaxWidth(), enabled = progress == null,
                        colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Soo Degso oo Rakib") }
                }
            }
        }
    }
}
