package com.example.budgettracker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.budgettracker.model.AppDatabase
import com.example.budgettracker.model.UserEntity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnSignUp = findViewById<Button>(R.id.btnSignUp)

        val db = AppDatabase.getDatabase(this)
        val dao = db.budgetDao()

        btnSignUp.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val existingUser = dao.getUserByEmail(email)
                if (existingUser != null) {
                    Toast.makeText(this@LoginActivity, "Account already exists! Try logging in.", Toast.LENGTH_SHORT).show()
                } else {
                    val newUser = UserEntity(
                        username = email.substringBefore("@"),
                        email = email,
                        passwordHash = password
                    )
                    dao.insertUser(newUser)
                    Toast.makeText(this@LoginActivity, "Account Created! You can now log in.", Toast.LENGTH_SHORT).show()
                }
            }
        }


        btnLogin.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val user = dao.getUserByEmail(email)

                if (user == null) {
                    Toast.makeText(this@LoginActivity, "Account not found. Please Sign Up.", Toast.LENGTH_SHORT).show()
                } else if (user.passwordHash == password) {
                    Toast.makeText(this@LoginActivity, "Welcome back, ${user.username}!", Toast.LENGTH_SHORT).show()

                    val sharedPreferences = getSharedPreferences("BudgetPrefs", Context.MODE_PRIVATE)
                    val editor = sharedPreferences.edit()
                    editor.putString("LOGGED_IN_EMAIL", user.email)
                    editor.apply()

                    val intent = Intent(this@LoginActivity, MainActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", user.id)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this@LoginActivity, "Incorrect password", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}