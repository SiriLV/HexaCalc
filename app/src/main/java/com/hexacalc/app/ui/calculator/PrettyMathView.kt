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
    data class Group(val inner: MathNode, val closed: Boolean) : MathNode
    data class Text(val text: String, val accent: Boolean = false) : MathNode
    data class Fraction(val num: MathNode, val den: MathNode) : MathNode
    data class Radical(val inner: MathNode) : MathNode
    data class Power(val base: MathNode, val exp: MathNode) : MathNode
    data class LogBase(val base: MathNode, val arg: MathNode, val closed: Boolean) : MathNode
}

fun needsPrettyPreview(expression: String): Boolean =
    expression.any { it == '/' || it == '÷' || it == '√' || it == '^' || it == ';' }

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
        RenderNode(node = node, color = color, accentColor = accentColor, fontSize = fontSize, depth = 0)
    }
}

@Composable
private fun RenderNode(
    node: MathNode,
    color: Color,
    accentColor: Color,
    fontSize: TextUnit,
    depth: Int,
) {
    when (node) {
        is MathNode.Seq -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                node.items.forEach { child -> RenderNode(child, color, accentColor, fontSize, depth) }
            }
        }
        is MathNode.Group -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("(", color = color.copy(alpha = 0.85f), fontSize = fontSize, fontWeight = FontWeight.Normal)
                RenderNode(node.inner, color, accentColor, fontSize, depth)
                if (node.closed) {
                    Text(")", color = color.copy(alpha = 0.85f), fontSize = fontSize, fontWeight = FontWeight.Normal)
                }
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
            val childSize = (fontSize.value * (if (depth == 0) 0.78f else 0.86f)).coerceAtLeast(11f).sp
            val cleanNum = unwrapGroup(node.num)
            val cleanDen = unwrapGroup(node.den)
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                RenderNode(cleanNum, color, accentColor, childSize, depth + 1)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (depth == 0) 1.8.dp else 1.2.dp)
                        .background(accentColor.copy(alpha = 0.9f)),
                )
                RenderNode(cleanDen, color, accentColor, childSize, depth + 1)
            }
        }
        is MathNode.Radical -> {
            val inner = unwrapGroup(node.inner)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .drawBehind {
                            val strokeW = 1.6.dp.toPx()
                            val path = Path().apply {
                                moveTo(0f, size.height * 0.60f)
                                lineTo(size.width * 0.28f, size.height * 0.56f)
                                lineTo(size.width * 0.54f, size.height * 0.94f)
                                lineTo(size.width * 0.98f, strokeW * 0.6f)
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
                            val strokeW = 1.5.dp.toPx()
                            drawLine(accentColor, Offset(0f, strokeW * 0.6f), Offset(size.width, strokeW * 0.6f), strokeW)
                        }
                        .padding(top = 3.dp, start = 2.dp, end = 3.dp),
                ) {
                    RenderNode(inner, color, accentColor, fontSize, depth + 1)
                }
            }
        }
        is MathNode.Power -> {
            val expSize = (fontSize.value * 0.64f).coerceAtLeast(10f).sp
            val cleanExp = unwrapGroup(node.exp)
            Row(verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                    RenderNode(node.base, color, accentColor, fontSize, depth)
                }
                Box(modifier = Modifier.offset(y = (-4).dp).padding(start = 1.dp)) {
                    RenderNode(cleanExp, color, accentColor, expSize, depth + 1)
                }
            }
        }
        is MathNode.LogBase -> {
            val subSize = (fontSize.value * 0.58f).coerceAtLeast(10f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("log", color = accentColor, fontSize = fontSize, fontWeight = FontWeight.SemiBold)
                Box(modifier = Modifier.offset(y = 5.dp).padding(end = 1.dp)) {
                    RenderNode(unwrapGroup(node.base), accentColor, accentColor, subSize, depth + 1)
                }
                Text("(", color = color.copy(alpha = 0.85f), fontSize = fontSize)
                RenderNode(node.arg, color, accentColor, fontSize, depth + 1)
                if (node.closed) {
                    Text(")", color = color.copy(alpha = 0.85f), fontSize = fontSize)
                }
            }
        }
    }
}

private fun unwrapGroup(node: MathNode): MathNode =
    if (node is MathNode.Group && node.closed) node.inner else node

private fun parsePretty(raw: String): MathNode {
    if (raw.isEmpty()) return MathNode.Text("0")
    return PrettyParser(raw.replace('÷', '/')).parseExpr()
}

private class PrettyParser(private val s: String) {
    private var i = 0
    private var recursion = 0

    private fun peek(): Char? = s.getOrNull(i)
    private fun next(): Char = s[i++]

    fun parseExpr(): MathNode {
        if (++recursion > 64) { recursion--; return MathNode.Text(s.substring(i)) }
        val items = mutableListOf<MathNode>()
        items += parseTerm()
        while (peek() == '+' || peek() == '−' || peek() == '-') {
            val op = next()
            items += MathNode.Text(" ${if (op == '-') '−' else op} ", accent = true)
            items += parseTerm()
        }
        recursion--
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
                ch != null && (ch.isDigit() || ch == '(' || ch == 'π' || ch == 'φ' || ch == '√' || ch == '∛' || ch.isLetter()) && !isClosingOrOp(ch) -> {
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
                MathNode.Group(inner, closed)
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
                while (peek()?.let { it.isLetter() || (it.isDigit() && s.substring(start, i) == "log") } == true) next()
                val name = s.substring(start, i)
                if (name == "log" && peek() == '(') {
                    next()
                    val first = parseExpr()
                    if (peek() == ';') {
                        next()
                        val second = parseExpr()
                        val closed = if (peek() == ')') { next(); true } else false
                        return MathNode.LogBase(first, second, closed)
                    } else {
                        val closed = if (peek() == ')') { next(); true } else false
                        return MathNode.Seq(listOf(MathNode.Text("log", accent = true), MathNode.Group(first, closed)))
                    }
                }
                if (peek() == '(') {
                    next()
                    val inner = parseExpr()
                    val closed = if (peek() == ')') { next(); true } else false
                    MathNode.Seq(listOf(MathNode.Text(name, accent = true), MathNode.Group(inner, closed)))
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
