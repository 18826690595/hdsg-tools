package com.gameauto.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.gameauto.R
import com.gameauto.model.TaskItem

/**
 * 任务列表 Adapter
 * - 日常任务（isDaily=true）：双列紧凑布局 item_task.xml
 * - 活动任务（isDaily=false）：带子选项的 item_activity_task.xml，点击"选项 ▾"弹窗多选子选项
 */
class TaskAdapter(
    private var tasks: List<TaskItem>,
    private val isDaily: Boolean = false,
    private val onCheckedChange: (TaskItem, Boolean) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_DAILY = 0
        private const val TYPE_ACTIVITY = 1
    }

    private val listeners = mutableMapOf<String, (TaskItem) -> Unit>()

    fun setSubOptionsListener(taskId: String, listener: (TaskItem) -> Unit) {
        listeners[taskId] = listener
    }

    fun updateSubOptions(taskId: String, newSubOptions: List<com.gameauto.model.TaskSubOption>) {
        val pos = tasks.indexOfFirst { it.id == taskId }
        if (pos >= 0) {
            val updated = tasks.toMutableList()
            updated[pos] = updated[pos].copy(subOptions = newSubOptions)
            tasks = updated
            notifyItemChanged(pos)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (isDaily) TYPE_DAILY else TYPE_ACTIVITY
    }

    // ===== 日常任务 ViewHolder =====
    class DailyViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkbox: CheckBox = view.findViewById(R.id.checkbox)
        val tvTaskName: TextView = view.findViewById(R.id.tvTaskName)
        val tvTaskCount: TextView = view.findViewById(R.id.tvTaskCount)
    }

    // ===== 活动任务 ViewHolder =====
    class ActivityViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkbox: CheckBox = view.findViewById(R.id.checkbox)
        val tvTaskName: TextView = view.findViewById(R.id.tvTaskName)
        val btnSubOptions: TextView = view.findViewById(R.id.btnSubOptions)
        val tvSelectedSubs: TextView = view.findViewById(R.id.tvSelectedSubs)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_DAILY) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_task, parent, false)
            DailyViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_activity_task, parent, false)
            ActivityViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val task = tasks[position]
        
        if (holder is DailyViewHolder) {
            bindDaily(holder, task)
        } else if (holder is ActivityViewHolder) {
            bindActivity(holder, task)
        }
    }

    private fun bindDaily(holder: DailyViewHolder, task: TaskItem) {
        holder.checkbox.isChecked = task.isEnabled
        holder.tvTaskName.text = task.name
        
        val countText = extractCountFromName(task.name)
        if (countText.isNotEmpty()) {
            holder.tvTaskCount.visibility = View.VISIBLE
            holder.tvTaskCount.text = countText
        } else {
            holder.tvTaskCount.visibility = View.GONE
        }
        
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            onCheckedChange(task, isChecked)
        }
        holder.itemView.setOnClickListener {
            holder.checkbox.toggle()
        }
    }

    private fun bindActivity(holder: ActivityViewHolder, task: TaskItem) {
        holder.checkbox.isChecked = task.isEnabled
        holder.tvTaskName.text = task.name

        // 子选项按钮：显示已勾数量
        val enabledCount = task.subOptions.count { it.isEnabled }
        holder.btnSubOptions.text = if (task.subOptions.isNotEmpty()) {
            "选项 ${enabledCount}/${task.subOptions.size} ▾"
        } else {
            "选项 ▾"
        }
        holder.btnSubOptions.visibility = if (task.subOptions.isNotEmpty()) View.VISIBLE else View.GONE

        // 已选子选项第二行标签
        val enabledSubs = task.subOptions.filter { it.isEnabled }
        if (enabledSubs.isNotEmpty()) {
            holder.tvSelectedSubs.visibility = View.VISIBLE
            holder.tvSelectedSubs.text = enabledSubs.joinToString("  ") { "✔ ${it.name}" }
        } else {
            holder.tvSelectedSubs.visibility = View.GONE
        }

        // 主勾选变化
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            onCheckedChange(task, isChecked)
        }
        holder.itemView.setOnClickListener {
            holder.checkbox.toggle()
        }

        // 子选项按钮：弹出多选对话框
        holder.btnSubOptions.setOnClickListener {
            showSubOptionsDialog(holder.itemView, task)
        }
    }

    private fun showSubOptionsDialog(itemView: View, task: TaskItem) {
        if (task.subOptions.isEmpty()) return

        val context = itemView.context
        val optionNames = task.subOptions.map { it.name }.toTypedArray()
        val initialChecked = task.subOptions.map { it.isEnabled }.toBooleanArray()

        AlertDialog.Builder(context)
            .setTitle("${task.name} - 选择子项")
            .setMultiChoiceItems(optionNames, initialChecked) { _, which, isChecked ->
                task.subOptions[which].isEnabled = isChecked
                // 实时刷新 UI
                notifyItemChanged(tasks.indexOfFirst { it.id == task.id })
            }
            .setPositiveButton("确定") { dialog, _ ->
                dialog.dismiss()
                // 通知外部保存
                listeners[task.id]?.invoke(task)
            }
            .setNeutralButton("全选") { _, _ ->
                task.subOptions.forEach { it.isEnabled = true }
                notifyItemChanged(tasks.indexOfFirst { it.id == task.id })
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun getItemCount() = tasks.size

    private fun extractCountFromName(name: String): String {
        val regex = Regex("(\\d+次)")
        val match = regex.find(name)
        return match?.value ?: ""
    }

    fun updateData(newTasks: List<TaskItem>) {
        tasks = newTasks
        notifyDataSetChanged()
    }
}
