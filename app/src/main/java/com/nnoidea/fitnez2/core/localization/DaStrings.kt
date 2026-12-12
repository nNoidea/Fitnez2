package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object DaStrings : EnStrings(
    appLocale = Locale.forLanguageTag("da"),
    languageName = "Dansk",
) {
    override val labelSystemLanguage = "Systemsprog"
    override val labelLanguage = "Sprog"

    override val errorExerciseNameBlank = "Træningsnavn kan ikke være tomt"

    override val errorIdMustBeZero = "Nye øvelser skal have et ID på 0"

    override fun errorExerciseAlreadyExists(name: String) = "Øvelse med namnet '$name' findes allerede"
    override fun errorExerciseRenameConflict(name: String) = "Øvelsesnavnet '$name' er allerede i brug"
    override fun errorExerciseNotFoundById(id: String) = "Øvelse med ID $id findes ikke"

    override val errorWorkoutNameBlank = "Udfyld venligst et navn"
    override fun errorWorkoutAlreadyExists(name: String) = "Træningspas med namnet '$name' findes allerede"
    override val errorWorkoutNoExercises = "Tilføj venligst mindst én øvelse"
    override val errorWorkoutEmpty = "Træningspasset er tomt"
    override val labelCreateExercise = "Opret en øvelse"
    override val labelWorkoutName = "Træningspassets Navn"
    override val labelWorkout = "Træningspas"
    override val labelExercise = "Øvelse"
    override val labelAdd = "Tilføj"
    override val labelExerciseName = "Øvelsesnavn"
    override val labelSave = "Gem"
    override val labelCancel = "Annuller"
    override val labelClose = "Luk"
    override val labelDelete = "Slet"
    override val labelAiTranslationsDisclaimer = "Oversættelser er udført af kunstig intelligens"

    override val labelTimeline = "Tidslinje"
    override val labelMonthly = "Månedlig"
    override val labelSettings = "Indstillinger"

    override val labelSets = "Sæt"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "Rediger $target"

    override val labelSelectExercise = "Vælg Noget"
    override val labelWeightUnit = "Vægtenhed"
    override val labelOpenDrawer = "Åbn Navigationsmenu"
    override val labelHistoryEmpty = "Ingen historik endnu."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Rediger øvelse"

    override val labelRecordDeleted = "Optegnelse slettet"
    override val labelRecordsDeleted = "Optegnelser slettet"
    override val labelUndo = "Fortryd"

    override val labelToday = "I dag"
    override val labelYesterday = "I går"
    override val labelDeleteExerciseWarning = "Denne handling vil slette alle optegnelser e kan ikke fortrydes"
    override val labelDeleteWorkoutWarning = "Er du sikker på, at du vil slette dette træningspas?"
    
    override val labelExerciseNamePlaceholder = "f.eks. Bænkpres"
    
    override val labelDefaultExerciseValues = "Standardværdier For Øvelse"

    override val labelDefaultSets = "Standardsæt"
    override val labelDefaultReps = "Standardreps"
    override val labelDefaultWeight = "Standardvægt"
    
    override val labelBack = "Tilbage"
    
    override val labelRotation = "Auto-roter"
    override val labelRotationSystem = "Følg Systemet"
    override val labelRotationOn = "Til"
    override val labelRotationOff = "Fra"

    override val labelExportData = "Eksporter Data"
    override val labelImportData = "Importer Data"
    override val labelExportSuccess = "Eksport Lykkedes"
    override val labelExportFailed = "Eksport Mislykkedes"
    override val labelImportSuccess = "Import Lykkedes"
    override val labelImportFailed = "Import Mislykkedes"
    
    override val titleImportWarning = "Overskriv Data?"
    override val msgImportWarning = 
        "Dette vil slette din nuværende database permanent e erstatte den med de " +
        "importerede data. Denne handling kan ikke fortrydes."
    override val labelConfirm = "Bekræft"
    override val labelDeveloperOptions = "Udviklerindstillinger"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Ukendt øvelse"

    // Developer Options
    override val devColorPalette = "Farvepalette"
    override val devViewColors = "Vis Farver"
    override val devDatabase = "Database"
    override val devRunStressTest = "Kør Datastresstest"
    override val devStressTestDescription = "Ryd DB & indsæt 1 mio. optegnelser"
    override val devStressTestConfirmTitle = "Kør stresstest?"
    override val devStressTestConfirmMessage = 
        "⚠️ ADVARSEL: Dette vil slette ALLE eksisterende data permanent e erstatte dem med ca. 1 million " +
        "genererede optegnelser.\n\nDenne proces kan tage et minut."
    override val devWipeAndGenerate = "Ryd & Generer"
    override val devGeneratingData = "Genererer data..."

    // Validation Errors
    override val errorSetsPositive = "Sæt skal være større end 0"
    override val errorRepsPositive = "Reps skal være større end 0"
    override val errorWeightInvalid = "Ugyldig vægtværdi"
    
    override val labelGoToCurrentMonth = "Gå til aktuel måned"
    
    // Graph Screen Translations
    override val labelGraph = "Graf"
    override val labelNoDataForExercise = "Ingen historik for denne øvelse endnu"
    override val labelNoExercises = "Ingen øvelser fundet. Opret en øvelse først!"
    override val labelCompareBy = "Sammenlign efter"
    override val labelGraphMaxWeight = "Vægt"
    override val labelGraphVolume = "Volumen"

    // Unsaved Work Dialog
    override val titleNoName = "Intet Navn"
    override val msgNoName = "Vil du kassere eller udfylde et navn og gemme?"
    override val titleUnsavedWork = "Ugemt Arbejde"
    override val msgUnsavedWork = "Gemme eller kassere?"
    override val labelDiscard = "Kasser"
    override val labelEditAction = "Rediger"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Træningspas"
    override val labelExercises = "Øvelser"

    // In-App Font Settings
    override val labelInAppFont = "Skrifttype i appen"
    override val labelFontSystemDefault = "Systemstandard"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Afrundet"

    // Auto-Backup
    override val labelAutoBackup = "Automatisk sikkerhedskopiering"
    override val labelAutoBackupOff = "Fra"
    override val labelAutoBackupEnabled = "Automatisk sikkerhedskopiering aktiveret"
    override val labelAutoBackupDisabled = "Automatisk sikkerhedskopiering slået fra"
    override val labelAutoBackupFailed = "Automatisk sikkerhedskopiering mislykkedes"
    override val labelAutoBackupFolderError = "Adgang til mappe mistet — tryk for at vælge igen"
    override val labelChangeFolder = "Skift"
    override val labelTurnOff = "Slå fra"
    override val msgAutoBackupDescription =
        "Ændringer gemmes direkte efter hver databaseændring, bare rolig."
    override fun labelAutoBackupFolder(folderName: String): String = "Aktuel placering: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Sidst gemt: $time"

    override val labelTutorialHelp = "Hjælp"
    override val labelTutorialNew = "Nyt"
    override val labelOk = "OK"
    override val labelHide = "Skjul"
    override val labelResetTutorials = "Nulstil vejledninger"
    override val labelTutorialsReset = "Vejledninger nulstillet"
    override val titleTimelineTutorial = "Hurtige tips"
    override val tutorialTimelineTapHint = "Tryk på et kort for at folde sæt ud og se tidspunkter"
    override val tutorialTimelineSwipeHint = "Stryg til venstre på et kort for at slette"
    override val titleExercisePickerTutorial = "Administrer øvelser"
    override val tutorialExerciseHoldHint =
        "Tryk og hold på en øvelse eller træning for at redigere eller slette"
    override val devHideDeveloperOptions = "Skjul udviklerindstillinger"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "$steps tryk fra udviklerindstillinger"
    override val labelDeveloperOptionsEnabled = "Udviklerindstillinger aktiveret"
    override val labelDeveloperOptionsAlreadyEnabled = "Udviklerindstillinger er allerede aktiveret"
    override val labelDeveloperOptionsHidden = "Udviklerindstillinger skjult"
    override val titleWorkoutTutorial = "Opbygning af en træning"
    override val tutorialWorkoutIntro =
        "En træning er en genanvendelig øvelsesrutine, du kan logge på én gang fra startskærmen."
    override val tutorialWorkoutReorderHint = "Tryk og hold på et kort, og træk derefter for at ændre rækkefølgen"
    override val tutorialSampleSquat = "Squat"
    override val tutorialSampleBenchPress = "Bænkpres"
    override val tutorialSamplePullUp = "Kropshævninger"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "Flyt 1 sæt til" else "Flyt $count sæt til"
    override val titleMoveDay = "Flyt dag"
    override val labelExtendFrom = "Udvid fra:"
    override val labelPlaceAtTop = "Øverst"
    override val labelPlaceAtBottom = "Nederst"
    override val errorCannotExtendSameDay = "Kan ikke udvide samme dag"
    override val errorFutureTimestamp = "Kan ikke vælge dato eller tid i fremtiden"
    override val errorDailyRecordLimitReached = "Daglig registreringsgrænse nået"
    override val errorHistoryLoad = "Kunne ikke indlæse træningshistorik"
    override val errorHistoryUpdate = "Kunne ikke opdatere træningshistorikken"
    override val labelRetry = "Prøv igen"
    override val labelDone = "Færdig"
    override val labelPreviousDay = "Forrige dag"
    override val labelNextDay = "Næste dag"
    override val titleMonthlyTutorial = "Månedskalender"
    override val tutorialMonthlyTapHint = "Tryk på en logget dag for at hoppe dertil i tidslinjen"
    override val tutorialMonthlyHoldHint = "Tryk og hold på en tidligere eller aktuel dag for at redigere"
    override val tutorialTimelineDragHint = "Tryk og hold på et kort for at flytte det til nærliggende dage"
    override val tutorialTimelineDateHeaderHint = "Tryk og hold på en datooverskrift for at logge øvelser til den dag"
    override val tutorialTimelineMoveDayHint = "Tryk og hold på en aktiv datooverskrift igen for at flytte hele dagen"
    override val tutorialTimelineTimestampHint = "Tryk på et kort for at vise tiden, og hold derefter på tiden for at ændre datoen"
    override val tutorialGraphWeightHint = "Tungeste enkelte vægt løftet i hver session."
    override val tutorialGraphVolumeHint = "Samlet løftet vægt i en session (sæt × gentagelser × vægt)."
    override val tutorialGraphOneRmHint = "Estimeret 1RM-styrke fra dit bedste sæt, med en lille bonus for ekstra sæt."
}
