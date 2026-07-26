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
        TaskItem("guild副本_2", "军团副本挑战2次", TaskCategory.DAILY, false, "", 2, 2),
        TaskItem("jingzhou_1", "守卫荆州挑战1次", TaskCategory.DAILY, false, "", 3, 1),
        TaskItem("shop_1", "任意商铺购买1次", TaskCategory.DAILY, false, "", 4, 1),
        TaskItem("recruit_1", "将军府招募1次", TaskCategory.DAILY, false, "", 5, 1),
        TaskItem("explore_3", "快速探索3次", TaskCategory.DAILY, false, "", 6, 3),
        TaskItem("hang_profit", "领取挂机收益1次", TaskCategory.DAILY, false, "", 7, 1),
        TaskItem("travel_3", "接取游历任务3次", TaskCategory.DAILY, false, "", 8, 3),
        TaskItem("trials_3", "试炼副本挑战3次", TaskCategory.DAILY, false, "", 9, 3),
        TaskItem("friendship_5", "赠送友情点5次", TaskCategory.DAILY, false, "", 10, 5),
        TaskItem("pk_1", "与玩家切磋1次", TaskCategory.DAILY, false, "", 11, 1),
        TaskItem("guild_help_1", "发起军团援助1次", TaskCategory.DAILY, false, "", 12, 1),
        TaskItem("legion_help_5", "军团帮助5次", TaskCategory.DAILY, false, "", 13, 5),
        TaskItem("alliance_help_1", "发起联盟援助1次", TaskCategory.DAILY, false, "", 14, 1),
        TaskItem("alliance_help_5", "联盟帮助5次", TaskCategory.DAILY, false, "", 15, 5),
        TaskItem("arena_3", "竞技场挑战3次", TaskCategory.DAILY, false, "", 16, 3),
        TaskItem("guild_sacrifice_5", "军团祭祀5次", TaskCategory.DAILY, false, "", 17, 5),
        TaskItem("wending", "问鼎天下", TaskCategory.DAILY, false, "", 18),
        TaskItem("guild_war_soul", "军团战灵", TaskCategory.DAILY, false, "", 19),
        TaskItem("alliance副本", "联盟副本", TaskCategory.DAILY, false, "", 20),
        TaskItem("alliance_build", "联盟建设", TaskCategory.DAILY, false, "", 21),
        TaskItem("chat", "发送一次世界聊天消息", TaskCategory.DAILY, false, "", 22),
        TaskItem("yunmeng_2", "云梦神沼挑战2次", TaskCategory.DAILY, false, "", 23, 2),
        TaskItem("hongyan", "红颜游园", TaskCategory.DAILY, false, "", 24),
        TaskItem("daily_gift", "领取每日福利礼包", TaskCategory.DAILY, false, "", 25),
        // 周礼包（周一、三、六执行）
        TaskItem("weekly_gift", "领取每周礼包", TaskCategory.DAILY, false, "周一、三、六执行", 26, 0, listOf(1, 3, 6)),
        TaskItem("vip_reward", "领取VIP奖励", TaskCategory.DAILY, false, "", 27),
        TaskItem("free_tax", "领取免费税收", TaskCategory.DAILY, false, "", 28),
        TaskItem("Vientiane_1", "领取万象奖励", TaskCategory.DAILY, false, "", 9, 3)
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
        TaskItem("dihun", "帝魂帝尊", TaskCategory.ACTIVITY, false, "", 2,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("shenmo", "傲世神魔", TaskCategory.ACTIVITY, false, "", 3,
            subOptions = listOf(
                TaskSubOption("free", "免费奖励"),
                TaskSubOption("yuanbao", "元宝奖励")
            )),
        TaskItem("jingshi", "净世真灵", TaskCategory.ACTIVITY, false, "", 4,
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
        TaskItem("huangbang", "奋揭皇榜", TaskCategory.ACTIVITY, false, "", 9,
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