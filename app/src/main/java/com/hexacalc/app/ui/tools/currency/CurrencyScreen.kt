package com.hexacalc.app.ui.tools.currency

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.data.CurrencyRate
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HeroResultCard
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard

@Composable
fun CurrencyScreen(
    settings: AppSettings,
    currencies: List<CurrencyRate>,
    onSaveCurrencies: (List<CurrencyRate>) -> Unit,
    onResetCurrencies: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val copiedMsg = stringResource(R.string.msg_copied)
    fun copyStr(text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText("HexaCalc", text))
        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
    }

    var fromCode by remember { mutableStateOf("USD") }
    var toCode by remember { mutableStateOf("RUB") }
    var amountText by remember { mutableStateOf("100") }
    var editing by remember { mutableStateOf<CurrencyRate?>(null) }
    var adding by remember { mutableStateOf(false) }

    val from = currencies.firstOrNull { it.code == fromCode } ?: currencies.first()
    val to = currencies.firstOrNull { it.code == toCode } ?: currencies.getOrElse(1) { currencies.first() }
    val amount = MathEngine.parseUserNumber(amountText)
    val usdBase = amount?.div(from.ratePerUsd)
    val result = usdBase?.times(to.ratePerUsd)
    val formatted = result?.let {
        MathEngine.formatDouble(it, 4, settings.decimalSeparator, settings.grouping)
    } ?: "—"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HexaTopBar(
                title = stringResource(R.string.tool_currency),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { adding = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.curr_add))
                    }
                    IconButton(onClick = onResetCurrencies) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = stringResource(R.string.curr_reset))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HeroResultCard(
                    label = "${from.code} → ${to.code}",
                    value = "$formatted ${to.code}",
                    subtitle = "1 ${from.code} = ${
                        MathEngine.formatDouble(to.ratePerUsd / from.ratePerUsd, 4, settings.decimalSeparator, settings.grouping)
                    } ${to.code} · ${stringResource(R.string.curr_offline_note)}",
                )
            }

            item {
                ToolCard {
                    NumberInputField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = stringResource(R.string.conv_value),
                        suffix = from.code,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CurrencyDropdown(
                            label = stringResource(R.string.conv_from),
                            selected = from,
                            items = currencies,
                            onSelect = { fromCode = it.code },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                val t = fromCode
                                fromCode = toCode
                                toCode = t
                            },
                        ) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = stringResource(R.string.conv_swap))
                        }
                        CurrencyDropdown(
                            label = stringResource(R.string.conv_to),
                            selected = to,
                            items = currencies,
                            onSelect = { toCode = it.code },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            items(currencies, key = { it.code }) { rate ->
                val converted = usdBase?.times(rate.ratePerUsd)
                val valText = converted?.let {
                    MathEngine.formatDouble(it, 2, settings.decimalSeparator, settings.grouping)
                } ?: "—"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (rate.code == to.code) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .clickable {
                            toCode = rate.code
                            if (converted != null) {
                                copyStr(valText)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rate.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${rate.name} · 1 USD = ${
                                MathEngine.formatDouble(rate.ratePerUsd, 4, settings.decimalSeparator, settings.grouping)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = valText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    IconButton(onClick = { editing = rate }) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.curr_edit))
                    }
                    if (rate.code != "USD" && currencies.size > 2) {
                        IconButton(
                            onClick = {
                                val next = currencies.filterNot { it.code == rate.code }
                                onSaveCurrencies(next)
                                if (fromCode == rate.code) fromCode = next.first().code
                                if (toCode == rate.code) toCode = next.first().code
                            },
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        val target = editing
        var code by remember(target) { mutableStateOf(target?.code ?: "") }
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var rateStr by remember(target) { mutableStateOf(target?.ratePerUsd?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { adding = false; editing = null },
            title = {
                Text(stringResource(if (target == null) R.string.curr_add else R.string.curr_edit))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { if (target == null) code = it.uppercase().take(6) },
                        label = { Text(stringResource(R.string.curr_code)) },
                        singleLine = true,
                        enabled = target == null,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.curr_name)) },
                        singleLine = true,
                    )
                    NumberInputField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = stringResource(R.string.curr_rate_per_usd),
                        allowEmpty = false,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val c = code.trim().uppercase()
                        val r = MathEngine.parseUserNumber(rateStr)
                        if (c.isNotEmpty() && r != null && r > 0.0) {
                            val entry = CurrencyRate(c, name.trim().ifEmpty { c }, if (c == "USD") 1.0 else r)
                            val updated = if (target == null) {
                                currencies.filterNot { it.code == c } + entry
                            } else {
                                currencies.map { if (it.code == target.code) entry else it }
                            }
                            onSaveCurrencies(updated)
                            adding = false
                            editing = null
                        }
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { adding = false; editing = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun CurrencyDropdown(
    label: String,
    selected: CurrencyRate,
    items: List<CurrencyRate>,
    onSelect: (CurrencyRate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(selected.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Rounded.ArrowDropDown, null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { rate ->
                DropdownMenuItem(
                    text = { Text("${rate.code} — ${rate.name}") },
                    onClick = {
                        expanded = false
                        onSelect(rate)
                    },
                )
            }
        }
    }
}
