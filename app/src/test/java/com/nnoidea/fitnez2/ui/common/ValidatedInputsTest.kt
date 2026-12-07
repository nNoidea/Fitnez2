package com.nnoidea.fitnez2.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ValidatedInputsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setsInput_validNumber_triggersOnValidChange() {
        var committedSets by mutableIntStateOf(3)

        composeRule.setContent {
            Column {
                SetsInput(
                    value = committedSets.toString(),
                    onValidChange = { committedSets = it }
                ) { state, inputTransformation, _, interactionSource, _ ->
                    BasicTextField(
                        state = state,
                        inputTransformation = inputTransformation,
                        interactionSource = interactionSource,
                        modifier = Modifier.testTag("sets_field")
                    )
                }
                BasicTextField(
                    state = rememberTextFieldState(),
                    modifier = Modifier.testTag("other_field")
                )
            }
        }

        // Tap field, type new valid number
        composeRule.onNodeWithTag("sets_field").performClick()
        composeRule.onNodeWithTag("sets_field").performTextReplacement("5")
        composeRule.waitForIdle()

        // Transfer focus to other_field to trigger blur
        composeRule.onNodeWithTag("other_field").performClick()
        composeRule.waitForIdle()

        assertEquals(5, committedSets)
    }

    @Test
    fun repsInput_validNumber_triggersOnValidChange() {
        var committedReps by mutableIntStateOf(10)

        composeRule.setContent {
            Column {
                RepsInput(
                    value = committedReps.toString(),
                    onValidChange = { committedReps = it }
                ) { state, inputTransformation, _, interactionSource, _ ->
                    BasicTextField(
                        state = state,
                        inputTransformation = inputTransformation,
                        interactionSource = interactionSource,
                        modifier = Modifier.testTag("reps_field")
                    )
                }
                BasicTextField(
                    state = rememberTextFieldState(),
                    modifier = Modifier.testTag("other_field")
                )
            }
        }

        composeRule.onNodeWithTag("reps_field").performClick()
        composeRule.onNodeWithTag("reps_field").performTextReplacement("12")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("other_field").performClick()
        composeRule.waitForIdle()

        assertEquals(12, committedReps)
    }

    @Test
    fun weightInput_validDecimal_triggersOnValidChange() {
        var committedWeight by mutableDoubleStateOf(75.0)

        composeRule.setContent {
            Column {
                WeightInput(
                    value = committedWeight,
                    onValidChange = { committedWeight = it }
                ) { state, inputTransformation, _, interactionSource, _ ->
                    BasicTextField(
                        state = state,
                        inputTransformation = inputTransformation,
                        interactionSource = interactionSource,
                        modifier = Modifier.testTag("weight_field")
                    )
                }
                BasicTextField(
                    state = rememberTextFieldState(),
                    modifier = Modifier.testTag("other_field")
                )
            }
        }

        composeRule.onNodeWithTag("weight_field").performClick()
        composeRule.onNodeWithTag("weight_field").performTextReplacement("82.5")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("other_field").performClick()
        composeRule.waitForIdle()

        assertEquals(82.5, committedWeight, 0.01)
    }

    @Test
    fun setsInput_singleKeystroke_reportsRawValueExactlyOnce() {
        var committedSets by mutableIntStateOf(3)
        val rawValues = mutableListOf<String>()

        composeRule.setContent {
            SetsInput(
                value = committedSets.toString(),
                onValidChange = { committedSets = it },
                onRawValueChange = { rawValues += it }
            ) { state, inputTransformation, _, interactionSource, _ ->
                BasicTextField(
                    state = state,
                    inputTransformation = inputTransformation,
                    interactionSource = interactionSource,
                    modifier = Modifier.testTag("sets_field")
                )
            }
        }

        composeRule.onNodeWithTag("sets_field").performClick()
        composeRule.waitForIdle()
        rawValues.clear()

        composeRule.onNodeWithTag("sets_field").performTextReplacement("7")
        composeRule.waitForIdle()

        assertEquals(listOf("7"), rawValues)
    }

    @Test
    fun setsInput_typedDecimalPoint_isAcceptedAndCanonicalizedOnBlur() {
        var committedSets by mutableIntStateOf(3)
        val rawValues = mutableListOf<String>()

        composeRule.setContent {
            Column {
                SetsInput(
                    value = committedSets.toString(),
                    onValidChange = { committedSets = it },
                    onRawValueChange = { rawValues += it }
                ) { state, inputTransformation, _, interactionSource, _ ->
                    BasicTextField(
                        state = state,
                        inputTransformation = inputTransformation,
                        interactionSource = interactionSource,
                        modifier = Modifier.testTag("sets_field")
                    )
                }
                BasicTextField(
                    state = rememberTextFieldState(),
                    modifier = Modifier.testTag("other_field")
                )
            }
        }

        composeRule.onNodeWithTag("sets_field").performClick()
        composeRule.waitForIdle()
        rawValues.clear()

        // ValidateAndCorrect.sets() is documented to accept "5.0" -> 5
        composeRule.onNodeWithTag("sets_field").performTextReplacement("5.0")
        composeRule.waitForIdle()

        assertEquals(listOf("5.0"), rawValues)

        composeRule.onNodeWithTag("other_field").performClick()
        composeRule.waitForIdle()

        assertEquals(5, committedSets)
    }

    @Test
    fun setsInput_letters_stillRejected() {
        var committedSets by mutableIntStateOf(3)
        val rawValues = mutableListOf<String>()

        composeRule.setContent {
            SetsInput(
                value = committedSets.toString(),
                onValidChange = { committedSets = it },
                onRawValueChange = { rawValues += it }
            ) { state, inputTransformation, _, interactionSource, _ ->
                BasicTextField(
                    state = state,
                    inputTransformation = inputTransformation,
                    interactionSource = interactionSource,
                    modifier = Modifier.testTag("sets_field")
                )
            }
        }

        composeRule.onNodeWithTag("sets_field").performClick()
        composeRule.waitForIdle()
        rawValues.clear()

        composeRule.onNodeWithTag("sets_field").performTextReplacement("abc")
        composeRule.waitForIdle()

        assertEquals(emptyList<String>(), rawValues)
    }
}
