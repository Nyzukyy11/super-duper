package com.lendtrack.app

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun defaultAccounts(): List<Account> = listOf(
    Account("AC-021", "Kym", "2026-01-15", "+63 993 223 4432", "CMU Musuan, Maramag", AccountStatus.Active),
    Account("AC-022", "Prnce", "2026-01-16", "+63 905 221 1098", "Valencia City, Bukidnon", AccountStatus.Inactive),
    Account("AC-023", "Keje", "2026-01-17", "+63 917 111 2222", "Maramag, Bukidnon", AccountStatus.Active)
)

fun defaultLoans(): List<Loan> = listOf(
    Loan("LN-1001", "AC-021", "2026-01-23", "2026-03-23", 50_000.0, 8.0, 2, 15_000.0, 39_000.0, LoanStatus.InProgress),
    Loan("LN-1002", "AC-022", "2025-12-20", "2026-01-20", 30_000.0, 7.0, 1, 32_100.0, 0.0, LoanStatus.Paid),
    Loan("LN-1003", "AC-023", "2026-03-20", "2026-05-20", 30_000.0, 8.5, 2, 0.0, 32_550.0, LoanStatus.Due)
)

fun todayDate(): String = LocalDate.now().format(DateTimeFormatter.ISO_DATE)

fun parseDate(value: String): LocalDate? =
    try {
        LocalDate.parse(value.take(10), DateTimeFormatter.ISO_DATE)
    } catch (_: Exception) {
        null
    }

fun isOverdue(dueDate: String): Boolean {
    val due = parseDate(dueDate) ?: return false
    return due.isBefore(LocalDate.now())
}

fun overdueDays(dueDate: String): Long {
    val due = parseDate(dueDate) ?: return 0
    return if (due.isBefore(LocalDate.now())) ChronoUnit.DAYS.between(due, LocalDate.now()) else 0
}

fun withinDateRange(dateText: String, from: String, to: String): Boolean {
    val d = parseDate(dateText) ?: return true
    val fromD = parseDate(from)
    val toD = parseDate(to)
    val okFrom = fromD?.let { !d.isBefore(it) } ?: true
    val okTo = toD?.let { !d.isAfter(it) } ?: true
    return okFrom && okTo
}
