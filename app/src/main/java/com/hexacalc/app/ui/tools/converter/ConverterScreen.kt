package com.hexacalc.app.ui.tools.converter

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.data.ConverterFavorite
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HeroResultCard
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard

@Composable
fun ConverterScreen(
    settings: AppSettings,
    favorites: List<ConverterFavorite>,
    onToggleFavorite: (String, String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val copiedMsg = stringResource(R.string.msg_copied)

    var selectedCategory by remember { mutableStateOf(UnitCategory.LENGTH) }
    var fromUnitId by remember { mutableStateOf("m") }
    var toUnitId by remember { mutableStateOf("ft") }
    var inputText by remember { mutableStateOf("1") }
    var searchQuery by remember { mutableStateOf("") }

    val unitsInCat = remember(selectedCategory) { UnitCatalog.byCategory(selectedCategory) }
    val fromUnit = UnitCatalog.findById(fromUnitId)?.takeIf { it.category == selectedCategory } ?: unitsInCat.first()
    val toUnit = UnitCatalog.findById(toUnitId)?.takeIf { it.category == selectedCategory }
        ?: unitsInCat.getOrElse(1) { unitsInCat.first() }

    val parsedInput = MathEngine.parseUserNumber(inputText)
    val converted = parsedInput?.let { UnitCatalog.convert(it, fromUnit, toUnit) }
    val formattedResult = converted?.let {
        MathEngine.formatDouble(it, settings.precision.coerceAtMost(8), settings.decimalSeparator, settings.grouping)
    } ?: "—"

    val isFavorite = favorites.any { it.fromId == fromUnit.id && it.toId == toUnit.id }
    val unitNames = unitsInCat.associateWith { stringResource(it.nameRes) }
    val filteredUnits = remember(unitsInCat, searchQuery, unitNames) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) unitsInCat
        else unitsInCat.filter {
            unitNames.getValue(it).lowercase().contains(q) || it.symbol.lowercase().contains(q)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HexaTopBar(
                title = stringResource(R.string.tool_converter),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onToggleFavorite(fromUnit.id, toUnit.id) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = stringResource(R.string.history_favorites),
                            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UnitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = {
                                selectedCategory = cat
                                val list = UnitCatalog.byCategory(cat)
                                fromUnitId = list.first().id
                                toUnitId = list.getOrElse(1) { list.first() }.id
                                searchQuery = ""
                            },
                            label = { Text(stringResource(cat.titleRes)) },
                        )
                    }
                }
            }

            if (favorites.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        favorites.forEach { fav ->
                            val f = UnitCatalog.findById(fav.fromId)
                            val t = UnitCatalog.findById(fav.toId)
                            if (f != null && t != null) {
                                FilterChip(
                                    selected = f.id == fromUnit.id && t.id == toUnit.id,
                                    onClick = {
                                        selectedCategory = f.category
                                        fromUnitId = f.id
                                        toUnitId = t.id
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Star, null, tint = MaterialTheme.colorScheme.tertiary) },
                                    label = { Text("${f.symbol} → ${t.symbol}") },
                                )
                            }
                        }
                    }
                }
            }

            item {
                HeroResultCard(
                    label = "${stringResource(fromUnit.nameRes)} → ${stringResource(toUnit.nameRes)}",
                    value = "$formattedResult ${toUnit.symbol}",
                    subtitle = parsedInput?.let {
                        val one = UnitCatalog.convert(1.0, fromUnit, toUnit)
                        one?.let { rate ->
                            "1 ${fromUnit.symbol} = ${
                                MathEngine.formatDouble(rate, 6, settings.decimalSeparator, settings.grouping)
                            } ${toUnit.symbol}"
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(
                            onClick = {
                                if (converted != null) {
                                    clipboard.setText(AnnotatedString(formattedResult))
                                    Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.msg_copied))
                        }
                    }
                }
            }

            item {
                ToolCard {
                    NumberInputField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = stringResource(R.string.conv_value),
                        suffix = fromUnit.symbol,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UnitDropdown(
                            label = stringResource(R.string.conv_from),
                            selected = fromUnit,
                            options = unitsInCat,
                            onSelect = { fromUnitId = it.id },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                val tmp = fromUnitId
                                fromUnitId = toUnitId
                                toUnitId = tmp
                            },
                        ) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = stringResource(R.string.conv_swap))
                        }
                        UnitDropdown(
                            label = stringResource(R.string.conv_to),
                            selected = toUnit,
                            options = unitsInCat,
                            onSelect = { toUnitId = it.id },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.conv_search_units)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.action_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            items(filteredUnits, key = { it.id }) { target ->
                val value = parsedInput?.let { UnitCatalog.convert(it, fromUnit, target) }
                val valueStr = value?.let {
                    MathEngine.formatDouble(it, settings.precision.coerceAtMost(8), settings.decimalSeparator, settings.grouping)
                } ?: "—"
                val highlighted = target.id == toUnit.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (highlighted) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .clickable {
                            toUnitId = target.id
                            if (value != null) {
                                clipboard.setText(AnnotatedString(valueStr))
                                Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(target.nameRes),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = target.symbol,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = valueStr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitDropdown(
    label: String,
    selected: UnitDef,
    options: List<UnitDef>,
    onSelect: (UnitDef) -> Unit,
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
            Text(
                text = selected.symbol,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text("${stringResource(option.nameRes)} (${option.symbol})") },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
