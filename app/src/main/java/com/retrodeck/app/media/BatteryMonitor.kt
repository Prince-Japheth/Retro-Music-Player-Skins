package com.retrodeck.app.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Battery(val percent: Int, val charging: Boolean)

/** The phone's real battery level, for skins whose screens show a battery gauge. */
object BatteryMonitor {
    private val _state = MutableStateFlow(Battery(100, false))
    val state: StateFlow<Battery> = _state.asStateFlow()

    fun start(context: Context) {
        val sticky = context.applicationContext.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { update(i) }
        }, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.let(::update)
    }

    private fun update(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val b = Battery(
            percent = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else _state.value.percent,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
        )
        if (b != _state.value) _state.value = b
    }
}
