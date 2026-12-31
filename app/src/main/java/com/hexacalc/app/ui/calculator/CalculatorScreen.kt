@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.data.HexaCalcRepository
import com.hexacalc.app.data.HistoryEntry
import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.ExactMathEvaluator
import com.hexacalc.app.math.MathDoc
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.math.MathError
import com.hexacalc.app.math.MathResult
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MathDocSaver = Saver<MathDoc, String>(
    save = { it.encodeState() },
    restore = { MathDoc.decodeState(it) },
)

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

    var doc by rememberSaveable(stateSaver = MathDocSaver) { mutableStateOf(MathDoc.EMPTY) }
    var showSci by rememberSaveable { mutableStateOf(false) }
    var invMode by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val exprString = remember(doc.root) { doc.toExpression() }
    val displayLen = remember(doc.root) { doc.toDisplayString().length }

    val ansValue = remember(history) {
        history.firstOrNull()?.result
            ?.let { MathEngine.parseUserNumber(it)?.let(BigDecimal::valueOf) }
            ?: BigDecimal.ZERO
    }

    val liveResult = remember(
        exprString,
        settings.angleMode,
        settings.precision,
        settings.decimalSeparator,
        settings.grouping,
        ansValue,
    ) {
        if (exprString == null) null
        else MathEngine.evaluate(
            expression = exprString,
            angleMode = settings.angleMode,
            precision = settings.precision,
            decimalSeparator = settings.decimalSeparator,
            groupingEnabled = settings.grouping,
            ans = ansValue,
        )
    }

    val exactResult = remember(exprString, settings.angleMode) {
        if (exprString.isNullOrBlank()) null
        else ExactMathEvaluator.evaluateExact(exprString, settings.angleMode)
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

    fun insertAtomsFromText(raw: String) {
        tapHaptic()
        var next = doc
        val normalized = raw.replace("\u202F", "").replace('-', '−')
        for (ch in normalized) {
            next = next.insertAtom(ch.toString())
        }
        doc = next
    }

    fun commitEqual() {
        if (doc.isEmpty) return
        tapHaptic()
        val result = liveResult
        if (result is MathResult.Value) {
            val savedExpr = doc.toDisplayString()
            val savedRes = result.formatted
            scope.launch { repository.addHistory(savedExpr, savedRes) }
            val plain = result.rawPlain
                .replace('.', settings.decimalSeparator.char)
                .replace('-', '−')
            doc = MathDoc.fromPlainString(plain)
        }
    }

    fun copyText(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("HexaCalc", text))
        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
    }

    fun currentBigDecimalOrNull(): BigDecimal? {
        if (!doc.isEmpty && liveResult is MathResult.Value) return liveResult.numeric
        if (doc.isEmpty && history.isNotEmpty()) return ansValue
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
    val curRootSize by rememberUpdatedState(doc.root.size)

    @Composable
    fun actionMenu(compact: Boolean) {
        val iconSize = if (compact) 20.dp else 24.dp
        val btnSize = if (compact) 36.dp else 44.dp
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.size(btnSize)) {
                Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.history_title), modifier = Modifier.size(iconSize))
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(btnSize)) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title), modifier = Modifier.size(iconSize))
            }
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(btnSize)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more), modifier = Modifier.size(iconSize))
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
        }
    }

    @Composable
    fun displayCard(compact: Boolean, modifier: Modifier) {
        val baseFont: TextUnit = when {
            compact && displayLen > 18 -> 20.sp
            compact && displayLen > 11 -> 24.sp
            compact -> 28.sp
            displayLen > 22 -> 22.sp
            displayLen > 14 -> 28.sp
            else -> 34.sp
        }
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(if (compact) 22.dp else 28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(if (compact) 22.dp else 28.dp),
                )
                .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 10.dp else 14.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (history.isNotEmpty()) {
                val last = history.first()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            tapHaptic()
                            doc = MathDoc.fromPlainString(last.expression)
                        }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Text(
                        text = "${last.expression} = ${last.result}",
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            // Single-surface interactive 2D structured math editor (no duplicate raw-string line)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            tapHaptic()
                            val idx = if (offset.x < size.width * 0.25f) 0 else curRootSize
                            doc = doc.moveCursorTo(com.hexacalc.app.math.MathCursor(emptyList(), idx))
                        }
                    }
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier.horizontalScroll(rememberScrollState(), reverseScrolling = true),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    MathEditorView(
                        doc = doc,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        accentColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.tertiary,
                        emptySlotColor = MaterialTheme.colorScheme.outline,
                        fontSize = baseFont,
                        onMoveCursor = { target ->
                            tapHaptic()
                            doc = doc.moveCursorTo(target)
                        },
                    )
                }
            }

            // Exact symbolic result chip + live numeric preview
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
            ) {
                if (settings.livePreview && !doc.isEmpty && exactResult != null && liveResult is MathResult.Value) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                            .clickable { copyText(exactResult) }
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "=",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = exactResult,
                            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (settings.livePreview && !doc.isEmpty && liveResult != null) {
                    val res = liveResult
                    val previewModifier = if (res is MathResult.Value) {
                        Modifier.combinedClickable(
                            onClick = { commitEqual() },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                copyText(res.formatted)
                            },
                        )
                    } else Modifier

                    Row(
                        modifier = previewModifier
                            .clip(RoundedCornerShape(10.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when (res) {
                            is MathResult.Value -> {
                                Text(
                                    "=",
                                    fontSize = if (compact) 18.sp else 22.sp,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = res.formatted,
                                    fontSize = if (compact) 19.sp else 24.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            is MathResult.Failure -> {
                                val errorRes = when (res.error) {
                                    MathError.DIVIDE_BY_ZERO -> R.string.err_divide_by_zero
                                    MathError.OVERFLOW -> R.string.err_overflow
                                    MathError.DOMAIN -> R.string.err_domain
                                    MathError.SYNTAX -> R.string.err_syntax
                                    MathError.EMPTY -> null
                                }
                                if (errorRes != null) {
                                    Text(
                                        text = stringResource(errorRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun memoryAndCursorBar(compact: Boolean) {
        val rowH = if (compact) 30.dp else 34.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val hasMem = settings.memoryValue.isNotBlank()
                MemoryChip("MC", enabled = hasMem, height = rowH) {
                    tapHaptic()
                    scope.launch { repository.setMemory("") }
                }
                MemoryChip("MR", enabled = hasMem, height = rowH) {
                    insertAtomsFromText(settings.memoryValue)
                }
                MemoryChip("M+", enabled = true, height = rowH) { adjustMemory(subtract = false) }
                MemoryChip("M−", enabled = true, height = rowH) { adjustMemory(subtract = true) }
                MemoryChip("Ans", enabled = history.isNotEmpty(), height = rowH) {
                    tapHaptic()
                    doc = doc.insertAtom("ans")
                }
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
            IconButton(onClick = { tapHaptic(); doc = doc.moveLeft() }, modifier = Modifier.size(rowH)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { tapHaptic(); doc = doc.moveRight() }, modifier = Modifier.size(rowH)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            TextButton(
                onClick = { showSci = !showSci },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.height(rowH),
            ) {
                Icon(
                    imageVector = if (showSci) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(stringResource(R.string.calc_sci_toggle), style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    @Composable
    fun sciPanel(keyHeight: Dp, gap: Dp) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                SciKey(if (invMode) "INV*" else "INV", highlight = invMode, keyHeight, Modifier.weight(1f)) { invMode = !invMode }
                SciKey(if (invMode) "arcsin" else "sin", false, keyHeight, Modifier.weight(1f)) {
                    tapHaptic(); doc = doc.insertFunc(if (invMode) "arcsin" else "sin")
                }
                SciKey(if (invMode) "arccos" else "cos", false, keyHeight, Modifier.weight(1f)) {
                    tapHaptic(); doc = doc.insertFunc(if (invMode) "arccos" else "cos")
                }
                SciKey(if (invMode) "arctg" else "tg", false, keyHeight, Modifier.weight(1f)) {
                    tapHaptic(); doc = doc.insertFunc(if (invMode) "arctg" else "tg")
                }
                SciKey("π", false, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertAtom("π") }
                SciKey("e", false, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertAtom("e") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                SciKey(if (invMode) "eˣ" else "ln", false, keyHeight, Modifier.weight(1f)) {
                    tapHaptic(); doc = doc.insertFunc(if (invMode) "exp" else "ln")
                }
                SciKey(if (invMode) "log₂" else "log", false, keyHeight, Modifier.weight(1f)) {
                    tapHaptic(); doc = if (invMode) doc.insertFunc("log2") else doc.insertLog()
                }
                SciKey("^", false, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertPower() }
                SciKey(if (invMode) "∛" else "√", false, keyHeight, Modifier.weight(1f)) {
                    tapHaptic(); doc = if (invMode) doc.insertFunc("cbrt") else doc.insertRadical()
                }
                SciKey("!", false, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertAtom("!") }
                SciKey(";", false, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertSemicolonOrNextLogSlot() }
            }
        }
    }

    @Composable
    fun keypadGrid(keyHeight: Dp, gap: Dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            KeypadRow(
                gap, keyHeight,
                listOf(
                    KeySpec("AC", KeyRole.CLEAR) { tapHaptic(); doc = MathDoc.EMPTY },
                    KeySpec("( )", KeyRole.FUNC) { tapHaptic(); doc = doc.insertSmartBracket() },
                    KeySpec("%", KeyRole.FUNC) { tapHaptic(); doc = doc.insertAtom("%") },
                    KeySpec("÷", KeyRole.OP) { tapHaptic(); doc = doc.insertFraction() },
                ),
            )
            KeypadRow(
                gap, keyHeight,
                listOf(
                    KeySpec("7", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("7") },
                    KeySpec("8", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("8") },
                    KeySpec("9", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("9") },
                    KeySpec("×", KeyRole.OP) { tapHaptic(); doc = doc.insertAtom("×") },
                ),
            )
            KeypadRow(
                gap, keyHeight,
                listOf(
                    KeySpec("4", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("4") },
                    KeySpec("5", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("5") },
                    KeySpec("6", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("6") },
                    KeySpec("−", KeyRole.OP) { tapHaptic(); doc = doc.insertAtom("−") },
                ),
            )
            KeypadRow(
                gap, keyHeight,
                listOf(
                    KeySpec("1", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("1") },
                    KeySpec("2", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("2") },
                    KeySpec("3", KeyRole.NUM) { tapHaptic(); doc = doc.insertAtom("3") },
                    KeySpec("+", KeyRole.OP) { tapHaptic(); doc = doc.insertAtom("+") },
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey("0", KeyRole.NUM, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertAtom("0") }
                CalcKey(decLabel, KeyRole.NUM, keyHeight, Modifier.weight(1f)) { tapHaptic(); doc = doc.insertAtom(decLabel) }
                BackspaceKey(
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { tapHaptic(); doc = doc.backspace() },
                    onLongClick = { tapHaptic(); doc = MathDoc.EMPTY },
                )
                CalcKey("=", KeyRole.EQUAL, keyHeight, Modifier.weight(1f), onClick = ::commitEqual)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            val isLandscape = maxWidth > maxHeight || maxHeight < 540.dp

            if (isLandscape) {
                val gap = 6.dp
                val availH = (maxHeight - 16.dp).coerceAtLeast(220.dp)
                val sciH = if (showSci) 32.dp else 0.dp
                val sciBlockH = if (showSci) sciH * 2 + gap * 2 else 0.dp
                val keyH = ((availH - sciBlockH - gap * 4) / 5f).coerceIn(34.dp, 60.dp)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Left pane: slim bar + single-surface 2D display + memory/cursor controls
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(38.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onOpenHome, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Apps, contentDescription = stringResource(R.string.cd_all_tools), modifier = Modifier.size(20.dp))
                            }
                            AnglePill(settings.angleMode) {
                                scope.launch {
                                    repository.setAngleMode(
                                        if (settings.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            actionMenu(compact = true)
                        }
                        displayCard(compact = true, modifier = Modifier.fillMaxWidth().weight(1f))
                        memoryAndCursorBar(compact = true)
                    }

                    // Right pane: full-height keypad (+ optional sci panel)
                    Column(
                        modifier = Modifier
                            .weight(1.22f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        AnimatedVisibility(
                            visible = showSci,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Column {
                                sciPanel(keyHeight = sciH, gap = gap)
                                Spacer(Modifier.height(gap))
                            }
                        }
                        keypadGrid(keyHeight = keyH, gap = gap)
                    }
                }
            } else {
                // Portrait layout with adaptive key heights so display never collapses
                val gap = 8.dp
                val sciH = if (showSci) 40.dp else 0.dp
                val sciBlockH = if (showSci) sciH * 2 + gap * 2 else 0.dp
                val minDisplay = 148.dp
                val reservedHeader = 64.dp + 38.dp + 28.dp // TopAppBar + memory bar + paddings
                val keypadBudget = (maxHeight - reservedHeader - minDisplay - sciBlockH).coerceAtLeast(240.dp)
                val keyH = ((keypadBudget - gap * 4) / 5f).coerceIn(46.dp, 64.dp)

                Column(modifier = Modifier.fillMaxSize()) {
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
                        actions = { actionMenu(compact = false) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        displayCard(compact = false, modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 120.dp))
                        memoryAndCursorBar(compact = false)
                        AnimatedVisibility(
                            visible = showSci,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            sciPanel(keyHeight = 40.dp, gap = 6.dp)
                        }
                        keypadGrid(keyHeight = keyH, gap = gap)
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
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
                    doc = MathDoc.fromPlainString(it)
                    showHistorySheet = false
                },
                onSelectResult = {
                    insertAtomsFromText(it)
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
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

@Composable
private fun MemoryChip(label: String, enabled: Boolean, height: Dp, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(height),
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SciKey(label: String, highlight: Boolean, height: Dp, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (highlight) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = fg,
            fontSize = when {
                label.length >= 6 -> 10.5.sp
                label.length == 5 -> 11.5.sp
                else -> 12.5.sp
            },
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

private enum class KeyRole { NUM, OP, FUNC, CLEAR, EQUAL }
private data class KeySpec(val label: String, val role: KeyRole, val onClick: () -> Unit)

@Composable
private fun KeypadRow(gap: Dp, keyHeight: Dp, keys: List<KeySpec>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        keys.forEach { spec ->
            CalcKey(spec.label, spec.role, keyHeight, Modifier.weight(1f), spec.onClick)
        }
    }
}

@Composable
private fun CalcKey(label: String, role: KeyRole, height: Dp, modifier: Modifier, onClick: () -> Unit) {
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
    val textSp = when {
        height < 42.dp && (role == KeyRole.NUM || role == KeyRole.OP || role == KeyRole.EQUAL) -> 18.sp
        height < 42.dp -> 14.sp
        role == KeyRole.NUM || role == KeyRole.OP || role == KeyRole.EQUAL -> 24.sp
        else -> 18.sp
    }
    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(RoundedCornerShape(if (height < 42.dp) 14.dp else 22.dp))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = textSp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun BackspaceKey(height: Dp, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(if (height < 42.dp) 14.dp else 22.dp))
            .background(colors.secondaryContainer)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = stringResource(R.string.cd_backspace),
            tint = colors.onSecondaryContainer,
            modifier = Modifier.size(if (height < 42.dp) 18.dp else 24.dp),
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
