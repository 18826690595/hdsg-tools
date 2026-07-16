package com.gameauto.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.gameauto.R
import com.gameauto.model.Account
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 账号列表 Adapter
 */
class AccountAdapter(
    private var accounts: List<Account>,
    private val onAction: (Account, Action) -> Unit
) : RecyclerView.Adapter<AccountAdapter.ViewHolder>() {

    enum class Action {
        EDIT, DELETE, ENABLE
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkboxEnabled: CheckBox = view.findViewById(R.id.checkboxEnabled)
        val tvOrder: TextView = view.findViewById(R.id.tvOrder)
        val tvUsername: TextView = view.findViewById(R.id.tvUsername)
        val tvRemark: TextView = view.findViewById(R.id.tvRemark)
        val tvLastRun: TextView = view.findViewById(R.id.tvLastRun)
        val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_account, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val account = accounts[position]
        
        // 启用状态
        holder.checkboxEnabled.isChecked = account.isEnabled
        holder.checkboxEnabled.setOnCheckedChangeListener { _, _ ->
            onAction(account, Action.ENABLE)
        }
        
        // 执行顺序
        holder.tvOrder.text = account.order.toString()
        
        // 账号名
        holder.tvUsername.text = account.username
        
        // 备注
        if (account.remark.isNotEmpty()) {
            holder.tvRemark.visibility = View.VISIBLE
            holder.tvRemark.text = account.remark
        } else {
            holder.tvRemark.visibility = View.GONE
        }
        
        // 上次执行时间
        if (account.lastRunTime > 0) {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            holder.tvLastRun.text = dateFormat.format(Date(account.lastRunTime))
        } else {
            holder.tvLastRun.text = "未执行"
        }
        
        // 编辑按钮
        holder.btnEdit.setOnClickListener {
            onAction(account, Action.EDIT)
        }
        
        // 删除按钮
        holder.btnDelete.setOnClickListener {
            onAction(account, Action.DELETE)
        }
    }

    override fun getItemCount() = accounts.size

    fun updateData(newAccounts: List<Account>) {
        accounts = newAccounts
        notifyDataSetChanged()
    }
}