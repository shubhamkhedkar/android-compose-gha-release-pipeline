package dev.shubhamkhedkar.rentwise.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.shubhamkhedkar.rentwise.QuoteUiState
import dev.shubhamkhedkar.rentwise.QuoteViewModel
import dev.shubhamkhedkar.rentwise.R
import dev.shubhamkhedkar.rentwise.core.Quote
import dev.shubhamkhedkar.rentwise.core.RejectionReason
import dev.shubhamkhedkar.rentwise.ui.theme.RentwiseTheme

@Composable
fun QuoteScreen(viewModel: QuoteViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    QuoteContent(
        state = state,
        onSelect = viewModel::selectItem,
        onDays = viewModel::changeDays,
        onQuantity = viewModel::changeQuantity,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteContent(
    state: QuoteUiState,
    onSelect: (String) -> Unit,
    onDays: (Int) -> Unit,
    onQuantity: (Int) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.title_quote)) }) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.label_item), style = MaterialTheme.typography.titleMedium)
            Column(Modifier.selectableGroup()) {
                state.catalog.forEach { item ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = item == state.selected,
                                    onClick = { onSelect(item.sku) },
                                    role = Role.RadioButton,
                                ).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = item == state.selected, onClick = null)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(item.name)
                            Text(
                                stringResource(R.string.per_day, item.dailyRate.formatInr(), item.deposit.formatInr()),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            Stepper(stringResource(R.string.label_days), state.days, onDays)
            Stepper(stringResource(R.string.label_quantity), state.quantity, onQuantity)
            state.quote?.let { QuoteBreakdown(it) }
            state.error?.let { Text(errorText(it), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        val decrease = stringResource(R.string.action_decrease, label)
        val increase = stringResource(R.string.action_increase, label)
        OutlinedButton(
            onClick = { onChange(-1) },
            modifier = Modifier.semantics { contentDescription = decrease },
        ) { Text("−") }
        Text(value.toString(), modifier = Modifier.padding(horizontal = 16.dp), fontWeight = FontWeight.Bold)
        OutlinedButton(
            onClick = { onChange(1) },
            modifier = Modifier.semantics { contentDescription = increase },
        ) { Text("+") }
    }
}

@Composable
private fun QuoteBreakdown(quote: Quote) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Line(stringResource(R.string.row_rental), quote.rentalCharge.formatInr())
            Line(stringResource(R.string.row_discount), "-" + quote.discount.formatInr())
            Line(stringResource(R.string.row_tax), quote.tax.formatInr())
            Line(stringResource(R.string.row_deposit), quote.deposit.formatInr())
            HorizontalDivider()
            Line(stringResource(R.string.row_payable), quote.payableNow.formatInr(), bold = true)
        }
    }
}

@Composable
private fun Line(
    label: String,
    value: String,
    bold: Boolean = false,
) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    Row {
        Text(label, fontWeight = weight)
        Spacer(Modifier.weight(1f))
        Text(value, fontWeight = weight)
    }
}

@Composable
private fun errorText(reason: RejectionReason): String =
    when (reason) {
        RejectionReason.INVALID_DAYS, RejectionReason.TOO_MANY_DAYS -> stringResource(R.string.error_days)
        RejectionReason.INVALID_QUANTITY -> stringResource(R.string.error_quantity)
        RejectionReason.RETURN_BEFORE_PICKUP -> stringResource(R.string.error_dates)
    }

@Preview(showBackground = true)
@Composable
private fun QuotePreview() {
    RentwiseTheme(darkTheme = false) {
        val viewModel = remember { QuoteViewModel() }
        val state by viewModel.state.collectAsState()
        QuoteContent(state = state, onSelect = {}, onDays = {}, onQuantity = {})
    }
}
