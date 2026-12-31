package com.hexacalc.app.ui.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexacalc.app.math.DocItem
import com.hexacalc.app.math.MathCursor
import com.hexacalc.app.math.MathDoc
import com.hexacalc.app.math.SlotKind
import com.hexacalc.app.math.SlotRef
import kotlinx.coroutines.delay

/**
 * Single-surface interactive 2D textbook math editor with blinking cursor,
 * left/right-half tap precision before or after any character, and dedicated
 * fraction exit tap gutters for effortless editing of ((a/b) + c) expressions.
 */
@Composable
fun MathEditorView(
    doc: MathDoc,
    textColor: Color,
    accentColor: Color,
    cursorColor: Color,
    emptySlotColor: Color,
    fontSize: TextUnit,
    onMoveCursor: (MathCursor) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Independent coroutine blink so cursor stays alive even when system animations are disabled
    var cursorVisible by remember { mutableStateOf(true) }
    val curRootSize by rememberUpdatedState(doc.root.size)
    LaunchedEffect(doc.cursor, doc.root) {
        cursorVisible = true
        while (true) {
            delay(520)
            cursorVisible = !cursorVisible
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left blank gutter: one tap places cursor at the very start of the expression (index 0)
        Box(
            modifier = Modifier
                .width(24.dp)
                .height((fontSize.value * 1.6f).coerceAtLeast(44f).dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onMoveCursor(MathCursor(emptyList(), 0)) },
        )

        if (doc.isEmpty) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CursorCaret(visible = cursorVisible, color = cursorColor, heightDp = fontSize.value * 1.15f)
                Text(
                    text = "0",
                    fontSize = fontSize,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.42f),
                )
            }
        } else {
            RenderSlot(
                items = doc.root,
                path = emptyList(),
                cursor = doc.cursor,
                cursorVisible = cursorVisible,
                textColor = textColor,
                accentColor = accentColor,
                cursorColor = cursorColor,
                emptySlotColor = emptySlotColor,
                fontSize = fontSize,
                depth = 0,
                isPlaceholderAllowed = false,
                onMoveCursor = onMoveCursor,
            )
        }

        // Right blank gutter: one tap exits ANY fraction/radical/log to the end of the root expression
        Box(
            modifier = Modifier
                .width(28.dp)
                .height((fontSize.value * 1.6f).coerceAtLeast(44f).dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onMoveCursor(MathCursor(emptyList(), curRootSize)) },
        )
    }
}

private fun adjacentToTallNode(items: List<DocItem>, caretIndex: Int): Boolean {
    val prev = items.getOrNull(caretIndex - 1)
    val next = items.getOrNull(caretIndex)
    return prev is DocItem.Fraction || next is DocItem.Fraction ||
        prev is DocItem.Radical || next is DocItem.Radical
}

@Composable
private fun RenderSlot(
    items: List<DocItem>,
    path: List<SlotRef>,
    cursor: MathCursor,
    cursorVisible: Boolean,
    textColor: Color,
    accentColor: Color,
    cursorColor: Color,
    emptySlotColor: Color,
    fontSize: TextUnit,
    depth: Int,
    isPlaceholderAllowed: Boolean,
    emptyHint: String? = null,
    onMoveCursor: (MathCursor) -> Unit,
) {
    val isFocusedSlot = cursor.path == path
    val showHint = items.isEmpty() && emptyHint != null && !isFocusedSlot
    val slotMod = if (items.isEmpty() && isPlaceholderAllowed && !showHint) {
        Modifier
            .width((fontSize.value * 0.72f).coerceAtLeast(16f).dp)
            .height((fontSize.value * 1.05f).coerceAtLeast(18f).dp)
            .border(
                width = if (isFocusedSlot) 1.6.dp else 1.dp,
                color = if (isFocusedSlot) cursorColor else emptySlotColor,
                shape = RoundedCornerShape(4.dp),
            )
            .background(
                color = if (isFocusedSlot) cursorColor.copy(alpha = 0.14f) else emptySlotColor.copy(alpha = 0.08f),
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onMoveCursor(MathCursor(path, 0)) }
    } else if (showHint) {
        Modifier
            .padding(horizontal = 1.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onMoveCursor(MathCursor(path, 0)) }
    } else {
        Modifier
            .then(
                if (isFocusedSlot && path.isNotEmpty()) {
                    Modifier
                        .border(1.dp, cursorColor.copy(alpha = 0.50f), RoundedCornerShape(4.dp))
                        .background(cursorColor.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                } else Modifier
            )
            .pointerInput(path, items.size) {
                detectTapGestures { offset ->
                    val target = if (offset.x < size.width * 0.25f) 0 else items.size
                    onMoveCursor(MathCursor(path, target))
                }
            }
    }

    Row(
        modifier = slotMod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (items.isEmpty()) Arrangement.Center else Arrangement.Start,
    ) {
        if (items.isEmpty()) {
            if (isFocusedSlot) {
                CursorCaret(visible = cursorVisible, color = cursorColor, heightDp = fontSize.value * 0.92f)
            } else if (emptyHint != null) {
                Text(
                    text = emptyHint,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Medium,
                    color = accentColor.copy(alpha = 0.48f),
                )
            }
            return@Row
        }

        if (isFocusedSlot && cursor.index == 0) {
            val tall = adjacentToTallNode(items, 0)
            CursorCaret(
                visible = cursorVisible,
                color = cursorColor,
                heightDp = fontSize.value * (if (tall) 1.48f else 1.12f),
            )
        }

        items.forEachIndexed { idx, item ->
            RenderItem(
                item = item,
                itemPath = path,
                itemIndex = idx,
                cursor = cursor,
                cursorVisible = cursorVisible,
                textColor = textColor,
                accentColor = accentColor,
                cursorColor = cursorColor,
                emptySlotColor = emptySlotColor,
                fontSize = fontSize,
                depth = depth,
                onMoveCursor = onMoveCursor,
            )
            if (isFocusedSlot && cursor.index == idx + 1) {
                val tall = adjacentToTallNode(items, idx + 1)
                CursorCaret(
                    visible = cursorVisible,
                    color = cursorColor,
                    heightDp = fontSize.value * (if (tall) 1.48f else 1.12f),
                )
            }
        }
    }
}

@Composable
private fun RenderItem(
    item: DocItem,
    itemPath: List<SlotRef>,
    itemIndex: Int,
    cursor: MathCursor,
    cursorVisible: Boolean,
    textColor: Color,
    accentColor: Color,
    cursorColor: Color,
    emptySlotColor: Color,
    fontSize: TextUnit,
    depth: Int,
    onMoveCursor: (MathCursor) -> Unit,
) {
    when (item) {
        is DocItem.Atom -> {
            val isOp = item.text in setOf("+", "−", "-", "×", "!", "%", ";")
            val label = if (item.text in setOf("+", "−", "×")) " ${item.text} " else item.text
            Text(
                text = label,
                fontSize = fontSize,
                lineHeight = fontSize * 1.08f,
                fontWeight = if (isOp) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isOp) accentColor else textColor,
                modifier = Modifier.pointerInput(itemPath, itemIndex) {
                    detectTapGestures { offset ->
                        // Left half places cursor BEFORE the digit/symbol, right half places it AFTER
                        val targetIdx = if (offset.x < size.width / 2f) itemIndex else itemIndex + 1
                        onMoveCursor(MathCursor(itemPath, targetIdx))
                    }
                },
            )
        }
        is DocItem.Fraction -> {
            val childSize = (fontSize.value * (if (depth == 0) 0.78f else 0.85f)).coerceAtLeast(11f).sp
            // Side exit tap gutters allow stepping cleanly before or after the entire fraction in one tap
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(7.dp)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onMoveCursor(MathCursor(itemPath, itemIndex)) },
                )
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    RenderSlot(
                        items = item.num,
                        path = itemPath + SlotRef(itemIndex, SlotKind.NUM),
                        cursor = cursor,
                        cursorVisible = cursorVisible,
                        textColor = textColor,
                        accentColor = accentColor,
                        cursorColor = cursorColor,
                        emptySlotColor = emptySlotColor,
                        fontSize = childSize,
                        depth = depth + 1,
                        isPlaceholderAllowed = true,
                        onMoveCursor = onMoveCursor,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (depth == 0) 2.dp else 1.3.dp)
                            .background(accentColor.copy(alpha = 0.92f)),
                    )
                    RenderSlot(
                        items = item.den,
                        path = itemPath + SlotRef(itemIndex, SlotKind.DEN),
                        cursor = cursor,
                        cursorVisible = cursorVisible,
                        textColor = textColor,
                        accentColor = accentColor,
                        cursorColor = cursorColor,
                        emptySlotColor = emptySlotColor,
                        fontSize = childSize,
                        depth = depth + 1,
                        isPlaceholderAllowed = true,
                        onMoveCursor = onMoveCursor,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(9.dp)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onMoveCursor(MathCursor(itemPath, itemIndex + 1)) },
                )
            }
        }
        is DocItem.Radical -> {
            StretchingRadical(
                indexText = null,
                items = item.inner,
                itemPath = itemPath,
                itemIndex = itemIndex,
                path = itemPath + SlotRef(itemIndex, SlotKind.INNER),
                cursor = cursor,
                cursorVisible = cursorVisible,
                textColor = textColor,
                accentColor = accentColor,
                cursorColor = cursorColor,
                emptySlotColor = emptySlotColor,
                fontSize = fontSize,
                depth = depth,
                onMoveCursor = onMoveCursor,
            )
        }
        is DocItem.Power -> {
            val expSize = (fontSize.value * 0.64f).coerceAtLeast(10f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.offset(y = (-6).dp).padding(start = 1.dp, end = 1.dp)) {
                    RenderSlot(
                        items = item.exp,
                        path = itemPath + SlotRef(itemIndex, SlotKind.EXP),
                        cursor = cursor,
                        cursorVisible = cursorVisible,
                        textColor = textColor,
                        accentColor = accentColor,
                        cursorColor = cursorColor,
                        emptySlotColor = emptySlotColor,
                        fontSize = expSize,
                        depth = depth + 1,
                        isPlaceholderAllowed = true,
                        onMoveCursor = onMoveCursor,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height((fontSize.value * 1.1f).dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onMoveCursor(MathCursor(itemPath, itemIndex + 1)) },
                )
            }
        }
        is DocItem.LogNode -> {
            val subSize = (fontSize.value * 0.56f).coerceAtLeast(10f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "log",
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    modifier = Modifier.pointerInput(itemPath, itemIndex, item.base.size) {
                        detectTapGestures { offset ->
                            if (offset.x < size.width * 0.35f) {
                                onMoveCursor(MathCursor(itemPath, itemIndex))
                            } else {
                                onMoveCursor(MathCursor(itemPath + SlotRef(itemIndex, SlotKind.LOG_BASE), item.base.size))
                            }
                        }
                    },
                )
                Box(modifier = Modifier.offset(y = 6.dp).padding(horizontal = 1.dp)) {
                    RenderSlot(
                        items = item.base,
                        path = itemPath + SlotRef(itemIndex, SlotKind.LOG_BASE),
                        cursor = cursor,
                        cursorVisible = cursorVisible,
                        textColor = accentColor,
                        accentColor = accentColor,
                        cursorColor = cursorColor,
                        emptySlotColor = emptySlotColor,
                        fontSize = subSize,
                        depth = depth + 1,
                        isPlaceholderAllowed = true,
                        emptyHint = "10",
                        onMoveCursor = onMoveCursor,
                    )
                }
                Text("(", fontSize = fontSize, color = textColor.copy(alpha = 0.85f))
                RenderSlot(
                    items = item.arg,
                    path = itemPath + SlotRef(itemIndex, SlotKind.LOG_ARG),
                    cursor = cursor,
                    cursorVisible = cursorVisible,
                    textColor = textColor,
                    accentColor = accentColor,
                    cursorColor = cursorColor,
                    emptySlotColor = emptySlotColor,
                    fontSize = fontSize,
                    depth = depth + 1,
                    isPlaceholderAllowed = true,
                    onMoveCursor = onMoveCursor,
                )
                Text(
                    ")",
                    fontSize = fontSize,
                    color = textColor.copy(alpha = 0.85f),
                    modifier = Modifier.pointerInput(itemPath, itemIndex, item.arg.size) {
                        detectTapGestures { offset ->
                            if (offset.x < size.width / 2f) {
                                onMoveCursor(MathCursor(itemPath + SlotRef(itemIndex, SlotKind.LOG_ARG), item.arg.size))
                            } else {
                                onMoveCursor(MathCursor(itemPath, itemIndex + 1))
                            }
                        }
                    },
                )
            }
        }
        is DocItem.FuncNode -> {
            if (item.name == "cbrt") {
                StretchingRadical(
                    indexText = "3",
                    items = item.arg,
                    itemPath = itemPath,
                    itemIndex = itemIndex,
                    path = itemPath + SlotRef(itemIndex, SlotKind.FUNC_ARG),
                    cursor = cursor,
                    cursorVisible = cursorVisible,
                    textColor = textColor,
                    accentColor = accentColor,
                    cursorColor = cursorColor,
                    emptySlotColor = emptySlotColor,
                    fontSize = fontSize,
                    depth = depth,
                    onMoveCursor = onMoveCursor,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        fontSize = fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.pointerInput(itemPath, itemIndex, item.arg.size) {
                            detectTapGestures { offset ->
                                if (offset.x < size.width * 0.35f) {
                                    onMoveCursor(MathCursor(itemPath, itemIndex))
                                } else {
                                    onMoveCursor(MathCursor(itemPath + SlotRef(itemIndex, SlotKind.FUNC_ARG), item.arg.size))
                                }
                            }
                        },
                    )
                    Text("(", fontSize = fontSize, color = textColor.copy(alpha = 0.85f))
                    RenderSlot(
                        items = item.arg,
                        path = itemPath + SlotRef(itemIndex, SlotKind.FUNC_ARG),
                        cursor = cursor,
                        cursorVisible = cursorVisible,
                        textColor = textColor,
                        accentColor = accentColor,
                        cursorColor = cursorColor,
                        emptySlotColor = emptySlotColor,
                        fontSize = fontSize,
                        depth = depth + 1,
                        isPlaceholderAllowed = true,
                        onMoveCursor = onMoveCursor,
                    )
                    Text(
                        ")",
                        fontSize = fontSize,
                        color = textColor.copy(alpha = 0.85f),
                        modifier = Modifier.pointerInput(itemPath, itemIndex, item.arg.size) {
                            detectTapGestures { offset ->
                                if (offset.x < size.width / 2f) {
                                    onMoveCursor(MathCursor(itemPath + SlotRef(itemIndex, SlotKind.FUNC_ARG), item.arg.size))
                                } else {
                                    onMoveCursor(MathCursor(itemPath, itemIndex + 1))
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StretchingRadical(
    indexText: String?,
    items: List<DocItem>,
    itemPath: List<SlotRef>,
    itemIndex: Int,
    path: List<SlotRef>,
    cursor: MathCursor,
    cursorVisible: Boolean,
    textColor: Color,
    accentColor: Color,
    cursorColor: Color,
    emptySlotColor: Color,
    fontSize: TextUnit,
    depth: Int,
    onMoveCursor: (MathCursor) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .padding(horizontal = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .heightIn(min = (fontSize.value * 1.05f).dp)
                .width(if (indexText != null) 15.dp else 11.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onMoveCursor(MathCursor(itemPath, itemIndex)) }
                .drawBehind {
                    val strokeW = 1.7.dp.toPx()
                    val xStart = if (indexText != null) 4.dp.toPx() else 0f
                    val pathDraw = Path().apply {
                        moveTo(xStart, size.height * 0.58f)
                        lineTo(xStart + (size.width - xStart) * 0.30f, size.height * 0.54f)
                        lineTo(xStart + (size.width - xStart) * 0.56f, size.height * 0.94f)
                        lineTo(size.width, strokeW * 0.6f)
                    }
                    drawPath(
                        pathDraw,
                        color = accentColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                },
            contentAlignment = Alignment.TopStart,
        ) {
            if (indexText != null) {
                Text(
                    text = indexText,
                    fontSize = (fontSize.value * 0.42f).coerceAtLeast(8f).sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.offset(x = 0.dp, y = 1.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .drawBehind {
                    val strokeW = 1.5.dp.toPx()
                    drawLine(accentColor, Offset(0f, strokeW * 0.6f), Offset(size.width, strokeW * 0.6f), strokeW)
                }
                .padding(top = 3.dp, start = 2.dp, end = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            RenderSlot(
                items = items,
                path = path,
                cursor = cursor,
                cursorVisible = cursorVisible,
                textColor = textColor,
                accentColor = accentColor,
                cursorColor = cursorColor,
                emptySlotColor = emptySlotColor,
                fontSize = fontSize,
                depth = depth + 1,
                isPlaceholderAllowed = true,
                onMoveCursor = onMoveCursor,
            )
        }
        // Right tap gutter to exit the radical in one tap
        Box(
            modifier = Modifier
                .width(7.dp)
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onMoveCursor(MathCursor(itemPath, itemIndex + 1)) },
        )
    }
}

@Composable
private fun CursorCaret(visible: Boolean, color: Color, heightDp: Float) {
    Box(
        modifier = Modifier
            .padding(horizontal = 0.5.dp)
            .width(2.2.dp)
            .height(heightDp.coerceAtLeast(14f).dp)
            .background(if (visible) color else Color.Transparent, RoundedCornerShape(1.dp)),
    )
}
