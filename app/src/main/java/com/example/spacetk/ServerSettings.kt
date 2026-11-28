package com.example.spacetk

import android.content.SharedPreferences

private const val KEY_HOST = "host"
private const val KEY_PORT = "port"
private const val KEY_USERNAME = "username"
private const val DEFAULT_PORT = "8090"

/** The last server connected to successfully. The password is deliberately never stored. */
class ServerSettings(private val preferences: SharedPreferences) {
    val host: String get() = preferences.getString(KEY_HOST, null).orEmpty()
    val port: String get() = preferences.getString(KEY_PORT, null) ?: DEFAULT_PORT
    val username: String get() = preferences.getString(KEY_USERNAME, null).orEmpty()

    fun save(host: String, port: String, username: String) {
        preferences.edit()
            .putString(KEY_HOST, host)
            .putString(KEY_PORT, port)
            .putString(KEY_USERNAME, username)
            .apply()
    }
}
