package com.nnoidea.fitnez2.ui.common

sealed interface UiSignal {
    data class ScrollToRecord(val recordId: String) : UiSignal
    data object DatabaseSeeded : UiSignal
}
