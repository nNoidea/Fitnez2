package com.nnoidea.fitnez2.ui.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.FontMode
import com.nnoidea.fitnez2.core.RotationMode
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.localization.EnStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.service.SettingsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

const val DEVELOPER_OPTIONS_UNLOCK_TAPS = 10

class GlobalUiState(
    val scope: CoroutineScope,
    private val settingsService: SettingsService
) {
    // State: Day Change Tracker Key (invalidated automatically at midnight or rollover hour)
    var midnightTransitionTimestamp by mutableLongStateOf(System.currentTimeMillis())
        private set

    var isScrollToTopButtonVisible by mutableStateOf(false)

    // State: Night Mode Rollover Hour (0 = standard midnight, 1..12 = rollover hour)
    var nightModeHour by androidx.compose.runtime.mutableIntStateOf(0)

    init {
        startDayChangeTracker()
    }

    private fun startDayChangeTracker() {
        scope.launch {
            while (true) {
                val delayMillis = getMillisUntilNextRollover(nightModeHour)
                kotlinx.coroutines.delay(delayMillis)
                midnightTransitionTimestamp = System.currentTimeMillis()
            }
        }
    }

    private fun getMillisUntilNextRollover(rolloverHour: Int): Long {
        val calendar = java.util.Calendar.getInstance()
        val now = calendar.timeInMillis
        calendar.set(java.util.Calendar.HOUR_OF_DAY, rolloverHour)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        if (calendar.timeInMillis <= now) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return (calendar.timeInMillis - now).coerceAtLeast(1000)
    }

    // State: Rotation Mode
    var rotationMode by mutableStateOf(RotationMode.SYSTEM)

    // State: Font Mode
    var fontMode by mutableStateOf(FontMode.ROUNDED)

    // State: Dismissed per-place tutorials
    var dismissedTutorials by mutableStateOf<Set<String>>(emptySet())

    // State: Developer Options visibility (unlocked via 10 version taps)
    var developerOptionsEnabled by mutableStateOf(false)
    private var versionTapCount = 0

    // Tracks optimistic writes in flight so stale DataStore emissions cannot revert them.
    private val pendingPersistedKeys = mutableMapOf<String, Int>()
    private val persistMutex = Mutex()

    private fun persist(key: String, write: suspend () -> Unit) {
        pendingPersistedKeys[key] = (pendingPersistedKeys[key] ?: 0) + 1
        scope.launch {
            try {
                persistMutex.withLock { write() }
            } finally {
                val remaining = (pendingPersistedKeys[key] ?: 1) - 1
                if (remaining <= 0) {
                    pendingPersistedKeys.remove(key)
                } else {
                    pendingPersistedKeys[key] = remaining
                }
            }
        }
    }

    internal fun applyPersisted(key: String, apply: () -> Unit) {
        if ((pendingPersistedKeys[key] ?: 0) == 0) {
            apply()
        }
    }

    fun resetVersionTapCount() {
        versionTapCount = 0
    }

    fun switchDeveloperOptionsEnabled(enabled: Boolean) {
        developerOptionsEnabled = enabled
        if (!enabled) {
            versionTapCount = 0
        }
        persist(KEY_DEVELOPER_OPTIONS) {
            settingsService.setDeveloperOptionsEnabled(enabled)
        }
    }

    /**
     * Records a tap on the app version item in the side panel.
     * Returns true on the 10th tap when developer options transitions from hidden to enabled.
     */
    fun onVersionButtonTapped(): Boolean {
        if (developerOptionsEnabled) {
            showSnackbar(globalLocalization.labelDeveloperOptionsAlreadyEnabled, inOverlay = true)
            return false
        }
        versionTapCount++
        val remaining = DEVELOPER_OPTIONS_UNLOCK_TAPS - versionTapCount
        return when {
            remaining <= 0 -> {
                versionTapCount = 0
                switchDeveloperOptionsEnabled(true)
                showSnackbar(globalLocalization.labelDeveloperOptionsEnabled, inOverlay = true)
                true
            }
            remaining in 1..4 -> {
                showSnackbar(globalLocalization.labelDeveloperOptionsStepsAway(remaining), inOverlay = true)
                false
            }
            else -> false
        }
    }

    fun dismissTutorial(id: TutorialId) {
        dismissedTutorials = dismissedTutorials + id.tag
        persist(KEY_DISMISSED_TUTORIALS) {
            settingsService.dismissTutorial(id.tag)
        }
    }

    fun resetTutorials() {
        dismissedTutorials = emptySet()
        persist(KEY_DISMISSED_TUTORIALS) {
            settingsService.resetTutorials()
        }
    }

    fun switchLanguage(newLanguage: EnStrings?) {
        LocalizationManager.setLanguage(newLanguage)
        persist(KEY_LANGUAGE) {
            settingsService.setLanguageCode(newLanguage?.appLocale?.language)
        }
    }

    fun switchWeightUnit(unit: String) {
        weightUnit = unit
        persist(KEY_WEIGHT_UNIT) {
            settingsService.setWeightUnit(unit)
        }
    }

    fun switchRotationMode(mode: String) {
        rotationMode = mode
        persist(KEY_ROTATION_MODE) {
            settingsService.setRotationMode(mode)
        }
    }

    fun switchFontMode(mode: String) {
        fontMode = mode
        persist(KEY_FONT_MODE) {
            settingsService.setFontMode(mode)
        }
    }

    fun switchNightModeHour(hour: Int) {
        nightModeHour = hour
        midnightTransitionTimestamp = System.currentTimeMillis()
        persist(KEY_NIGHT_MODE_HOUR) {
            settingsService.setNightModeHour(hour)
        }
    }

    // State: Is any overlay (Drawer, Dialog, etc.) currently masking the main content?
    var isOverlayOpen by mutableStateOf(false)

    // State: Selected Language
    val selectedLanguage: EnStrings?
        get() = LocalizationManager.selectedLanguage

    // State: Weight Unit
    var weightUnit by mutableStateOf("kg")

    // State: BottomSheet Offset for Snackbars
    var snackbarBottomInset by mutableStateOf(0.dp)

    // State: BottomSheet Hide (for auto-hide on scroll)
    var isBottomSheetHidden by mutableStateOf(false)

    // State: Active card drag-to-reorder gesture (blocks side-panel edge/content swipes)
    var isDragReorderActive by mutableStateOf(false)

    // Signals: One-off events (e.g. ScrollToTop). Buffered so emitSignal never
    // suspends the caller: collectors live on the Main/test dispatcher, and a
    // zero-buffer emit from the main thread would deadlock under a queued
    // (StandardTestDispatcher) test clock.
    private val _signalFlow = MutableSharedFlow<UiSignal>(extraBufferCapacity = 64)
    val signalFlow = _signalFlow.asSharedFlow()

    suspend fun emitSignal(signal: UiSignal) {
        _signalFlow.emit(signal)
    }

    // State: Snackbar triggered from inside the side panel (renders above the drawer footer)
    var isSnackbarOverDrawer by mutableStateOf(false)
        private set

    // Snackbar State
    val snackbarHostState = SnackbarHostState()
    private var currentSnackbarJob: Job? = null

    fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        withDismissAction: Boolean = false,
        duration: SnackbarDuration = SnackbarDuration.Short,
        inOverlay: Boolean = false,
        onActionPerformed: () -> Unit = {}
    ) {
        currentSnackbarJob?.cancel()
        isSnackbarOverDrawer = inOverlay
        currentSnackbarJob = scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                withDismissAction = withDismissAction,
                duration = duration
            )
            if (result == SnackbarResult.ActionPerformed) {
                onActionPerformed()
            }
        }
    }

    internal companion object {
        const val KEY_LANGUAGE = "language"
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_ROTATION_MODE = "rotation_mode"
        const val KEY_FONT_MODE = "font_mode"
        const val KEY_NIGHT_MODE_HOUR = "night_mode_hour"
        const val KEY_DISMISSED_TUTORIALS = "dismissed_tutorials"
        const val KEY_DEVELOPER_OPTIONS = "developer_options"
    }
}
