package com.retrodeck.app.ui.render

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.retrodeck.app.SkinPrefs

/**
 * Provides crisp hardware haptics for tactile controls across all 10 RetroDeck skins.
 */
object TactileEngine {
    private val initLock = Any()

    @Volatile private var initialized = false
    @Volatile private var vibrator: Vibrator? = null

    fun init(context: Context) {
        if (initialized) return
        synchronized(initLock) {
            if (initialized) return
            val appCtx = context.applicationContext

            vibrator = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            }.getOrNull()

            initialized = true
        }
    }

    fun playPress(view: View, heavy: Boolean = false) {
        if (!initialized) init(view.context)
        if (!SkinPrefs.flag("haptics_off")) {
            vibrateEffect(
                view = view,
                predefinedId = if (heavy) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK,
                oneShotMs = if (heavy) 30L else 18L,
                amplitude = if (heavy) 250 else 195,
                fallbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
            )
        }
    }

    fun playRelease(view: View, heavy: Boolean = false) {
        if (!initialized) init(view.context)
        if (!SkinPrefs.flag("haptics_off")) {
            val fallback = if (Build.VERSION.SDK_INT >= 27) {
                HapticFeedbackConstants.VIRTUAL_KEY_RELEASE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            vibrateEffect(
                view = view,
                predefinedId = if (heavy) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK,
                oneShotMs = if (heavy) 14L else 10L,
                amplitude = if (heavy) 145 else 110,
                fallbackConstant = fallback,
            )
        }
    }

    fun playTick(view: View) {
        if (!initialized) init(view.context)
        if (!SkinPrefs.flag("haptics_off")) {
            vibrateEffect(
                view = view,
                predefinedId = VibrationEffect.EFFECT_TICK,
                oneShotMs = 10L,
                amplitude = 145,
                fallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            )
        }
    }

    private fun vibrateEffect(
        view: View,
        predefinedId: Int,
        oneShotMs: Long,
        amplitude: Int,
        fallbackConstant: Int,
    ) {
        val vib = vibrator
        if (vib == null || !vib.hasVibrator()) {
            view.performHapticFeedback(fallbackConstant)
            return
        }
        val didHardware = runCatching {
            val effect = if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vib.areAllEffectsSupported(predefinedId) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES
            ) {
                VibrationEffect.createPredefined(predefinedId)
            } else {
                VibrationEffect.createOneShot(oneShotMs, amplitude)
            }
            vib.vibrate(effect)
        }.isSuccess
        if (!didHardware) {
            view.performHapticFeedback(fallbackConstant)
        }
    }
}
