package io.github.yakovlevds.volpower

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

@Suppress("DEPRECATION")
class KeyService : AccessibilityService() {
    private val h = Handler(Looper.getMainLooper())
    private var fired = false
    private var awakeLock: PowerManager.WakeLock? = null
    private var sp: SharedPreferences? = null
    private val fire = Runnable { fired = true; toggle() }
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, k -> if (k == "awake") applyAwake() }

    override fun onServiceConnected() {
        sp = getSharedPreferences("p", Context.MODE_PRIVATE).also { it.registerOnSharedPreferenceChangeListener(listener) }
        applyAwake()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        sp?.unregisterOnSharedPreferenceChangeListener(listener)
        awakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    // «Не засинати»: тримаємо повний wake lock, поки служба працює і опція ввімкнена
    private fun applyAwake() {
        val on = sp?.getBoolean("awake", false) == true
        if (on && awakeLock == null) {
            val pm = getSystemService(PowerManager::class.java)
            awakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK, "volpower:awake").also { it.acquire() }
        } else if (!on) {
            awakeLock?.let { if (it.isHeld) it.release() }
            awakeLock = null
        }
    }

    private fun toggle() {
        val pm = getSystemService(PowerManager::class.java)
        if (pm.isInteractive) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "volpower:wake").acquire(3000)
        }
    }

    override fun onKeyEvent(e: KeyEvent): Boolean {
        val p = sp ?: return false
        val up = p.getString("key", "down") == "up"
        val want = if (up) KeyEvent.KEYCODE_VOLUME_UP else KeyEvent.KEYCODE_VOLUME_DOWN
        if (!p.getBoolean("on", true) || e.keyCode != want) return false

        if (p.getString("mode", "long") == "short") {      // одне натискання = сон/пробудження
            if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) toggle()
            return true
        }
        when (e.action) {                                   // довге натискання = сон/пробудження, коротке = гучність
            KeyEvent.ACTION_DOWN -> if (e.repeatCount == 0) { fired = false; h.postDelayed(fire, 600) }
            KeyEvent.ACTION_UP -> {
                h.removeCallbacks(fire)
                if (!fired) getSystemService(AudioManager::class.java).adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI)
            }
        }
        return true
    }
}
