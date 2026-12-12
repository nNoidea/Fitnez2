package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object SvStrings : EnStrings(
    appLocale = Locale.forLanguageTag("sv"),
    languageName = "Svenska",
) {
    override val labelSystemLanguage = "Systemspråk"
    override val labelLanguage = "Språk"

    override val errorExerciseNameBlank = "Övningens namn kan inte vara tomt"

    override val errorIdMustBeZero = "Nya övningar måste ha ett ID på 0"

    override fun errorExerciseAlreadyExists(name: String) = "Övning med namnet '$name' finns redan"
    override fun errorExerciseRenameConflict(name: String) = "Övningsnamnet '$name' används redan"
    override fun errorExerciseNotFoundById(id: String) = "Övning med ID $id finns inte"

    override val errorWorkoutNameBlank = "Vänligen fyll i ett namn"
    override fun errorWorkoutAlreadyExists(name: String) = "Träningspass med namnet '$name' finns redan"
    override val errorWorkoutNoExercises = "Vänligen lägg till minst en övning"
    override val errorWorkoutEmpty = "Träningspasset är tomt"
    override val labelCreateExercise = "Skapa en övning"
    override val labelWorkoutName = "Träningspassets Namn"
    override val labelWorkout = "Träningspass"
    override val labelExercise = "Övning"
    override val labelAdd = "Lägg till"
    override val labelExerciseName = "Övningsnamn"
    override val labelSave = "Spara"
    override val labelCancel = "Avbryt"
    override val labelClose = "Stäng"
    override val labelDelete = "Ta bort"
    override val labelAiTranslationsDisclaimer = "Översättningar görs av artificiell intelligens"

    override val labelTimeline = "Tidslinje"
    override val labelMonthly = "Månadsvis"
    override val labelSettings = "Inställningar"

    override val labelSets = "Set"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "Redigera $target"

    override val labelSelectExercise = "Välj Något"
    override val labelWeightUnit = "Viktenhet"
    override val labelOpenDrawer = "Öppna Navigeringsmeny"
    override val labelHistoryEmpty = "Ingen historik ännu."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Redigera övning"

    override val labelRecordDeleted = "Post borttagen"
    override val labelRecordsDeleted = "Poster borttagna"
    override val labelUndo = "Ångra"

    override val labelToday = "Idag"
    override val labelYesterday = "Igår"
    override val labelDeleteExerciseWarning = "Denna åtgärd kommer att ta bort alla poster och kan inte ångras"
    override val labelDeleteWorkoutWarning = "Är du säker på att du vill ta bort detta träningspass?"
    
    override val labelExerciseNamePlaceholder = "t.ex. Bänkpress"
    
    override val labelDefaultExerciseValues = "Standardvärden För Övning"

    override val labelDefaultSets = "Standardset"
    override val labelDefaultReps = "Standardreps"
    override val labelDefaultWeight = "Standardvikt"
    
    override val labelBack = "Bakåt"
    
    override val labelRotation = "Auto-rotera"
    override val labelRotationSystem = "Följ Systemet"
    override val labelRotationOn = "På"
    override val labelRotationOff = "Av"

    override val labelExportData = "Exportera Data"
    override val labelImportData = "Importera Data"
    override val labelExportSuccess = "Export Lyckades"
    override val labelExportFailed = "Export Misslyckades"
    override val labelImportSuccess = "Import Lyckades"
    override val labelImportFailed = "Import Misslyckades"
    
    override val titleImportWarning = "Skriv Över Data?"
    override val msgImportWarning = 
        "Detta kommer att permanent radera din nuvarande databas och ersätta den med " +
        "importerad data. Denna åtgärd kan inte ångras."
    override val labelConfirm = "Bekräfta"
    override val labelDeveloperOptions = "Utvecklaralternativ"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Okänd övning"

    // Developer Options
    override val devColorPalette = "Färgpalett"
    override val devViewColors = "Visa Färger"
    override val devDatabase = "Databas"
    override val devRunStressTest = "Kör Datastresstest"
    override val devStressTestDescription = "Rensa DB & infoga 1 miljon poster"
    override val devStressTestConfirmTitle = "Kör stresstest?"
    override val devStressTestConfirmMessage = 
        "⚠️ VARNING: Detta kommer att permanent RADERA ALLA befintliga data och ersätta dem med ca 1 " +
        "miljon genererade poster.\n\nDenna process kan ta en minut."
    override val devWipeAndGenerate = "Rensa & Generera"
    override val devGeneratingData = "Genererar data..."

    // Validation Errors
    override val errorSetsPositive = "Set måste vara större än 0"
    override val errorRepsPositive = "Reps måste vara större än 0"
    override val errorWeightInvalid = "Ogiltigt viktvärde"
    
    override val labelGoToCurrentMonth = "Gå till aktuell månad"
    
    // Graph Screen Translations
    override val labelGraph = "Graf"
    override val labelNoDataForExercise = "Ingen historik för denna övning ännu"
    override val labelNoExercises = "Inga övningar hittades. Skapa en övning först!"
    override val labelCompareBy = "Jämför efter"
    override val labelGraphMaxWeight = "Vikt"
    override val labelGraphVolume = "Volym"

    // Unsaved Work Dialog
    override val titleNoName = "Inget Namn"
    override val msgNoName = "Vill du kasta bort eller fylla i ett namn och spara?"
    override val titleUnsavedWork = "Osparat Arbete"
    override val msgUnsavedWork = "Vill du kasta bort eller spara?"
    override val labelDiscard = "Kasta bort"
    override val labelEditAction = "Redigera"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Träningspass"
    override val labelExercises = "Övningar"

    // In-App Font Settings
    override val labelInAppFont = "Teckensnitt i appen"
    override val labelFontSystemDefault = "Systemstandard"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Rundad"

    // Auto-Backup
    override val labelAutoBackup = "Automatisk säkerhetskopiering"
    override val labelAutoBackupOff = "Av"
    override val labelAutoBackupEnabled = "Automatisk säkerhetskopiering aktiverad"
    override val labelAutoBackupDisabled = "Automatisk säkerhetskopiering avstängd"
    override val labelAutoBackupFailed = "Automatisk säkerhetskopiering misslyckades"
    override val labelAutoBackupFolderError = "Mappåtkomst förlorad — tryck för att välja igen"
    override val labelChangeFolder = "Byt"
    override val labelTurnOff = "Stäng av"
    override val msgAutoBackupDescription =
        "Ändringar sparas direkt efter varje databasändring, var inte orolig."
    override fun labelAutoBackupFolder(folderName: String): String = "Nuvarande plats: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Senast sparad: $time"

    override val labelTutorialHelp = "Hjälp"
    override val labelTutorialNew = "Nytt"
    override val labelOk = "OK"
    override val labelHide = "Dölj"
    override val labelResetTutorials = "Återställ guider"
    override val labelTutorialsReset = "Guider återställda"
    override val titleTimelineTutorial = "Snabbtips"
    override val tutorialTimelineTapHint = "Tryck på ett kort för att fälla ut set och se exakta tider"
    override val tutorialTimelineSwipeHint = "Svep åt vänster på valfritt kort för att ta bort"
    override val titleExercisePickerTutorial = "Hantera övningar"
    override val tutorialExerciseHoldHint =
        "Tryck och håll på en övning eller pass för att redigera eller ta bort"
    override val devHideDeveloperOptions = "Dölj utvecklaralternativ"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "$steps tryck från utvecklaralternativ"
    override val labelDeveloperOptionsEnabled = "Utvecklaralternativ aktiverade"
    override val labelDeveloperOptionsAlreadyEnabled = "Utvecklaralternativ är redan aktiverade"
    override val labelDeveloperOptionsHidden = "Utvecklaralternativ dolda"
    override val titleWorkoutTutorial = "Skapa ett träningspass"
    override val tutorialWorkoutIntro =
        "Ett träningspass är en återanvändbar rutin med övningar som du kan logga samtidigt från startskärmen."
    override val tutorialWorkoutReorderHint = "Tryck och håll på ett kort och dra sedan för att ändra ordning"
    override val tutorialSampleSquat = "Knäböj"
    override val tutorialSampleBenchPress = "Bänkpress"
    override val tutorialSamplePullUp = "Chins"

    override fun titleMoveSetsTo(count: Int) = "Flytta $count set till"
    override val titleMoveDay = "Flytta dag"
    override val labelExtendFrom = "Utöka från:"
    override val labelPlaceAtTop = "Överst"
    override val labelPlaceAtBottom = "Nederst"
    override val errorCannotExtendSameDay = "Kan inte utöka samma dag"
    override val errorFutureTimestamp = "Kan inte välja datum eller tid i framtiden"
    override val errorDailyRecordLimitReached = "Daglig gräns för poster nådd"
    override val errorHistoryLoad = "Det gick inte att läsa in träningshistoriken"
    override val errorHistoryUpdate = "Det gick inte att uppdatera träningshistoriken"
    override val labelRetry = "Försök igen"
    override val labelDone = "Klar"
    override val labelPreviousDay = "Föregående dag"
    override val labelNextDay = "Nästa dag"
    override val titleMonthlyTutorial = "Månadskalender"
    override val tutorialMonthlyTapHint = "Tryck på en loggad dag för att hoppa dit i tidslinjen"
    override val tutorialMonthlyHoldHint = "Tryck och håll på en tidigare eller aktuell dag för att lägga till eller ändra"
    override val tutorialTimelineDragHint = "Tryck och håll på ett kort för att ändra ordning eller flytta till närliggande dagar"
    override val tutorialTimelineDateHeaderHint = "Tryck och håll på en datumrubrik för att logga övningar på den dagen"
    override val tutorialTimelineMoveDayHint = "Tryck och håll på en aktiv datumrubrik igen för att flytta hela dagen"
    override val tutorialTimelineTimestampHint = "Tryck på ett kort för att visa tiden och håll sedan på tiden för att byta datum"
    override val tutorialGraphWeightHint = "Tyngsta enskilda vikt som lyfts under varje pass."
    override val tutorialGraphVolumeHint = "Total lyft vikt under ett pass (set × repetitioner × vikt)."
    override val tutorialGraphOneRmHint = "Uppskattad 1RM-styrka från ditt bästa set, med en liten bonus för extra set."
}
