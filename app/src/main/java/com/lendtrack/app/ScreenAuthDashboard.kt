package com.lendtrack.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(onLogin: (String, String) -> Boolean) {
    val scrollState = rememberScrollState()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.ic_lendtrack_icon),
                contentDescription = "LendTrack logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
            )
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val ok = onLogin(email.trim(), password)
            if (!ok) error = "Invalid credentials"
        }, modifier = Modifier.fillMaxWidth()) { Text("Login") }
        if (error != null) Text(error!!, color = Color(0xFFD32F2F), modifier = Modifier.padding(top = 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(loans: List<Loan>, txns: List<TransactionEntry>, onOpenReports: () -> Unit) {
    val totalPrincipal = loans.sumOf { it.principal }
    val totalExpected = loans.sumOf { it.principal * (1 + it.interestRate / 100.0) }
    val totalCollected = txns.filter { it.type == "PAYMENT" }.sumOf { it.amount }
    val collectionRate = if (totalExpected <= 0) 0.0 else (totalCollected / totalExpected) * 100

    val overdueLoans = loans.filter { isOverdue(it.dueDate) && it.status != LoanStatus.Paid }
    val agingBuckets = overdueLoans.groupBy {
        val days = overdueDays(it.dueDate)
        when {
            days <= 30 -> "0-30 days"
            days <= 60 -> "31-60 days"
            else -> "61+ days"
        }
    }.mapValues { it.value.size }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Dashboard", fontWeight = FontWeight.SemiBold) },
            actions = { IconButton(onClick = onOpenReports) { Icon(Icons.Default.Analytics, contentDescription = "Open reports") } }
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F8FF))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Portfolio Analytics", fontWeight = FontWeight.Bold)
                        Text("Principal: PHP ${"%,.2f".format(totalPrincipal)}")
                        Text("Collected: PHP ${"%,.2f".format(totalCollected)}")
                        Text("Collection Rate: ${"%.2f".format(collectionRate)}%")
                        Text("Overdue Loans: ${overdueLoans.size}")
                        Text("Aging 0-30: ${agingBuckets["0-30 days"] ?: 0}")
                        Text("Aging 31-60: ${agingBuckets["31-60 days"] ?: 0}")
                        Text("Aging 61+: ${agingBuckets["61+ days"] ?: 0}")
                        MiniBarChart(values = listOf(3f, 5f, 4f, 7f, 6f, 8f, 5f))
                    }
                }
            }
            if (loans.isEmpty()) item { EmptyState("No loans found.") }
            items(loans.take(5)) { loan -> LoanCard(loan = loan, accountName = loan.accountId) }
        }
    }
}

@Composable
fun MiniBarChart(values: List<Float>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        values.forEach { value ->
            Canvas(Modifier.width(18.dp).height(70.dp)) {
                val h = size.height * (value / 10f)
                drawRoundRect(
                    color = Color(0xFF2E36C9),
                    topLeft = androidx.compose.ui.geometry.Offset(2f, size.height - h),
                    size = androidx.compose.ui.geometry.Size(size.width - 4f, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                )
            }
        }
    }
}

@Composable
fun LoanCard(loan: Loan, accountName: String) {
    val statusColor = when (loan.status) {
        LoanStatus.InProgress -> Color(0xFF5C6BC0)
        LoanStatus.Paid -> Color(0xFF2EAD57)
        LoanStatus.Due -> Color(0xFFD32F2F)
    }
    Card {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${loan.id} • $accountName", fontWeight = FontWeight.Bold)
            DetailRow("Principal", "PHP ${"%,.2f".format(loan.principal)}")
            DetailRow("Interest", "${loan.interestRate}%")
            DetailRow("Term", "${loan.termMonths} months")
            DetailRow("Paid", "PHP ${"%,.2f".format(loan.paidAmount)}")
            DetailRow("Remaining", "PHP ${"%,.2f".format(loan.remainingBalance)}")
            DetailRow("Due", loan.dueDate)
            DetailRow("Status", loan.status.name, valueColor = statusColor)
        }
    }
}
