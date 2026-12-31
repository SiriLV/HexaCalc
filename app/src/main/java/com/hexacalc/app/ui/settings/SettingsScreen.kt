package com.hexacalc.app.ui.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.hexacalc.app.R
import com.hexacalc.app.data.AppLanguage
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.data.HexaCalcRepository
import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.DecimalSeparator
import com.hexacalc.app.theme.ThemeMode
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.ToolCard
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    repository: HexaCalcRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backupOk = stringResource(R.string.msg_backup_saved)
    val backupFail = stringResource(R.string.msg_export_failed)
    val restoreOk = stringResource(R.string.msg_backup_restored)
    val restoreFail = stringResource(R.string.msg_import_failed)

    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportFullBackupJson()
                    val stream = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                    true
                }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) backupOk else backupFail, Toast.LENGTH_SHORT).show()
        }
    }

    val importBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching false
                    val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    repository.importFullBackupJson(raw)
                }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) restoreOk else restoreFail, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.settings_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToolCard(stringResource(R.string.settings_appearance)) {
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                        ThemeMode.AMOLED to R.string.theme_amoled,
                    ).forEach { (mode, resId) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { scope.launch { repository.setThemeMode(mode) } },
                            label = { Text(stringResource(resId)) },
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SwitchRow(
                        label = stringResource(R.string.settings_dynamic_color),
                        checked = settings.dynamicColor,
                        onCheckedChange = { scope.launch { repository.setDynamicColor(it) } },
                    )
                }
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppLanguage.SYSTEM to R.string.lang_system,
                        AppLanguage.RU to R.string.lang_ru,
                        AppLanguage.EN to R.string.lang_en,
                    ).forEach { (lang, resId) ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = {
                                scope.launch { repository.setLanguage(lang) }
                                val list = if (lang.tag.isEmpty()) LocaleListCompat.getEmptyLocaleList()
                                else LocaleListCompat.forLanguageTags(lang.tag)
                                AppCompatDelegate.setApplicationLocales(list)
                            },
                            label = { Text(stringResource(resId)) },
                        )
                    }
                }
            }

            ToolCard(stringResource(R.string.tool_calculator)) {
                SwitchRow(
                    label = stringResource(R.string.settings_live_preview),
                    checked = settings.livePreview,
                    onCheckedChange = { scope.launch { repository.setLivePreview(it) } },
                )
                SwitchRow(
                    label = stringResource(R.string.settings_grouping),
                    checked = settings.grouping,
                    onCheckedChange = { scope.launch { repository.setGrouping(it) } },
                )
                SwitchRow(
                    label = stringResource(R.string.settings_haptics),
                    checked = settings.haptics,
                    onCheckedChange = { scope.launch { repository.setHaptics(it) } },
                )
                Text(
                    text = stringResource(R.string.settings_precision, settings.precision),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = settings.precision.toFloat(),
                    onValueChange = { scope.launch { repository.setPrecision(it.roundToInt()) } },
                    valueRange = 2f..12f,
                    steps = 9,
                )
                Text(stringResource(R.string.settings_decimal_sep), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.decimalSeparator == DecimalSeparator.DOT,
                        onClick = { scope.launch { repository.setDecimalSeparator(DecimalSeparator.DOT) } },
                        label = { Text(".") },
                    )
                    FilterChip(
                        selected = settings.decimalSeparator == DecimalSeparator.COMMA,
                        onClick = { scope.launch { repository.setDecimalSeparator(DecimalSeparator.COMMA) } },
                        label = { Text(",") },
                    )
                }
                Text(stringResource(R.string.settings_angle_mode), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AngleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.angleMode == mode,
                            onClick = { scope.launch { repository.setAngleMode(mode) } },
                            label = { Text(mode.name) },
                        )
                    }
                }
            }

            ToolCard(stringResource(R.string.settings_backup)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { exportBackup.launch("hexacalc-backup.json") }) {
                        Text(stringResource(R.string.action_export))
                    }
                    OutlinedButton(onClick = { importBackup.launch(arrayOf("application/json", "*/*")) }) {
                        Text(stringResource(R.string.action_import))
                    }
                }
            }

            ToolCard(stringResource(R.string.settings_about)) {
                Text(
                    text = "HexaCalc 1.3.1",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.about_license),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
