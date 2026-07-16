package com.gameauto

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.gameauto.utils.LogManager
import com.google.android.material.appbar.MaterialToolbar

/**
 * 日志查看页面
 * 
 * 功能：
 * 1. 显示脚本运行日志
 * 2. 支持清空日志
 * 3. 支持刷新日志
 */
class LogActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var logAdapter: LogAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log)
        
        // 设置 Toolbar
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "运行日志"
        toolbar.setNavigationOnClickListener {
            finish()
        }
        
        // 初始化 RecyclerView
        recyclerView = findViewById(R.id.recyclerViewLogs)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        // 初始化适配器
        logAdapter = LogAdapter()
        recyclerView.adapter = logAdapter
        
        // 加载日志
        loadLogs()
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_log, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                loadLogs()
                Toast.makeText(this, "日志已刷新", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_clear -> {
                LogManager.clearLogs()
                loadLogs()
                Toast.makeText(this, "日志已清空", Toast.LENGTH_SHORT).show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadLogs()
    }
    
    private fun loadLogs() {
        val logs = LogManager.getLogs().reversed()  // 最新的在上面
        logAdapter.updateLogs(logs)
        
        // 滚动到顶部
        if (logs.isNotEmpty()) {
            recyclerView.scrollToPosition(0)
        }
    }
}

/**
 * 日志适配器
 */
class LogAdapter : RecyclerView.Adapter<LogAdapter.LogViewHolder>() {
    
    private val logs = mutableListOf<String>()
    
    fun updateLogs(newLogs: List<String>) {
        logs.clear()
        logs.addAll(newLogs)
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): LogViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_log, parent, false)
        return LogViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        holder.bind(logs[position])
    }
    
    override fun getItemCount() = logs.size
    
    class LogViewHolder(itemView: android.view.View) : RecyclerView.ViewHolder(itemView) {
        private val textView: android.widget.TextView = itemView.findViewById(android.R.id.text1)
        
        fun bind(log: String) {
            textView.text = log
            
            // 根据日志级别设置颜色
            val color = when {
                log.contains("[ERROR]") -> android.graphics.Color.RED
                log.contains("[WARN]") -> android.graphics.Color.parseColor("#FF9800")
                log.contains("[INFO]") -> android.graphics.Color.parseColor("#4CAF50")
                else -> android.graphics.Color.DKGRAY
            }
            textView.setTextColor(color)
        }
    }
}
