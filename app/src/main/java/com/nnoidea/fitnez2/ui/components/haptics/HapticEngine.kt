package com.nnoidea.fitnez2.ui.components.haptics

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** Explicit feedback for custom interactions. Standard Compose controls handle their own feedback. */
@JvmInline
value class HapticEngine(private val feedback: HapticFeedback) {
    fun tap() = feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
    fun confirm() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)
    fun reject() = feedback.performHapticFeedback(HapticFeedbackType.Reject)
    fun longPress() = feedback.performHapticFeedback(HapticFeedbackType.LongPress)
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
    fun frequentTick() = feedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    fun threshold() = feedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    fun gestureEnd() = feedback.performHapticFeedback(HapticFeedbackType.GestureEnd)

    companion object {
        val current: HapticEngine
            @Composable get() = HapticEngine(LocalHapticFeedback.current)
    }
}
