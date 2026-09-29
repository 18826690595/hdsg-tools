package com.gameauto

/**
 * 应用常量定义
 */
object Constants {

    // 应用信息
    const val APP_NAME = "游戏自动化助手"
    const val VERSION = "1.0.0"
    
    // 游戏包名
    const val GAME_PACKAGE_NAME = "com.wxbz_sgshjz.ks10"
    
    // 作者信息
    const val AUTHOR_QQ = "1272010499"
    const val AUTHOR_INFO = "作者QQ：$AUTHOR_QQ"
    
    // 权限相关
    const val PERMISSION_ACCESSIBILITY = "无障碍服务"
    const val PERMISSION_FLOATING_WINDOW = "悬浮窗权限"
    
    // 任务执行相关
    const val TASK_DELAY_MS = 1000L         // 任务间延迟
    const val CLICK_DELAY_MS = 500L         // 点击后延迟
    const val PAGE_LOAD_DELAY_MS = 2000L    // 页面加载等待
    const val MAX_RETRY_COUNT = 3           // 最大重试次数
    const val RETRY_DELAY_MS = 2000L        // 重试延迟
    const val DEFAULT_TIMEOUT_MS = 10000L   // 默认超时时间
    
    // 悬浮窗相关
    const val FLOATING_BUTTON_SIZE = 60     // 悬浮球大小(dp)
    const val FLOATING_BUTTON_ALPHA = 0.8f  // 悬浮球透明度
    
    // SharedPreferences 键名
    const val PREF_NAME = "GameAutoPrefs"
    const val PREF_DAILY_TASKS = "daily_tasks"
    const val PREF_ACTIVITIES = "activities"
    const val PREF_DUNGEON_TASKS = "dungeon_tasks"
    const val PREF_ACCOUNTS = "accounts"
    const val PREF_ACCOUNT_GROUPS = "account_groups"
    const val PREF_RUN_ORDER = "run_order"
    const val PREF_AUTO_START = "auto_start"
    const val PREF_NOTIFICATION = "notification_enabled"
    const val PREF_EMAIL_NOTIFY = "email_notify_enabled"
    const val PREF_LOOP_RUN = "loop_run"
    const val PREF_LOOP_INTERVAL = "loop_interval"
    
    // Intent Action
    const val ACTION_START_SCRIPT = "com.gameauto.START_SCRIPT"
    const val ACTION_STOP_SCRIPT = "com.gameauto.STOP_SCRIPT"
    const val ACTION_STOP_LOOP = "com.gameauto.STOP_LOOP"
    const val ACTION_UPDATE_STATUS = "com.gameauto.UPDATE_STATUS"
    const val ACTION_SCRIPT_STOPPED = "com.gameauto.SCRIPT_STOPPED"
    
    // 通知 ID
    const val NOTIFICATION_ID_RUNNING = 1001
    const val NOTIFICATION_ID_COMPLETE = 1002
    const val NOTIFICATION_ID_ERROR = 1003
    
    // 执行顺序
    const val ORDER_DAILY_FIRST = "daily_first"
    const val ORDER_ACTIVITY_FIRST = "activity_first"
    
    // 运行模式
    const val MODE_FREE = "free"                    // 自由模式
    const val MODE_MULTI_ACCOUNT = "multi_account"  // 多号模式
    const val PREF_RUN_MODE = "run_mode"            // 运行模式键名
}