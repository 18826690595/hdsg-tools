package com.gameauto.adapter

import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.gameauto.R
import com.gameauto.model.DungeonConfig

/**
 * 副本挑战列表 Adapter
 * 
 * 功能：
 * - 显示副本列表
 * - 支持勾选启用/禁用
 * - 支持输入挑战次数（不支持"无限"，以兼容循环运行模式）
 * 
 * @param dungeons 副本列表
 * @param onConfigChange 配置变化回调（副本配置、是否启用、次数）
 */
class DungeonAdapter(
    private var dungeons: List<DungeonConfig>,
    private val onConfigChange: (DungeonConfig, Boolean, Int) -> Unit
) : RecyclerView.Adapter<DungeonAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkbox: CheckBox = view.findViewById(R.id.checkbox)
        val tvDungeonName: TextView = view.findViewById(R.id.tvDungeonName)
        val etCount: EditText = view.findViewById(R.id.etCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dungeon, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val dungeon = dungeons[position]
        
        // 设置名称和勾选状态
        holder.tvDungeonName.text = dungeon.name
        holder.checkbox.isChecked = dungeon.isEnabled
        
        // 设置次数（显示当前配置的次数）
        holder.etCount.setText(dungeon.count.toString())
        
        // 次数输入框只允许输入 1-999
        holder.etCount.inputType = InputType.TYPE_CLASS_NUMBER
        
        // 勾选状态变化
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            val count = holder.etCount.text.toString().toIntOrNull() ?: 10
            val validCount = count.coerceIn(1, 999)
            onConfigChange(dungeon, isChecked, validCount)
        }
        
        // 次数输入变化（失去焦点时保存）
        holder.etCount.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val count = holder.etCount.text.toString().toIntOrNull() ?: 10
                val validCount = count.coerceIn(1, 999)
                holder.etCount.setText(validCount.toString())
                if (dungeon.isEnabled) {
                    onConfigChange(dungeon, dungeon.isEnabled, validCount)
                }
            }
        }
        
        // 点击整行勾选
        holder.itemView.setOnClickListener {
            holder.checkbox.toggle()
        }
    }

    override fun getItemCount() = dungeons.size

    /**
     * 更新数据
     */
    fun updateData(newDungeons: List<DungeonConfig>) {
        dungeons = newDungeons
        notifyDataSetChanged()
    }
}