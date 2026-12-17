package com.shlok.salesbook.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shlok.salesbook.data.PaymentMode
import com.shlok.salesbook.data.SaleEntry
import com.shlok.salesbook.ui.theme.CashColor
import com.shlok.salesbook.ui.theme.OnlineColor
import com.shlok.salesbook.util.qty
import com.shlok.salesbook.voice.VoiceParser
import kotlinx.coroutines.launch

/** What the form starts with: an existing line to edit, or values heard by voice. */
data class EntryDraft(
    val existing: SaleEntry? = null,
    val itemName: String = existing?.itemName ?: "",
    val quantity: String = existing?.quantity?.let { qty(it) } ?: "1",
    val amount: String = existing?.amount?.let { qty(it) } ?: "",
    val payment: PaymentMode = existing?.payment ?: PaymentMode.CASH,
    val heard: String? = null,
) {
    companion object {
        fun fromVoice(text: String, parsed: VoiceParser.Result) = EntryDraft(
            itemName = parsed.itemName,
            quantity = parsed.quantity?.let { qty(it) } ?: "1",
            amount = parsed.amount?.let { qty(it) } ?: "",
            payment = parsed.payment ?: PaymentMode.CASH,
            heard = text,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntrySheet(
    draft: EntryDraft,
    knownItems: List<String>,
    suggestUnitPrice: suspend (String) -> Double?,
    onListen: () -> Unit,
    onSave: (SaleEntry) -> Unit,
    onDelete: (SaleEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var item by remember(draft) { mutableStateOf(draft.itemName) }
    var quantity by remember(draft) { mutableStateOf(draft.quantity) }
    var amount by remember(draft) { mutableStateOf(draft.amount) }
    var payment by remember(draft) { mutableStateOf(draft.payment) }
    var amountTouched by remember(draft) { mutableStateOf(draft.amount.isNotBlank()) }
    var showErrors by remember(draft) { mutableStateOf(false) }

    val q = quantity.toDoubleOrNull()
    val a = amount.toDoubleOrNull()
    val itemOk = item.isNotBlank()
    val qtyOk = q != null && q > 0
    val amountOk = a != null && a >= 0

    // Fill the amount from the last price of this item, until she types her own.
    LaunchedEffect(item, quantity) {
        if (!amountTouched && itemOk && qtyOk) {
            suggestUnitPrice(item)?.let { unit -> amount = qty(unit * q!!) }
        }
    }

    fun close(after: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion { after(); onDismiss() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (draft.existing == null) "New sale" else "Edit sale",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(onClick = onListen, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.Mic, contentDescription = "Speak again")
                }
            }
            if (draft.heard != null) {
                Text(
                    "Heard: “${draft.heard}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = item,
                onValueChange = { item = it },
                label = { Text("Item name") },
                singleLine = true,
                isError = showErrors && !itemOk,
                supportingText = { if (showErrors && !itemOk) Text("Enter the item") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            val matches = remember(item, knownItems) {
                val t = item.trim()
                knownItems.filter { t.isEmpty() || (it.contains(t, ignoreCase = true) && !it.equals(t, true)) }.take(8)
            }
            if (matches.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    matches.forEach { name ->
                        SuggestionChip(onClick = { item = name }, label = { Text(name) })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Quantity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FilledTonalIconButton(onClick = {
                    val cur = quantity.toDoubleOrNull() ?: 1.0
                    if (cur > 1) quantity = qty(cur - 1)
                }) { Icon(Icons.Outlined.Remove, contentDescription = "Less") }
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { v -> quantity = v.filter { it.isDigit() || it == '.' } },
                    singleLine = true,
                    isError = showErrors && !qtyOk,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.width(96.dp).padding(horizontal = 8.dp),
                )
                FilledTonalIconButton(onClick = {
                    quantity = qty((quantity.toDoubleOrNull() ?: 0.0) + 1)
                }) { Icon(Icons.Outlined.Add, contentDescription = "More") }
            }
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = amount,
                onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' }; amountTouched = true },
                label = { Text("Total amount for this item") },
                prefix = { Text("₹ ") },
                singleLine = true,
                isError = showErrors && !amountOk,
                supportingText = { if (showErrors && !amountOk) Text("Enter the amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                textStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))

            Text("Payment", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                PaymentMode.entries.forEachIndexed { i, mode ->
                    val color = if (mode == PaymentMode.CASH) CashColor else OnlineColor
                    SegmentedButton(
                        selected = payment == mode,
                        onClick = { payment = mode },
                        shape = SegmentedButtonDefaults.itemShape(i, PaymentMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = color.copy(alpha = 0.15f),
                            activeContentColor = color,
                        ),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text(if (mode == PaymentMode.CASH) "Cash" else "Online / UPI")
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (itemOk && qtyOk && amountOk) {
                        val base = draft.existing ?: SaleEntry(date = "", itemName = "", quantity = 1.0, amount = 0.0, payment = payment)
                        val entry = base.copy(itemName = item.trim(), quantity = q!!, amount = a!!, payment = payment)
                        close { onSave(entry) }
                    } else showErrors = true
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(if (draft.existing == null) "Add to sheet" else "Save changes") }

            if (draft.existing != null) {
                TextButton(
                    onClick = { close { onDelete(draft.existing) } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(6.dp))
                    Text("Delete this sale", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
