package com.sys.assist.x7k2

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.random.Random

class AdSkipAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastClickTime = 0L
    private var lastWindowKey = ""

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!Prefs.isSkipEnabled(this)) return
        val pkg = event?.packageName?.toString().orEmpty()
        if (pkg == packageName) return
        if (Prefs.isWhitelistOnly(this) && !Prefs.inWhitelist(this, pkg)) return

        val root = rootInActiveWindow ?: return
        val cls = event?.className?.toString().orEmpty().ifEmpty { root.className?.toString().orEmpty() }
        val windowKey = "$pkg/$cls"

        if (windowKey != lastWindowKey) {
            lastWindowKey = windowKey
            lastClickTime = 0L
        }

        val now = System.currentTimeMillis()
        if (now - lastClickTime < Prefs.delayMin(this)) return

        val isAd = RuleEngine.isAdWindow(pkg, cls)
        val allNodes = ArrayList<AccessibilityNodeInfo>()
        
        try {
            collectNodesSafely(root, allNodes, 0)
        } catch (e: Exception) {
            return
        }

        val rewardNode = findNode(allNodes) { RuleEngine.hitReward(RuleEngine.nodeText(it)) }
        if (rewardNode != null) {
            if (performClick(rewardNode)) lastClickTime = now
            return
        }

        if (isAd) {
            val skipNode = findNode(allNodes) { RuleEngine.hitSkip(RuleEngine.nodeText(it)) }
            if (skipNode != null) {
                if (performClick(skipNode)) lastClickTime = now
            }
        }
    }

    private fun collectNodesSafely(node: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        if (depth > 30) return
        out.add(node)
        try {
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { collectNodesSafely(it, out, depth + 1) }
            }
        } catch (e: Exception) { }
    }

    private fun findNode(nodes: List<AccessibilityNodeInfo>, predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        for (n in nodes) {
            try {
                if (!n.isVisibleToUser) continue
                val text = RuleEngine.nodeText(n)
                if (text.isEmpty()) continue
                if (!predicate(n)) continue

                var target = n
                var guard = 0
                while (!target.isClickable && target.parent != null && guard < 5) {
                    target = target.parent
                    guard++
                }
                
                val rect = Rect()
                target.getBoundsInScreen(rect)
                val dm = resources.displayMetrics
                
                // 严格防止全屏大容器被误点 (超过屏幕90%面积)
                if (rect.width() > dm.widthPixels * 0.9 && rect.height() > dm.heightPixels * 0.9) {
                    continue 
                }
                return target
            } catch (e: Exception) { }
        }
        return null
    }

    private fun performClick(node: AccessibilityNodeInfo): Boolean {
        return try {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.width() <= 0 || rect.height() <= 0) return false

            val x = (rect.centerX() + Random.nextInt(-5, 6)).toFloat()
            val y = (rect.centerY() + Random.nextInt(-5, 6)).toFloat()
            
            val path = Path().apply { moveTo(x, y) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                .build()
            dispatchGesture(gesture, null, handler)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun onInterrupt() {}
}
