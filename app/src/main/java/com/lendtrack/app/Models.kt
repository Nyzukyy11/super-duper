package com.lendtrack.app

import androidx.compose.ui.graphics.vector.ImageVector

enum class LoanStatus { InProgress, Paid, Due }
enum class AccountStatus { Active, Inactive }

data class Loan(
    val id: String,
    val accountId: String,
    val issuedDate: String,
    val dueDate: String,
    val principal: Double,
    val interestRate: Double,
    val termMonths: Int,
    val paidAmount: Double,
    val remainingBalance: Double,
    val status: LoanStatus
)

data class Account(
    val id: String,
    val name: String,
    val created: String,
    val phone: String,
    val address: String,
    val status: AccountStatus
)

data class TransactionEntry(
    val id: String,
    val type: String,
    val loanId: String?,
    val accountId: String?,
    val amount: Double,
    val note: String,
    val createdAt: String,
    val createdBy: String,
    val actionType: String,
    val prevHash: String,
    val hash: String,
    val reversalOf: String?,
    val syncState: String
)

data class AdminAction(val title: String, val subtitle: String, val route: String, val icon: ImageVector)
data class BottomItem(val route: String, val label: String, val icon: ImageVector)

const val RouteDashboard = "dashboard"
const val RouteLoans = "loans"
const val RouteAccounts = "accounts"
const val RouteAdmin = "admin"
const val RouteCreateAccount = "create_account"
const val RouteCreateLoan = "create_loan"
const val RoutePayment = "payment"
const val RouteReports = "reports"
const val RouteSettings = "settings"
const val RouteLedger = "ledger"
const val RouteAccountDetail = "account"
const val RouteLoanDetail = "loan"
const val RouteSync = "sync"
const val RouteBackup = "backup"
