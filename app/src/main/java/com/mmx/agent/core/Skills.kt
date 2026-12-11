package com.mmx.agent.core

/**
 * Built-in "skills": prompt presets the user can drop into the composer.
 * Same idea as MiniMax Code's 技能 entry — a named task with a ready-made prompt.
 */
data class Skill(
    val id: String,
    val title: String,
    val desc: String,
    val prompt: String,
)

object Skills {

    val presets: List<Skill> = listOf(
        Skill(
            id = "look_screen",
            title = "看看屏幕",
            desc = "读当前界面，说明这里能做什么",
            prompt = "先读一下当前屏幕，告诉我这是什么界面、能做什么，然后把最显眼的那几个按钮说明一下。"
        ),
        Skill(
            id = "summarize_chat",
            title = "总结群聊",
            desc = "打开微信，把最近的群聊要点整理出来",
            prompt = "打开微信，进入最近有消息的群聊，往上翻到今天最早的消息，" +
                "把内容总结成几条要点，需要我处理的事情单独列出来。不要替我回复任何消息。"
        ),
        Skill(
            id = "checkin",
            title = "自动签到",
            desc = "打开指定 App 完成每日签到",
            prompt = "帮我完成每日签到：先看手机里有哪些常用 App，我没指定就先问我要签到哪个。" +
                "如果遇到需要登录或验证码，停下来告诉我。"
        ),
        Skill(
            id = "find_order",
            title = "查订单物流",
            desc = "在购物 App 里找到最近订单的物流",
            prompt = "打开淘宝，进入「我的」→「全部订单」，找到最近一个还没签收的订单，" +
                "把商品名和物流状态告诉我。不要下单、不要付款。"
        ),
        Skill(
            id = "tidy_shots",
            title = "整理截图",
            desc = "看看相册最近的截图分别是什么",
            prompt = "打开相册，看最近 10 张截图，逐张告诉我它是什么内容、里面有没有需要我处理的信息。" +
                "不要删除或移动任何文件。"
        ),
        Skill(
            id = "daily_news",
            title = "今日热点",
            desc = "用浏览器看一眼今天的热点",
            prompt = "用浏览器打开一个新闻热搜页面，把今天排名前 10 的热点标题念给我听，每条一句话点评。"
        ),
    )
}
