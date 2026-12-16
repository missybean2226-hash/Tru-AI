package com.clockstopper.april

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import java.util.concurrent.TimeUnit

data class Workspace(val id: String, val name: String, val slug: String)
data class Project(val id: String, val workspaceId: String, val name: String, val slug: String, val type: String)
data class ProjectFile(val id: String, val path: String, val content: String, val language: String?)

private const val DEFAULT_API_BASE = "https://april-api-pied.vercel.app"

class AprilApi(context: Context) {
    private val appContext = context.applicationContext
    private val cookieJar = PersistentCookieJar(appContext)
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun pref(name: String) = appContext.getSharedPreferences("april_connection", Context.MODE_PRIVATE)
    private fun apiBase(): String = pref("api").getString("base", DEFAULT_API_BASE)!!.trim().trimEnd('/')
    private fun authBase(): String = pref("auth").getString("base", DEFAULT_AUTH_BASE)!!.trim().trimEnd('/')
    private var accessToken: String?
        get() = SecretStore.read(appContext, "access_token")
        set(value) { if (value == null) SecretStore.clear(appContext) else SecretStore.write(appContext, "access_token", value) }

    fun hasSession(): Boolean = !accessToken.isNullOrBlank()

    fun saveApiBase(value: String) {
        pref("api").edit().putString("base", value.trim().trimEnd('/')).apply()
    }

    suspend fun signIn(email: String, password: String): String = withContext(Dispatchers.IO) {
        authenticate("/sign-in/email", JSONObject().put("email", email).put("password", password).put("rememberMe", true))
        "Signed in successfully."
    }

    suspend fun signUp(name: String, email: String, password: String): String = withContext(Dispatchers.IO) {
        authenticate("/sign-up/email", JSONObject().put("name", name).put("email", email)
            .put("password", password).put("rememberMe", true))
        "Account created and signed in."
    }

    private fun authenticate(endpoint: String, body: JSONObject) {
        val request = Request.Builder()
            .url("${authBase()}${endpoint}")
            .header("Origin", "https://april-api-pied.vercel.app")
            .header("Accept", "application/json")
            .post(body.toString().toRequestBody(jsonType))
            .build()
        execute(request)
        val session = Request.Builder()
            .url("${authBase()}/get-session")
            .header("Origin", "https://april-api-pied.vercel.app")
            .header("Accept", "application/json")
            .get().build()
        val response = client.newCall(session).execute()
        response.use {
            val responseBody = it.body?.string().orEmpty()
            if (!it.isSuccessful) throw IOException("Account request succeeded, but session setup failed (${it.code}): ${parseError(responseBody, it.code)}")
            val headerToken = it.header("Set-Auth-Jwt") ?: it.header("set-auth-jwt")
            if (!headerToken.isNullOrBlank()) {
                accessToken = headerToken
                return
            }
        }
        // Some Neon Auth deployments expose the JWT through /token rather than the response header.
        val tokenRequest = Request.Builder()
            .url("${authBase()}/token")
            .header("Origin", "https://april-api-pied.vercel.app")
            .header("Accept", "application/json")
            .get().build()
        val tokenResponse = client.newCall(tokenRequest).execute()
        tokenResponse.use {
            val raw = it.body?.string().orEmpty()
            if (!it.isSuccessful) throw IOException("Account was created, but April could not obtain its API token (${it.code}): ${parseError(raw, it.code)}")
            val token = try { JSONObject(raw).optString("token") } catch (_: Exception) { "" }
            if (token.isBlank()) throw IOException("Account response received, but no API JWT was returned. Check Neon Auth's JWT plugin.")
            accessToken = token
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url("${authBase()}/sign-out").post("{}".toRequestBody(jsonType)).build()
            client.newCall(request).execute().close()
        } finally {
            accessToken = null
            cookieJar.clear()
        }
    }

    suspend fun workspaces(): List<Workspace> = withContext(Dispatchers.IO) {
        val array = apiRequest("GET", "/v1/workspaces") as JSONArray
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Workspace(item.getString("id"), item.getString("name"), item.getString("slug"))
        }
    }

    suspend fun createWorkspace(name: String): Workspace = withContext(Dispatchers.IO) {
        val slug = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(64)
        val obj = apiRequest("POST", "/v1/workspaces", JSONObject().put("name", name.trim()).put("slug", slug)) as JSONObject
        Workspace(obj.getString("id"), obj.getString("name"), obj.getString("slug"))
    }

    suspend fun projects(workspaceId: String): List<Project> = withContext(Dispatchers.IO) {
        val array = apiRequest("GET", "/v1/workspaces/$workspaceId/projects") as JSONArray
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Project(item.getString("id"), item.getString("workspace_id"), item.getString("name"),
                item.getString("slug"), item.optString("project_type", "general"))
        }
    }

    suspend fun createProject(workspaceId: String, name: String, type: String): Project = withContext(Dispatchers.IO) {
        val slug = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(64)
        val body = JSONObject().put("name", name.trim()).put("slug", slug).put("project_type", type)
        val item = apiRequest("POST", "/v1/workspaces/$workspaceId/projects", body) as JSONObject
        Project(item.getString("id"), item.getString("workspace_id"), item.getString("name"),
            item.getString("slug"), item.optString("project_type", type))
    }

    suspend fun files(projectId: String): List<ProjectFile> = withContext(Dispatchers.IO) {
        val array = apiRequest("GET", "/v1/projects/$projectId/files") as JSONArray
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            ProjectFile(item.getString("id"), item.getString("path"), item.optString("content", ""),
                item.optString("language").takeIf { value -> value.isNotBlank() && value != "null" })
        }
    }

    suspend fun createFile(projectId: String, path: String, content: String, language: String?): ProjectFile =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("path", path).put("content", content)
            if (language != null) body.put("language", language)
            val item = apiRequest("POST", "/v1/projects/$projectId/files", body) as JSONObject
            ProjectFile(item.getString("id"), item.getString("path"), item.optString("content", ""), language)
        }

    suspend fun updateFile(fileId: String, content: String, message: String): ProjectFile =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("content", content).put("commit_message", message)
            val item = apiRequest("PUT", "/v1/files/$fileId", body) as JSONObject
            ProjectFile(item.getString("id"), item.getString("path"), item.optString("content", ""),
                item.optString("language").takeIf { it.isNotBlank() && it != "null" })
        }

    suspend fun runFile(projectId: String, fileId: String): CloudRun = withContext(Dispatchers.IO) {
        val body = JSONObject().put("file_id", fileId).put("language", "python").put("timeout_seconds", 10)
        parseRun(apiRequest("POST", "/v1/projects/$projectId/runs", body) as JSONObject)
    }

    suspend fun runStatus(projectId: String, runId: String): CloudRun = withContext(Dispatchers.IO) {
        parseRun(apiRequest("GET", "/v1/projects/$projectId/runs/$runId") as JSONObject)
    }

    private fun parseRun(item: JSONObject) = CloudRun(
        item.getString("id"), item.getString("status"), item.optString("stdout", ""),
        item.optString("stderr", "").takeIf { it.isNotBlank() },
        item.optInt("exit_code").takeIf { item.has("exit_code") && !item.isNull("exit_code") }
    )

    private fun apiRequest(method: String, path: String, body: JSONObject? = null): Any {
        val base = apiBase()
        if (base.isBlank()) throw IOException("Set the April API URL in Connection settings first.")
        val token = accessToken ?: throw IOException("Please sign in again.")
        val builder = Request.Builder().url(base + path).header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "PUT" -> builder.put((body ?: JSONObject()).toString().toRequestBody(jsonType))
        }
        val request = builder.build()
        val response = client.newCall(request).execute()
        response.use {
            val raw = it.body?.string().orEmpty()
            if (!it.isSuccessful) throw IOException(parseError(raw, it.code))
            return if (raw.trimStart().startsWith("[")) JSONArray(raw) else JSONObject(raw)
        }
    }

    private fun execute(request: Request) {
        val response = client.newCall(request).execute()
        response.use {
            if (!it.isSuccessful) throw IOException(parseError(it.body?.string().orEmpty(), it.code))
        }
    }

    private fun parseError(raw: String, code: Int): String = try {
        val json = JSONObject(raw)
        json.optString("message").ifBlank {
            json.optString("detail").ifBlank {
                json.optJSONObject("error")?.optString("message")?.ifBlank { "Request failed ($code)." }
                    ?: json.optString("code").ifBlank { "Request failed ($code)." }
            }
        }
    } catch (_: Exception) {
        raw.takeIf { it.isNotBlank() }?.take(240) ?: "Request failed ($code)."
    }

    companion object {
        const val DEFAULT_AUTH_BASE = "https://ep-jolly-surf-bd8fgdh9.neonauth.c-8.us-east-2.aws.neon.tech/neondb/auth"
    }
}

private class MemoryCookieJar : CookieJar {
    private val cookies = mutableListOf<Cookie>()
    override fun saveFromResponse(url: HttpUrl, newCookies: List<Cookie>) {
        synchronized(cookies) {
            cookies.removeAll { old -> newCookies.any { it.name == old.name && it.domain == old.domain && it.path == old.path } }
            cookies.addAll(newCookies.filterNot { it.expiresAt < System.currentTimeMillis() })
        }
    }
    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(cookies) {
        cookies.removeAll { it.expiresAt < System.currentTimeMillis() }
        cookies.filter { it.matches(url) }
    }
    fun clear() = synchronized(cookies) { cookies.clear() }
}
