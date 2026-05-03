package com.example.budgettracker

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.budgettracker.model.AccountEntity
import com.example.budgettracker.model.AppDatabase
import com.example.budgettracker.model.BudgetDao
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class ManageAccountsActivity : AppCompatActivity() {

    private lateinit var accountAdapter: AccountAdapter
    private var loggedInUserId: Long = -1L

    private lateinit var tvTotalNetWorth: TextView
    private lateinit var tvTotalIncome: TextView
    private lateinit var tvTotalExpense: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_accounts)

        loggedInUserId = intent.getLongExtra("LOGGED_IN_USER_ID", -1L)

        tvTotalNetWorth = findViewById(R.id.tvTotalNetWorth)
        tvTotalIncome = findViewById(R.id.tvTotalIncome)
        tvTotalExpense = findViewById(R.id.tvTotalExpense)

        val rvAccounts = findViewById<RecyclerView>(R.id.rvAccounts)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddAccount)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        val db = AppDatabase.getDatabase(this)
        val dao = db.budgetDao()

        accountAdapter = AccountAdapter(emptyList(),
            onAccountClick = { clickedAccount ->
                showAccountDialog(dao, clickedAccount) // Open editor
            },
            onAccountLongClick = { accountToDelete ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Account")
                    .setMessage("Are you sure you want to delete '${accountToDelete.name}'?")
                    .setPositiveButton("Delete") { _, _ ->
                        lifecycleScope.launch {
                            dao.deleteAccount(accountToDelete)
                            loadDashboardData(dao)
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )

        rvAccounts.layoutManager = LinearLayoutManager(this)
        rvAccounts.adapter = accountAdapter

        loadDashboardData(dao)

        fabAdd.setOnClickListener { showAccountDialog(dao, null) }

        setupBottomNav(bottomNav)
    }

    private fun loadDashboardData(dao: BudgetDao) {
        lifecycleScope.launch {
            val accounts = dao.getAllAccounts()
            accountAdapter.updateData(accounts)

            val netWorth = accounts.sumOf { it.balance }
            tvTotalNetWorth.text = "$${String.format("%.2f", netWorth)}"

            val totalIncome = dao.getTotalIncome() ?: 0.0
            val totalExpense = dao.getTotalExpense() ?: 0.0

            tvTotalIncome.text = "+$${String.format("%.2f", totalIncome)}"
            tvTotalExpense.text = "-$${String.format("%.2f", totalExpense)}"
        }
    }

    private fun showAccountDialog(dao: BudgetDao, accountToEdit: AccountEntity?) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)

        val nameInput = EditText(this).apply { hint = "Name (e.g. Chase Checking)" }
        val typeInput = EditText(this).apply { hint = "Type (e.g. Bank, Cash, Credit)" }
        val balanceInput = EditText(this).apply {
            hint = "Starting Balance"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val currencyInput = EditText(this).apply { hint = "Currency (e.g. $, €)" }

        accountToEdit?.let {
            nameInput.setText(it.name)
            typeInput.setText(it.type)
            balanceInput.setText(it.balance.toString())
            currencyInput.setText(it.currency)
        }

        layout.addView(nameInput)
        layout.addView(typeInput)
        layout.addView(balanceInput)
        layout.addView(currencyInput)

        AlertDialog.Builder(this)
            .setTitle(if (accountToEdit == null) "New Account" else "Edit Account")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val name = nameInput.text.toString()
                val type = typeInput.text.toString()
                val balanceStr = balanceInput.text.toString()
                val currency = currencyInput.text.toString().ifEmpty { "$" }

                if (name.isNotEmpty() && type.isNotEmpty() && balanceStr.isNotEmpty()) {
                    val newAccount = AccountEntity(
                        id = accountToEdit?.id ?: 0L,
                        name = name,
                        type = type,
                        balance = balanceStr.toDoubleOrNull() ?: 0.0,
                        currency = currency
                    )

                    lifecycleScope.launch {
                        if (accountToEdit == null) dao.insertAccount(newAccount)
                        else dao.updateAccount(newAccount)
                        loadDashboardData(dao)
                    }
                } else {
                    Toast.makeText(this, "Please fill required fields", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupBottomNav(bottomNav: BottomNavigationView) {
        bottomNav.selectedItemId = R.id.nav_accounts
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_transactions -> {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", loggedInUserId)
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_accounts -> true // Already here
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
    }
}