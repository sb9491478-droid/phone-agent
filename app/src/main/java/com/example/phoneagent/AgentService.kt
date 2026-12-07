package com.example.phoneagent

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class AgentService : AccessibilityService() {

    companion object {
        var instance: AgentService? = null
    }

    private val aliases = mapOf(
        "ইউটিউব" to "youtube",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "ফেসবুক" to "facebook",
        "ক্যামেরা" to "camera",
        "সেটিংস" to "settings",
        "ক্রোম" to "chrome",
        "মেসেঞ্জার" to "messenger",
        "গ্যালারি" to "gallery",
        "ফোন" to "phone"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    fun handleCommand(raw: String) {
        val text = raw.trim().lowercase()

        val openWords = listOf("খোলো", "খুলো", "খুলুন", "open")
        val clickWords = listOf("ক্লিক", "চাপো", "click", "tap")

        val openWord = openWords.firstOrNull { text.contains(it) }
        val clickWord = clickWords.firstOrNull { text.contains(it) }

        when {
            openWord != null -> {
                val name = text.replace(openWord, "").trim()
                openApp(name)
            }
            clickWord != null -> {
                val name = text.replace(clickWord, "").trim()
                clickText(name)
            }
            text.contains("নিচে") || text.contains("scroll down") -> swipe(true)
            text.contains("উপরে") || text.contains("scroll up") -> swipe(false)
            text.contains("হোম") || text.contains("home") ->
                performGlobalAction(GLOBAL_ACTION_HOME)
            text.contains("পেছনে") || text.contains("back") ->
                performGlobalAction(GLOBAL_ACTION_BACK)
            else -> toast("কমান্ড বুঝতে পারিনি")
        }
    }

    private fun openApp(spoken: String) {
        val name = aliases[spoken] ?: spoken
        val apps = packageManager.getInstalledApplications(0)
        for (app in apps) {
            val label = packageManager.getApplicationLabel(app).toString().lowercase()
            if (label.contains(name)) {
                val intent = packageManager.getLaunchIntentForPackage(app.packageName)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    return
                }
            }
        }
        toast("$name নামের অ্যাপ পাইনি")
    }

    private fun clickText(name: String) {
        val root = rootInActiveWindow
        if (root == null) {
            toast("স্ক্রিন পড়তে পারিনি")
            return
        }
        val nodes = root.findAccessibilityNodeInfosByText(name)
        for (node in nodes) {
            var current: AccessibilityNodeInfo? = node
            while (current != null) {
                if (current.isClickable) {
                    current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    return
                }
                current = current.parent
            }
        }
        toast("$name খুঁজে পাইনি")
    }

    private fun swipe(up: Boolean) {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        val startY = if (up) m.heightPixels * 0.7f else m.heightPixels * 0.3f
        val endY = if (up) m.heightPixels * 0.3f else m.heightPixels * 0.7f
        val path = Path()
        path.moveTo(x, startY)
        path.lineTo(x, endY)
        val stroke = GestureDescription.StrokeDescription(path, 0, 400)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
