package com.clockstopper.april

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject

/** Persists the Better Auth session cookie encrypted with the Android Keystore. */
class PersistentCookieJar(private val context: Context) : CookieJar {
    private val cookies = mutableListOf<Cookie>()

    init {
        val saved = SecretStore.read(context, "auth_cookies")
        if (!saved.isNullOrBlank()) {
            try {
                val array = JSONArray(saved)
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val builder = Cookie.Builder()
                        .name(item.getString("name"))
                        .value(item.getString("value"))
                        .path(item.getString("path"))
                        .expiresAt(item.getLong("expiresAt"))
                    if (item.getBoolean("hostOnly")) builder.hostOnlyDomain(item.getString("domain"))
                    else builder.domain(item.getString("domain"))
                    if (item.optBoolean("secure")) builder.secure()
                    if (item.optBoolean("httpOnly")) builder.httpOnly()
                    cookies.add(builder.build())
                }
            } catch (_: Exception) {
                cookies.clear()
                SecretStore.write(context, "auth_cookies", "")
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, newCookies: List<Cookie>) {
        synchronized(cookies) {
            cookies.removeAll { old -> newCookies.any { it.name == old.name && it.domain == old.domain && it.path == old.path } }
            cookies.addAll(newCookies.filterNot { it.expiresAt < System.currentTimeMillis() })
            persist()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(cookies) {
        cookies.removeAll { it.expiresAt < System.currentTimeMillis() }
        persist()
        cookies.filter { it.matches(url) }
    }

    private fun persist() {
        val array = JSONArray()
        cookies.forEach { cookie ->
            array.put(JSONObject()
                .put("name", cookie.name)
                .put("value", cookie.value)
                .put("domain", cookie.domain)
                .put("path", cookie.path)
                .put("expiresAt", cookie.expiresAt)
                .put("hostOnly", cookie.hostOnly)
                .put("secure", cookie.secure)
                .put("httpOnly", cookie.httpOnly))
        }
        SecretStore.write(context, "auth_cookies", array.toString())
    }

    fun clear() = synchronized(cookies) {
        cookies.clear()
        SecretStore.write(context, "auth_cookies", "")
    }
}
