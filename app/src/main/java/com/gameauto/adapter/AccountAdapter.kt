package com.gameauto.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.gameauto.R
import com.gameauto.model.AccountGroup

/**
 * 账号组列表适配器
 * 每行展示一组账号：CheckBox + 组名 + 数量 + 编辑 + 删除
 */
class AccountAdapter(
    private var groups: MutableList<AccountGroup> = mutableListOf(),
    private val onToggle: (AccountGroup, Boolean) -> Unit,
    private val onEdit: (AccountGroup) -> Unit,
    private val onDelete: (AccountGroup) -> Unit
) : RecyclerView.Adapter<AccountAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cbEnabled: CheckBox = view.findViewById(R.id.cbEnabled)
        val tvGroupName: TextView = view.findViewById(R.id.tvGroupName)
        val tvGroupInfo: TextView = view.findViewById(R.id.tvGroupInfo)
        val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_account, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val group = groups[position]
        holder.tvGroupName.text = group.displayName
        holder.tvGroupInfo.text = " ${group.accountCount()}个账号" +
            if (group.remark.isNotBlank()) " · ${group.remark}" else ""
        holder.cbEnabled.isChecked = group.isEnabled

        // CheckBox 勾选
        holder.cbEnabled.setOnCheckedChangeListener { _, isChecked ->
            if (group.isEnabled != isChecked) {
                group.isEnabled = isChecked
                onToggle(group, isChecked)
            }
        }

        holder.btnEdit.setOnClickListener { onEdit(group) }
        holder.btnDelete.setOnClickListener { onDelete(group) }
    }

    override fun getItemCount() = groups.size

    fun updateData(newGroups: List<AccountGroup>) {
        groups = newGroups.toMutableList()
        notifyDataSetChanged()
    }

    fun getGroups(): List<AccountGroup> = groups
}
