package com.hexacalc.app.math

/**
 * Immutable 2D structured math document for direct in-place editing of
 * fractions (including nested/chained divisions), radicals, exponents,
 * arbitrary-base logarithms log_b(x), and function calls.
 */
sealed interface DocItem {
    data class Atom(val text: String) : DocItem
    data class Fraction(val num: List<DocItem>, val den: List<DocItem>) : DocItem
    data class Radical(val inner: List<DocItem>) : DocItem
    data class Power(val exp: List<DocItem>) : DocItem
    data class LogNode(val base: List<DocItem>, val arg: List<DocItem>) : DocItem
    data class FuncNode(val name: String, val arg: List<DocItem>) : DocItem
}

enum class SlotKind { NUM, DEN, INNER, EXP, LOG_BASE, LOG_ARG, FUNC_ARG }

data class SlotRef(val itemIndex: Int, val slot: SlotKind)

data class MathCursor(val path: List<SlotRef> = emptyList(), val index: Int = 0)

data class MathDoc(
    val root: List<DocItem> = emptyList(),
    val cursor: MathCursor = MathCursor(),
) {
    val isEmpty: Boolean get() = root.isEmpty()

    /** Inserts a digit, dot, operator, constant, or parenthesis at the current cursor slot. */
    fun insertAtom(text: String): MathDoc = editAtCursor { list, idx ->
        val next = list.toMutableList()
        next.add(idx, DocItem.Atom(text))
        next to (idx + 1)
    }

    /** Inserts a smart parenthesis '(' or ')' based on unmatched '(' before cursor inside the current slot. */
    fun insertSmartBracket(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val before = list.take(cursor.index.coerceIn(0, list.size))
        val openCount = before.count { it is DocItem.Atom && it.text == "(" }
        val closeCount = before.count { it is DocItem.Atom && it.text == ")" }
        val last = before.lastOrNull()
        val canClose = openCount > closeCount && last != null && when (last) {
            is DocItem.Atom -> last.text.all { it.isDigit() } || last.text in setOf(")", "π", "e", "%", "!")
            else -> true
        }
        return insertAtom(if (canClose) ")" else "(")
    }

    /**
     * Wraps the preceding operand into a stacked fraction (num / den) and puts the cursor inside the denominator.
     * Handles chained divisions: tapping ÷ at the end of a filled denominator produces (a/b) / □ so math evaluates left-to-right!
     */
    fun insertFraction(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)

        // Chained division inside an existing fraction's denominator ONLY when the whole denominator is one operand:
        // e.g. (8 / 4) ÷ -> ((8/4) / □), whereas 1 / (2 + 3) ÷ -> 1 / (2 + (3/□))
        val (numItems, startIdx) = extractPrecedingOperand(list, idx)
        if (idx == list.size && cursor.path.isNotEmpty() && cursor.path.last().slot == SlotKind.DEN && list.isNotEmpty() && startIdx == 0) {
            val parentPath = cursor.path.dropLast(1)
            val parentIdx = cursor.path.last().itemIndex
            val parentList = getListAt(parentPath) ?: return this
            val existingFrac = parentList.getOrNull(parentIdx) as? DocItem.Fraction ?: return this
            val wrapped = DocItem.Fraction(num = listOf(existingFrac), den = emptyList())
            val updatedParent = parentList.toMutableList().apply { set(parentIdx, wrapped) }
            val nextRoot = setListAt(root, parentPath, updatedParent)
            val nextCursor = MathCursor(parentPath + SlotRef(parentIdx, SlotKind.DEN), 0)
            return MathDoc(nextRoot, nextCursor)
        }

        // Standard wrap of preceding operand before cursor in current slot
        if (numItems.isEmpty()) {
            // Avoid nesting an empty fraction inside an empty denominator by accident
            if (cursor.path.isNotEmpty() && cursor.path.last().slot == SlotKind.DEN && list.isEmpty()) {
                return this
            }
            // Start an empty fraction □ / □ with cursor in numerator
            val updated = list.toMutableList().apply { add(idx, DocItem.Fraction(emptyList(), emptyList())) }
            return MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path + SlotRef(idx, SlotKind.NUM), 0))
        }
        val cleanNum = unwrapOuterParens(numItems)
        val frac = DocItem.Fraction(num = cleanNum, den = emptyList())
        val updated = list.toMutableList().apply {
            subList(startIdx, idx).clear()
            add(startIdx, frac)
        }
        return MathDoc(
            root = setListAt(root, cursor.path, updated),
            cursor = MathCursor(cursor.path + SlotRef(startIdx, SlotKind.DEN), 0),
        )
    }

    /** Inserts √(□) and places cursor inside the radical. */
    fun insertRadical(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        val node = DocItem.Radical(emptyList())
        val updated = list.toMutableList().apply { add(idx, node) }
        return MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path + SlotRef(idx, SlotKind.INNER), 0))
    }

    /** Inserts a superscript exponent slot ^□ right after cursor and places cursor inside. */
    fun insertPower(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        val node = DocItem.Power(emptyList())
        val updated = list.toMutableList().apply { add(idx, node) }
        return MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path + SlotRef(idx, SlotKind.EXP), 0))
    }

    /** Inserts log_□(□) and places cursor inside the base slot so user can type any base (empty defaults to 10). */
    fun insertLog(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        val node = DocItem.LogNode(base = emptyList(), arg = emptyList())
        val updated = list.toMutableList().apply { add(idx, node) }
        return MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path + SlotRef(idx, SlotKind.LOG_BASE), 0))
    }

    /** Jumps from logarithm base to logarithm argument when ';' is pressed inside a log base; otherwise inserts ';'. */
    fun insertSemicolonOrNextLogSlot(): MathDoc {
        if (cursor.path.isNotEmpty() && cursor.path.last().slot == SlotKind.LOG_BASE) {
            val lastRef = cursor.path.last()
            val argPath = cursor.path.dropLast(1) + SlotRef(lastRef.itemIndex, SlotKind.LOG_ARG)
            if (getListAt(argPath) != null) return copy(cursor = MathCursor(argPath, 0))
        }
        return insertAtom(";")
    }

    /** Inserts name(□) and places cursor inside the argument slot. */
    fun insertFunc(name: String): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        val node = DocItem.FuncNode(name, emptyList())
        val updated = list.toMutableList().apply { add(idx, node) }
        return MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path + SlotRef(idx, SlotKind.FUNC_ARG), 0))
    }

    fun moveCursorTo(target: MathCursor): MathDoc {
        val list = getListAt(target.path) ?: return this
        return copy(cursor = MathCursor(target.path, target.index.coerceIn(0, list.size)))
    }

    fun moveLeft(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        if (idx > 0) {
            val prev = list[idx - 1]
            val enterSlot = lastSlotOf(prev)
            return if (enterSlot != null) {
                val childPath = cursor.path + SlotRef(idx - 1, enterSlot)
                val childList = getListAt(childPath) ?: return this
                copy(cursor = MathCursor(childPath, childList.size))
            } else {
                copy(cursor = MathCursor(cursor.path, idx - 1))
            }
        }
        // At start of current slot -> step to previous slot of same node or just before node in parent
        if (cursor.path.isEmpty()) return this
        val lastRef = cursor.path.last()
        val parentPath = cursor.path.dropLast(1)
        val prevSiblingSlot = prevSlotInNode(lastRef.slot)
        if (prevSiblingSlot != null) {
            val siblingPath = parentPath + SlotRef(lastRef.itemIndex, prevSiblingSlot)
            val siblingList = getListAt(siblingPath)
            if (siblingList != null) return copy(cursor = MathCursor(siblingPath, siblingList.size))
        }
        return copy(cursor = MathCursor(parentPath, lastRef.itemIndex))
    }

    fun moveRight(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        if (idx < list.size) {
            val next = list[idx]
            val enterSlot = firstSlotOf(next)
            return if (enterSlot != null) {
                copy(cursor = MathCursor(cursor.path + SlotRef(idx, enterSlot), 0))
            } else {
                copy(cursor = MathCursor(cursor.path, idx + 1))
            }
        }
        // At end of current slot -> step to next slot of same node or just after node in parent
        if (cursor.path.isEmpty()) return this
        val lastRef = cursor.path.last()
        val parentPath = cursor.path.dropLast(1)
        val nextSiblingSlot = nextSlotInNode(lastRef.slot)
        if (nextSiblingSlot != null) {
            val siblingPath = parentPath + SlotRef(lastRef.itemIndex, nextSiblingSlot)
            if (getListAt(siblingPath) != null) return copy(cursor = MathCursor(siblingPath, 0))
        }
        return copy(cursor = MathCursor(parentPath, lastRef.itemIndex + 1))
    }

    fun backspace(): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val idx = cursor.index.coerceIn(0, list.size)
        if (idx > 0) {
            val prev = list[idx - 1]
            return if (prev is DocItem.Atom) {
                val updated = list.toMutableList().apply { removeAt(idx - 1) }
                MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path, idx - 1))
            } else {
                // Step into the end of structured node for surgical editing
                val enterSlot = lastSlotOf(prev) ?: return this
                val childPath = cursor.path + SlotRef(idx - 1, enterSlot)
                val childList = getListAt(childPath) ?: return this
                if (childList.isEmpty() && canDeleteWholeNode(prev)) {
                    val updated = list.toMutableList().apply { removeAt(idx - 1) }
                    MathDoc(setListAt(root, cursor.path, updated), MathCursor(cursor.path, idx - 1))
                } else {
                    copy(cursor = MathCursor(childPath, childList.size))
                }
            }
        }
        // At index 0 of a nested slot -> smart unwrap or delete empty structured node
        if (cursor.path.isEmpty()) return this
        val lastRef = cursor.path.last()
        val parentPath = cursor.path.dropLast(1)
        val parentList = getListAt(parentPath) ?: return this
        val node = parentList.getOrNull(lastRef.itemIndex) ?: return this

        return when (node) {
            is DocItem.Fraction -> when (lastRef.slot) {
                SlotKind.DEN -> {
                    if (node.den.isEmpty()) {
                        // Unwrap fraction back into its numerator items
                        val updated = parentList.toMutableList().apply {
                            removeAt(lastRef.itemIndex)
                            addAll(lastRef.itemIndex, node.num)
                        }
                        MathDoc(setListAt(root, parentPath, updated), MathCursor(parentPath, lastRef.itemIndex + node.num.size))
                    } else {
                        // Non-destructive step back to end of numerator
                        copy(cursor = MathCursor(parentPath + SlotRef(lastRef.itemIndex, SlotKind.NUM), node.num.size))
                    }
                }
                SlotKind.NUM -> {
                    if (node.num.isEmpty()) {
                        val updated = parentList.toMutableList().apply {
                            removeAt(lastRef.itemIndex)
                            addAll(lastRef.itemIndex, node.den)
                        }
                        MathDoc(setListAt(root, parentPath, updated), MathCursor(parentPath, lastRef.itemIndex))
                    } else {
                        copy(cursor = MathCursor(parentPath, lastRef.itemIndex))
                    }
                }
                else -> this
            }
            is DocItem.LogNode -> when (lastRef.slot) {
                SlotKind.LOG_ARG -> copy(cursor = MathCursor(parentPath + SlotRef(lastRef.itemIndex, SlotKind.LOG_BASE), node.base.size))
                SlotKind.LOG_BASE -> {
                    if (node.base.isEmpty()) {
                        val updated = parentList.toMutableList().apply {
                            removeAt(lastRef.itemIndex)
                            addAll(lastRef.itemIndex, node.arg)
                        }
                        MathDoc(setListAt(root, parentPath, updated), MathCursor(parentPath, lastRef.itemIndex))
                    } else {
                        copy(cursor = MathCursor(parentPath, lastRef.itemIndex))
                    }
                }
                else -> this
            }
            is DocItem.Radical -> {
                val updated = parentList.toMutableList().apply {
                    removeAt(lastRef.itemIndex)
                    addAll(lastRef.itemIndex, node.inner)
                }
                MathDoc(setListAt(root, parentPath, updated), MathCursor(parentPath, lastRef.itemIndex))
            }
            is DocItem.Power -> {
                val updated = parentList.toMutableList().apply {
                    removeAt(lastRef.itemIndex)
                    addAll(lastRef.itemIndex, node.exp)
                }
                MathDoc(setListAt(root, parentPath, updated), MathCursor(parentPath, lastRef.itemIndex))
            }
            is DocItem.FuncNode -> {
                val updated = parentList.toMutableList().apply {
                    removeAt(lastRef.itemIndex)
                    addAll(lastRef.itemIndex, node.arg)
                }
                MathDoc(setListAt(root, parentPath, updated), MathCursor(parentPath, lastRef.itemIndex))
            }
            is DocItem.Atom -> this
        }
    }

    /** Returns an unambiguous parenthesized expression string for MathEngine / ExactMathEvaluator, or null if incomplete. */
    fun toExpression(): String? {
        if (root.isEmpty()) return null
        return emitList(root)
    }

    /** Human-readable expression string saved to history. */
    fun toDisplayString(): String = emitDisplayList(root)

    /** Compact lossless encoding (AST + cursor) used by rememberSaveable across rotation. */
    fun encodeState(): String {
        val sb = StringBuilder()
        sb.append(cursor.index).append('|')
        sb.append(cursor.path.joinToString(",") { "${it.itemIndex}:${it.slot.ordinal}" })
        sb.append('|')
        encodeList(root, sb)
        return sb.toString()
    }

    private fun encodeList(items: List<DocItem>, sb: StringBuilder) {
        sb.append(items.size).append('[')
        for (item in items) {
            when (item) {
                is DocItem.Atom -> {
                    sb.append('A').append(item.text.length).append(':').append(item.text)
                }
                is DocItem.Fraction -> {
                    sb.append('F')
                    encodeList(item.num, sb)
                    encodeList(item.den, sb)
                }
                is DocItem.Radical -> {
                    sb.append('R')
                    encodeList(item.inner, sb)
                }
                is DocItem.Power -> {
                    sb.append('P')
                    encodeList(item.exp, sb)
                }
                is DocItem.LogNode -> {
                    sb.append('L')
                    encodeList(item.base, sb)
                    encodeList(item.arg, sb)
                }
                is DocItem.FuncNode -> {
                    sb.append('U').append(item.name.length).append(':').append(item.name)
                    encodeList(item.arg, sb)
                }
            }
        }
        sb.append(']')
    }

    private fun emitList(items: List<DocItem>): String? {
        if (items.isEmpty()) return null
        val sb = StringBuilder()
        var idx = 0
        while (idx < items.size) {
            val item = items[idx]
            // Wrap consecutive sibling Power nodes so visually-chained (base^e1)^e2 stays unambiguous in MathEngine
            if (item !is DocItem.Power && idx + 1 < items.size && items[idx + 1] is DocItem.Power) {
                // Collect base operand starting from current contiguous run of digits or single item
                val baseBuf = StringBuilder()
                if (item is DocItem.Atom && item.text.length == 1 && (item.text[0].isDigit() || item.text[0] == '.' || item.text[0] == ',')) {
                    while (idx < items.size) {
                        val cur = items[idx]
                        if (cur is DocItem.Atom && cur.text.length == 1 && (cur.text[0].isDigit() || cur.text[0] == '.' || cur.text[0] == ',')) {
                            baseBuf.append(cur.text)
                            idx++
                        } else break
                    }
                } else {
                    baseBuf.append(emitSingle(item) ?: return null)
                    idx++
                }
                var expr = baseBuf.toString()
                var powerCount = 0
                while (idx < items.size && items[idx] is DocItem.Power) {
                    val p = items[idx] as DocItem.Power
                    val exp = emitList(p.exp) ?: return null
                    expr = if (powerCount == 0) "$expr^($exp)" else "($expr)^($exp)"
                    powerCount++
                    idx++
                }
                sb.append(expr)
                continue
            }
            sb.append(emitSingle(item) ?: return null)
            idx++
        }
        return sb.toString()
    }

    private fun emitSingle(item: DocItem): String? = when (item) {
        is DocItem.Atom -> item.text
        is DocItem.Fraction -> {
            val n = emitList(item.num) ?: return null
            val d = emitList(item.den) ?: return null
            "(($n)/($d))"
        }
        is DocItem.Radical -> {
            val inner = emitList(item.inner) ?: return null
            "√($inner)"
        }
        is DocItem.Power -> {
            val exp = emitList(item.exp) ?: return null
            "^($exp)"
        }
        is DocItem.LogNode -> {
            val arg = emitList(item.arg) ?: return null
            if (item.base.isEmpty()) {
                "log($arg)"
            } else {
                val base = emitList(item.base) ?: return null
                "log($base;$arg)"
            }
        }
        is DocItem.FuncNode -> {
            val arg = emitList(item.arg) ?: return null
            "${item.name}($arg)"
        }
    }

    private fun emitDisplayList(items: List<DocItem>): String {
        val sb = StringBuilder()
        for (item in items) {
            when (item) {
                is DocItem.Atom -> sb.append(item.text)
                is DocItem.Fraction -> {
                    val n = emitDisplayList(item.num)
                    val d = emitDisplayList(item.den)
                    sb.append(if (needsGroup(item.num)) "($n)" else n)
                    sb.append("÷")
                    sb.append(if (needsGroup(item.den)) "($d)" else d)
                }
                is DocItem.Radical -> sb.append("√(${emitDisplayList(item.inner)})")
                is DocItem.Power -> sb.append("^(${emitDisplayList(item.exp)})")
                is DocItem.LogNode -> {
                    val b = emitDisplayList(item.base)
                    val a = emitDisplayList(item.arg)
                    if (b.isEmpty()) sb.append("log($a)") else sb.append("log($b;$a)")
                }
                is DocItem.FuncNode -> sb.append("${item.name}(${emitDisplayList(item.arg)})")
            }
        }
        return sb.toString()
    }

    private fun needsGroup(items: List<DocItem>): Boolean =
        items.size > 1 && items.any { it is DocItem.Atom && it.text in setOf("+", "−", "-", "×", "÷", "/") }

    private fun editAtCursor(transform: (List<DocItem>, Int) -> Pair<List<DocItem>, Int>): MathDoc {
        val list = getListAt(cursor.path) ?: return this
        val (nextList, nextIdx) = transform(list, cursor.index.coerceIn(0, list.size))
        return MathDoc(setListAt(root, cursor.path, nextList), MathCursor(cursor.path, nextIdx))
    }

    private fun getListAt(path: List<SlotRef>): List<DocItem>? {
        var cur = root
        for (ref in path) {
            val item = cur.getOrNull(ref.itemIndex) ?: return null
            cur = getSlot(item, ref.slot) ?: return null
        }
        return cur
    }

    private fun setListAt(items: List<DocItem>, path: List<SlotRef>, replacement: List<DocItem>): List<DocItem> {
        if (path.isEmpty()) return replacement
        val head = path.first()
        val target = items.getOrNull(head.itemIndex) ?: return items
        val sub = getSlot(target, head.slot) ?: return items
        val updatedSub = setListAt(sub, path.drop(1), replacement)
        val updatedItem = withSlot(target, head.slot, updatedSub)
        return items.toMutableList().apply { set(head.itemIndex, updatedItem) }
    }

    private fun getSlot(item: DocItem, slot: SlotKind): List<DocItem>? = when {
        item is DocItem.Fraction && slot == SlotKind.NUM -> item.num
        item is DocItem.Fraction && slot == SlotKind.DEN -> item.den
        item is DocItem.Radical && slot == SlotKind.INNER -> item.inner
        item is DocItem.Power && slot == SlotKind.EXP -> item.exp
        item is DocItem.LogNode && slot == SlotKind.LOG_BASE -> item.base
        item is DocItem.LogNode && slot == SlotKind.LOG_ARG -> item.arg
        item is DocItem.FuncNode && slot == SlotKind.FUNC_ARG -> item.arg
        else -> null
    }

    private fun withSlot(item: DocItem, slot: SlotKind, content: List<DocItem>): DocItem = when {
        item is DocItem.Fraction && slot == SlotKind.NUM -> item.copy(num = content)
        item is DocItem.Fraction && slot == SlotKind.DEN -> item.copy(den = content)
        item is DocItem.Radical && slot == SlotKind.INNER -> item.copy(inner = content)
        item is DocItem.Power && slot == SlotKind.EXP -> item.copy(exp = content)
        item is DocItem.LogNode && slot == SlotKind.LOG_BASE -> item.copy(base = content)
        item is DocItem.LogNode && slot == SlotKind.LOG_ARG -> item.copy(arg = content)
        item is DocItem.FuncNode && slot == SlotKind.FUNC_ARG -> item.copy(arg = content)
        else -> item
    }

    private fun firstSlotOf(item: DocItem): SlotKind? = when (item) {
        is DocItem.Atom -> null
        is DocItem.Fraction -> SlotKind.NUM
        is DocItem.Radical -> SlotKind.INNER
        is DocItem.Power -> SlotKind.EXP
        is DocItem.LogNode -> SlotKind.LOG_BASE
        is DocItem.FuncNode -> SlotKind.FUNC_ARG
    }

    private fun lastSlotOf(item: DocItem): SlotKind? = when (item) {
        is DocItem.Atom -> null
        is DocItem.Fraction -> SlotKind.DEN
        is DocItem.Radical -> SlotKind.INNER
        is DocItem.Power -> SlotKind.EXP
        is DocItem.LogNode -> SlotKind.LOG_ARG
        is DocItem.FuncNode -> SlotKind.FUNC_ARG
    }

    private fun nextSlotInNode(slot: SlotKind): SlotKind? = when (slot) {
        SlotKind.NUM -> SlotKind.DEN
        SlotKind.LOG_BASE -> SlotKind.LOG_ARG
        else -> null
    }

    private fun prevSlotInNode(slot: SlotKind): SlotKind? = when (slot) {
        SlotKind.DEN -> SlotKind.NUM
        SlotKind.LOG_ARG -> SlotKind.LOG_BASE
        else -> null
    }

    private fun canDeleteWholeNode(item: DocItem): Boolean = when (item) {
        is DocItem.Fraction -> item.num.isEmpty() && item.den.isEmpty()
        is DocItem.LogNode -> item.base.isEmpty() && item.arg.isEmpty()
        is DocItem.Radical -> item.inner.isEmpty()
        is DocItem.Power -> item.exp.isEmpty()
        is DocItem.FuncNode -> item.arg.isEmpty()
        is DocItem.Atom -> true
    }

    private fun extractPrecedingOperand(list: List<DocItem>, endIdx: Int): Pair<List<DocItem>, Int> {
        if (endIdx <= 0) return emptyList<DocItem>() to endIdx
        var i = endIdx
        // Include trailing postfix power/factorial/percent
        while (i > 0) {
            val item = list[i - 1]
            if (item is DocItem.Power || (item is DocItem.Atom && item.text in setOf("!", "%", "²", "³"))) {
                i--
            } else break
        }
        if (i <= 0) return list.subList(0, endIdx).toList() to 0
        val head = list[i - 1]
        if (head is DocItem.Atom && head.text == ")") {
            var depth = 0
            var j = i - 1
            while (j >= 0) {
                val it = list[j]
                if (it is DocItem.Atom && it.text == ")") depth++
                else if (it is DocItem.Atom && it.text == "(") {
                    depth--
                    if (depth == 0) return list.subList(j, endIdx).toList() to j
                }
                j--
            }
            return list.subList(0, endIdx).toList() to 0
        }
        if (head !is DocItem.Atom) {
            return list.subList(i - 1, endIdx).toList() to (i - 1)
        }
        if (head.text in setOf("+", "−", "-", "×")) {
            return emptyList<DocItem>() to endIdx
        }
        if (head.text in setOf("π", "e", "φ", "ans")) {
            return list.subList(i - 1, endIdx).toList() to (i - 1)
        }
        // Contiguous number digits / decimal separator
        var j = i
        while (j > 0) {
            val cur = list[j - 1]
            if (cur is DocItem.Atom && cur.text.length == 1 && (cur.text[0].isDigit() || cur.text[0] == '.' || cur.text[0] == ',')) {
                j--
            } else break
        }
        return if (j < endIdx) list.subList(j, endIdx).toList() to j else emptyList<DocItem>() to endIdx
    }

    private fun unwrapOuterParens(items: List<DocItem>): List<DocItem> {
        if (items.size < 2) return items
        val first = items.first()
        val last = items.last()
        if (first !is DocItem.Atom || first.text != "(" || last !is DocItem.Atom || last.text != ")") return items
        var depth = 0
        for (i in 0 until items.lastIndex) {
            val it = items[i]
            if (it is DocItem.Atom && it.text == "(") depth++
            else if (it is DocItem.Atom && it.text == ")") depth--
            if (depth == 0) return items
        }
        return items.subList(1, items.lastIndex)
    }

    companion object {
        val EMPTY = MathDoc()

        fun fromPlainString(raw: String): MathDoc {
            if (raw.isEmpty()) return EMPTY
            val doc = PlainToDocParser(raw).parse()
            return doc.copy(cursor = MathCursor(emptyList(), doc.root.size))
        }

        fun decodeState(encoded: String): MathDoc {
            if (encoded.isEmpty()) return EMPTY
            return runCatching {
                val p1 = encoded.indexOf('|')
                val p2 = encoded.indexOf('|', p1 + 1)
                if (p1 < 0 || p2 < 0) return EMPTY
                val cursorIndex = encoded.substring(0, p1).toInt()
                val pathRaw = encoded.substring(p1 + 1, p2)
                val path = if (pathRaw.isEmpty()) emptyList() else pathRaw.split(',').map { seg ->
                    val parts = seg.split(':')
                    SlotRef(parts[0].toInt(), SlotKind.entries[parts[1].toInt()])
                }
                val decoder = StateDecoder(encoded, p2 + 1)
                val root = decoder.readList()
                val candidate = MathDoc(root, MathCursor(path, cursorIndex))
                val targetList = candidate.getListAt(path) ?: return candidate.copy(cursor = MathCursor(emptyList(), root.size))
                candidate.copy(cursor = MathCursor(path, cursorIndex.coerceIn(0, targetList.size)))
            }.getOrDefault(EMPTY)
        }
    }
}

private class StateDecoder(private val s: String, private var pos: Int) {
    private fun readIntUntil(delim: Char): Int {
        val end = s.indexOf(delim, pos)
        val value = s.substring(pos, end).toInt()
        pos = end + 1
        return value
    }

    fun readList(): List<DocItem> {
        val count = readIntUntil('[')
        val out = ArrayList<DocItem>(count)
        repeat(count) {
            when (val tag = s[pos++]) {
                'A' -> {
                    val len = readIntUntil(':')
                    val text = s.substring(pos, pos + len)
                    pos += len
                    out += DocItem.Atom(text)
                }
                'F' -> out += DocItem.Fraction(readList(), readList())
                'R' -> out += DocItem.Radical(readList())
                'P' -> out += DocItem.Power(readList())
                'L' -> out += DocItem.LogNode(readList(), readList())
                'U' -> {
                    val len = readIntUntil(':')
                    val name = s.substring(pos, pos + len)
                    pos += len
                    out += DocItem.FuncNode(name, readList())
                }
                else -> error("Unknown tag $tag")
            }
        }
        check(s[pos++] == ']')
        return out
    }
}

private class PlainToDocParser(private val s: String) {
    private var i = 0
    private var depth = 0

    private fun peek(): Char? = s.getOrNull(i)
    private fun next(): Char = s[i++]

    fun parse(): MathDoc = MathDoc(parseExpr())

    private fun parseExpr(): List<DocItem> {
        if (++depth > 48) { depth--; return emptyList() }
        val out = mutableListOf<DocItem>()
        out += parseTerm()
        while (peek() == '+' || peek() == '−' || peek() == '-') {
            val op = next()
            out += DocItem.Atom(if (op == '-') "−" else op.toString())
            out += parseTerm()
        }
        depth--
        return out
    }

    private fun parseTerm(): List<DocItem> {
        var cur = parsePower()
        while (true) {
            val ch = peek()
            when {
                ch == '÷' || ch == '/' -> {
                    next()
                    val right = parsePower()
                    cur = listOf(DocItem.Fraction(unwrap(cur), unwrap(right)))
                }
                ch == '×' || ch == '*' -> {
                    next()
                    cur = cur + DocItem.Atom("×") + parsePower()
                }
                ch != null && (ch.isDigit() || ch == '(' || ch == 'π' || ch == 'φ' || ch == '√' || ch == '∛' || ch.isLetter()) -> {
                    cur = cur + parsePower()
                }
                else -> break
            }
        }
        return cur
    }

    private fun parsePower(): List<DocItem> {
        val base = parsePrimary().toMutableList()
        while (peek() == '^') {
            next()
            val exp = if (peek() == '(') {
                next()
                val inner = parseExpr()
                if (peek() == ')') next()
                inner
            } else {
                parsePrimary()
            }
            base += DocItem.Power(exp)
        }
        return base
    }

    private fun parsePrimary(): List<DocItem> {
        val ch = peek() ?: return emptyList()
        return when {
            ch == '−' || ch == '-' -> {
                next()
                listOf(DocItem.Atom("−")) + parsePrimary()
            }
            ch == '(' -> {
                next()
                val inner = parseExpr()
                val closed = if (peek() == ')') { next(); true } else false
                if (closed) listOf(DocItem.Atom("(")) + inner + DocItem.Atom(")") else listOf(DocItem.Atom("(")) + inner
            }
            ch == '√' || ch == '∛' -> {
                val isCube = next() == '∛'
                val inner = if (peek() == '(') {
                    next()
                    val e = parseExpr()
                    if (peek() == ')') next()
                    e
                } else {
                    parsePrimary()
                }
                listOf(if (isCube) DocItem.FuncNode("cbrt", inner) else DocItem.Radical(inner))
            }
            ch.isDigit() || ch == '.' || ch == ',' -> {
                val out = mutableListOf<DocItem>()
                while (peek()?.let { it.isDigit() || it == '.' || it == ',' } == true) {
                    out += DocItem.Atom(next().toString())
                }
                while (peek() == '!' || peek() == '%') out += DocItem.Atom(next().toString())
                out
            }
            ch == 'π' || ch == 'e' || ch == 'φ' -> {
                val tok = next().toString()
                if (tok == "e" && peek()?.isLetter() == true) {
                    // exp(...)
                    val start = i - 1
                    while (peek()?.isLetter() == true) next()
                    val name = s.substring(start, i)
                    parseFuncCall(name)
                } else listOf(DocItem.Atom(tok))
            }
            ch.isLetter() -> {
                val start = i
                while (peek()?.let { it.isLetter() || (it.isDigit() && s.substring(start, i) == "log") } == true) next()
                val name = s.substring(start, i)
                if (name == "ans") listOf(DocItem.Atom("ans"))
                else parseFuncCall(name)
            }
            else -> listOf(DocItem.Atom(next().toString()))
        }
    }

    private fun parseFuncCall(name: String): List<DocItem> {
        if (name == "log" && peek() == '(') {
            next()
            val first = parseExpr()
            if (peek() == ';') {
                next()
                val second = parseExpr()
                if (peek() == ')') next()
                return listOf(DocItem.LogNode(first, second))
            }
            if (peek() == ')') next()
            return listOf(DocItem.LogNode(emptyList(), first))
        }
        if (peek() == '(') {
            next()
            val inner = parseExpr()
            if (peek() == ')') next()
            return listOf(DocItem.FuncNode(name, inner))
        }
        return listOf(DocItem.Atom(name))
    }

    private fun unwrap(items: List<DocItem>): List<DocItem> {
        if (items.size < 2) return items
        val f = items.first()
        val l = items.last()
        if (f !is DocItem.Atom || f.text != "(" || l !is DocItem.Atom || l.text != ")") return items
        var d = 0
        for (k in 0 until items.lastIndex) {
            val it = items[k]
            if (it is DocItem.Atom && it.text == "(") d++
            else if (it is DocItem.Atom && it.text == ")") d--
            if (d == 0) return items
        }
        return items.subList(1, items.lastIndex)
    }
}
