package com.lendtrack.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(onOpenRoute: (String) -> Unit, onLogout: () -> Unit) {
    val actions = listOf(
        AdminAction("Ledger", "Immutable transaction audit trail", RouteLedger, Icons.Default.Security),
        AdminAction("Reports", "Portfolio and collection analytics", RouteReports, Icons.Default.Analytics),
        AdminAction("Sync Center", "Offline-first sync status", RouteSync, Icons.Default.Sync),
        AdminAction("Settings", "Backup/Restore and app controls", RouteSettings, Icons.Default.Settings)
    )
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Admin") })
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(actions) { action ->
                Card(Modifier.fillMaxWidth().clickable { onOpenRoute(action.route) }) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(action.icon, contentDescription = action.title)
                        Spacer(Modifier.width(10.dp))
                        Column { Text(action.title, fontWeight = FontWeight.Bold); Text(action.subtitle, color = Color.Gray) }
                    }
                }
            }
            item {
                Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log out")
                    Spacer(Modifier.width(8.dp))
                    Text("Log Out")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(loans: List<Loan>, onBack: () -> Unit) {
    val totalExpected = loans.sumOf { it.principal * (1 + it.interestRate / 100.0) }
    val totalRemaining = loans.sumOf { it.remainingBalance }
    val paidLoans = loans.count { it.status == LoanStatus.Paid }
    val overdue = loans.count { it.status == LoanStatus.Due }
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Reports", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { StatCard("Total Expected", "PHP ${"%,.2f".format(totalExpected)}") }
            item { StatCard("Total Remaining", "PHP ${"%,.2f".format(totalRemaining)}") }
            item { StatCard("Paid Loans", paidLoans.toString()) }
            item { StatCard("Overdue Loans", overdue.toString()) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(txns: List<TransactionEntry>, onBack: () -> Unit, onReverse: (String, String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    var min by rememberSaveable { mutableStateOf("") }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var reverseTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var reason by rememberSaveable { mutableStateOf("") }

    val filtered = txns.filter {
        (typeFilter == "ALL" || it.actionType == typeFilter) &&
            it.note.contains(query, true) &&
            it.amount >= (min.toDoubleOrNull() ?: 0.0) &&
            withinDateRange(it.createdAt.take(10), from, to)
    }

    Column(Modifier.fillMaxSize()) {
        AppTopBar("Ledger", onBack)
        OutlinedTextField(query, { query = it }, label = { Text("Search note") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL", "PAYMENT_ENTRY", "CREATE_ACCOUNT", "UPDATE_ACCOUNT", "UPDATE_LOAN", "DELETE_LOAN", "REVERSAL").forEach {
                FilterChip(selected = typeFilter == it, onClick = { typeFilter = it }, label = { Text(it) })
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(min, { min = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Min Amount") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(from, { from = it }, label = { Text("From YYYY-MM-DD") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(to, { to = it }, label = { Text("To YYYY-MM-DD") }, modifier = Modifier.fillMaxWidth())
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filtered.isEmpty()) item { EmptyState("No transactions match your filters.") }
            items(filtered) { txn ->
                Card {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DetailRow("ID", txn.id)
                        DetailRow("Created", txn.createdAt)
                        DetailRow("Action", txn.actionType)
                        DetailRow("Amount", "PHP ${"%,.2f".format(txn.amount)}")
                        DetailRow("Note", txn.note)
                        DetailRow("Sync", txn.syncState)
                        DetailRow("Hash", txn.hash.take(16) + "...")
                        if (txn.reversalOf == null && txn.amount > 0) {
                            Button(onClick = { reverseTarget = txn.id }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Restore, contentDescription = "Reverse transaction")
                                Spacer(Modifier.width(8.dp))
                                Text("Reverse Transaction")
                            }
                        }
                    }
                }
            }
        }
    }

    if (reverseTarget != null) {
        AlertDialog(
            onDismissRequest = { reverseTarget = null },
            title = { Text("Reverse transaction") },
            text = {
                Column {
                    Text("A reversal entry will be appended for audit compliance.")
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { if (reason.isNotBlank()) { onReverse(reverseTarget!!, reason); reason = ""; reverseTarget = null } }) { Text("Confirm Reversal") } },
            dismissButton = { Button(onClick = { reverseTarget = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(pending: Int, onBack: () -> Unit) {
    val scrollState = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Sync Center", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Sync, contentDescription = "Offline first sync")
                        Spacer(Modifier.width(8.dp))
                        Text("Offline-first mode enabled", fontWeight = FontWeight.Bold)
                    }
                    Text("All writes are committed to local SQLite immediately.")
                    Text("Remote sync provider is not configured yet.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SyncProblem, contentDescription = "Pending sync")
                        Spacer(Modifier.width(6.dp))
                        Text("Pending remote sync entries: $pending")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenBackup: () -> Unit) {
    val scrollState = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Settings", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(Modifier.fillMaxWidth().clickable { onOpenBackup() }) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Save, contentDescription = "Backup and restore")
                    Spacer(Modifier.width(10.dp))
                    Column { Text("Backup & Restore", fontWeight = FontWeight.Bold); Text("Export CSV and backup JSON", color = Color.Gray) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Accessibility", fontWeight = FontWeight.Bold)
                    Text("Buttons and icons include descriptive labels. Keep text size at default or larger for readability.", color = Color.Gray)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    onExportCsv: () -> String,
    onBackup: () -> String,
    onRestore: () -> String?,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Backup & Export", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(onClick = {
                val p = onExportCsv()
                scope.launch { snackbarHostState.showSnackbar("CSV exported: $p") }
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Download, contentDescription = "Export CSV")
                Spacer(Modifier.width(8.dp))
                Text("Export Transactions CSV")
            }
            Button(onClick = {
                val p = onBackup()
                scope.launch { snackbarHostState.showSnackbar("Backup saved: $p") }
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Save, contentDescription = "Create backup")
                Spacer(Modifier.width(8.dp))
                Text("Backup to JSON")
            }
            Button(onClick = {
                val p = onRestore()
                scope.launch { snackbarHostState.showSnackbar(p?.let { "Restored from: $it" } ?: "No backup file found") }
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Restore, contentDescription = "Restore backup")
                Spacer(Modifier.width(8.dp))
                Text("Restore from JSON")
            }
        }
    }
}
