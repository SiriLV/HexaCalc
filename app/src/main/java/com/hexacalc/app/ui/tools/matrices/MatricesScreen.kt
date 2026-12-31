package com.hexacalc.app.ui.tools.matrices

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HeroResultCard
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard

private enum class MatrixMode { OPS, LINEAR }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MatricesScreen(settings: AppSettings, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(MatrixMode.OPS) }
    var size by remember { mutableIntStateOf(3) }
    var gridA by remember { mutableStateOf(defaultGrid(4, identity = false)) }
    var gridB by remember { mutableStateOf(defaultGrid(4, identity = true)) }
    var vectorB by remember { mutableStateOf(List(4) { i -> (i + 1).toString() }) }
    var scalarText by remember { mutableStateOf("2") }
    var resultTitle by remember { mutableStateOf("") }
    var scalarResult by remember { mutableStateOf<String?>(null) }
    var matrixResult by remember { mutableStateOf<Matrix?>(null) }
    var vectorResult by remember { mutableStateOf<List<String>?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 4, settings.decimalSeparator, settings.grouping) }
    }

    fun parseMatrix(grid: List<List<String>>): Matrix =
        Array(size) { r -> DoubleArray(size) { c -> MathEngine.parseUserNumber(grid[r][c]) ?: 0.0 } }

    fun parseVector(): DoubleArray =
        DoubleArray(size) { r -> MathEngine.parseUserNumber(vectorB[r]) ?: 0.0 }

    fun clearOutput() {
        scalarResult = null
        matrixResult = null
        vectorResult = null
        errorMsg = null
    }

    val singularErr = stringResource(R.string.mat_singular)
    val noSolErr = stringResource(R.string.mat_no_solution)
    val infSolErr = stringResource(R.string.mat_inf_solutions)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_matrices), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == MatrixMode.OPS,
                        onClick = { mode = MatrixMode.OPS; clearOutput() },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text(stringResource(R.string.mat_mode_ops)) }
                    SegmentedButton(
                        selected = mode == MatrixMode.LINEAR,
                        onClick = { mode = MatrixMode.LINEAR; clearOutput() },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text(stringResource(R.string.mat_mode_slae)) }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { n ->
                        FilterChip(
                            selected = size == n,
                            onClick = { size = n; clearOutput() },
                            label = { Text("${n}×$n") },
                        )
                    }
                }
            }

            item {
                ToolCard(title = stringResource(R.string.mat_matrix_a)) {
                    MatrixEditor(gridA, size) { r, c, value ->
                        gridA = gridA.mapIndexed { ri, row ->
                            if (ri == r) row.mapIndexed { ci, cell -> if (ci == c) value else cell } else row
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { gridA = defaultGrid(4, identity = true) }) {
                            Text("I")
                        }
                        OutlinedButton(onClick = { gridA = List(4) { List(4) { "0" } } }) {
                            Text(stringResource(R.string.action_clear))
                        }
                        if (mode == MatrixMode.OPS) {
                            OutlinedButton(onClick = { val tmp = gridA; gridA = gridB; gridB = tmp }) {
                                Text("A ⇄ B")
                            }
                        }
                    }
                }
            }

            if (mode == MatrixMode.OPS) {
                item {
                    ToolCard(title = stringResource(R.string.mat_matrix_b)) {
                        MatrixEditor(gridB, size) { r, c, value ->
                            gridB = gridB.mapIndexed { ri, row ->
                                if (ri == r) row.mapIndexed { ci, cell -> if (ci == c) value else cell } else row
                            }
                        }
                        NumberInputField(
                            value = scalarText,
                            onValueChange = { scalarText = it },
                            label = stringResource(R.string.mat_scalar_k),
                        )
                    }
                }

                item {
                    ToolCard(title = stringResource(R.string.mat_operations)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val ops = listOf(
                                "A + B" to { clearOutput(); resultTitle = "A + B"; matrixResult = MatricesMath.add(parseMatrix(gridA), parseMatrix(gridB)) },
                                "A − B" to { clearOutput(); resultTitle = "A − B"; matrixResult = MatricesMath.subtract(parseMatrix(gridA), parseMatrix(gridB)) },
                                "A × B" to { clearOutput(); resultTitle = "A × B"; matrixResult = MatricesMath.multiply(parseMatrix(gridA), parseMatrix(gridB)) },
                                "det(A)" to { clearOutput(); resultTitle = "det(A)"; scalarResult = fmt(MatricesMath.determinant(parseMatrix(gridA))) },
                                "A⁻¹" to {
                                    clearOutput()
                                    resultTitle = "A⁻¹"
                                    val inv = MatricesMath.inverse(parseMatrix(gridA))
                                    if (inv != null) matrixResult = inv else errorMsg = singularErr
                                },
                                "Aᵀ" to { clearOutput(); resultTitle = "Aᵀ"; matrixResult = MatricesMath.transpose(parseMatrix(gridA)) },
                                "rank(A)" to { clearOutput(); resultTitle = "rank(A)"; scalarResult = MatricesMath.rank(parseMatrix(gridA)).toString() },
                                "tr(A)" to { clearOutput(); resultTitle = "tr(A)"; scalarResult = fmt(MatricesMath.trace(parseMatrix(gridA))) },
                                "k × A" to {
                                    clearOutput()
                                    resultTitle = "k × A"
                                    val k = MathEngine.parseUserNumber(scalarText) ?: 1.0
                                    matrixResult = MatricesMath.scale(parseMatrix(gridA), k)
                                },
                            )
                            ops.forEach { (label, action) ->
                                FilterChip(selected = false, onClick = action, label = { Text(label) })
                            }
                        }
                    }
                }
            } else {
                item {
                    ToolCard(title = stringResource(R.string.mat_vector_b)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (r in 0 until size) {
                                OutlinedTextField(
                                    value = vectorB[r],
                                    onValueChange = { v ->
                                        vectorB = vectorB.mapIndexed { i, old -> if (i == r) v else old }
                                    },
                                    label = { Text("b${r + 1}") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Button(
                            onClick = {
                                clearOutput()
                                resultTitle = "A · x = b"
                                when (val res = MatricesMath.solveLinearSystem(parseMatrix(gridA), parseVector())) {
                                    is LinearSystemResult.Unique -> {
                                        vectorResult = res.solution.mapIndexed { i, v -> "x${i + 1} = ${fmt(v)}" }
                                    }
                                    LinearSystemResult.NoSolution -> errorMsg = noSolErr
                                    LinearSystemResult.InfiniteSolutions -> errorMsg = infSolErr
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.mat_solve))
                        }
                    }
                }
            }

            if (scalarResult != null || errorMsg != null) {
                item {
                    HeroResultCard(
                        label = resultTitle,
                        value = scalarResult ?: errorMsg.orEmpty(),
                    )
                }
            }

            vectorResult?.let { rows ->
                item {
                    HeroResultCard(label = resultTitle, value = rows.firstOrNull().orEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rows.drop(1).forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            matrixResult?.let { mat ->
                item {
                    ToolCard(title = resultTitle) {
                        Column(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            mat.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { v ->
                                        Text(
                                            text = fmt(v),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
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
}

@Composable
private fun MatrixEditor(
    grid: List<List<String>>,
    size: Int,
    onEdit: (Int, Int, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (r in 0 until size) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0 until size) {
                    OutlinedTextField(
                        value = grid[r][c],
                        onValueChange = { onEdit(r, c, it) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun defaultGrid(n: Int, identity: Boolean): List<List<String>> =
    List(n) { r ->
        List(n) { c ->
            if (identity) {
                if (r == c) "1" else "0"
            } else {
                when {
                    r == c -> (r + 2).toString()
                    (r + c) % 2 == 1 -> "1"
                    else -> "0"
                }
            }
        }
    }
