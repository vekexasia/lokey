package org.lokey.app

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

// Collects visible text from other apps so prediction can follow the conversation.
// Editable and password fields are skipped: the editor already supplies typed text.
class ScreenContextService:AccessibilityService() {
    private val main=Handler(Looper.getMainLooper())
    private val capture=Runnable { captureScreen() }

    override fun onServiceConnected() { active=this }

    override fun onAccessibilityEvent(event:AccessibilityEvent) {
        if(event.packageName?.toString()==packageName) return
        main.removeCallbacks(capture)
        main.postDelayed(capture,150)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        main.removeCallbacks(capture)
        if(active===this) { active=null;clear() }
        super.onDestroy()
    }

    private fun captureScreen() {
        if(!Prefs(applicationContext).screenContext) { clear();return }
        val windows=windows ?: return
        val out=StringBuilder()
        for(window in windows) {
            if(window.type==AccessibilityWindowInfo.TYPE_INPUT_METHOD) { window.recycle();continue }
            val root=window.root
            if(root!=null) { collect(root,out);root.recycle() }
            window.recycle()
        }
        val value=out.toString().trim().takeLast(MAX_CHARS)
        if(value!=text) { text=value;generation++ }
    }

    private fun collect(node:AccessibilityNodeInfo,out:StringBuilder) {
        if(node.packageName?.toString()==packageName || node.isEditable || node.isPassword) return
        if(node.isVisibleToUser) node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.append(it).append('\n') }
        for(i in 0 until node.childCount) {
            val child=node.getChild(i) ?: continue
            collect(child,out)
            child.recycle()
        }
    }

    private fun clear() { if(text.isNotEmpty()) { text="";generation++ } }

    companion object {
        private const val MAX_CHARS=600
        @Volatile private var active:ScreenContextService?=null
        @Volatile var text=""
            private set
        @Volatile var generation=0
            private set
        fun enabled()=active!=null
    }
}
