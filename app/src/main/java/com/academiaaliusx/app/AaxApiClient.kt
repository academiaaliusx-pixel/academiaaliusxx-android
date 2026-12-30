package com.academiaaliusx.app

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val BASE = "https://academiaaliusx.com"
private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

private class MemorySessionCookieJar : CookieJar {
    private val lock = Any()
    private val cookies = mutableListOf<Cookie>()
    override fun saveFromResponse(url: HttpUrl, cookiesFromResponse: List<Cookie>) = synchronized(lock) {
        cookiesFromResponse.forEach { incoming ->
            cookies.removeAll { it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path }
            if (incoming.expiresAt > System.currentTimeMillis()) cookies.add(incoming)
        }
    }
    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        cookies.removeAll { it.expiresAt <= System.currentTimeMillis() }
        cookies.filter { it.matches(url) }
    }
    fun clear() = synchronized(lock) { cookies.clear() }
}

class AaxApiException(val status: Int, override val message: String) : IOException(message)

class AaxApiClient {
    private val jar = MemorySessionCookieJar()
    private val client = OkHttpClient.Builder()
        .cookieJar(jar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    suspend fun me() = get("/api/me")
    suspend fun login(identifier: String, password: String) =
        post("/api/login", JSONObject().put("id", identifier.trim()).put("password", password))
    suspend fun logout() = try { post("/api/logout", JSONObject()) } finally { jar.clear() }
    suspend fun tournaments(): JSONArray = get("/api/tournaments").optJSONArray("items") ?: JSONArray()
    suspend fun standings(game: String): JSONArray =
        get("/api/standings?game=" + URLEncoder.encode(game, "UTF-8")).optJSONArray("items") ?: JSONArray()
    suspend fun teams(): JSONArray = get("/api/social/teams").optJSONArray("teams") ?: JSONArray()
    suspend fun profile(nick: String) =
        get("/api/profile?nick=" + URLEncoder.encode(nick, "UTF-8"))
    suspend fun tournamentAction(join: Boolean, id: Int) =
        post(if (join) "/api/join" else "/api/leave", JSONObject().put("id", id))
    suspend fun requestTeam(id: Int) =
        post("/api/social/team-join", JSONObject().put("team_id", id).put("message", "Solicitud enviada desde la app AAX."))
    suspend fun claimTeam(id: Int) =
        post("/api/social/team-claim", JSONObject().put("team_id", id))
    suspend fun rename(value: String) =
        post("/api/identity", JSONObject().put("scope", "main").put("value", value.trim()))

    private suspend fun get(path: String) = request(path, null)
    private suspend fun post(path: String, body: JSONObject) = request(path, body)
    private suspend fun request(path: String, body: JSONObject?): JSONObject = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(BASE + path).header("Accept", "application/json")
        if (body == null) builder.get() else builder
            .header("Origin", BASE)
            .header("Referer", "$BASE/")
            .post(body.toString().toRequestBody(JSON_TYPE))
        client.newCall(builder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val json = try { if (raw.isBlank()) JSONObject() else JSONObject(raw) }
                catch (_: Exception) { JSONObject().put("error", "Respuesta no válida del servidor.") }
            if (!response.isSuccessful) {
                throw AaxApiException(response.code, json.optString("error", "Error HTTP ${response.code}."))
            }
            json
        }
    }
}
