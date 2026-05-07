package com.lendtrack.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun LendTrackApp() {
    val context = LocalContext.current
    val db = remember { LocalDatabase(context) }
    var loggedIn by rememberSaveable { mutableStateOf(false) }
    var loading by rememberSaveable { mutableStateOf(true) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val accounts = remember { mutableStateListOf<Account>() }
    val loans = remember { mutableStateListOf<Loan>() }
    val txns = remember { mutableStateListOf<TransactionEntry>() }

    if (loading) {
        LaunchedLoad(db, accounts, loans, txns, onError = { error = it }, onDone = { loading = false })
    }

    when {
        loading -> {
            EmptyFullscreen("Loading data...")
            return
        }
        error != null -> {
            EmptyFullscreen("Error: $error")
            return
        }
        !loggedIn -> {
            LoginScreen { email, password ->
                val ok = email.isNotBlank() && password.isNotBlank()
                if (ok) {
                    loggedIn = true
                    txns.add(0, db.addTransaction("AUTH", null, null, 0.0, "Login success for $email", email, "LOGIN"))
                }
                ok
            }
        }
        else -> {
            MainNavScaffold(accounts, loans, txns, db) {
                db.addTransaction("AUTH", null, null, 0.0, "User logged out", "admin", "LOGOUT")
                loggedIn = false
            }
        }
    }
}

@Composable
private fun LaunchedLoad(
    db: LocalDatabase,
    accounts: MutableList<Account>,
    loans: MutableList<Loan>,
    txns: MutableList<TransactionEntry>,
    onError: (String) -> Unit,
    onDone: () -> Unit
) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        try {
            db.seedIfEmpty(defaultAccounts(), defaultLoans())
            accounts.clear(); accounts.addAll(db.loadAccounts())
            loans.clear(); loans.addAll(db.loadLoans())
            txns.clear(); txns.addAll(db.loadTransactions())
            onDone()
        } catch (e: Exception) {
            onError(e.message ?: "Unknown error")
            onDone()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavScaffold(
    accounts: MutableList<Account>,
    loans: MutableList<Loan>,
    txns: MutableList<TransactionEntry>,
    db: LocalDatabase,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun refreshAll() {
        accounts.clear(); accounts.addAll(db.loadAccounts())
        loans.clear(); loans.addAll(db.loadLoans())
        txns.clear(); txns.addAll(db.loadTransactions())
    }

    val bottomItems = listOf(
        BottomItem(RouteDashboard, "Dashboard", Icons.Default.Dashboard),
        BottomItem(RouteLoans, "Loans", Icons.Default.AccountBalanceWallet),
        BottomItem(RouteAccounts, "Accounts", Icons.Default.Group),
        BottomItem(RouteAdmin, "Admin", Icons.Default.AdminPanelSettings)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            NavigationBar {
                bottomItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { androidx.compose.material3.Text(item.label) }
                    )
                }
            }
        }
    ) { pv ->
        NavHost(navController, startDestination = RouteDashboard, modifier = Modifier.padding(pv)) {
            composable(RouteDashboard) { DashboardScreen(loans, txns) { navController.navigate(RouteReports) } }
            composable(RouteLoans) { LoansScreen(loans, accounts, { navController.navigate(RoutePayment) }) { navController.navigate("$RouteLoanDetail/$it") } }
            composable(RouteAccounts) { AccountsScreen(accounts, { navController.navigate(RouteCreateAccount) }) { navController.navigate("$RouteAccountDetail/$it") } }
            composable(RouteAdmin) { AdminScreen({ navController.navigate(it) }, onLogout) }
            composable(RouteCreateAccount) {
                CreateAccountScreen(onBack = { navController.popBackStack() }) {
                    db.upsertAccount(it)
                    db.addTransaction("ACCOUNT", null, it.id, 0.0, "Created account ${it.name}", "admin", "CREATE_ACCOUNT")
                    refreshAll()
                    scope.launch { snackbarHostState.showSnackbar("Account created") }
                    navController.popBackStack()
                }
            }
            composable("$RouteAccountDetail/{accountId}") { bse ->
                val id = bse.arguments?.getString("accountId")
                val account = accounts.firstOrNull { it.id == id }
                if (account == null) EmptyState("Account not found") else {
                    AccountDetailScreen(
                        account = account,
                        accountLoans = loans.filter { it.accountId == account.id },
                        onBack = { navController.popBackStack() },
                        onCreateLoan = { navController.navigate("$RouteCreateLoan/${account.id}") },
                        onSave = {
                        db.upsertAccount(it)
                        db.addTransaction("ACCOUNT", null, it.id, 0.0, "Updated account ${it.id}", "admin", "UPDATE_ACCOUNT")
                        refreshAll(); scope.launch { snackbarHostState.showSnackbar("Account updated") }
                    }, onDelete = {
                        db.deleteAccount(it.id)
                        db.addTransaction("ACCOUNT", null, it.id, 0.0, "Deleted account ${it.id}", "admin", "DELETE_ACCOUNT")
                        refreshAll(); navController.popBackStack()
                    })
                }
            }
            composable("$RouteCreateLoan/{accountId}") { bse ->
                val accountId = bse.arguments?.getString("accountId")
                val account = accounts.firstOrNull { it.id == accountId }
                if (account == null) {
                    EmptyState("Account not found")
                } else {
                    CreateLoanForAccountScreen(
                        account = account,
                        onBack = { navController.popBackStack() },
                        onCreate = { loan ->
                            db.upsertLoan(loan)
                            db.addTransaction("LOAN", loan.id, loan.accountId, loan.principal, "Created loan ${loan.id}", "admin", "CREATE_LOAN")
                            refreshAll()
                            scope.launch { snackbarHostState.showSnackbar("Loan created for ${account.name}") }
                            navController.popBackStack()
                        }
                    )
                }
            }
            composable(RoutePayment) {
                PaymentEntryScreen(accounts, loans, { navController.popBackStack() }) { loanId, accountId, amount, note ->
                    val loan = loans.firstOrNull { it.id == loanId } ?: return@PaymentEntryScreen
                    val paid = loan.paidAmount + amount
                    val remaining = (loan.principal * (1 + loan.interestRate / 100.0)) - paid
                    val status = when {
                        remaining <= 0.0 -> LoanStatus.Paid
                        isOverdue(loan.dueDate) -> LoanStatus.Due
                        else -> LoanStatus.InProgress
                    }
                    db.upsertLoan(loan.copy(paidAmount = paid, remainingBalance = maxOf(0.0, remaining), status = status))
                    db.addTransaction("PAYMENT", loanId, accountId, amount, note, "admin", "PAYMENT_ENTRY")
                    refreshAll()
                    scope.launch { snackbarHostState.showSnackbar("Payment recorded") }
                    navController.popBackStack()
                }
            }
            composable("$RouteLoanDetail/{loanId}") { bse ->
                val id = bse.arguments?.getString("loanId")
                val loan = loans.firstOrNull { it.id == id }
                if (loan == null) EmptyState("Loan not found") else {
                    LoanDetailScreen(loan, accounts, { navController.popBackStack() }, onSave = {
                        db.upsertLoan(it)
                        db.addTransaction("LOAN", it.id, it.accountId, 0.0, "Updated loan ${it.id}", "admin", "UPDATE_LOAN")
                        refreshAll(); scope.launch { snackbarHostState.showSnackbar("Loan updated") }
                    }, onDelete = {
                        db.deleteLoan(it.id)
                        db.addTransaction("LOAN", it.id, it.accountId, 0.0, "Deleted loan ${it.id}", "admin", "DELETE_LOAN")
                        refreshAll(); navController.popBackStack()
                    })
                }
            }
            composable(RouteReports) { ReportsScreen(loans) { navController.popBackStack() } }
            composable(RouteLedger) { LedgerScreen(txns, { navController.popBackStack() }) { id, reason -> db.reverseTransaction(id, reason, "admin"); refreshAll() } }
            composable(RouteSync) { SyncScreen(db.pendingSyncCount()) { navController.popBackStack() } }
            composable(RouteBackup) {
                BackupScreen(
                    onBack = { navController.popBackStack() },
                    onExportCsv = {
                        val file = File(context.externalCacheDir ?: context.cacheDir, "lendtrack_transactions.csv")
                        db.exportCsv(file).absolutePath
                    },
                    onBackup = {
                        val file = File(context.filesDir, "lendtrack_backup.json")
                        db.backupToJson(file).absolutePath
                    },
                    onRestore = {
                        val file = File(context.filesDir, "lendtrack_backup.json")
                        if (file.exists()) {
                            db.restoreFromJson(file)
                            refreshAll()
                            file.absolutePath
                        } else null
                    },
                    snackbarHostState = snackbarHostState
                )
            }
            composable(RouteSettings) { SettingsScreen({ navController.popBackStack() }) { navController.navigate(RouteBackup) } }
        }
    }
}
