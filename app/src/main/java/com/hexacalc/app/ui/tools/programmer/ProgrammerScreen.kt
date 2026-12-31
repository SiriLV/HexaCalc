package com.hexacalc.app.ui.tools.programmer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.ToolCard

private enum class NumBase(val radix: Int, val label: String) {
    HEX(16, "HEX"),
    DEC(10, "DEC"),
    OCT(8, "OCT"),
    BIN(2, "BIN"),
}

private enum class WordSize(val bits: Int, val mask: Long) {
    BYTE(8, 0xFFL),
    WORD(16, 0xFFFFL),
    DWORD(32, 0xFFFFFFFFL),
    QWORD(64, -1L),
}

private enum class BitOp(val symbol: String) {
    AND("AND"), OR("OR"), XOR("XOR"), SHL("<<"), SHR(">>"),
    ADD("+"), SUB("−"), MUL("×"), DIV("÷"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgrammerScreen(onBack: () -> Unit) {
    var value by remember { mutableLongStateOf(42L) }
    var pendingLeft by remember { mutableStateOf<Long?>(null) }
    var pendingOp by remember { mutableStateOf<BitOp?>(null) }
    var base by remember { mutableStateOf(NumBase.DEC) }
    var wordSize by remember { mutableStateOf(WordSize.DWORD) }
    var signedMode by remember { mutableStateOf(true) }

    fun maskValue(v: Long): Long = v and wordSize.mask

    fun signedDisplay(v: Long): Long {
        val masked = maskValue(v)
        if (!signedMode || wordSize == WordSize.QWORD) return masked
        val signBit = 1L shl (wordSize.bits - 1)
        return if ((masked and signBit) != 0L) masked or wordSize.mask.inv() else masked
    }

    fun formatBase(target: NumBase, v: Long): String {
        val masked = maskValue(v)
        return when (target) {
            NumBase.HEX -> java.lang.Long.toHexString(masked).uppercase()
            NumBase.DEC -> if (signedMode) signedDisplay(masked).toString() else java.lang.Long.toUnsignedString(masked)
            NumBase.OCT -> java.lang.Long.toOctalString(masked)
            NumBase.BIN -> java.lang.Long.toBinaryString(masked).padStart(minOf(wordSize.bits, 8), '0')
                .reversed().chunked(4).joinToString(" ").reversed()
        }
    }

    fun appendDigit(ch: Char) {
        val digit = ch.digitToIntOrNull(base.radix) ?: return
        val cur = maskValue(value)
        val next = cur * base.radix + digit
        value = maskValue(next)
    }

    fun applyBinary(left: Long, op: BitOp, right: Long): Long =
        maskValue(
            when (op) {
                BitOp.AND -> left and right
                BitOp.OR -> left or right
                BitOp.XOR -> left xor right
                BitOp.SHL -> left shl (right.toInt() and 63)
                BitOp.SHR -> left ushr (right.toInt() and 63)
                BitOp.ADD -> left + right
                BitOp.SUB -> left - right
                BitOp.MUL -> left * right
                BitOp.DIV -> if (right == 0L) 0L else if (signedMode) signedDisplay(left) / signedDisplay(right) else java.lang.Long.divideUnsigned(left, right)
            }
        )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_programmer), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WordSize.entries.forEach { ws ->
                        FilterChip(
                            selected = wordSize == ws,
                            onClick = { wordSize = ws; value = value and ws.mask },
                            label = { Text("${ws.bits}-bit") },
                        )
                    }
                    FilterChip(
                        selected = signedMode,
                        onClick = { signedMode = !signedMode },
                        label = { Text(stringResource(if (signedMode) R.string.prog_signed else R.string.prog_unsigned)) },
                    )
                }
            }

            item {
                ToolCard {
                    if (pendingOp != null && pendingLeft != null) {
                        Text(
                            text = "${formatBase(base, pendingLeft!!)} ${pendingOp!!.symbol}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    NumBase.entries.forEach { itemBase ->
                        val active = base == itemBase
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { base = itemBase }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = itemBase.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(44.dp),
                            )
                            Text(
                                text = formatBase(itemBase, value),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
            }

            item {
                ToolCard(title = stringResource(R.string.prog_bits)) {
                    val totalBits = wordSize.bits
                    val rows = ((totalBits - 1) downTo 0).chunked(8)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { bitIndices ->
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                bitIndices.forEach { bit ->
                                    val isSet = ((value ushr bit) and 1L) == 1L
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSet) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                            .clickable { value = maskValue(value xor (1L shl bit)) }
                                            .padding(vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = if (isSet) "1" else "0",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSet) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = bit.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSet) MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.8f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                ToolCard {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BitOp.entries.forEach { op ->
                            ProgChip(op.symbol, highlight = pendingOp == op) {
                                pendingLeft = maskValue(value)
                                pendingOp = op
                                value = 0L
                            }
                        }
                        ProgChip("NOT", false) { value = maskValue(value.inv()) }
                        ProgChip("⌫", false) {
                            value = if (base == NumBase.DEC && signedMode) {
                                maskValue(signedDisplay(value) / base.radix)
                            } else {
                                maskValue(java.lang.Long.divideUnsigned(maskValue(value), base.radix.toLong()))
                            }
                        }
                        ProgChip("AC", false) { value = 0L; pendingLeft = null; pendingOp = null }
                        ProgChip("=", true) {
                            val left = pendingLeft
                            val op = pendingOp
                            if (left != null && op != null) {
                                value = applyBinary(left, op, maskValue(value))
                                pendingLeft = null
                                pendingOp = null
                            }
                        }
                    }

                    val digits = listOf('A', 'B', 'C', 'D', 'E', 'F', '7', '8', '9', '4', '5', '6', '1', '2', '3', '0')
                    digits.chunked(4).forEach { rowDigits ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowDigits.forEach { d ->
                                val enabled = d.digitToIntOrNull(base.radix) != null
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (enabled) MaterialTheme.colorScheme.surfaceContainerHigh
                                            else MaterialTheme.colorScheme.surfaceContainerLowest
                                        )
                                        .clickable(enabled = enabled) { appendDigit(d) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = d.toString(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (enabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgChip(label: String, highlight: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
