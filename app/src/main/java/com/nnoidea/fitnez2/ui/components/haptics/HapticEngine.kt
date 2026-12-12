package com.nnoidea.fitnez2.ui.components.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/** Android 12+ touch feedback. Unsupported compositions use Android's predefined effects. */
object HapticEngine {

    private fun getVibrator(context: Context): Vibrator? {
        return try {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } catch (_: Throwable) {
            null
        }
    }

    private fun vibrateEffect(vibrator: Vibrator?, effect: VibrationEffect): Boolean {
        return try {
            if (vibrator == null || !vibrator.hasVibrator()) return false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    // Android silently drops the entire composition when even one primitive is missing.
    private inline fun playComposition(
        context: Context,
        fallback: Int,
        first: Int,
        second: Int? = null,
        build: () -> VibrationEffect
    ): Boolean {
        val vibrator = getVibrator(context) ?: return false
        val played = try {
            val supported = if (second == null) {
                vibrator.areAllPrimitivesSupported(first)
            } else {
                vibrator.areAllPrimitivesSupported(first, second)
            }
            supported && vibrateEffect(vibrator, build())
        } catch (_: RuntimeException) {
            false
        }
        return played || vibrateEffect(vibrator, VibrationEffect.createPredefined(fallback))
    }

    fun playPrimitive(context: Context, primitiveId: Int, scale: Float): Boolean {
        val fallback = when (primitiveId) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
            VibrationEffect.Composition.PRIMITIVE_TICK,
            VibrationEffect.Composition.PRIMITIVE_SPIN -> VibrationEffect.EFFECT_TICK
            VibrationEffect.Composition.PRIMITIVE_THUD -> VibrationEffect.EFFECT_HEAVY_CLICK
            else -> VibrationEffect.EFFECT_CLICK
        }
        return playComposition(context, fallback, primitiveId) {
            VibrationEffect.startComposition().addPrimitive(primitiveId, scale.coerceIn(0.1f, 1f)).compose()
        }
    }

    /**
     * Plays a crisp, light hardware click for button/card taps.
     */
    fun performClick(context: Context, scale: Float = 0.5f) {
        playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_CLICK, scale)
    }

    /**
     * Plays a two-stage Spring Snap (quick rise swell + tactile click) for threshold crossings.
     */
    fun performSpringSnap(context: Context, scale: Float = HapticDefaults.PopScale) {
        val clampedScale = scale.coerceIn(0.1f, 1.0f)
        val rise = VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        playComposition(context, VibrationEffect.EFFECT_HEAVY_CLICK, rise, click) {
            VibrationEffect.startComposition()
                .addPrimitive(rise, (0.7f * clampedScale).coerceAtLeast(0.1f))
                .addPrimitive(click, clampedScale, 16)
                .compose()
        }
    }

    fun performClockBack(context: Context, scale: Float = HapticDefaults.SwipeTickScale) {
        playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.7f * scale.coerceIn(0.1f, 1f))
    }

    /**
     * Standard view-based affirmative confirmation (e.g. dialog confirm, item commit).
     */
    fun performConfirm(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
    }

    /**
     * Standard view-based error or reject feedback (e.g. validation error, illegal action).
     */
    fun performReject(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.REJECT, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
    }

    /**
     * Standard view-based gesture start feedback.
     */
    fun performGestureStart(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.GESTURE_START, 0)
        }
    }

    /**
     * Standard view-based clock tick feedback for sliders, charts, and step toggles.
     */
    fun performClockTick(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.CLOCK_TICK, 0)
        }
    }

    /**
     * Standard view-based keyboard tap feedback.
     */
    fun performKeyboardTap(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP, 0)
        }
    }

    /**
     * Plays a raw Android [HapticFeedbackConstants] value through the unified [HapticEngine].
     */
    fun performViewFeedback(view: View?, feedbackConstant: Int) {
        view?.let {
            performViewHaptic(it, feedbackConstant, 0)
        }
    }

    /**
     * Full execution dispatcher for configured [PopHapticMode] threshold POPs.
     */
    fun executePopMode(
        context: Context,
        view: View?,
        mode: PopHapticMode,
        scale: Float,
        durationMs: Long = 50L,
        amplitude: Int = 255,
        ignoreViewSetting: Boolean = true
    ) {
        val flags = if (ignoreViewSetting) HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING else 0
        val clampedScale = scale.coerceIn(0.1f, 1.0f)

        when (mode) {
            PopHapticMode.SPRING_SNAP -> performSpringSnap(context, clampedScale)
            PopHapticMode.PRIMITIVE_THUD -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_THUD, clampedScale)
            PopHapticMode.LINEAGE_COMPOUND,
            PopHapticMode.PRIMITIVE_CLICK,
            PopHapticMode.DOUBLE_PRIMITIVE_CLICK,
            PopHapticMode.EFFECT_HEAVY_CLICK,
            PopHapticMode.EFFECT_POP,
            PopHapticMode.STRONG_POP,
            PopHapticMode.DOUBLE_PULSE -> executePrimitivePop(context, mode, clampedScale, durationMs, amplitude)
            PopHapticMode.GESTURE_THRESHOLD,
            PopHapticMode.CONFIRM,
            PopHapticMode.REJECT,
            PopHapticMode.LONG_PRESS -> executeViewPop(view, mode, flags)
            PopHapticMode.NONE -> { /* Silent */ }
        }
    }

    private fun executePrimitivePop(
        context: Context,
        mode: PopHapticMode,
        clampedScale: Float,
        durationMs: Long,
        amplitude: Int
    ) {
        when (mode) {
            PopHapticMode.LINEAGE_COMPOUND, PopHapticMode.DOUBLE_PRIMITIVE_CLICK -> {
                val compound = mode == PopHapticMode.LINEAGE_COMPOUND
                val click = VibrationEffect.Composition.PRIMITIVE_CLICK
                val first = if (compound) VibrationEffect.Composition.PRIMITIVE_TICK else click
                playComposition(context, VibrationEffect.EFFECT_DOUBLE_CLICK, first, click) {
                    VibrationEffect.startComposition()
                        .addPrimitive(first, clampedScale)
                        .addPrimitive(click, clampedScale, if (compound) 52 else 40)
                        .compose()
                }
            }
            PopHapticMode.PRIMITIVE_CLICK -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_CLICK, clampedScale)
            PopHapticMode.EFFECT_HEAVY_CLICK -> vibratePredefined(context, PopHapticMode.EFFECT_HEAVY_CLICK)
            PopHapticMode.EFFECT_POP -> vibratePredefined(context, PopHapticMode.EFFECT_POP)
            PopHapticMode.STRONG_POP -> {
                val amp = (amplitude * clampedScale).toInt().coerceIn(1, 255)
                vibrateEffect(getVibrator(context), VibrationEffect.createOneShot(durationMs, amp))
            }
            PopHapticMode.DOUBLE_PULSE -> {
                val amp = (amplitude * clampedScale).toInt().coerceIn(1, 255)
                val effect = VibrationEffect.createWaveform(longArrayOf(0, 20, 25, 25), intArrayOf(0, amp, 0, amp), -1)
                vibrateEffect(getVibrator(context), effect)
            }
            else -> Unit
        }
    }

    private fun executeViewPop(view: View?, mode: PopHapticMode, flags: Int) {
        val targetView = view ?: return
        val constant = when (mode) {
            PopHapticMode.GESTURE_THRESHOLD ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                } else {
                    HapticFeedbackConstants.CONFIRM
                }
            PopHapticMode.CONFIRM -> HapticFeedbackConstants.CONFIRM
            PopHapticMode.REJECT -> HapticFeedbackConstants.REJECT
            PopHapticMode.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            else -> return
        }
        performViewHaptic(targetView, constant, flags)
    }

    /**
     * Full execution dispatcher for configured [SliderTickMode] continuous ticks.
     */
    fun executeSliderTickMode(
        context: Context,
        view: View?,
        mode: SliderTickMode,
        scale: Float,
        ignoreViewSetting: Boolean = true
    ) {
        val flags = if (ignoreViewSetting) HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING else 0
        val clampedScale = scale.coerceIn(0.1f, 1.0f)

        when (mode) {
            SliderTickMode.PRIMITIVE_LOW_TICK -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_LOW_TICK, clampedScale)
            SliderTickMode.PRIMITIVE_TICK -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_TICK, clampedScale)
            SliderTickMode.PRIMITIVE_SPIN -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_SPIN, clampedScale)
            SliderTickMode.EFFECT_TICK -> vibratePredefined(context, SliderTickMode.EFFECT_TICK)
            SliderTickMode.MICRO_PULSE -> {
                val amp = (120 * clampedScale).toInt().coerceIn(10, 255)
                vibrateEffect(getVibrator(context), VibrationEffect.createOneShot(10L, amp))
            }
            SliderTickMode.LINEAGE_SLIDER_TICK,
            SliderTickMode.SEGMENT_TICK,
            SliderTickMode.SEGMENT_FREQUENT_TICK,
            SliderTickMode.CLOCK_TICK -> executeViewSliderTick(view, mode, flags)
            SliderTickMode.NONE -> { /* Silent */ }
        }
    }

    private fun executeViewSliderTick(view: View?, mode: SliderTickMode, flags: Int) {
        val targetView = view ?: return
        val constant = when (mode) {
            SliderTickMode.LINEAGE_SLIDER_TICK -> 23
            SliderTickMode.SEGMENT_TICK ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            SliderTickMode.SEGMENT_FREQUENT_TICK ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            SliderTickMode.CLOCK_TICK -> HapticFeedbackConstants.CLOCK_TICK
            else -> return
        }
        performViewHaptic(targetView, constant, flags)
    }

    /**
     * Resolves and plays a prebaked [VibrationEffect]. Wrapped in try/catch because
     * an id the running platform does not recognise throws from createPredefined.
     */
    private fun vibratePredefined(context: Context, mode: PopHapticMode) {
        val id = predefinedEffectId(mode) ?: return
        try {
            vibrateEffect(getVibrator(context), VibrationEffect.createPredefined(id))
        } catch (_: Throwable) { /* Unsupported on this platform */ }
    }

    private fun vibratePredefined(context: Context, mode: SliderTickMode) {
        val id = predefinedEffectId(mode) ?: return
        try {
            vibrateEffect(getVibrator(context), VibrationEffect.createPredefined(id))
        } catch (_: Throwable) { /* Unsupported on this platform */ }
    }

    private fun performViewHaptic(view: View, feedbackConstant: Int, flags: Int) {
        try {
            view.performHapticFeedback(feedbackConstant, flags)
        } catch (_: Throwable) {
            try {
                view.performHapticFeedback(feedbackConstant)
            } catch (_: Throwable) {}
        }
    }
}
