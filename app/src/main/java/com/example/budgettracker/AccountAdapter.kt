package com.example.budgettracker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.budgettracker.model.AccountEntity

class AccountAdapter(
    private var accounts: List<AccountEntity>,
    private val onAccountClick: (AccountEntity) -> Unit,
    private val onAccountLongClick: (AccountEntity) -> Unit
) : RecyclerView.Adapter<AccountAdapter.AccountViewHolder>() {

    class AccountViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvAccountName: TextView = view.findViewById(R.id.tvAccountName)
        val tvAccountType: TextView = view.findViewById(R.id.tvAccountType)
        val tvAccountBalance: TextView = view.findViewById(R.id.tvAccountBalance)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_account, parent, false)
        return AccountViewHolder(view)
    }

    override fun onBindViewHolder(holder: AccountViewHolder, position: Int) {
        val account = accounts[position]
        holder.tvAccountName.text = account.name
        holder.tvAccountType.text = account.type

        holder.tvAccountBalance.text = "${account.currency}${String.format("%.2f", account.balance)}"

        holder.itemView.setOnClickListener { onAccountClick(account) }
        holder.itemView.setOnLongClickListener {
            onAccountLongClick(account)
            true
        }
    }

    override fun getItemCount() = accounts.size

    fun updateData(newAccounts: List<AccountEntity>) {
        this.accounts = newAccounts
        notifyDataSetChanged()
    }
}