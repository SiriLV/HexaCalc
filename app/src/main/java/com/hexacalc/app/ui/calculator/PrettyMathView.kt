package com.hexacalc.app.ui.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Lightweight AST nodes for textbook-style stacked fractions, radicals, exponents, and log_b(x). */
private sealed interface MathNode {
    data class Seq(val items: List<MathNode>) : MathNode
    data class Text(val text: String, val accent: Boolean = false) : MathNode
    data class Fraction(val num: MathNode, val den: MathNode) : MathNode
    data class Radical(val inner: MathNode) : MathNode
    data class Power(val base: MathNode, val exp: MathNode) : MathNode
    data class LogBase(val base: MathNode, val arg: MathNode) : MathNode
}

@Composable
fun PrettyMathText(
    expression: String,
    color: Color,
    accentColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val node = parsePretty(expression)
    Box(modifier = modifier) {
        RenderNode(node = node, color = color, accentColor = accentColor, fontSize = fontSize)
    }
}

@Composable
private fun RenderNode(
    node: MathNode,
    color: Color,
    accentColor: Color,
    fontSize: TextUnit,
) {
    when (node) {
        is MathNode.Seq -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                node.items.forEach { child -> RenderNode(child, color, accentColor, fontSize) }
            }
        }
        is MathNode.Text -> {
            Text(
                text = node.text,
                color = if (node.accent) accentColor else color,
                fontSize = fontSize,
                lineHeight = fontSize * 1.1f,
                fontWeight = if (node.accent) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
        is MathNode.Fraction -> {
            val childSize = (fontSize.value * 0.72f).coerceAtLeast(13f).sp
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                RenderNode(node.num, color, accentColor, childSize)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.8.dp)
                        .background(accentColor.copy(alpha = 0.85f)),
                )
                RenderNode(node.den, color, accentColor, childSize)
            }
        }
        is MathNode.Radical -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .drawBehind {
                            val strokeW = 1.8.dp.toPx()
                            val path = Path().apply {
                                moveTo(0f, size.height * 0.60f)
                                lineTo(size.width * 0.30f, size.height * 0.56f)
                                lineTo(size.width * 0.55f, size.height * 0.94f)
                                lineTo(size.width * 0.96f, strokeW * 0.6f)
                            }
                            drawPath(
                                path,
                                color = accentColor,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                        .padding(start = 10.dp, end = 2.dp)
                        .height((fontSize.value * 1.05f).dp),
                )
                Box(
                    modifier = Modifier
                        .drawBehind {
                            val strokeW = 1.6.dp.toPx()
                            drawLine(accentColor, Offset(0f, strokeW * 0.6f), Offset(size.width, strokeW * 0.6f), strokeW)
                        }
                        .padding(top = 3.dp, start = 2.dp, end = 3.dp),
                ) {
                    RenderNode(node.inner, color, accentColor, fontSize)
                }
            }
        }
        is MathNode.Power -> {
            val expSize = (fontSize.value * 0.62f).coerceAtLeast(11f).sp
            Row(verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                    RenderNode(node.base, color, accentColor, fontSize)
                }
                Box(modifier = Modifier.offset(y = (-4).dp).padding(start = 1.dp)) {
                    RenderNode(node.exp, color, accentColor, expSize)
                }
            }
        }
        is MathNode.LogBase -> {
            val subSize = (fontSize.value * 0.58f).coerceAtLeast(11f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("log", color = accentColor, fontSize = fontSize, fontWeight = FontWeight.Medium)
                Box(modifier = Modifier.offset(y = 5.dp).padding(end = 1.dp)) {
                    RenderNode(node.base, accentColor, accentColor, subSize)
                }
                Text("(", color = color, fontSize = fontSize)
                RenderNode(node.arg, color, accentColor, fontSize)
                Text(")", color = color, fontSize = fontSize)
            }
        }
    }
}

private fun parsePretty(raw: String): MathNode {
    if (raw.isEmpty()) return MathNode.Text("0")
    return PrettyParser(raw.replace('÷', '/').replace('×', '×')).parseExpr()
}

private class PrettyParser(private val s: String) {
    private var i = 0

    private fun peek(): Char? = s.getOrNull(i)
    private fun next(): Char = s[i++]

    fun parseExpr(): MathNode {
        val items = mutableListOf<MathNode>()
        val first = parseTerm()
        items += first
        while (peek() == '+' || peek() == '−' || peek() == '-') {
            val op = next()
            items += MathNode.Text(" ${if (op == '-') '−' else op} ", accent = true)
            items += parseTerm()
        }
        return if (items.size == 1) items[0] else MathNode.Seq(items)
    }

    private fun parseTerm(): MathNode {
        var left = parsePower()
        while (true) {
            val ch = peek()
            when {
                ch == '/' -> {
                    next()
                    val right = parsePower()
                    left = MathNode.Fraction(left, right)
                }
                ch == '×' || ch == '*' -> {
                    next()
                    val right = parsePower()
                    left = MathNode.Seq(listOf(left, MathNode.Text(" × ", accent = true), right))
                }
                ch != null && (ch.isDigit() || ch == '(' || ch == 'π' || ch == '√' || ch.isLetter()) && !isClosingOrOp(ch) -> {
                    val right = parsePower()
                    left = MathNode.Seq(listOf(left, right))
                }
                else -> break
            }
        }
        return left
    }

    private fun isClosingOrOp(ch: Char): Boolean = ch == ')' || ch == ';' || ch == '+' || ch == '-' || ch == '−'

    private fun parsePower(): MathNode {
        val base = parsePrimary()
        return if (peek() == '^') {
            next()
            val exp = parsePower()
            MathNode.Power(base, exp)
        } else {
            base
        }
    }

    private fun parsePrimary(): MathNode {
        val ch = peek() ?: return MathNode.Text("")
        return when {
            ch == '−' || ch == '-' -> {
                next()
                MathNode.Seq(listOf(MathNode.Text("−", accent = true), parsePrimary()))
            }
            ch == '(' -> {
                next()
                val inner = parseExpr()
                val closed = if (peek() == ')') { next(); true } else false
                if (closed) MathNode.Seq(listOf(MathNode.Text("("), inner, MathNode.Text(")")))
                else MathNode.Seq(listOf(MathNode.Text("("), inner))
            }
            ch == '√' -> {
                next()
                val inner = if (peek() == '(') {
                    next()
                    val e = parseExpr()
                    if (peek() == ')') next()
                    e
                } else {
                    parsePrimary()
                }
                MathNode.Radical(inner)
            }
            ch.isDigit() || ch == '.' || ch == ',' -> {
                val start = i
                while (peek()?.let { it.isDigit() || it == '.' || it == ',' } == true) next()
                var node: MathNode = MathNode.Text(s.substring(start, i))
                while (peek() == '²' || peek() == '³' || peek() == '!' || peek() == '%') {
                    val pf = next()
                    node = when (pf) {
                        '²' -> MathNode.Power(node, MathNode.Text("2"))
                        '³' -> MathNode.Power(node, MathNode.Text("3"))
                        else -> MathNode.Seq(listOf(node, MathNode.Text(pf.toString(), accent = true)))
                    }
                }
                node
            }
            ch == 'π' || ch == 'φ' -> {
                next()
                MathNode.Text(ch.toString())
            }
            ch.isLetter() -> {
                val start = i
                while (peek()?.let { it.isLetter() || (it.isDigit() && s.substring(start, i).startsWith("log")) } == true) next()
                val name = s.substring(start, i)
                if (name == "log" && peek() == '(') {
                    next()
                    val first = parseExpr()
                    if (peek() == ';') {
                        next()
                        val second = parseExpr()
                        if (peek() == ')') next()
                        return MathNode.LogBase(first, second)
                    } else {
                        val closed = if (peek() == ')') { next(); true } else false
                        return if (closed) {
                            MathNode.Seq(listOf(MathNode.Text("log", accent = true), MathNode.Text("("), first, MathNode.Text(")")))
                        } else {
                            MathNode.Seq(listOf(MathNode.Text("log", accent = true), MathNode.Text("("), first))
                        }
                    }
                }
                if (peek() == '(') {
                    next()
                    val inner = parseExpr()
                    val closed = if (peek() == ')') { next(); true } else false
                    val tail = if (closed) listOf(MathNode.Text("("), inner, MathNode.Text(")")) else listOf(MathNode.Text("("), inner)
                    MathNode.Seq(listOf(MathNode.Text(name, accent = true)) + tail)
                } else {
                    MathNode.Text(name)
                }
            }
            else -> {
                next()
                MathNode.Text(ch.toString())
            }
        }
    }
}
