package com.gameauto.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.gameauto.R
import com.gameauto.model.TaskItem

/**
 * 任务列表 Adapter
 * @param tasks 任务列表
 * @param isDaily 是否为日常任务（日常任务用双列紧凑布局）
 * @param onCheckedChange 勾选状态变化回调
 */
class TaskAdapter(
    private var tasks: List<TaskItem>,
    private val isDaily: Boolean = false,
    private val onCheckedChange: (TaskItem, Boolean) -> Unit
) : RecyclerView.Adapter<TaskAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkbox: CheckBox = view.findViewById(R.id.checkbox)
        val tvTaskName: TextView = view.findViewById(R.id.tvTaskName)
        val tvTaskCount: TextView = view.findViewById(R.id.tvTaskCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val task = tasks[position]
        
        holder.checkbox.isChecked = task.isEnabled
        holder.tvTaskName.text = task.name
        
        // 显示次数标签（日常任务）
        if (isDaily) {
            // 从任务名称提取次数信息，如 "试炼之塔挑战3次" -> "3次"
            val countText = extractCountFromName(task.name)
            if (countText.isNotEmpty()) {
                holder.tvTaskCount.visibility = View.VISIBLE
                holder.tvTaskCount.text = countText
            } else {
                holder.tvTaskCount.visibility = View.GONE
            }
        } else {
            // 活动任务显示子选项提示
            if (task.subOptions.isNotEmpty()) {
                holder.tvTaskCount.visibility = View.VISIBLE
                holder.tvTaskCount.text = "有${task.subOptions.size}个选项"
            } else {
                holder.tvTaskCount.visibility = View.GONE
            }
        }
        
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            onCheckedChange(task, isChecked)
        }
        
        // 点击整行也能勾选
        holder.itemView.setOnClickListener {
            holder.checkbox.toggle()
        }
    }

    override fun getItemCount() = tasks.size

    /**
     * 从任务名称提取次数信息
     */
    private fun extractCountFromName(name: String): String {
        // 匹配 "3次" 或 "2次" 等模式
        val regex = Regex("(\\d+次)")
        val match = regex.find(name)
        return match?.value ?: ""
    }

    fun updateData(newTasks: List<TaskItem>) {
        tasks = newTasks
        notifyDataSetChanged()
    }
}