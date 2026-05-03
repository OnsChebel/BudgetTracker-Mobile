package com.example.budgettracker

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.budgettracker.model.AppDatabase
import com.example.budgettracker.model.CategoryEntity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class ManageCategoriesActivity : AppCompatActivity() {

    private lateinit var categoryAdapter: CategoryAdapter
    private var loggedInUserId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_categories)

        loggedInUserId = intent.getLongExtra("LOGGED_IN_USER_ID", -1L)
        val rvCategories = findViewById<RecyclerView>(R.id.rvCategories)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddCategory)

        val db = AppDatabase.getDatabase(this)
        val dao = db.budgetDao()

        categoryAdapter = CategoryAdapter(emptyList()) { categoryToDelete ->
            AlertDialog.Builder(this)
                .setTitle("Delete Category")
                .setMessage("Are you sure you want to delete '${categoryToDelete.name}'?")
                .setPositiveButton("Delete") { _, _ ->
                    lifecycleScope.launch {
                        dao.deleteCategory(categoryToDelete)
                        loadCategories()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        rvCategories.layoutManager = LinearLayoutManager(this)
        rvCategories.adapter = categoryAdapter

        loadCategories()

        fabAdd.setOnClickListener {
            showAddCategoryDialog(dao)
        }

        val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.selectedItemId = R.id.nav_categories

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

                R.id.nav_accounts -> {
                    val intent = Intent(this, ManageAccountsActivity::class.java)
                    intent.putExtra("LOGGED_IN_USER_ID", loggedInUserId)
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }

                R.id.nav_categories -> true // We are already here, do nothing!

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

    private fun loadCategories() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@ManageCategoriesActivity)
            val categories = db.budgetDao().getAllCategories()
            categoryAdapter.updateData(categories)
        }
    }

    private fun showAddCategoryDialog(dao: com.example.budgettracker.model.BudgetDao) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)

        val iconInput = EditText(this)
        iconInput.hint = "Emoji Icon (e.g. ✈️)"
        layout.addView(iconInput)

        val nameInput = EditText(this)
        nameInput.hint = "Category Name (e.g. Travel)"
        layout.addView(nameInput)

        AlertDialog.Builder(this)
            .setTitle("New Category")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val iconText = iconInput.text.toString()
                val nameText = nameInput.text.toString()

                if (iconText.isNotEmpty() && nameText.isNotEmpty()) {
                    lifecycleScope.launch {
                        dao.insertCategory(CategoryEntity(name = nameText, icon = iconText))
                        Toast.makeText(this@ManageCategoriesActivity, "Saved!", Toast.LENGTH_SHORT).show()
                        loadCategories()
                    }
                } else {
                    Toast.makeText(this, "Fields cannot be empty!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}