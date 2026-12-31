package com.hexacalc.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.theme.CategoryPalette
import com.hexacalc.app.theme.PaletteData
import com.hexacalc.app.theme.PaletteEveryday
import com.hexacalc.app.theme.PaletteMath
import com.hexacalc.app.theme.PaletteScience
import com.hexacalc.app.theme.ThemeMode
import com.hexacalc.app.ui.common.HexaTopBar

data class ToolDescriptor(
    val route: String,
    val titleRes: Int,
    val icon: ImageVector,
    val category: ToolCategory,
)

enum class ToolCategory(val titleRes: Int, val palette: CategoryPalette) {
    MATH(R.string.cat_math, PaletteMath),
    EVERYDAY(R.string.cat_everyday, PaletteEveryday),
    DATA(R.string.cat_data, PaletteData),
    SCIENCE(R.string.cat_science, PaletteScience),
}

val ALL_TOOLS: List<ToolDescriptor> = listOf(
    ToolDescriptor("calculator", R.string.tool_calculator, Icons.Rounded.Calculate, ToolCategory.MATH),
    ToolDescriptor("graph", R.string.tool_graph, Icons.AutoMirrored.Rounded.ShowChart, ToolCategory.MATH),
    ToolDescriptor("matrices", R.string.tool_matrices, Icons.Rounded.GridOn, ToolCategory.MATH),
    ToolDescriptor("programmer", R.string.tool_programmer, Icons.Rounded.Code, ToolCategory.MATH),
    ToolDescriptor("geometry", R.string.tool_geometry, Icons.Rounded.SquareFoot, ToolCategory.MATH),
    ToolDescriptor("converter", R.string.tool_converter, Icons.Rounded.SwapHoriz, ToolCategory.EVERYDAY),
    ToolDescriptor("currency", R.string.tool_currency, Icons.Rounded.CurrencyExchange, ToolCategory.EVERYDAY),
    ToolDescriptor("finance", R.string.tool_finance, Icons.Rounded.AccountBalance, ToolCategory.EVERYDAY),
    ToolDescriptor("dates", R.string.tool_dates, Icons.Rounded.CalendarMonth, ToolCategory.EVERYDAY),
    ToolDescriptor("bodymass", R.string.tool_bodymass, Icons.Rounded.MonitorWeight, ToolCategory.EVERYDAY),
    ToolDescriptor("statistics", R.string.tool_statistics, Icons.Rounded.BarChart, ToolCategory.DATA),
    ToolDescriptor("sandbox", R.string.tool_sandbox, Icons.Rounded.Widgets, ToolCategory.SCIENCE),
    ToolDescriptor("projectile", R.string.tool_projectile, Icons.Rounded.RocketLaunch, ToolCategory.SCIENCE),
    ToolDescriptor("resistor", R.string.tool_resistor, Icons.Rounded.ElectricalServices, ToolCategory.SCIENCE),
    ToolDescriptor("elements", R.string.tool_elements, Icons.Rounded.Science, ToolCategory.SCIENCE),
)

@Composable
fun HomeScreen(
    themeMode: ThemeMode,
    recentRoutes: List<String>,
    onOpenTool: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val toolNames = ALL_TOOLS.associateWith { stringResource(it.titleRes) }
    val recentTools = remember(recentRoutes) {
        recentRoutes.mapNotNull { r -> ALL_TOOLS.firstOrNull { it.route == r } }.take(4)
    }
    val matches = remember(query, toolNames) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList() else ALL_TOOLS.filter { toolNames.getValue(it).lowercase().contains(q) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HexaTopBar(
                title = stringResource(R.string.app_name),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(148.dp),
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.home_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.action_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                )
            }

            if (query.isNotBlank()) {
                if (matches.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.home_no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                } else {
                    items(matches, key = { "search_${it.route}" }) { tool ->
                        ToolTile(tool, toolNames.getValue(tool), dark) { onOpenTool(tool.route) }
                    }
                }
            } else {
                if (recentTools.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionLabel(stringResource(R.string.home_recent))
                    }
                    items(recentTools, key = { "recent_${it.route}" }) { tool ->
                        ToolTile(tool, toolNames.getValue(tool), dark) { onOpenTool(tool.route) }
                    }
                }
                ToolCategory.entries.forEach { category ->
                    val group = ALL_TOOLS.filter { it.category == category }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionLabel(stringResource(category.titleRes))
                    }
                    items(group, key = { it.route }) { tool ->
                        ToolTile(tool, toolNames.getValue(tool), dark) { onOpenTool(tool.route) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun ToolTile(tool: ToolDescriptor, title: String, dark: Boolean, onClick: () -> Unit) {
    val palette = tool.category.palette
    val bg = if (dark) palette.darkBg else palette.lightBg
    val fg = if (dark) palette.darkFg else palette.lightFg
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(tool.icon, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
