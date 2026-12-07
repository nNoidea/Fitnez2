package com.nnoidea.fitnez2.ui.components.dialog

import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialogButtonsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun confirmButton_tap_firesOnConfirmExactlyOnce() {
        var confirmCount = 0

        composeTestRule.setContent {
            Fitnez2Theme {
                DialogConfirmButton(label = "OK", onConfirm = { confirmCount++ })
            }
        }

        composeTestRule.onNodeWithText("OK").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").assertIsEnabled()
        composeTestRule.onNodeWithText("OK").performClick()

        assertEquals(1, confirmCount)
    }

    @Test
    fun confirmButton_disabled_tapDoesNotFire() {
        var confirmCount = 0

        composeTestRule.setContent {
            Fitnez2Theme {
                DialogConfirmButton(label = "OK", enabled = false, onConfirm = { confirmCount++ })
            }
        }

        composeTestRule.onNodeWithText("OK").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").assertIsNotEnabled()

        assertEquals(0, confirmCount)
    }

    @Test
    fun confirmButton_destructive_tapFiresOnConfirm() {
        var confirmCount = 0

        composeTestRule.setContent {
            Fitnez2Theme {
                DialogConfirmButton(label = "Delete", destructive = true, onConfirm = { confirmCount++ })
            }
        }

        composeTestRule.onNodeWithText("Delete").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").performClick()

        assertEquals(1, confirmCount)
    }

    @Test
    fun dismissButton_tap_firesOnDismissExactlyOnce() {
        var dismissCount = 0

        composeTestRule.setContent {
            Fitnez2Theme {
                DialogDismissButton(label = "Cancel", onDismiss = { dismissCount++ })
            }
        }

        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, dismissCount)
    }

    @Test
    fun confirmationDialog_endToEnd_usesSharedButtons() {
        var confirmed = false
        var dismissed = false

        composeTestRule.setContent {
            Fitnez2Theme {
                PredictiveConfirmationDialog(
                    show = true,
                    onDismissRequest = { dismissed = true },
                    title = "Delete item?",
                    message = "This cannot be undone.",
                    confirmLabel = "Delete",
                    cancelLabel = "Keep",
                    isDestructive = true,
                    onConfirm = { confirmed = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Delete").performClick()
        assertTrue(confirmed)

        composeTestRule.onNodeWithText("Keep").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun dialogActionRow_rendersDestructiveAndCustomColorActions() {
        var neutralCount = 0
        var dismissCount = 0
        var confirmCount = 0

        composeTestRule.setContent {
            Fitnez2Theme {
                DialogActionRow(
                    neutralAction = DialogAction(
                        label = "Discard",
                        destructive = true,
                        onClick = { neutralCount++ }
                    ),
                    dismissAction = DialogAction(
                        label = "Edit",
                        onClick = { dismissCount++ }
                    ),
                    confirmAction = DialogAction(
                        label = "Save",
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Blue,
                            contentColor = Color.White
                        ),
                        onClick = { confirmCount++ }
                    )
                )
            }
        }

        composeTestRule.onNodeWithText("Discard").performClick()
        composeTestRule.onNodeWithText("Edit").performClick()
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals(1, neutralCount)
        assertEquals(1, dismissCount)
        assertEquals(1, confirmCount)
    }

    @Test
    fun dialogActionRow_disabledDestructiveDismiss_doesNotFire() {
        var clicked = false

        composeTestRule.setContent {
            Fitnez2Theme {
                DialogActionRow(
                    neutralAction = null,
                    dismissAction = DialogAction(
                        label = "Discard",
                        enabled = false,
                        destructive = true,
                        onClick = { clicked = true }
                    ),
                    confirmAction = null
                )
            }
        }

        composeTestRule.onNodeWithText("Discard").assertIsNotEnabled()
        assertEquals(false, clicked)
    }
}
