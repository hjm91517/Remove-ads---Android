package com.sys.assist.x7k2

import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo

object RuleEngine {
    val skipRegex = Regex("(?i)(跳过|关闭|skip|close|跳过广告|关闭广告|跳过\\s*\\d+|\\d+\\s*s\\s*跳过)")
    // 去掉大写 X，防止在游戏中被误识别为关闭按钮
    val skipExactChars = setOf("x", "×", "✕", "✖") 
    
    val rewardRegex = Regex("(?i)(领取|领取奖励|获得奖励|奖励|claim|collect|收下|立即领取|领取成功)")
    val adActivityKeys = listOf("advert", "rewarded", "interstitial", "splash")

    fun isAdWindow(pkg: String, cls: String): Boolean {
        val s = "$pkg/$cls".lowercase()
        return adActivityKeys.any { s.contains(it) }
    }

    fun hitSkip(text: String): Boolean {
        val t = text.trim()
        if (t.isNotEmpty() && t.length <= 2 && skipExactChars.contains(t)) return true
        return skipRegex.containsMatchIn(t)
    }

    fun hitReward(text: String): Boolean = rewardRegex.containsMatchIn(text)

    fun nodeText(node: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        if (Build.VERSION.SDK_INT >= 26) node.hintText?.let { sb.append(it).append(' ') }
        return sb.toString().trim()
    }
}
