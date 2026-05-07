package com.lendtrack.app

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(accounts: List<Account>, onAddAccount: () -> Unit, onOpenAccount: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var active by rememberSaveable { mutableStateOf(true) }
    val filtered = accounts.filter { (if (active) it.status == AccountStatus.Active else it.status == AccountStatus.Inactive) && it.name.contains(query, true) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Accounts") },
            navigationIcon = { IconButton(onClick = onAddAccount) { Icon(Icons.Default.Add, contentDescription = "Create account") } },
            actions = { Icon(Icons.Default.Search, contentDescription = null) }
        )
        OutlinedTextField(query, { query = it }, label = { Text("Search account") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = active, onClick = { active = true }, label = { Text("Active") })
            FilterChip(selected = !active, onClick = { active = false }, label = { Text("Inactive") })
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (filtered.isEmpty()) item { EmptyState("No accounts found.") }
            items(filtered) { account -> AccountRow(account) { onOpenAccount(account.id) } }
        }
    }
}

@Composable
private fun AccountRow(account: Account, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFE6EBFF)), contentAlignment = Alignment.Center) {
                    Text(account.name.take(1))
                }
                Spacer(Modifier.width(10.dp))
                Column { Text(account.name); Text(account.id, fontSize = 12.sp, color = Color.Gray) }
            }
            Text(account.status.name)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    account: Account,
    accountLoans: List<Loan>,
    onBack: () -> Unit,
    onCreateLoan: () -> Unit,
    onSave: (Account) -> Unit,
    onDelete: (Account) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(account.name) }
    var phone by rememberSaveable { mutableStateOf(account.phone) }
    var address by rememberSaveable { mutableStateOf(account.address) }
    var active by rememberSaveable { mutableStateOf(account.status == AccountStatus.Active) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar("Account Detail", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(account.name, fontSize = 20.sp)
                        Text("Account ID: ${account.id}", color = Color.Gray)
                        Text("Status: ${account.status.name}", color = if (account.status == AccountStatus.Active) Color(0xFF2EAD57) else Color.Gray)
                        Text("Loans: ${accountLoans.size}", color = Color.Gray)
                    }
                }
            }
            item { Text("Edit account information", color = Color.Gray) }
            item { OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(address, { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Button(onClick = onCreateLoan, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Loan For This Account")
                }
            }
            item { Text("Loans under this account", color = Color.Gray) }
            if (accountLoans.isEmpty()) {
                item { EmptyState("No loans for this account yet.") }
            } else {
                items(accountLoans) { loan ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(loan.id, color = Color.Gray, fontSize = 12.sp)
                            Text("Principal: PHP ${"%,.2f".format(loan.principal)}")
                            Text("Remaining: PHP ${"%,.2f".format(loan.remainingBalance)}")
                            Text("Due: ${loan.dueDate}")
                            Text("Status: ${loan.status.name}")
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Active")
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
            item {
                Button(onClick = {
                    onSave(account.copy(name = name, phone = phone, address = address, status = if (active) AccountStatus.Active else AccountStatus.Inactive))
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Save, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Save Changes")
                }
            }
            item {
                Button(onClick = { showDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Delete, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Delete Account")
                }
            }
        }
    }
    if (showDelete) ConfirmDialog("Delete account?", "This cannot be undone.", onConfirm = { onDelete(account); showDelete = false }, onDismiss = { showDelete = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAccountScreen(onBack: () -> Unit, onCreate: (Account) -> Unit) {
    val scrollState = rememberScrollState()
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Create Account", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onCreate(Account("AC-${(100..999).random()}", name.trim(), todayDate(), phone.trim(), address.trim(), AccountStatus.Active)) },
                enabled = name.isNotBlank() && phone.isNotBlank() && address.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create Account") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateLoanForAccountScreen(
    account: Account,
    onBack: () -> Unit,
    onCreate: (Loan) -> Unit
) {
    val scrollState = rememberScrollState()
    var principal by rememberSaveable { mutableStateOf("") }
    var interestRate by rememberSaveable { mutableStateOf("8.0") }
    var termMonths by rememberSaveable { mutableStateOf("2") }
    var dueDate by rememberSaveable { mutableStateOf(todayDate()) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar("Create Loan", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = account.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("Account") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = principal,
                onValueChange = { principal = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Principal Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = interestRate,
                onValueChange = { interestRate = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Interest Rate %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = termMonths,
                onValueChange = { termMonths = it.filter { c -> c.isDigit() } },
                label = { Text("Term (Months)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text("Due Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val p = principal.toDoubleOrNull() ?: 0.0
                    val r = interestRate.toDoubleOrNull() ?: 0.0
                    val t = termMonths.toIntOrNull() ?: 1
                    val expected = p * (1 + r / 100.0)
                    val status = if (isOverdue(dueDate)) LoanStatus.Due else LoanStatus.InProgress
                    onCreate(
                        Loan(
                            id = "LN-${(1000..9999).random()}",
                            accountId = account.id,
                            issuedDate = todayDate(),
                            dueDate = dueDate,
                            principal = p,
                            interestRate = r,
                            termMonths = t,
                            paidAmount = 0.0,
                            remainingBalance = expected,
                            status = status
                        )
                    )
                },
                enabled = (principal.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Loan")
            }
        }
    }
}
