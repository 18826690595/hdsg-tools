package com.gameauto.model

/**
 * 任务项模型
 */
data class TaskItem(
    val id: String,                   // 任务ID
    val name: String,                 // 任务名称（显示）
    val category: TaskCategory,       // 任务分类
    var isEnabled: Boolean = false,   // 是否启用（勾选状态）- 改为 var 以支持动态修改
    val description: String = "",     // 任务描述
    val priority: Int = 0,            // 执行优先级（数字越小越先执行）
    val requiredCount: Int = 0,       // 需要完成的次数（0表示不限次数）
    val scheduleDays: List<Int> = emptyList(), // 执行周期（周几执行，1-7表示周一到周日）
    val subOptions: List<TaskSubOption> = emptyList(), // 子选项（如免费奖励、元宝奖励）
    val isDeveloping: Boolean = false // 是否正在开发中
)

/**
 * 任务子选项（用于活动的多项勾选）
 */
data class TaskSubOption(
    val id: String,                   // 子选项ID
    val name: String,                 // 子选项名称
    var isEnabled: Boolean = false    // 是否启用 - 改为 var 以支持动态修改
)

/**
 * 任务分类
 */
enum class TaskCategory {
    DAILY,        // 日常任务/奖励
    ACTIVITY,     // 活动配置
    DUNGEON,      // 副本挑战
    OTHER         // 其他扩展（暂未开发）
}

/**
 * 任务执行结果
 */
data class TaskResult(
    val taskId: String,
    val success: Boolean,
    val message: String,
    val retryCount: Int = 0,
    val executeTime: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 副本挑战配置
 * 
 * 注意：为兼容循环运行模式，副本挑战不支持"无限"次数
 * 用户必须输入具体挑战次数（默认10次）
 */
data class DungeonConfig(
    val id: String,                   // 副本ID
    val name: String,                 // 副本名称
    var isEnabled: Boolean = false,   // 是否启用
    var count: Int = 10               // 挑战次数（默认10次，最小1次）
)

/**
 * 预定义的日常任务/奖励
 */
object DailyTasks {
    val ALL_TASKS = listOf(
        // 简单勾选任务
        TaskItem("tower_3", "试炼之塔挑战3次", TaskCategory.DAILY, false, "", 1, 3),
        TaskItem("jingzhou_1", "守卫荆州挑战1次", TaskCategory.DAILY, false, "", 3, 1),
        TaskItem("shop_1", "任意商铺购买1次", TaskCategory.DAILY, false, "", 4, 1),
        TaskItem("recruit_1", "将军府招募1次", TaskCategory.DAILY, false, "", 5, 1),
        TaskItem("hang_profit", "征战任务/派遣", TaskCategory.DAILY, false, "", 7, 1),
        TaskItem("dungeon", "试炼副本扫荡", TaskCategory.DAILY, false, "", 9, 3),
        TaskItem("friendship", "赠送友情/切磋", TaskCategory.DAILY, false, "", 10, 5),
        TaskItem("arena_3", "竞技场挑战5次", TaskCategory.DAILY, false, "", 16, 3),
        TaskItem("legionTask", "军团任务", TaskCategory.DAILY, false, "", 17, 5),
        TaskItem("wending", "问鼎天下", TaskCategory.DAILY, false, "", 18),
        TaskItem("guild_war_soul", "军团战灵", TaskCategory.DAILY, false, "", 19),
        TaskItem("allianceTask", "联盟任务", TaskCategory.DAILY, false, "", 20),
        TaskItem("chat", "聊天、援助", TaskCategory.DAILY, false, "", 22),
        TaskItem("yunmeng_2", "云梦神沼挑战2次", TaskCategory.DAILY, false, "", 23, 2),
        TaskItem("daily_gift", "领取每日福利礼包", TaskCategory.DAILY, false, "", 25),
        // 周礼包（周一、三、六执行）
        TaskItem("weekly_gift", "领取每周礼包", TaskCategory.DAILY, false, "周一、三、六执行", 26, 0, listOf(1, 3, 6)),
        TaskItem("vip_reward", "领取VIP奖励", TaskCategory.DAILY, false, "", 27),
        TaskItem("free_tax", "领取免费税收", TaskCategory.DAILY, false, "", 28),
        TaskItem("levy_1", "领取攻城奖励", TaskCategory.DAILY, false, "", 29),
        TaskItem("bogu_1", "领取博古收益", TaskCategory.DAILY, false, "", 29),
        TaskItem("chibi_1", "赤壁扫荡", TaskCategory.DAILY, false, "", 30),
        TaskItem("hulao", "虎牢日常", TaskCategory.DAILY, false, "", 31),
        TaskItem("sevenStars", "七星遗迹日常", TaskCategory.DAILY, false, "", 32),
        TaskItem("VisitPark", "红颜日常", TaskCategory.DAILY, false, "", 33),
        TaskItem("doneTask", "一键领取任务奖励", TaskCategory.DAILY, false, "", 50),
        TaskItem("Vientiane_1", "领取万象奖励", TaskCategory.DAILY, false, "", 30, 3)
    )
    
    fun getTaskById(id: String): TaskItem? = ALL_TASKS.find { it.id == id }
}

/**
 * 预定义的活动配置
 */
object ActivityTasks {
    val ALL_TASKS = listOf(
        TaskItem("hongyun", "天降鸿运", TaskCategory.ACTIVITY, false, "", 1, 
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("DiHun", "帝魂帝尊", TaskCategory.ACTIVITY, false, "", 2,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("shenmo", "傲世神魔", TaskCategory.ACTIVITY, false, "", 3,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("zhenling", "净世真灵", TaskCategory.ACTIVITY, false, "", 4,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("bazhen", "八阵奇图", TaskCategory.ACTIVITY, false, "", 5,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        // 暂未开发
        TaskItem("guandu", "决战官渡", TaskCategory.ACTIVITY, false, "暂未开发", 6, isDeveloping = true),
        TaskItem("zhulu", "逐鹿中原", TaskCategory.ACTIVITY, false, "", 7,
            subOptions = listOf(
                TaskSubOption("top4", "竞猜前四")
            )),
        TaskItem("libing", "厉兵秣马", TaskCategory.ACTIVITY, false, "", 8,
            subOptions = listOf(
                TaskSubOption("daily_gift", "每日礼包"),
                TaskSubOption("challenge_reward", "领取挑战奖励"),
                TaskSubOption("daily_reward", "领取每日奖励")
            )),
        TaskItem("RoyalDecree", "奋揭皇榜", TaskCategory.ACTIVITY, false, "", 9,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励")
            )),
        TaskItem("shenling", "圣灵神殿", TaskCategory.ACTIVITY, false, "", 10,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("bogu", "博古通今", TaskCategory.ACTIVITY, false, "", 11,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励"),
                TaskSubOption("hang_profit", "挂机收益")
            )),
        TaskItem("shenshou", "神兽降世", TaskCategory.ACTIVITY, false, "", 12,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("camp", "阵营夺魁", TaskCategory.ACTIVITY, false, "", 11,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励"),
                TaskSubOption("hang_profit", "挂机收益")
            ))
    )
    
    fun getTaskById(id: String): TaskItem? = ALL_TASKS.find { it.id == id }
}

/**
 * 预定义的副本挑战
 */
object DungeonTasks {
    val ALL_DUNGEONS = listOf(
        DungeonConfig("tower", "试炼之塔", false),
        DungeonConfig("nightmare", "恶梦之塔", false),
        DungeonConfig("fenghuo", "烽火四海", false),
        DungeonConfig("trial", "试炼副本", false),
        DungeonConfig("jingzhou", "守卫荆州", false),
        DungeonConfig("gongcheng", "攻城略地", false),
        DungeonConfig("yunmeng", "云梦神沼", false),
        DungeonConfig("wanxiang", "万象古境", false),
        DungeonConfig("jiuzhou", "九州寰域", false),
        DungeonConfig("danqi", "单骑救主", false),
        DungeonConfig("tutu", "关卡推图", false)
    )
    
    fun getDungeonById(id: String): DungeonConfig? = ALL_DUNGEONS.find { it.id == id }
}