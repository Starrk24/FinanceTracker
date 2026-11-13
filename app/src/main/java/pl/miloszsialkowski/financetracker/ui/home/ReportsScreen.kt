package pl.miloszsialkowski.financetracker.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.miloszsialkowski.financetracker.ui.navigation.AppBottomBar
import pl.miloszsialkowski.financetracker.ui.navigation.Routes
import pl.miloszsialkowski.financetracker.util.formatCents
import pl.miloszsialkowski.financetracker.util.formatMonth
import pl.miloszsialkowski.financetracker.util.formatMonthShort

private val incomeColor = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(viewModel: FinanceViewModel, onNavigate: (String) -> Unit) {
    val state by viewModel.reportState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Raporty") }) },
        bottomBar = { AppBottomBar(Routes.REPORTS, onNavigate) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = viewModel::previousMonth) { Text("‹") }
                    Text(formatMonth(state.month), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = viewModel::nextMonth) { Text("›") }
                }
            }

            item { MonthSummary(state) }

            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Wydatki według kategorii", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        if (state.slices.isEmpty()) {
                            Text("Brak wydatków w tym miesiącu")
                        } else {
                            DonutChart(
                                slices = state.slices,
                                modifier = Modifier.fillMaxWidth().height(200.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Legend(state.slices)
                        }
                    }
                }
            }

            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Ostatnie 6 miesięcy", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            LegendDot(incomeColor, "Przychody")
                            LegendDot(MaterialTheme.colorScheme.error, "Wydatki")
                        }
                        Spacer(Modifier.height(12.dp))
                        TrendChart(state.trend)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthSummary(state: ReportUiState) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Bilans miesiąca", style = MaterialTheme.typography.labelMedium)
            Text(formatCents(state.balanceCents), style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Przychody: ${formatCents(state.incomeCents)}")
                Text("Wydatki: ${formatCents(state.expenseCents)}")
            }
        }
    }
}

@Composable
private fun DonutChart(slices: List<CategorySlice>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.amountCents }.toFloat()

    Canvas(modifier = modifier) {
        val strokeWidth = 36.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        var startAngle = -90f

        slices.forEach { slice ->
            val sweep = slice.amountCents / total * 360f
            drawArc(
                color = parseColor(slice.colorHex),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun Legend(slices: List<CategorySlice>) {
    val total = slices.sumOf { it.amountCents }.toFloat()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        slices.forEach { slice ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(parseColor(slice.colorHex)))
                Spacer(Modifier.width(8.dp))
                Text(slice.name, Modifier.weight(1f))
                Text("${formatCents(slice.amountCents)} (${(slice.amountCents / total * 100).toInt()}%)")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TrendChart(trend: List<MonthTotal>) {
    val maxValue = (trend.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) } ?: 0L)
        .coerceAtLeast(1L).toFloat()
    val expenseColor = MaterialTheme.colorScheme.error

    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val groupWidth = size.width / trend.size
        val barWidth = groupWidth * 0.28f
        val gap = groupWidth * 0.04f

        trend.forEachIndexed { index, month ->
            val x = index * groupWidth + groupWidth * 0.2f
            val incomeHeight = size.height * (month.incomeCents / maxValue)
            val expenseHeight = size.height * (month.expenseCents / maxValue)

            drawRect(
                color = incomeColor,
                topLeft = Offset(x, size.height - incomeHeight),
                size = Size(barWidth, incomeHeight)
            )
            drawRect(
                color = expenseColor,
                topLeft = Offset(x + barWidth + gap, size.height - expenseHeight),
                size = Size(barWidth, expenseHeight)
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth()) {
        trend.forEach { month ->
            Text(
                text = formatMonthShort(month.month),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}