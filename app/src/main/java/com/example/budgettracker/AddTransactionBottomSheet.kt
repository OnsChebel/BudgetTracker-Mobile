package com.example.budgettracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.example.budgettracker.model.AccountEntity
import com.example.budgettracker.model.AppDatabase
import com.example.budgettracker.model.CategoryEntity
import com.example.budgettracker.model.TransactionEntity
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddTransactionBottomSheet : BottomSheetDialogFragment() {

    private var loggedInUserId: Long = -1


    private var accountsList: List<AccountEntity> = emptyList()
    private var categoriesList: List<CategoryEntity> = emptyList()

    companion object {
        fun newInstance(userId: Long, transactionId: Long = -1L): AddTransactionBottomSheet {
            val fragment = AddTransactionBottomSheet()
            val args = Bundle()
            args.putLong("USER_ID", userId)
            args.putLong("TRANSACTION_ID", transactionId)
            fragment.arguments = args
            return fragment
        }
    }

    private var editingTransactionId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loggedInUserId = arguments?.getLong("USER_ID") ?: -1
        editingTransactionId = arguments?.getLong("TRANSACTION_ID") ?: -1L
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.form_add_transaction, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        val etAmount = view.findViewById<EditText>(R.id.etAmount)
        val etDescription = view.findViewById<EditText>(R.id.etDescription)
        val spinnerAccount = view.findViewById<Spinner>(R.id.spinnerAccount)
        val spinnerCategory = view.findViewById<Spinner>(R.id.spinnerCategory)
        val spinnerType = view.findViewById<Spinner>(R.id.spinnerType)
        val btnSave = view.findViewById<Button>(R.id.btnSaveTransaction)
        val etDate = view.findViewById<EditText>(R.id.etDate)

        val defaultDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        etDate.setText(defaultDate)


        etDate.isFocusable = false
        etDate.isClickable = true


        etDate.setOnClickListener {
            val calendar = java.util.Calendar.getInstance()
            val year = calendar.get(java.util.Calendar.YEAR)
            val month = calendar.get(java.util.Calendar.MONTH)
            val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)

            val datePickerDialog = android.app.DatePickerDialog(
                requireContext(),
                { _, selectedYear, selectedMonth, selectedDay ->
                    val formattedDate = String.format(
                        Locale.getDefault(),
                        "%04d-%02d-%02d",
                        selectedYear,
                        selectedMonth + 1,
                        selectedDay
                    )
                    etDate.setText(formattedDate)
                },
                year, month, day
            )
            datePickerDialog.show()
        }

        val db = AppDatabase.getDatabase(requireContext())
        val dao = db.budgetDao()


        lifecycleScope.launch {
            accountsList = dao.getAllAccounts()
            categoriesList = dao.getAllCategories()

            val accountNames = accountsList.map { it.name }
            val categoryNames = categoriesList.map { "${it.icon} ${it.name}" }

            val accountAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                accountNames
            )
            spinnerAccount.adapter = accountAdapter

            val categoryAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                categoryNames
            )
            spinnerCategory.adapter = categoryAdapter

            val types = listOf("EXPENSE", "INCOME")
            val typeAdapter =
                ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, types)
            spinnerType.adapter = typeAdapter
        }

        if (editingTransactionId != -1L) {
            lifecycleScope.launch {
                val transactionToEdit = dao.getTransactionById(editingTransactionId)
                transactionToEdit?.let {
                    etAmount.setText(it.amount.toString())
                    etDescription.setText(it.description)
                    etDate.setText(it.transactionDate)

                    val accountIndex = accountsList.indexOfFirst { acc -> acc.id == it.accountId }
                    if (accountIndex >= 0) spinnerAccount.setSelection(accountIndex)

                    val categoryIndex =
                        categoriesList.indexOfFirst { cat -> cat.id == it.categoryId }
                    if (categoryIndex >= 0) spinnerCategory.setSelection(categoryIndex)

                    spinnerType.setSelection(if (it.type == "INCOME") 1 else 0)
                }
            }
        }

        btnSave.setOnClickListener {
            val amountText = etAmount.text.toString()
            val description = etDescription.text.toString()

            if (amountText.isEmpty() || description.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill out all fields", Toast.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            }

            val amountValue = amountText.toDouble()
            val selectedAccount = accountsList[spinnerAccount.selectedItemPosition]
            val selectedCategory = categoriesList[spinnerCategory.selectedItemPosition]
            val selectedType = spinnerType.selectedItem.toString()

            lifecycleScope.launch {
                if (editingTransactionId != -1L) {
                    val oldTransaction = dao.getTransactionById(editingTransactionId)
                    if (oldTransaction != null) {
                        val oldAccount = dao.getAccountById(oldTransaction.accountId)
                        oldAccount?.let {
                            val revertedBalance = if (oldTransaction.type == "INCOME") {
                                it.balance - oldTransaction.amount
                            } else {
                                it.balance + oldTransaction.amount
                            }
                            dao.updateAccount(it.copy(balance = revertedBalance))
                        }
                    }

                    val newTransaction = TransactionEntity(
                        id = editingTransactionId,
                        accountId = selectedAccount.id,
                        categoryId = selectedCategory.id,
                        userId = loggedInUserId,
                        amount = amountValue,
                        transactionDate = etDate.text.toString(),
                        description = description,
                        type = selectedType
                    )
                    dao.updateTransaction(newTransaction)

                    val updatedBalance = if (selectedType == "INCOME") {
                        selectedAccount.balance + amountValue
                    } else {
                        selectedAccount.balance - amountValue
                    }
                    dao.updateAccount(selectedAccount.copy(balance = updatedBalance))

                    Toast.makeText(requireContext(), "Transaction Updated!", Toast.LENGTH_SHORT)
                        .show()
                } else {
                    val newTransaction = TransactionEntity(
                        accountId = selectedAccount.id,
                        categoryId = selectedCategory.id,
                        userId = loggedInUserId,
                        amount = amountValue,
                        transactionDate = etDate.text.toString(),
                        description = description,
                        type = selectedType
                    )
                    dao.insertTransaction(newTransaction)

                    val newBalance = if (selectedType == "INCOME") {
                        selectedAccount.balance + amountValue
                    } else {
                        selectedAccount.balance - amountValue
                    }

                    dao.updateAccount(selectedAccount.copy(balance = newBalance))

                    Toast.makeText(requireContext(), "Transaction Saved!", Toast.LENGTH_SHORT)
                        .show()
                }

                (activity as? MainActivity)?.recreate()
                dismiss()
            }
        }
    }
}