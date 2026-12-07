package com.nnoidea.fitnez2.ui.common

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView

/**
 * Core validated input logic. Handles:
 * 1. Clear on focus (save current value as placeholder)
 * 2. Restore on blur if empty
 * 3. Validate on blur - revert if invalid
 * 4. Clear focus when keyboard dismissed
 * 5. Canonicalize numeric values (e.g., "01" -> "1")
 */
@Composable
internal fun <T> SmartValidatedInput(
    value: String,
    validate: (String) -> T?,
    inputFilter: (String) -> Boolean,
    onValidChange: (T) -> Unit,
    onRawValueChange: ((String) -> Unit)? = null,
    content: @Composable (
        state: TextFieldState,
        inputTransformation: InputTransformation,
        placeholder: String,
        interactionSource: MutableInteractionSource,
        isFocused: Boolean
    ) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val textFieldState = rememberTextFieldState(initialText = value)
    val inputTransformation = remember(inputFilter) {
        InputTransformation {
            if (!inputFilter(asCharSequence().toString())) {
                revertAllChanges()
            }
        }
    }
    var savedValue by remember { mutableStateOf("") }
    var wasFocused by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val view = LocalView.current

    // Clear focus when keyboard dismissed
    LaunchedEffect(isKeyboardVisible) {
        if (!isKeyboardVisible && isFocused) {
            focusManager.clearFocus()
        }
    }

    // Sync with upstream value when not focused
    LaunchedEffect(value) {
        if (!isFocused && textFieldState.text.toString() != value) {
            textFieldState.setTextAndPlaceCursorAtEnd(value)
        }
    }

    val currentValidate by rememberUpdatedState(validate)
    val currentOnValidChange by rememberUpdatedState(onValidChange)

    // Focus/Unfocus behavior
    LaunchedEffect(isFocused) {
        if (isFocused) {
            // Focus gained - save and clear
            InputDefaults.performFocusHaptic(view)
            savedValue = textFieldState.text.toString()
            textFieldState.clearText()
            wasFocused = true
        } else if (wasFocused) {
            // Focus lost - validate and commit or revert
            wasFocused = false

            val rawText = textFieldState.text.toString()
            if (rawText.isEmpty()) {
                // Empty -> restore saved value
                textFieldState.setTextAndPlaceCursorAtEnd(savedValue)
                return@LaunchedEffect
            }

            // Canonicalize (remove leading zeros, format decimals)
            var effectiveValue = rawText
            effectiveValue.toDoubleOrNull()?.let { num ->
                effectiveValue = if (num % 1.0 == 0.0) {
                    num.toInt().toString()
                } else {
                    num.toString()
                }
            }

            // Validate
            val validated = currentValidate(effectiveValue)
            if (validated != null) {
                // Valid -> commit
                textFieldState.setTextAndPlaceCursorAtEnd(effectiveValue)
                if (effectiveValue != value) {
                    InputDefaults.performCommitHaptic(view)
                    currentOnValidChange(validated)
                }
            } else {
                // Invalid -> revert (tooltip already shown by ValidateAndCorrect)
                InputDefaults.performErrorHaptic(view)
                textFieldState.setTextAndPlaceCursorAtEnd(savedValue)
            }
        }
    }

    // Report raw value on initial composition, when synced from upstream, and on typing
    val currentOnRawValueChange by rememberUpdatedState(onRawValueChange)
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { currentOnRawValueChange?.invoke(it) }
    }

    content(textFieldState, inputTransformation, savedValue, interactionSource, isFocused)
}
