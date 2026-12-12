package com.nnoidea.fitnez2.core

import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.core.localization.globalLocalization
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalizationTest {

    @Before
    fun setUp() {
        LocalizationManager.setLanguage(null)
    }

    @After
    fun tearDown() {
        LocalizationManager.setLanguage(null)
    }

    @Test
    fun supportedLanguages_isPopulated() {
        val languages = LocalizationManager.supportedLanguages
        assertTrue("Supported languages should not be empty", languages.isNotEmpty())
        assertTrue("Should include English", languages.any { it.appLocale.language == "en" })
    }

    @Test
    fun getLanguageByCode_knownCodes_returnsMatchingLanguage() {
        val en = LocalizationManager.getLanguageByCode("en")
        assertNotNull(en)
        assertEquals("en", en?.appLocale?.language)

        val de = LocalizationManager.getLanguageByCode("de")
        assertNotNull(de)
        assertEquals("de", de?.appLocale?.language)

        val fr = LocalizationManager.getLanguageByCode("fr")
        assertNotNull(fr)
        assertEquals("fr", fr?.appLocale?.language)
    }

    @Test
    fun getLanguageByCode_unknownCode_returnsNull() {
        val unknown = LocalizationManager.getLanguageByCode("xyz123")
        assertEquals(null, unknown)
    }

    @Test
    fun setLanguage_updatesCurrentLanguageAndGlobalAccessor() {
        val de = LocalizationManager.getLanguageByCode("de")
        assertNotNull(de)

        LocalizationManager.setLanguage(de)
        assertEquals(de, LocalizationManager.currentLanguage)
        assertEquals(de, globalLocalization)

        // Reset to system / default
        LocalizationManager.setLanguage(null)
        assertNotNull(globalLocalization)
    }

    @Test
    fun stringFormatters_produceNonEmptyMessages() {
        val strings = EnglishStrings
        assertTrue(strings.errorExerciseAlreadyExists("Squat").contains("Squat"))
        assertTrue(strings.errorExerciseRenameConflict("Bench").contains("Bench"))
        assertTrue(strings.errorExerciseNotFoundById("123").contains("123"))
        assertTrue(strings.errorRecordNotFoundById("456").contains("456"))
        assertTrue(strings.errorWorkoutAlreadyExists("Push Day").contains("Push Day"))
    }

    @Test
    fun developerOptionsStrings_allSupportedLanguagesProvideNonBlankTranslations() {
        LocalizationManager.supportedLanguages.forEach { strings ->
            val lang = strings.appLocale.language
            assertTrue("[$lang] devHideDeveloperOptions blank", strings.devHideDeveloperOptions.isNotBlank())
            val stepsMsg = strings.labelDeveloperOptionsStepsAway(3)
            assertTrue("[$lang] labelDeveloperOptionsStepsAway missing count", stepsMsg.contains("3"))
            assertTrue("[$lang] labelDeveloperOptionsEnabled blank", strings.labelDeveloperOptionsEnabled.isNotBlank())
            assertTrue("[$lang] labelDeveloperOptionsAlreadyEnabled blank", strings.labelDeveloperOptionsAlreadyEnabled.isNotBlank())
            assertTrue("[$lang] labelDeveloperOptionsHidden blank", strings.labelDeveloperOptionsHidden.isNotBlank())
        }
    }

    @Test
    fun workoutTutorialStrings_allSupportedLanguagesProvideNonBlankTranslations() {
        LocalizationManager.supportedLanguages.forEach { strings ->
            val lang = strings.appLocale.language
            assertTrue("[$lang] titleWorkoutTutorial blank", strings.titleWorkoutTutorial.isNotBlank())
            assertTrue("[$lang] tutorialWorkoutIntro blank", strings.tutorialWorkoutIntro.isNotBlank())
            assertTrue("[$lang] tutorialWorkoutReorderHint blank", strings.tutorialWorkoutReorderHint.isNotBlank())
            assertTrue("[$lang] tutorialSampleSquat blank", strings.tutorialSampleSquat.isNotBlank())
            assertTrue("[$lang] tutorialSampleBenchPress blank", strings.tutorialSampleBenchPress.isNotBlank())
            assertTrue("[$lang] tutorialSamplePullUp blank", strings.tutorialSamplePullUp.isNotBlank())
        }
    }

    @Test
    fun pastWorkoutAndMonthlyTutorialStrings_allSupportedLanguagesProvideNonBlankTranslations() {
        LocalizationManager.supportedLanguages.forEach { strings ->
            val lang = strings.appLocale.language
            assertTrue("[$lang] titleMoveSetsTo(1) missing 1", strings.titleMoveSetsTo(1).contains("1"))
            assertTrue("[$lang] titleMoveSetsTo(3) missing 3", strings.titleMoveSetsTo(3).contains("3"))
            assertTrue("[$lang] errorFutureTimestamp blank", strings.errorFutureTimestamp.isNotBlank())
            assertTrue("[$lang] errorDailyRecordLimitReached empty", strings.errorDailyRecordLimitReached.isNotBlank())
            assertTrue("[$lang] titleMoveDay empty", strings.titleMoveDay.isNotBlank())
            assertTrue("[$lang] labelExtendFrom empty", strings.labelExtendFrom.isNotBlank())
            assertTrue("[$lang] labelPlaceAtTop empty", strings.labelPlaceAtTop.isNotBlank())
            assertTrue("[$lang] labelPlaceAtBottom empty", strings.labelPlaceAtBottom.isNotBlank())
            assertTrue("[$lang] errorCannotExtendSameDay empty", strings.errorCannotExtendSameDay.isNotBlank())
            assertTrue("[$lang] tutorialTimelineMoveDayHint empty", strings.tutorialTimelineMoveDayHint.isNotBlank())
            assertTrue("[$lang] labelDone blank", strings.labelDone.isNotBlank())
            assertTrue("[$lang] labelPreviousDay blank", strings.labelPreviousDay.isNotBlank())
            assertTrue("[$lang] labelNextDay blank", strings.labelNextDay.isNotBlank())
            assertTrue("[$lang] titleMonthlyTutorial blank", strings.titleMonthlyTutorial.isNotBlank())
            assertTrue("[$lang] tutorialMonthlyTapHint blank", strings.tutorialMonthlyTapHint.isNotBlank())
            assertTrue("[$lang] tutorialMonthlyHoldHint blank", strings.tutorialMonthlyHoldHint.isNotBlank())
            assertTrue("[$lang] tutorialTimelineDragHint blank", strings.tutorialTimelineDragHint.isNotBlank())
            assertTrue("[$lang] labelOk blank", strings.labelOk.isNotBlank())
            assertTrue("[$lang] labelHide blank", strings.labelHide.isNotBlank())
            assertTrue("[$lang] tutorialTimelineDateHeaderHint blank", strings.tutorialTimelineDateHeaderHint.isNotBlank())
            assertTrue("[$lang] tutorialTimelineTimestampHint blank", strings.tutorialTimelineTimestampHint.isNotBlank())
        }
    }
}
