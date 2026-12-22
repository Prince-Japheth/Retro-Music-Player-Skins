package com.retrodeck.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Asks for a Play Store rating, politely. Google never tells an app whether someone has already rated
 * it, so this works around that: the in-app sheet is Google's own (if the person has rated before it shows
 * their existing rating instead of a blank form) and it is shown at most twice, weeks apart, after real use.
 * Tapping "Rate" in the menu (or finishing the sheet) retires the menu chip and every later nudge.
 */
object RateApp {
    private const val FILE = "rate"
    private const val DAY = 24L * 60 * 60 * 1000

    private fun prefs(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun rated(c: Context) = prefs(c).getBoolean("rated", false)

    /** Counts a launch (once per process) and remembers that something has actually been played. */
    fun noteUse(c: Context, played: Boolean) {
        val p = prefs(c)
        val e = p.edit()
        if (p.getLong("first", 0L) == 0L) e.putLong("first", System.currentTimeMillis())
        if (!launchCounted) { launchCounted = true; e.putInt("launches", p.getInt("launches", 0) + 1) }
        if (played) e.putBoolean("played", true)
        e.apply()
    }

    private var launchCounted = false

    fun shouldPrompt(c: Context): Boolean {
        val p = prefs(c)
        if (p.getBoolean("rated", false) || !p.getBoolean("played", false)) return false
        val now = System.currentTimeMillis()
        val asked = p.getInt("asked", 0)
        return p.getInt("launches", 0) >= 3 &&
            now - p.getLong("first", now) >= 2 * DAY &&
            asked < 2 &&
            now - p.getLong("last_ask", 0L) >= 21 * DAY
    }

    /** Google's in-app review sheet. Whatever happens, count it as asked so nobody is nagged. */
    fun askInApp(activity: Activity) {
        prefs(activity).edit().putInt("asked", prefs(activity).getInt("asked", 0) + 1).putLong("last_ask", System.currentTimeMillis()).apply()
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { req ->
            if (req.isSuccessful) manager.launchReviewFlow(activity, req.result)
        }
    }

    /** The "Rate" chip: opens the store page and stops asking. */
    fun openStore(c: Context) {
        prefs(c).edit().putBoolean("rated", true).apply()
        val id = c.packageName
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { c.startActivity(i) }.onFailure {
            runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
