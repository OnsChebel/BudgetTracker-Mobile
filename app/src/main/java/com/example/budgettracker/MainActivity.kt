package com.example.budgettracker

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.budgettracker.model.AccountEntity
import com.example.budgettracker.model.AppDatabase
import com.example.budgettracker.model.CategoryEntity
import com.example.budgettracker.model.BudgetDao
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private var loggedInUserId: Long = -1
    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var dao: BudgetDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        loggedInUserId = intent.getLongExtra("LOGGED_IN_USER_ID", -1)

        if (loggedInUserId == -1L) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val db = AppDatabase.getDatabase(this)
        dao = db.budgetDao()

        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddTransaction)
        val rvTransactions = findViewById<RecyclerView>(R.id.rvTransactions)
        val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.selectedItemId = R.id.nav_transactions

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_transactions -> true
                R.id.nav_accounts -> {
                    val intent = Intent(this, ManageAccountsActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", loggedInUserId)
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_categories -> {
                    val intent = Intent(this, ManageCategoriesActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", loggedInUserId)
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_user -> {
                    val intent = Intent(this, UserActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", loggedInUserId)
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                else -> false
            }
        }

        transactionAdapter = TransactionAdapter(
            emptyList(), emptyList(), emptyList(),
            onTransactionClick = { clickedTransaction ->
                val bottomSheet = AddTransactionBottomSheet.newInstance(loggedInUserId, clickedTransaction.id)
                bottomSheet.show(supportFragmentManager, "EditTransaction")
            },
            onTransactionLongClick = { transactionToDelete ->
                android.app.AlertDialog.Builder(this)
                    .setTitle("Delete Transaction")
                    .setMessage("Are you sure you want to delete '${transactionToDelete.description}'?")
                    .setPositiveButton("Delete") { _, _ ->
                        lifecycleScope.launch {
                            val account = dao.getAccountById(transactionToDelete.accountId)

                            if (account != null) {
                                val newBalance = if (transactionToDelete.type == "EXPENSE") {
                                    account.balance + transactionToDelete.amount
                                } else {
                                    account.balance - transactionToDelete.amount
                                }

                                dao.updateAccount(account.copy(balance = newBalance))
                            }

                            dao.deleteTransaction(transactionToDelete)
                            Toast.makeText(this@MainActivity, "Transaction deleted and balance updated", Toast.LENGTH_SHORT).show()
                            recreate()
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )

        rvTransactions.layoutManager = LinearLayoutManager(this)
        rvTransactions.adapter = transactionAdapter

        setupDatabaseDefaultsAndLoad()

        fabAdd.setOnClickListener {
            val bottomSheet = AddTransactionBottomSheet.newInstance(loggedInUserId)
            bottomSheet.show(supportFragmentManager, "AddTransaction")
        }
    }

    private fun setupDatabaseDefaultsAndLoad() {
        lifecycleScope.launch {
            if (dao.getAllCategories().isEmpty()) {
                dao.insertCategory(CategoryEntity(name = "Food & Dining", icon = "🍔"))
                dao.insertCategory(CategoryEntity(name = "Transportation", icon = "🚗"))
                dao.insertCategory(CategoryEntity(name = "Shopping", icon = "🛍️"))
                dao.insertCategory(CategoryEntity(name = "Salary", icon = "💰"))
            }

            if (dao.getAllAccounts().isEmpty()) {
                dao.insertAccount(AccountEntity(name = "Checking Account", type = "Bank", balance = 1500.00, currency = "$"))
                dao.insertAccount(AccountEntity(name = "Cash Wallet", type = "Cash", balance = 200.00, currency = "$"))
            }

            val transactions = dao.getAllTransactions()
            transactionAdapter.updateData(transactions, dao.getAllCategories(), dao.getAllAccounts())
        }
    }
}