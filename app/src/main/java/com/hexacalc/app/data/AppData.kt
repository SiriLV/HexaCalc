package com.hexacalc.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.DecimalSeparator
import com.hexacalc.app.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.hexacalc.app.ui.tools.sandbox.SandboxProject

private val Context.hexaDataStore by preferencesDataStore(name = "hexacalc_store")

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    EN("en"),
    RU("ru"),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val precision: Int = 10,
    val livePreview: Boolean = true,
    val haptics: Boolean = true,
    val decimalSeparator: DecimalSeparator = DecimalSeparator.DOT,
    val grouping: Boolean = true,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val memoryValue: String = "",
    val recentTools: List<String> = emptyList(),
)

@Serializable
data class HistoryEntry(
    val id: Long = 0L,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = "",
    val isFavorite: Boolean = false,
)

@Serializable
data class HistoryBackupFile(
    val version: Int = 1,
    val entries: List<HistoryEntry> = emptyList(),
)

@Serializable
data class CurrencyRate(
    val code: String,
    val name: String,
    val ratePerUsd: Double,
)

@Serializable
data class ConverterFavorite(
    val fromId: String,
    val toId: String,
)

@Serializable
data class FullBackup(
    val version: Int = 1,
    val history: List<HistoryEntry> = emptyList(),
    val currencies: List<CurrencyRate> = emptyList(),
    val converterFavorites: List<ConverterFavorite> = emptyList(),
    val memoryValue: String = "",
)

val DEFAULT_CURRENCY_RATES: List<CurrencyRate> = listOf(
    CurrencyRate("USD", "US Dollar", 1.0),
    CurrencyRate("EUR", "Euro", 0.94),
    CurrencyRate("RUB", "Russian Ruble", 82.1),
    CurrencyRate("GBP", "British Pound", 0.78),
    CurrencyRate("CNY", "Chinese Yuan", 6.67),
    CurrencyRate("JPY", "Japanese Yen", 162.5),
    CurrencyRate("CHF", "Swiss Franc", 0.87),
    CurrencyRate("KZT", "Kazakhstani Tenge", 453.5),
    CurrencyRate("BYN", "Belarusian Ruble", 3.01),
    CurrencyRate("TRY", "Turkish Lira", 51.6),
    CurrencyRate("AED", "UAE Dirham", 3.67),
    CurrencyRate("UAH", "Ukrainian Hryvnia", 45.2),
    CurrencyRate("PLN", "Polish Zloty", 4.14),
    CurrencyRate("CAD", "Canadian Dollar", 1.44),
    CurrencyRate("AUD", "Australian Dollar", 1.54),
    CurrencyRate("KRW", "South Korean Won", 1333.5),
    CurrencyRate("INR", "Indian Rupee", 93.6),
    CurrencyRate("BRL", "Brazilian Real", 5.67),
)

private val jsonCodec = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
}

class HexaCalcRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val ANGLE = stringPreferencesKey("angle_mode")
        val PRECISION = intPreferencesKey("precision")
        val PREVIEW = booleanPreferencesKey("live_preview")
        val HAPTICS = booleanPreferencesKey("haptics")
        val DECIMAL = stringPreferencesKey("decimal_sep")
        val GROUPING = booleanPreferencesKey("grouping")
        val LANGUAGE = stringPreferencesKey("language")
        val MEMORY = stringPreferencesKey("memory_value")
        val RECENT = stringPreferencesKey("recent_tools")
        val HISTORY = stringPreferencesKey("history_json")
        val CURRENCIES = stringPreferencesKey("currencies_json")
        val CONV_FAVS = stringPreferencesKey("converter_favorites_json")
        val SANDBOX_PROJECTS = stringPreferencesKey("sandbox_projects_json")
    }

    val settings: Flow<AppSettings> = context.hexaDataStore.data.map { p ->
        AppSettings(
            themeMode = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            dynamicColor = p[Keys.DYNAMIC] ?: false,
            angleMode = p[Keys.ANGLE]?.let { runCatching { AngleMode.valueOf(it) }.getOrNull() } ?: AngleMode.DEG,
            precision = (p[Keys.PRECISION] ?: 10).coerceIn(2, 12),
            livePreview = p[Keys.PREVIEW] ?: true,
            haptics = p[Keys.HAPTICS] ?: true,
            decimalSeparator = p[Keys.DECIMAL]?.let { runCatching { DecimalSeparator.valueOf(it) }.getOrNull() }
                ?: DecimalSeparator.DOT,
            grouping = p[Keys.GROUPING] ?: true,
            language = p[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.SYSTEM,
            memoryValue = p[Keys.MEMORY] ?: "",
            recentTools = p[Keys.RECENT]?.split(',')?.filter { it.isNotBlank() }.orEmpty(),
        )
    }

    val history: Flow<List<HistoryEntry>> = context.hexaDataStore.data.map { p ->
        decodeHistory(p[Keys.HISTORY].orEmpty())
    }

    val currencies: Flow<List<CurrencyRate>> = context.hexaDataStore.data.map { p ->
        decodeCurrencies(p[Keys.CURRENCIES].orEmpty())
    }

    val converterFavorites: Flow<List<ConverterFavorite>> = context.hexaDataStore.data.map { p ->
        val raw = p[Keys.CONV_FAVS].orEmpty()
        if (raw.isBlank()) emptyList()
        else runCatching { jsonCodec.decodeFromString<List<ConverterFavorite>>(raw) }.getOrDefault(emptyList())
    }

    val sandboxProjects: Flow<List<SandboxProject>> = context.hexaDataStore.data.map { p ->
        val raw = p[Keys.SANDBOX_PROJECTS].orEmpty()
        if (raw.isBlank()) emptyList()
        else runCatching { jsonCodec.decodeFromString<List<SandboxProject>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveSandboxProject(project: SandboxProject) {
        context.hexaDataStore.edit { p ->
            val current = p[Keys.SANDBOX_PROJECTS].orEmpty().let { raw ->
                if (raw.isBlank()) emptyList()
                else runCatching { jsonCodec.decodeFromString<List<SandboxProject>>(raw) }.getOrDefault(emptyList())
            }
            val updated = (listOf(project) + current.filterNot { it.id == project.id }).take(40)
            p[Keys.SANDBOX_PROJECTS] = jsonCodec.encodeToString(updated)
        }
    }

    suspend fun deleteSandboxProject(id: String) {
        context.hexaDataStore.edit { p ->
            val current = p[Keys.SANDBOX_PROJECTS].orEmpty().let { raw ->
                if (raw.isBlank()) emptyList()
                else runCatching { jsonCodec.decodeFromString<List<SandboxProject>>(raw) }.getOrDefault(emptyList())
            }
            p[Keys.SANDBOX_PROJECTS] = jsonCodec.encodeToString(current.filterNot { it.id == id })
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = editKey(Keys.THEME, mode.name)
    suspend fun setDynamicColor(enabled: Boolean) = editKey(Keys.DYNAMIC, enabled)
    suspend fun setAngleMode(mode: AngleMode) = editKey(Keys.ANGLE, mode.name)
    suspend fun setPrecision(value: Int) = editKey(Keys.PRECISION, value.coerceIn(2, 12))
    suspend fun setLivePreview(enabled: Boolean) = editKey(Keys.PREVIEW, enabled)
    suspend fun setHaptics(enabled: Boolean) = editKey(Keys.HAPTICS, enabled)
    suspend fun setDecimalSeparator(sep: DecimalSeparator) = editKey(Keys.DECIMAL, sep.name)
    suspend fun setGrouping(enabled: Boolean) = editKey(Keys.GROUPING, enabled)
    suspend fun setLanguage(lang: AppLanguage) = editKey(Keys.LANGUAGE, lang.name)
    suspend fun setMemory(value: String) = editKey(Keys.MEMORY, value)

    suspend fun recordRecentTool(route: String) {
        context.hexaDataStore.edit { p ->
            val current = p[Keys.RECENT]?.split(',')?.filter { it.isNotBlank() }.orEmpty()
            val updated = (listOf(route) + current.filter { it != route }).take(6)
            p[Keys.RECENT] = updated.joinToString(",")
        }
    }

    suspend fun addHistory(expression: String, result: String) {
        context.hexaDataStore.edit { p ->
            val list = decodeHistory(p[Keys.HISTORY].orEmpty())
            val nextId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
            val entry = HistoryEntry(id = nextId, expression = expression, result = result)
            p[Keys.HISTORY] = jsonCodec.encodeToString(listOf(entry) + list.take(MAX_HISTORY - 1))
        }
    }

    suspend fun toggleFavorite(id: Long) {
        context.hexaDataStore.edit { p ->
            val list = decodeHistory(p[Keys.HISTORY].orEmpty()).map {
                if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
            }
            p[Keys.HISTORY] = jsonCodec.encodeToString(list)
        }
    }

    suspend fun updateNote(id: Long, note: String) {
        context.hexaDataStore.edit { p ->
            val list = decodeHistory(p[Keys.HISTORY].orEmpty()).map {
                if (it.id == id) it.copy(note = note.trim()) else it
            }
            p[Keys.HISTORY] = jsonCodec.encodeToString(list)
        }
    }

    suspend fun deleteHistory(id: Long) {
        context.hexaDataStore.edit { p ->
            val list = decodeHistory(p[Keys.HISTORY].orEmpty()).filterNot { it.id == id }
            p[Keys.HISTORY] = jsonCodec.encodeToString(list)
        }
    }

    suspend fun clearHistory(keepFavorites: Boolean = true) {
        context.hexaDataStore.edit { p ->
            val list = if (keepFavorites) decodeHistory(p[Keys.HISTORY].orEmpty()).filter { it.isFavorite } else emptyList()
            p[Keys.HISTORY] = jsonCodec.encodeToString(list)
        }
    }

    suspend fun exportHistoryJson(): String =
        jsonCodec.encodeToString(HistoryBackupFile(entries = history.first()))

    suspend fun importHistoryJson(raw: String): Int? =
        runCatching {
            val incoming = jsonCodec.decodeFromString<HistoryBackupFile>(raw).entries.filter { it.expression.isNotBlank() }
            var added = 0
            context.hexaDataStore.edit { p ->
                val current = decodeHistory(p[Keys.HISTORY].orEmpty()).toMutableList()
                val existing = current.map { it.expression to it.timestamp }.toMutableSet()
                var nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
                incoming.forEach { entry ->
                    val key = entry.expression to entry.timestamp
                    if (key !in existing) {
                        current.add(0, entry.copy(id = nextId++))
                        existing += key
                        added++
                    }
                }
                p[Keys.HISTORY] = jsonCodec.encodeToString(current.take(MAX_HISTORY))
            }
            added
        }.getOrNull()

    suspend fun saveCurrencies(list: List<CurrencyRate>) =
        editKey(Keys.CURRENCIES, jsonCodec.encodeToString(list))

    suspend fun resetCurrencies() = saveCurrencies(DEFAULT_CURRENCY_RATES)

    suspend fun toggleConverterFavorite(fromId: String, toId: String) {
        context.hexaDataStore.edit { p ->
            val raw = p[Keys.CONV_FAVS].orEmpty()
            val list = if (raw.isBlank()) mutableListOf()
            else runCatching { jsonCodec.decodeFromString<List<ConverterFavorite>>(raw).toMutableList() }.getOrDefault(mutableListOf())
            val pair = ConverterFavorite(fromId, toId)
            if (pair in list) list.remove(pair) else list.add(0, pair)
            p[Keys.CONV_FAVS] = jsonCodec.encodeToString(list.take(24))
        }
    }

    suspend fun exportFullBackupJson(): String =
        jsonCodec.encodeToString(
            FullBackup(
                history = history.first(),
                currencies = currencies.first(),
                converterFavorites = converterFavorites.first(),
                memoryValue = settings.first().memoryValue,
            )
        )

    suspend fun importFullBackupJson(raw: String): Boolean =
        runCatching {
            val backup = jsonCodec.decodeFromString<FullBackup>(raw)
            context.hexaDataStore.edit { p ->
                p[Keys.HISTORY] = jsonCodec.encodeToString(backup.history.take(MAX_HISTORY))
                if (backup.currencies.isNotEmpty()) {
                    p[Keys.CURRENCIES] = jsonCodec.encodeToString(backup.currencies)
                }
                p[Keys.CONV_FAVS] = jsonCodec.encodeToString(backup.converterFavorites)
                p[Keys.MEMORY] = backup.memoryValue
            }
            true
        }.getOrDefault(false)

    private suspend fun <T> editKey(key: androidx.datastore.preferences.core.Preferences.Key<T>, value: T) {
        context.hexaDataStore.edit { it[key] = value }
    }

    private fun decodeHistory(raw: String): List<HistoryEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching { jsonCodec.decodeFromString<List<HistoryEntry>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeCurrencies(raw: String): List<CurrencyRate> {
        if (raw.isBlank()) return DEFAULT_CURRENCY_RATES
        return runCatching {
            jsonCodec.decodeFromString<List<CurrencyRate>>(raw)
                .filter { it.code.isNotBlank() && it.ratePerUsd > 0.0 && it.ratePerUsd.isFinite() }
        }.getOrDefault(emptyList()).ifEmpty { DEFAULT_CURRENCY_RATES }
    }

    private companion object {
        const val MAX_HISTORY = 500
    }
}
