package com.kaydapp.app

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

const val ADMIN = "appkayd98@gmail.com"
private const val BASE = "https://frovvlrxwiohtvfbahzx.supabase.co"
private const val KEY = "sb_publishable_XOBu62ceMEUwEdWTfogI6g_i_geFsQD"

data class AppItem(val name: String, val description: String, val path: String, val size: Long, val category: String, val icon: String, val version: String,
    val id: String, val shortName: String, val platform: String, val uploader: String, val downloads: Int, val shots: List<String>) {
    val iconUrl get() = publicUrl(icon)
    val url get() = publicUrl(path)
}
fun publicUrl(p: String) = "$BASE/storage/v1/object/public/apks/$p"

class Api(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("session", Context.MODE_PRIVATE)
    private var token = ""
    var email = prefs.getString("email", "") ?: ""
        private set

    private fun open(path: String, method: String) =
        (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20000
            readTimeout = 60000
            setRequestProperty("apikey", KEY)
            if (token.isNotEmpty()) setRequestProperty("Authorization", "Bearer $token")
        }

    private fun HttpURLConnection.result(): String {
        val ok = responseCode in 200..299
        val text = (if (ok) inputStream else errorStream)?.bufferedReader()?.readText() ?: ""
        if (!ok) {
            val j = runCatching { JSONObject(text) }.getOrNull()
            error(j?.optString("msg")?.ifEmpty { j.optString("message") }?.ifEmpty { null } ?: "Khalad $responseCode")
        }
        return text
    }

    private fun send(path: String, body: JSONObject): String = open(path, "POST").run {
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        outputStream.use { it.write(body.toString().toByteArray()) }
        result()
    }

    private fun save(j: JSONObject) {
        token = j.getString("access_token")
        email = j.getJSONObject("user").getString("email")
        prefs.edit().putString("refresh", j.getString("refresh_token")).putString("email", email).apply()
    }

    fun login(mail: String, pass: String) {
        token = ""
        save(JSONObject(send("/auth/v1/token?grant_type=password", JSONObject().put("email", mail).put("password", pass))))
    }

    /** true = wuu soo galay; false = email-ka ha xaqiijiyo */
    fun signUp(mail: String, pass: String): Boolean {
        token = ""
        val j = JSONObject(send("/auth/v1/signup", JSONObject().put("email", mail).put("password", pass)))
        if (!j.has("access_token")) return false
        save(j)
        return true
    }

    fun restore(): Boolean {
        val r = prefs.getString("refresh", null) ?: return false
        token = ""
        save(JSONObject(send("/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", r))))
        return true
    }

    fun logout() { token = ""; email = ""; prefs.edit().clear().apply() }

    fun list(): List<AppItem> {
        restore()
        val a = JSONArray(open("/rest/v1/apps?select=*&order=created_at.desc", "GET").result())
        return List(a.length()) {
            val o = a.getJSONObject(it)
            AppItem(o.getString("name"), o.getString("description"), o.getString("file_path"), o.getLong("size_bytes"), o.getString("category"), o.optString("icon_path"), o.optString("version"),
                o.getString("id"), o.optString("short_name"), o.optString("platform"), o.optString("uploader"), o.optInt("downloads"),
                o.optJSONArray("screenshots").let { s -> List(s?.length() ?: 0) { n -> s!!.getString(n) } })
        }
    }

    private fun copy(i: InputStream, o: OutputStream, total: Long, progress: (Float) -> Unit, start: Long = 0L) {
        val buf = ByteArray(65536)
        var done = start
        var last = -1L
        while (true) {
            val n = i.read(buf)
            if (n < 0) break
            o.write(buf, 0, n)
            done += n
            if (total > 0 && done * 100 / total != last) {
                last = done * 100 / total
                progress(done.toFloat() / total)
            }
        }
    }

    fun download(app: AppItem, progress: (Float) -> Unit): File {
        val file = File(ctx.cacheDir, app.path)
        val part = File(ctx.cacheDir, app.path + ".part")
        val c = URL(app.url).openConnection() as HttpURLConnection
        val have = part.length()
        if (have > 0 && have < app.size) c.setRequestProperty("Range", "bytes=$have-")
        val resume = c.responseCode == 206
        if (c.responseCode != 200 && !resume) error("Soo dejintu way fashilantay (${c.responseCode})")
        c.inputStream.use { i -> java.io.FileOutputStream(part, resume).use { copy(i, it, app.size, progress, if (resume) have else 0L) } }
        if (app.size > 0 && part.length() != app.size) error("Faylku ma dhammaystirna")
        part.renameTo(file)
        return file
    }

    fun count(id: String) { send("/rest/v1/rpc/count_download", JSONObject().put("app_id", id)) }

    private fun put(path: String, type: String, size: Long, input: InputStream, progress: (Float) -> Unit = {}) {
        open("/storage/v1/object/apks/$path", "POST").run {
            doOutput = true
            setRequestProperty("Content-Type", type)
            setFixedLengthStreamingMode(size)
            input.use { i -> outputStream.use { copy(i, it, size, progress) } }
            result()
        }
    }

    /** step: 0 = files, 1 = processing, 2 = store */
    fun publish(uri: Uri, meta: JSONObject, icon: ByteArray?, shots: List<ByteArray>, step: (Int) -> Unit, progress: (Float) -> Unit) {
        restore()
        val size = ctx.contentResolver.openAssetFileDescriptor(uri, "r")!!.use { it.length }
        if (size <= 0) error("Faylka lama akhrin karo")
        val id = UUID.randomUUID().toString()
        step(0)
        put("$id.apk", "application/vnd.android.package-archive", size, ctx.contentResolver.openInputStream(uri)!!) { progress(it * 0.85f) }
        step(1)
        if (icon != null) put("$id.png", "image/png", icon.size.toLong(), icon.inputStream())
        val names = JSONArray()
        shots.forEachIndexed { n, b ->
            put("$id-$n.jpg", "image/jpeg", b.size.toLong(), b.inputStream())
            names.put("$id-$n.jpg")
            progress(0.85f + 0.1f * (n + 1) / shots.size)
        }
        step(2)
        send("/rest/v1/apps", meta.put("file_path", "$id.apk").put("size_bytes", size)
            .put("icon_path", if (icon == null) "" else "$id.png").put("screenshots", names)
            .put("uploader", email.substringBefore('@')))
        progress(1f)
    }
}
