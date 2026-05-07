package com.lendtrack.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class LocalDatabase(context: Context) : SQLiteOpenHelper(context, DbName, null, DbVersion) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE accounts(
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                created TEXT NOT NULL,
                phone TEXT NOT NULL,
                address TEXT NOT NULL,
                status TEXT NOT NULL,
                updatedAt TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE loans(
                id TEXT PRIMARY KEY,
                accountId TEXT NOT NULL,
                issuedDate TEXT NOT NULL,
                dueDate TEXT NOT NULL,
                principal REAL NOT NULL,
                interestRate REAL NOT NULL,
                termMonths INTEGER NOT NULL,
                paidAmount REAL NOT NULL,
                remainingBalance REAL NOT NULL,
                status TEXT NOT NULL,
                updatedAt TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE txns(
                id TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                loanId TEXT,
                accountId TEXT,
                amount REAL NOT NULL,
                note TEXT NOT NULL,
                createdAt TEXT NOT NULL,
                createdBy TEXT NOT NULL,
                actionType TEXT NOT NULL,
                prevHash TEXT NOT NULL,
                hash TEXT NOT NULL,
                reversalOf TEXT,
                syncState TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS txns")
        db.execSQL("DROP TABLE IF EXISTS loans")
        db.execSQL("DROP TABLE IF EXISTS accounts")
        onCreate(db)
    }

    fun seedIfEmpty(accounts: List<Account>, loans: List<Loan>) {
        if (loadAccounts().isEmpty()) accounts.forEach { upsertAccount(it) }
        if (loadLoans().isEmpty()) loans.forEach { upsertLoan(it) }
    }

    fun loadAccounts(): List<Account> {
        val cursor = readableDatabase.rawQuery(
            "SELECT id,name,created,phone,address,status FROM accounts ORDER BY name ASC",
            null
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        Account(
                            id = it.getString(0),
                            name = it.getString(1),
                            created = it.getString(2),
                            phone = it.getString(3),
                            address = it.getString(4),
                            status = AccountStatus.valueOf(it.getString(5))
                        )
                    )
                }
            }
        }
    }

    fun upsertAccount(account: Account) {
        writableDatabase.insertWithOnConflict(
            "accounts",
            null,
            ContentValues().apply {
                put("id", account.id)
                put("name", account.name)
                put("created", account.created)
                put("phone", account.phone)
                put("address", account.address)
                put("status", account.status.name)
                put("updatedAt", now())
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteAccount(accountId: String) {
        writableDatabase.delete("accounts", "id=?", arrayOf(accountId))
    }

    fun loadLoans(): List<Loan> {
        val cursor = readableDatabase.rawQuery(
            """
            SELECT id,accountId,issuedDate,dueDate,principal,interestRate,termMonths,paidAmount,remainingBalance,status
            FROM loans ORDER BY dueDate ASC
            """.trimIndent(),
            null
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        Loan(
                            id = it.getString(0),
                            accountId = it.getString(1),
                            issuedDate = it.getString(2),
                            dueDate = it.getString(3),
                            principal = it.getDouble(4),
                            interestRate = it.getDouble(5),
                            termMonths = it.getInt(6),
                            paidAmount = it.getDouble(7),
                            remainingBalance = it.getDouble(8),
                            status = LoanStatus.valueOf(it.getString(9))
                        )
                    )
                }
            }
        }
    }

    fun upsertLoan(loan: Loan) {
        writableDatabase.insertWithOnConflict(
            "loans",
            null,
            ContentValues().apply {
                put("id", loan.id)
                put("accountId", loan.accountId)
                put("issuedDate", loan.issuedDate)
                put("dueDate", loan.dueDate)
                put("principal", loan.principal)
                put("interestRate", loan.interestRate)
                put("termMonths", loan.termMonths)
                put("paidAmount", loan.paidAmount)
                put("remainingBalance", loan.remainingBalance)
                put("status", loan.status.name)
                put("updatedAt", now())
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteLoan(loanId: String) {
        writableDatabase.delete("loans", "id=?", arrayOf(loanId))
    }

    fun loadTransactions(): List<TransactionEntry> {
        val cursor = readableDatabase.rawQuery(
            """
            SELECT id,type,loanId,accountId,amount,note,createdAt,createdBy,actionType,prevHash,hash,reversalOf,syncState
            FROM txns ORDER BY createdAt DESC
            """.trimIndent(),
            null
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        TransactionEntry(
                            id = it.getString(0),
                            type = it.getString(1),
                            loanId = it.getString(2),
                            accountId = it.getString(3),
                            amount = it.getDouble(4),
                            note = it.getString(5),
                            createdAt = it.getString(6),
                            createdBy = it.getString(7),
                            actionType = it.getString(8),
                            prevHash = it.getString(9),
                            hash = it.getString(10),
                            reversalOf = it.getString(11),
                            syncState = it.getString(12)
                        )
                    )
                }
            }
        }
    }

    fun addTransaction(
        type: String,
        loanId: String?,
        accountId: String?,
        amount: Double,
        note: String,
        createdBy: String,
        actionType: String
    ): TransactionEntry {
        val prev = readableDatabase.rawQuery("SELECT hash FROM txns ORDER BY createdAt DESC LIMIT 1", null).use {
            if (it.moveToFirst()) it.getString(0) else "GENESIS"
        }
        val entry = TransactionEntry(
            id = "TXN-${UUID.randomUUID().toString().substring(0, 8)}",
            type = type,
            loanId = loanId,
            accountId = accountId,
            amount = amount,
            note = note,
            createdAt = now(),
            createdBy = createdBy,
            actionType = actionType,
            prevHash = prev,
            hash = sha256("$type|$loanId|$accountId|$amount|$note|$createdBy|$actionType|$prev|${now()}"),
            reversalOf = null,
            syncState = "LOCAL_ONLY"
        )
        writableDatabase.insert("txns", null, entry.toValues())
        return entry
    }

    fun reverseTransaction(transactionId: String, reason: String, user: String): TransactionEntry? {
        val original = loadTransactions().firstOrNull { it.id == transactionId } ?: return null
        return addTransaction(
            type = "REVERSAL",
            loanId = original.loanId,
            accountId = original.accountId,
            amount = -original.amount,
            note = "Reversal of ${original.id}: $reason",
            createdBy = user,
            actionType = "REVERSAL"
        ).copy(reversalOf = original.id).also { inserted ->
            writableDatabase.update(
                "txns",
                ContentValues().apply { put("reversalOf", original.id) },
                "id=?",
                arrayOf(inserted.id)
            )
        }
    }

    fun exportCsv(file: File): File {
        val rows = loadTransactions()
        val header = "id,createdAt,type,actionType,loanId,accountId,amount,note,createdBy,syncState,hash,prevHash,reversalOf"
        val lines = rows.joinToString("\n") { t ->
            listOf(
                t.id, t.createdAt, t.type, t.actionType, t.loanId ?: "", t.accountId ?: "",
                t.amount.toString(), csv(t.note), t.createdBy, t.syncState, t.hash, t.prevHash, t.reversalOf ?: ""
            ).joinToString(",")
        }
        file.writeText("$header\n$lines")
        return file
    }

    fun backupToJson(file: File): File {
        val obj = JSONObject()
            .put("accounts", JSONArray(loadAccounts().map { a ->
                JSONObject()
                    .put("id", a.id)
                    .put("name", a.name)
                    .put("created", a.created)
                    .put("phone", a.phone)
                    .put("address", a.address)
                    .put("status", a.status.name)
            }))
            .put("loans", JSONArray(loadLoans().map { l ->
                JSONObject()
                    .put("id", l.id)
                    .put("accountId", l.accountId)
                    .put("issuedDate", l.issuedDate)
                    .put("dueDate", l.dueDate)
                    .put("principal", l.principal)
                    .put("interestRate", l.interestRate)
                    .put("termMonths", l.termMonths)
                    .put("paidAmount", l.paidAmount)
                    .put("remainingBalance", l.remainingBalance)
                    .put("status", l.status.name)
            }))
            .put("txns", JSONArray(loadTransactions().map { t ->
                JSONObject()
                    .put("id", t.id)
                    .put("type", t.type)
                    .put("loanId", t.loanId)
                    .put("accountId", t.accountId)
                    .put("amount", t.amount)
                    .put("note", t.note)
                    .put("createdAt", t.createdAt)
                    .put("createdBy", t.createdBy)
                    .put("actionType", t.actionType)
                    .put("prevHash", t.prevHash)
                    .put("hash", t.hash)
                    .put("reversalOf", t.reversalOf)
                    .put("syncState", t.syncState)
            }))
        file.writeText(obj.toString())
        return file
    }

    fun restoreFromJson(file: File) {
        val json = JSONObject(file.readText())
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("accounts", null, null)
            writableDatabase.delete("loans", null, null)
            writableDatabase.delete("txns", null, null)

            val acc = json.getJSONArray("accounts")
            for (i in 0 until acc.length()) {
                val o = acc.getJSONObject(i)
                upsertAccount(
                    Account(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        created = o.getString("created"),
                        phone = o.getString("phone"),
                        address = o.getString("address"),
                        status = AccountStatus.valueOf(o.getString("status"))
                    )
                )
            }

            val loans = json.getJSONArray("loans")
            for (i in 0 until loans.length()) {
                val o = loans.getJSONObject(i)
                upsertLoan(
                    Loan(
                        id = o.getString("id"),
                        accountId = o.getString("accountId"),
                        issuedDate = o.getString("issuedDate"),
                        dueDate = o.getString("dueDate"),
                        principal = o.getDouble("principal"),
                        interestRate = o.getDouble("interestRate"),
                        termMonths = o.getInt("termMonths"),
                        paidAmount = o.getDouble("paidAmount"),
                        remainingBalance = o.getDouble("remainingBalance"),
                        status = LoanStatus.valueOf(o.getString("status"))
                    )
                )
            }

            val txns = json.getJSONArray("txns")
            for (i in 0 until txns.length()) {
                val o = txns.getJSONObject(i)
                writableDatabase.insert(
                    "txns",
                    null,
                    TransactionEntry(
                        id = o.getString("id"),
                        type = o.getString("type"),
                        loanId = if (o.isNull("loanId")) null else o.getString("loanId"),
                        accountId = if (o.isNull("accountId")) null else o.getString("accountId"),
                        amount = o.getDouble("amount"),
                        note = o.getString("note"),
                        createdAt = o.getString("createdAt"),
                        createdBy = o.getString("createdBy"),
                        actionType = o.getString("actionType"),
                        prevHash = o.getString("prevHash"),
                        hash = o.getString("hash"),
                        reversalOf = if (o.isNull("reversalOf")) null else o.getString("reversalOf"),
                        syncState = o.getString("syncState")
                    ).toValues()
                )
            }

            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
    }

    fun pendingSyncCount(): Int {
        return readableDatabase.rawQuery("SELECT COUNT(*) FROM txns WHERE syncState='LOCAL_ONLY'", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    private fun now(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    companion object {
        private const val DbName = "lendtrack.db"
        private const val DbVersion = 1
    }
}

private fun TransactionEntry.toValues(): ContentValues =
    ContentValues().apply {
        put("id", id)
        put("type", type)
        put("loanId", loanId)
        put("accountId", accountId)
        put("amount", amount)
        put("note", note)
        put("createdAt", createdAt)
        put("createdBy", createdBy)
        put("actionType", actionType)
        put("prevHash", prevHash)
        put("hash", hash)
        put("reversalOf", reversalOf)
        put("syncState", syncState)
    }
