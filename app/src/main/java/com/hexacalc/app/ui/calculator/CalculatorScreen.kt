@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hexacalc.app.ui.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.data.HexaCalcRepository
import com.hexacalc.app.data.HistoryEntry
import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.ExactMathEvaluator
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.math.MathError
import com.hexacalc.app.math.MathResult
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CalculatorScreen(
    settings: AppSettings,
    history: List<HistoryEntry>,
    repository: HexaCalcRepository,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var exprField by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue("", TextRange(0)))
    }
    var showSci by rememberSaveable { mutableStateOf(false) }
    var invMode by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val expression = exprField.text

    val ansValue = remember(history) {
        history.firstOrNull()?.result
            ?.let { MathEngine.parseUserNumber(it)?.let(BigDecimal::valueOf) }
            ?: BigDecimal.ZERO
    }

    val liveResult = remember(
        expression,
        settings.angleMode,
        settings.precision,
        settings.decimalSeparator,
        settings.grouping,
        ansValue,
    ) {
        MathEngine.evaluate(
            expression = expression,
            angleMode = settings.angleMode,
            precision = settings.precision,
            decimalSeparator = settings.decimalSeparator,
            groupingEnabled = settings.grouping,
            ans = ansValue,
        )
    }

    val exactResult = remember(expression, settings.angleMode) {
        if (expression.isBlank()) null
        else ExactMathEvaluator.evaluateExact(expression, settings.angleMode)
    }

    val decLabel = settings.decimalSeparator.char.toString()
    val copiedMsg = stringResource(R.string.msg_copied)
    val exportOkMsg = stringResource(R.string.msg_history_exported)
    val exportFailMsg = stringResource(R.string.msg_export_failed)
    val importFailMsg = stringResource(R.string.msg_import_failed)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportHistoryJson()
                    val stream = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                    true
                }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) exportOkMsg else exportFailMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
                    stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.getOrNull()
            }
            val imported = raw?.let { repository.importHistoryJson(it) }
            val message = if (imported != null) {
                context.getString(R.string.msg_history_imported, imported)
            } else {
                importFailMsg
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun tapHaptic() {
        if (settings.haptics) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun setFullExpression(text: String) {
        exprField = TextFieldValue(text, TextRange(text.length))
    }

    fun insertAtCursor(token: String) {
        tapHaptic()
        val text = exprField.text
        val start = exprField.selection.min.coerceIn(0, text.length)
        val end = exprField.selection.max.coerceIn(start, text.length)
        val next = text.substring(0, start) + token + text.substring(end)
        val newPos = start + token.length
        exprField = TextFieldValue(next, TextRange(newPos))
    }

    fun moveCursor(delta: Int) {
        tapHaptic()
        val pos = exprField.selection.end.coerceIn(0, exprField.text.length)
        val nextPos = (pos + delta).coerceIn(0, exprField.text.length)
        exprField = exprField.copy(selection = TextRange(nextPos))
    }

    fun appendSmartBracket() {
        val text = exprField.text
        val cursor = exprField.selection.min.coerceIn(0, text.length)
        val before = text.substring(0, cursor)
        val openCount = before.count { it == '(' }
        val closeCount = before.count { it == ')' }
        val last = before.lastOrNull()
        val canClose = openCount > closeCount && last != null &&
            (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!' || last == '²' || last == '³')
        insertAtCursor(if (canClose) ")" else "(")
    }

    fun backspace() {
        tapHaptic()
        val text = exprField.text
        if (text.isEmpty()) return
        val start = exprField.selection.min.coerceIn(0, text.length)
        val end = exprField.selection.max.coerceIn(start, text.length)
        if (start != end) {
            exprField = TextFieldValue(text.removeRange(start, end), TextRange(start))
            return
        }
        if (start == 0) return
        val before = text.substring(0, start)
        val after = text.substring(start)
        val funcSuffix = listOf(
            "asinh(", "acosh(", "atanh(", "sinh(", "cosh(", "tanh(",
            "asin(", "acos(", "atan(", "atg(", "sqrt(", "cbrt(", "log2(",
            "sin(", "cos(", "tan(", "tg(", "log(", "abs(", "exp(",
            "nCr(", "nPr(", "ans", "ln(", "√(",
        ).firstOrNull { before.endsWith(it) }
        val dropLen = funcSuffix?.length ?: 1
        val nextBefore = before.dropLast(dropLen)
        exprField = TextFieldValue(nextBefore + after, TextRange(nextBefore.length))
    }

    fun commitEqual() {
        if (expression.isBlank()) return
        tapHaptic()
        if (liveResult is MathResult.Value) {
            val savedExpr = expression
            val savedRes = liveResult.formatted
            scope.launch { repository.addHistory(savedExpr, savedRes) }
            val plain = liveResult.rawPlain
                .replace('.', settings.decimalSeparator.char)
                .replace('-', '−')
            setFullExpression(plain)
        }
    }

    fun copyText(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("HexaCalc", text))
        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
    }

    fun currentBigDecimalOrNull(): BigDecimal? {
        if (expression.isNotBlank() && liveResult is MathResult.Value) return liveResult.numeric
        if (expression.isBlank() && history.isNotEmpty()) return ansValue
        return null
    }

    fun adjustMemory(subtract: Boolean) {
        val delta = currentBigDecimalOrNull() ?: return
        tapHaptic()
        val current = settings.memoryValue.takeIf { it.isNotBlank() }
            ?.let { runCatching { BigDecimal(it) }.getOrNull() } ?: BigDecimal.ZERO
        val next = if (subtract) current.subtract(delta) else current.add(delta)
        val plain = if (next.compareTo(BigDecimal.ZERO) == 0) "0" else next.stripTrailingZeros().toPlainString()
        scope.launch { repository.setMemory(plain) }
    }

    val formattedMemory = remember(settings.memoryValue, settings.decimalSeparator) {
        settings.memoryValue.replace('-', '−').replace('.', settings.decimalSeparator.char)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onOpenHome) {
                        Icon(Icons.Rounded.Apps, contentDescription = stringResource(R.string.cd_all_tools))
                    }
                },
                title = {
                    AnglePill(settings.angleMode) {
                        scope.launch {
                            repository.setAngleMode(
                                if (settings.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showHistorySheet = true }) {
                        Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.history_title))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more))
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.history_export_json)) },
                                leadingIcon = { Icon(Icons.Rounded.FileUpload, null) },
                                enabled = history.isNotEmpty(),
                                onClick = {
                                    showMenu = false
                                    exportLauncher.launch("hexacalc-history.json")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.history_import_json)) },
                                leadingIcon = { Icon(Icons.Rounded.Download, null) },
                                onClick = {
                                    showMenu = false
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.history_clear)) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                                enabled = history.isNotEmpty(),
                                onClick = {
                                    showMenu = false
                                    showClearDialog = true
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Display surface with movable cursor + automatic textbook stacked-fraction preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .animateContentSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                if (history.isNotEmpty()) {
                    val last = history.first()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { setFullExpression(last.expression) }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = "${last.expression} = ${last.result}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Spacer(Modifier.height(2.dp))
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val exprSize = when {
                        expression.length > 22 -> 24.sp
                        expression.length > 14 -> 30.sp
                        else -> 38.sp
                    }

                    // Editable expression with blinking cursor & zero system keyboard popup
                    InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
                        BasicTextField(
                            value = exprField,
                            onValueChange = { updated -> exprField = updated },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = exprSize,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.End,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.tertiary),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                    if (expression.isEmpty()) {
                                        Text(
                                            text = "0",
                                            fontSize = exprSize,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Automatic textbook stacked-fraction / radical / log_b preview
                    if (expression.isNotEmpty() && needsPrettyPreview(expression)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState(), reverseScrolling = true)
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            PrettyMathText(
                                expression = expression,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                accentColor = MaterialTheme.colorScheme.primary,
                                fontSize = 20.sp,
                            )
                        }
                    }

                    if (settings.livePreview && expression.isNotBlank() && exactResult != null && liveResult is MathResult.Value) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                .clickable { copyText(exactResult) }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("=", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(
                                text = exactResult,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (settings.livePreview && expression.isNotBlank()) {
                        val previewModifier = if (liveResult is MathResult.Value) {
                            Modifier.combinedClickable(
                                onClick = { commitEqual() },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    copyText(liveResult.formatted)
                                },
                            )
                        } else {
                            Modifier
                        }
                        Row(
                            modifier = previewModifier
                                .clip(RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when (liveResult) {
                                is MathResult.Value -> {
                                    Text("=", fontSize = 22.sp, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = liveResult.formatted,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                is MathResult.Failure -> {
                                    val errorRes = when (liveResult.error) {
                                        MathError.DIVIDE_BY_ZERO -> R.string.err_divide_by_zero
                                        MathError.OVERFLOW -> R.string.err_overflow
                                        MathError.DOMAIN -> R.string.err_domain
                                        MathError.SYNTAX -> R.string.err_syntax
                                        MathError.EMPTY -> null
                                    }
                                    if (errorRes != null) {
                                        Text(
                                            text = stringResource(errorRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Memory row + cursor arrows + Sci toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hasMem = settings.memoryValue.isNotBlank()
                    MemoryChip("MC", enabled = hasMem) {
                        tapHaptic()
                        scope.launch { repository.setMemory("") }
                    }
                    MemoryChip("MR", enabled = hasMem) {
                        insertAtCursor(settings.memoryValue.replace('-', '−'))
                    }
                    MemoryChip("M+", enabled = true) { adjustMemory(subtract = false) }
                    MemoryChip("M−", enabled = true) { adjustMemory(subtract = true) }
                    MemoryChip("Ans", enabled = history.isNotEmpty()) { insertAtCursor("ans") }
                    if (hasMem) {
                        Text(
                            text = stringResource(R.string.memory_badge, formattedMemory),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
                IconButton(onClick = { moveCursor(-1) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { moveCursor(1) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                TextButton(
                    onClick = { showSci = !showSci },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(
                        imageVector = if (showSci) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(stringResource(R.string.calc_sci_toggle), style = MaterialTheme.typography.labelMedium)
                }
            }

            // Focused scientific strip: sin, cos, tg, π, e, ln, log, ^, √, !, ; (+ INV)
            AnimatedVisibility(
                visible = showSci,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SciKey(if (invMode) "INV*" else "INV", highlight = invMode, Modifier.weight(1f)) { invMode = !invMode }
                        SciKey(if (invMode) "asin" else "sin", false, Modifier.weight(1f)) { insertAtCursor(if (invMode) "asin(" else "sin(") }
                        SciKey(if (invMode) "acos" else "cos", false, Modifier.weight(1f)) { insertAtCursor(if (invMode) "acos(" else "cos(") }
                        SciKey(if (invMode) "atg" else "tg", false, Modifier.weight(1f)) { insertAtCursor(if (invMode) "atg(" else "tg(") }
                        SciKey("π", false, Modifier.weight(1f)) { insertAtCursor("π") }
                        SciKey("e", false, Modifier.weight(1f)) { insertAtCursor("e") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SciKey(if (invMode) "eˣ" else "ln", false, Modifier.weight(1f)) { insertAtCursor(if (invMode) "exp(" else "ln(") }
                        SciKey(if (invMode) "log₂" else "log", false, Modifier.weight(1f)) { insertAtCursor(if (invMode) "log2(" else "log(") }
                        SciKey("^", false, Modifier.weight(1f)) { insertAtCursor("^") }
                        SciKey(if (invMode) "∛" else "√", false, Modifier.weight(1f)) { insertAtCursor(if (invMode) "cbrt(" else "√(") }
                        SciKey("!", false, Modifier.weight(1f)) { insertAtCursor("!") }
                        SciKey(";", false, Modifier.weight(1f)) { insertAtCursor(";") }
                    }
                }
            }

            // Main keypad
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KeypadRow(
                    listOf(
                        KeySpec("AC", KeyRole.CLEAR) { tapHaptic(); setFullExpression("") },
                        KeySpec("( )", KeyRole.FUNC) { appendSmartBracket() },
                        KeySpec("%", KeyRole.FUNC) { insertAtCursor("%") },
                        KeySpec("÷", KeyRole.OP) { insertAtCursor("÷") },
                    )
                )
                KeypadRow(
                    listOf(
                        KeySpec("7", KeyRole.NUM) { insertAtCursor("7") },
                        KeySpec("8", KeyRole.NUM) { insertAtCursor("8") },
                        KeySpec("9", KeyRole.NUM) { insertAtCursor("9") },
                        KeySpec("×", KeyRole.OP) { insertAtCursor("×") },
                    )
                )
                KeypadRow(
                    listOf(
                        KeySpec("4", KeyRole.NUM) { insertAtCursor("4") },
                        KeySpec("5", KeyRole.NUM) { insertAtCursor("5") },
                        KeySpec("6", KeyRole.NUM) { insertAtCursor("6") },
                        KeySpec("−", KeyRole.OP) { insertAtCursor("−") },
                    )
                )
                KeypadRow(
                    listOf(
                        KeySpec("1", KeyRole.NUM) { insertAtCursor("1") },
                        KeySpec("2", KeyRole.NUM) { insertAtCursor("2") },
                        KeySpec("3", KeyRole.NUM) { insertAtCursor("3") },
                        KeySpec("+", KeyRole.OP) { insertAtCursor("+") },
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CalcKey("0", KeyRole.NUM, Modifier.weight(1f)) { insertAtCursor("0") }
                    CalcKey(decLabel, KeyRole.NUM, Modifier.weight(1f)) { insertAtCursor(decLabel) }
                    BackspaceKey(Modifier.weight(1f), onClick = ::backspace, onLongClick = { tapHaptic(); setFullExpression("") })
                    CalcKey("=", KeyRole.EQUAL, Modifier.weight(1f), onClick = ::commitEqual)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            HistorySheetContent(
                history = history,
                onSelectExpression = {
                    setFullExpression(it)
                    showHistorySheet = false
                },
                onSelectResult = {
                    insertAtCursor(it.replace("\u202F", "").replace('-', '−'))
                    showHistorySheet = false
                },
                onToggleFavorite = { id -> scope.launch { repository.toggleFavorite(id) } },
                onUpdateNote = { id, note -> scope.launch { repository.updateNote(id, note) } },
                onDelete = { id -> scope.launch { repository.deleteHistory(id) } },
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.history_clear)) },
            text = { Text(stringResource(R.string.history_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.clearHistory(keepFavorites = true) }
                    showClearDialog = false
                }) {
                    Text(stringResource(R.string.history_clear_keep_fav))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun AnglePill(mode: AngleMode, onClick: () -> Unit) {
    Text(
        text = mode.name,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun MemoryChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(34.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SciKey(label: String, highlight: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (highlight) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
    }
}

private enum class KeyRole { NUM, OP, FUNC, CLEAR, EQUAL }
private data class KeySpec(val label: String, val role: KeyRole, val onClick: () -> Unit)

@Composable
private fun KeypadRow(keys: List<KeySpec>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.forEach { spec ->
            CalcKey(spec.label, spec.role, Modifier.weight(1f), spec.onClick)
        }
    }
}

@Composable
private fun CalcKey(label: String, role: KeyRole, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "keyScale")
    val colors = MaterialTheme.colorScheme
    val (bg, fg) = when (role) {
        KeyRole.NUM -> colors.surfaceContainerHigh to colors.onSurface
        KeyRole.OP -> colors.primaryContainer to colors.onPrimaryContainer
        KeyRole.FUNC -> colors.secondaryContainer to colors.onSecondaryContainer
        KeyRole.CLEAR -> colors.errorContainer to colors.onErrorContainer
        KeyRole.EQUAL -> colors.tertiary to colors.onTertiary
    }
    Box(
        modifier = modifier
            .height(64.dp)
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = if (role == KeyRole.NUM || role == KeyRole.OP || role == KeyRole.EQUAL) 24.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun BackspaceKey(modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.secondaryContainer)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = stringResource(R.string.cd_backspace),
            tint = colors.onSecondaryContainer,
        )
    }
}

@Composable
private fun HistorySheetContent(
    history: List<HistoryEntry>,
    onSelectExpression: (String) -> Unit,
    onSelectResult: (String) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onUpdateNote: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<HistoryEntry?>(null) }
    val dateFormatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    val filtered = remember(history, query, favOnly) {
        val q = query.trim().lowercase()
        history.filter { item ->
            (!favOnly || item.isFavorite) &&
                (q.isEmpty() ||
                    item.expression.lowercase().contains(q) ||
                    item.result.lowercase().contains(q) ||
                    item.note.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.history_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.action_clear))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !favOnly,
                onClick = { favOnly = false },
                label = { Text(stringResource(R.string.history_all)) },
            )
            FilterChip(
                selected = favOnly,
                onClick = { favOnly = true },
                leadingIcon = { Icon(Icons.Rounded.Star, null, Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.history_favorites)) },
            )
        }
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(
                        when {
                            query.isNotBlank() -> R.string.history_no_matches
                            favOnly -> R.string.history_no_favorites
                            else -> R.string.history_empty
                        }
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onSelectExpression(item.expression) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.expression,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { editingNote = item }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Edit, stringResource(R.string.history_note), Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onToggleFavorite(item.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = stringResource(R.string.history_favorites),
                                    tint = if (item.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (!item.isFavorite) {
                                IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), Modifier.size(18.dp))
                                }
                            }
                        }
                        if (item.note.isNotBlank()) {
                            Text(text = item.note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "= ${item.result}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectResult(item.result) }
                                    .padding(end = 8.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = dateFormatter.format(Date(item.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    editingNote?.let { target ->
        var noteText by remember(target.id) { mutableStateOf(target.note) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text(stringResource(R.string.history_note)) },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateNote(target.id, noteText)
                    editingNote = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}
