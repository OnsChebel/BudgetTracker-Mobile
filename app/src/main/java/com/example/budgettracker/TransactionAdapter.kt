package com.example.budgettracker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.budgettracker.model.AccountEntity
import com.example.budgettracker.model.CategoryEntity
import com.example.budgettracker.model.TransactionEntity

class TransactionAdapter(
    private var transactions: List<TransactionEntity>,
    private var categories: List<CategoryEntity>,
    private var accounts: List<AccountEntity>,
    private val onTransactionClick: (TransactionEntity) -> Unit,
    private val onTransactionLongClick: (TransactionEntity) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDescription: TextView = view.findViewById(R.id.tvDescription)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvDate: TextView = view.findViewById(R.id.tvDate)

        val tvCategoryIcon: TextView = view.findViewById(R.id.tvCategoryIcon)
        val tvCategoryName: TextView = view.findViewById(R.id.tvCategoryName)
        val tvAccount: TextView = view.findViewById(R.id.tvAccount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]

        holder.tvDescription.text = transaction.description
        holder.tvDate.text = transaction.transactionDate

        val prefix = if (transaction.type == "INCOME") "+" else "-"
        holder.tvAmount.text = "$prefix$${transaction.amount}"

        val matchingCategory = categories.find { it.id == transaction.categoryId }
        val matchingAccount = accounts.find { it.id == transaction.accountId }

        holder.tvCategoryIcon.text = matchingCategory?.icon ?: "❓"
        holder.tvCategoryName.text = matchingCategory?.name ?: "Unknown Category"
        holder.tvAccount.text = matchingAccount?.name ?: "Unknown Account"
        holder.itemView.setOnClickListener { onTransactionClick(transaction) }
        holder.itemView.setOnLongClickListener {
            onTransactionLongClick(transaction)
            true
        }
    }

    override fun getItemCount() = transactions.size

    fun updateData(
        newTransactions: List<TransactionEntity>,
        newCategories: List<CategoryEntity>,
        newAccounts: List<AccountEntity>
    ) {
        this.transactions = newTransactions
        this.categories = newCategories
        this.accounts = newAccounts
        notifyDataSetChanged()
    }
}