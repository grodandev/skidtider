package com.example.skidtider

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Var tiderna kommer ifrån, i turordning:
 * 1. Den inbyggda kopian av data/skidtider.json (finns alltid, även utan nät).
 * 2. Den senast hämtade kopian från GitHub, sparad i appens egen mapp.
 * 3. En ny hämtning från GitHub. Filen där hålls aktuell av ett schemalagt jobb
 *    som varje vecka kontrollerar IBU:s och FIS:s tider.
 * Den av 1 och 2 som är senast uppdaterad visas tills hämtningen är klar.
 */
class ScheduleRepository(private val context: Context) {

    companion object {
        const val DATA_URL =
            "https://raw.githubusercontent.com/grodandev/skidtider/main/data/skidtider.json"
        private const val ASSET = "skidtider.json"
        private const val CACHE = "skidtider-hamtad.json"
    }

    private val cacheFile get() = File(context.filesDir, CACHE)

    suspend fun loadLocal(): Schedule = withContext(Dispatchers.IO) {
        val bundled = ScheduleParser.parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })
        val cached = runCatching { ScheduleParser.parse(cacheFile.readText()) }.getOrNull()
        if (cached?.updated != null && bundled.updated != null && cached.updated.isAfter(bundled.updated)) cached
        else if (cached != null && bundled.updated == null) cached
        else bundled
    }

    /** Hämtar filen från GitHub. Sparar den bara om den går att tolka. */
    suspend fun fetchRemote(): Schedule = withContext(Dispatchers.IO) {
        val conn = (URL(DATA_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            if (conn.responseCode != 200) error("Servern svarade ${conn.responseCode}")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val schedule = ScheduleParser.parse(text)
            cacheFile.writeText(text)
            schedule
        } finally {
            conn.disconnect()
        }
    }
}
