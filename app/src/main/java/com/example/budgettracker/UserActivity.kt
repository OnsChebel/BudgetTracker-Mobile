package com.example.budgettracker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.budgettracker.model.AppDatabase
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UserActivity : AppCompatActivity() {

    private var loggedInUserId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user)

        val tvFirstName = findViewById<TextView>(R.id.tvUsername)
        val tvEmail = findViewById<TextView>(R.id.tvEmail)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        val sharedPreferences = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
        val loggedInEmail = sharedPreferences.getString("LOGGED_IN_EMAIL", null)

        loggedInUserId = intent.getLongExtra("LOGGED_IN_USER_ID", -1L)
        if (loggedInUserId == -1L) {
            loggedInUserId = sharedPreferences.getLong("LOGGED_IN_USER_ID", -1L)
        }

        if (loggedInEmail != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                val db = AppDatabase.getDatabase(this@UserActivity)
                val currentUser = db.budgetDao().getUserByEmail(loggedInEmail)

                withContext(Dispatchers.Main) {
                    if (currentUser != null) {
                        tvFirstName.text = "Username: ${currentUser.username}"
                        tvEmail.text = "Email: ${currentUser.email}"

                        if (loggedInUserId == -1L) {
                            loggedInUserId = currentUser.id.toLong()
                        }
                    }
                }
            }
        } else {
            logoutUser()
        }

        btnLogout.setOnClickListener {
            logoutUser()
        }

        bottomNavigationView.selectedItemId = R.id.nav_user

        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_transactions -> {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", loggedInUserId)
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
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
                R.id.nav_user -> true
                else -> false
            }
        }
    }
    private fun logoutUser() {
        try {
            Toast.makeText(this, "Logging out...", Toast.LENGTH_SHORT).show()

            val sharedPreferences = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
            val editor = sharedPreferences.edit()
            editor.clear()
            editor.apply()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()

        } catch (e: Exception) {
            Toast.makeText(this, "Error logging out: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }
}