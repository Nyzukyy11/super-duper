package com.lendtrack.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(loans: List<Loan>, accounts: List<Account>, onAddPayment: () -> Unit, onOpenLoan: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(LoanStatus.InProgress) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf("Due Date") }
    var showSort by rememberSaveable { mutableStateOf(false) }

    val filtered = loans.filter { it.status == filter }
        .filter {
            val accName = accounts.firstOrNull { a -> a.id == it.accountId }?.name.orEmpty()
            accName.contains(query, true) || it.id.contains(query, true)
        }
        .let {
            when (sort) {
                "Amount Desc" -> it.sortedByDescending { l -> l.principal }
                "Amount Asc" -> it.sortedBy { l -> l.principal }
                else -> it.sortedBy { l -> l.dueDate }
            }
        }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Loans") },
            actions = {
                IconButton(onClick = { showSort = true }) { Icon(Icons.Default.FilterAlt, contentDescription = "Sort and filter") }
                IconButton(onClick = onAddPayment) { Icon(Icons.Default.Payments, contentDescription = "Add payment") }
            }
        )
        DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
            listOf("Due Date", "Amount Asc", "Amount Desc").forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = { sort = it; showSort = false })
            }
        }
        OutlinedTextField(query, { query = it }, label = { Text("Search borrower/loan") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filter == LoanStatus.InProgress, onClick = { filter = LoanStatus.InProgress }, label = { Text("In Progress") })
            FilterChip(selected = filter == LoanStatus.Paid, onClick = { filter = LoanStatus.Paid }, label = { Text("Paid") })
            FilterChip(selected = filter == LoanStatus.Due, onClick = { filter = LoanStatus.Due }, label = { Text("Due") })
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filtered.isEmpty()) item { EmptyState("No loans match your filters.") }
            items(filtered) { loan ->
                androidx.compose.foundation.layout.Box(Modifier.clickable { onOpenLoan(loan.id) }) {
                    LoanCard(loan = loan, accountName = accounts.firstOrNull { it.id == loan.accountId }?.name ?: loan.accountId)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanDetailScreen(
    loan: Loan,
    accounts: List<Account>,
    onBack: () -> Unit,
    onSave: (Loan) -> Unit,
    onDelete: (Loan) -> Unit
) {
    var principal by rememberSaveable { mutableStateOf(loan.principal.toString()) }
    var rate by rememberSaveable { mutableStateOf(loan.interestRate.toString()) }
    var term by rememberSaveable { mutableStateOf(loan.termMonths.toString()) }
    var due by rememberSaveable { mutableStateOf(loan.dueDate) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar("Loan Detail", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Loan ID: ${loan.id}") }
            item { Text("Borrower: ${accounts.firstOrNull { it.id == loan.accountId }?.name ?: loan.accountId}") }
            item { OutlinedTextField(principal, { principal = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Principal") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(rate, { rate = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Interest Rate %") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(term, { term = it.filter { c -> c.isDigit() } }, label = { Text("Term Months") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(due, { due = it }, label = { Text("Due Date YYYY-MM-DD") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Button(onClick = {
                    val newPrincipal = principal.toDoubleOrNull() ?: loan.principal
                    val newRate = rate.toDoubleOrNull() ?: loan.interestRate
                    val newTerm = term.toIntOrNull() ?: loan.termMonths
                    val expected = newPrincipal * (1 + newRate / 100.0)
                    val remaining = maxOf(0.0, expected - loan.paidAmount)
                    val status = when {
                        remaining <= 0.0 -> LoanStatus.Paid
                        isOverdue(due) -> LoanStatus.Due
                        else -> LoanStatus.InProgress
                    }
                    onSave(loan.copy(principal = newPrincipal, interestRate = newRate, termMonths = newTerm, dueDate = due, remainingBalance = remaining, status = status))
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Changes")
                }
            }
            item {
                Button(onClick = { showDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Loan")
                }
            }
        }
    }
    if (showDelete) ConfirmDialog("Delete loan?", "This removes the loan record.", onConfirm = { onDelete(loan); showDelete = false }, onDismiss = { showDelete = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentEntryScreen(
    accounts: List<Account>,
    loans: List<Loan>,
    onBack: () -> Unit,
    onSubmit: (loanId: String, accountId: String, amount: Double, note: String) -> Unit
) {
    val scrollState = rememberScrollState()
    var accountId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var loanId by rememberSaveable { mutableStateOf(loans.firstOrNull()?.id.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("Payment collection") }
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Payment Entry", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(accountId, { accountId = it }, label = { Text("Account ID") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(loanId, { loanId = it }, label = { Text("Loan ID") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onSubmit(loanId, accountId, amount.toDoubleOrNull() ?: 0.0, note) },
                enabled = loanId.isNotBlank() && accountId.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Submit Payment") }
        }
    }
}
