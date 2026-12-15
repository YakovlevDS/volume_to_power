package io.github.yakovlevds.volpower

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val sp by lazy { getSharedPreferences("p", Context.MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var keyBtn: Button
    private lateinit var modeBtn: Button

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad * 2, pad, pad) }
        status = TextView(this).apply { textSize = 18f }
        val open = Button(this).apply { text = "Відкрити налаштування спеціальних можливостей"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
        val remap = Switch(this).apply { text = "Кнопка гучності вмикає/вимикає екран"; isChecked = sp.getBoolean("on", true)
            setOnCheckedChangeListener { _, v -> sp.edit().putBoolean("on", v).apply() } }
        keyBtn = Button(this).apply { setOnClickListener {
            sp.edit().putString("key", if (sp.getString("key", "down") == "down") "up" else "down").apply(); refresh() } }
        modeBtn = Button(this).apply { setOnClickListener {
            sp.edit().putString("mode", if (sp.getString("mode", "long") == "long") "short" else "long").apply(); refresh() } }
        val awake = Switch(this).apply { text = "Не вимикати екран взагалі"; isChecked = sp.getBoolean("awake", false)
            setOnCheckedChangeListener { _, v -> sp.edit().putBoolean("awake", v).apply() } }
        val hint = TextView(this).apply { textSize = 13f
            text = "Фізична кнопка живлення працює як раніше: застосунок лише додає керування кнопкою гучності. " +
                   "«Не вимикати екран» швидше розряджає батарею." }
        listOf(status, open, remap, keyBtn, modeBtn, awake, hint).forEach {
            root.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = pad / 2 }) }
        setContentView(root)
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains(packageName) == true
        status.text = if (enabled) "Служба увімкнена" else "Служба вимкнена: увімкніть «Volume Power» у спеціальних можливостях"
        keyBtn.text = "Кнопка: " + if (sp.getString("key", "down") == "down") "гучність −" else "гучність +"
        modeBtn.text = "Жест: " + if (sp.getString("mode", "long") == "long") "довге натискання (коротке регулює гучність)" else "одне натискання"
    }
}
