package org.lokey.app

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

// Collects visible text from the app being typed in so prediction can follow the conversation.
// Editable and password fields are skipped: the editor already supplies typed text.
class ScreenContextService:AccessibilityService() {
    private val main=Handler(Looper.getMainLooper())
    private val capture=Runnable { captureScreen() }

    override fun onServiceConnected() { active=this;schedule() }

    override fun onAccessibilityEvent(event:AccessibilityEvent) {
        if(event.packageName?.toString()!=packageName) schedule()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        main.removeCallbacks(capture)
        if(active===this) { active=null;update("") }
        super.onDestroy()
    }

    private fun schedule() {
        main.removeCallbacks(capture)
        if(watching) main.postDelayed(capture,150)
    }

    // The focused application window excludes notifications, the lock screen and other apps on screen.
    private fun captureScreen() {
        if(!watching) return
        val out=StringBuilder()
        windows.firstOrNull { it.type==AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }?.root?.let { collect(it,out) }
        update(out.toString().trim().takeLast(MAX_CHARS))
    }

    private fun collect(node:AccessibilityNodeInfo,out:StringBuilder) {
        if(node.packageName?.toString()==packageName || node.isEditable || node.isPassword) return
        if(node.isVisibleToUser) node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.append(it).append('\n') }
        for(i in 0 until node.childCount) collect(node.getChild(i) ?: continue,out)
    }

    companion object {
        private const val MAX_CHARS=600
        @Volatile private var active:ScreenContextService?=null
        private var watching=false
        @Volatile var text=""
            private set
        @Volatile var generation=0
            private set
        fun enabled()=active!=null
        private var ready:(()->Unit)?=null
        // The keyboard allows reading only while it is open in a field that is not private.
        // It predicts before the first capture, so it is told once when text becomes available.
        fun watch(value:Boolean,available:(()->Unit)?=null) {
            ready=available
            if(watching==value) return
            watching=value
            if(!value) update("")
            active?.schedule()
        }
        // Turning the feature off also gives back the accessibility permission.
        fun stop() { watch(false);active?.disableSelf() }
        private fun update(value:String) {
            if(value==text) return
            val first=text.isEmpty()
            text=value;generation++
            if(first) ready?.invoke()
        }
    }
}
