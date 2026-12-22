package com.example.data

import android.content.Context
import android.net.Uri
import com.example.core.FreedomConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class FreedomRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun load(): FreedomConfiguration = withContext(Dispatchers.IO) {
        val raw = prefs.getString(KEY_CONFIG_JSON, null)
        if (raw.isNullOrBlank()) {
            FreedomConfiguration()
        } else {
            runCatching { FreedomJsonCodec.decode(raw) }
                .getOrElse { FreedomConfiguration() }
        }
    }

    suspend fun save(config: FreedomConfiguration): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = FreedomJsonCodec.encode(config)
            prefs.edit().putString(KEY_CONFIG_JSON, encoded).apply()
            true
        }.getOrDefault(false)
    }

    suspend fun exportToUri(destination: Uri, config: FreedomConfiguration): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = FreedomJsonCodec.encode(config).toByteArray(Charsets.UTF_8)
                appContext.contentResolver.openOutputStream(destination)?.use { out ->
                    out.write(payload)
                    out.flush()
                } ?: error("Cannot open output stream")
            }
        }

    suspend fun importFromUri(source: Uri): Result<FreedomConfiguration> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = appContext.contentResolver.openInputStream(source)?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                } ?: error("Cannot open input stream")
                FreedomJsonCodec.decode(text)
            }
        }

    companion object {
        private const val PREFS_NAME = "essential_freedom_studio_v2"
        private const val KEY_CONFIG_JSON = "config_json"
    }
}
