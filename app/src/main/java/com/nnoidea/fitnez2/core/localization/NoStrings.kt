package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object NoStrings : EnStrings(
    appLocale = Locale.forLanguageTag("no"),
    languageName = "Norsk",
) {
    override val labelSystemLanguage = "Systemspråk"
    override val labelLanguage = "Språk"

    override val errorExerciseNameBlank = "Navn på øvelse kan ikke være tomt"

    override val errorIdMustBeZero = "Nye øvelser må ha en ID på 0"

    override fun errorExerciseAlreadyExists(name: String) = "Øvelse med navn '$name' finnes allerede"
    override fun errorExerciseRenameConflict(name: String) = "Navn på øvelse '$name' er allerede i bruk"
    override fun errorExerciseNotFoundById(id: String) = "Øvelse med ID $id finnes ikke"

    override val errorWorkoutNameBlank = "Vennligst fyll ut et navn"
    override fun errorWorkoutAlreadyExists(name: String) = "Treningsøkt med navn '$name' finnes allerede"
    override val errorWorkoutNoExercises = "Vennligst legg til minst én øvelse"
    override val errorWorkoutEmpty = "Treningsøkten er tom"
    override val labelCreateExercise = "Opprett en øvelse"
    override val labelWorkoutName = "Navn På Treningsøkt"
    override val labelWorkout = "Treningsøkt"
    override val labelExercise = "Øvelse"
    override val labelAdd = "Legg til"
    override val labelExerciseName = "Navn på øvelse"
    override val labelSave = "Lagre"
    override val labelCancel = "Avbryt"
    override val labelClose = "Lukk"
    override val labelDelete = "Slett"
    override val labelAiTranslationsDisclaimer = "Oversettelser er gjort av kunstig intelligens"

    override val labelTimeline = "Tidslinje"
    override val labelMonthly = "Månedlig"
    override val labelSettings = "Innstillinger"

    override val labelSets = "Sett"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "Rediger $target"

    override val labelSelectExercise = "Velg Noe"
    override val labelWeightUnit = "Vektenhet"
    override val labelOpenDrawer = "Åpne Navigasjonsskuff"
    override val labelHistoryEmpty = "Ingen historikk ennå."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Rediger øvelse"

    override val labelRecordDeleted = "Oppføring slettet"
    override val labelRecordsDeleted = "Oppføringer slettet"
    override val labelUndo = "Angre"

    override val labelToday = "I dag"
    override val labelYesterday = "I går"
    override val labelDeleteExerciseWarning = "Denne handlingen vil slette alle oppføringer og kan ikke angres"
    override val labelDeleteWorkoutWarning = "Er du sikker på at du vil slette denne treningsøkten?"
    
    override val labelExerciseNamePlaceholder = "f.eks. Benkpress"
    
    override val labelDefaultExerciseValues = "Standardverdier For Øvelse"

    override val labelDefaultSets = "Standardsett"
    override val labelDefaultReps = "Standardreps"
    override val labelDefaultWeight = "Standardvikt"
    
    override val labelBack = "Tilbake"
    
    override val labelRotation = "Auto-roter"
    override val labelRotationSystem = "Følg Systemet"
    override val labelRotationOn = "På"
    override val labelRotationOff = "Av"

    override val labelExportData = "Eksporter Data"
    override val labelImportData = "Importer Data"
    override val labelExportSuccess = "Eksport Vellykket"
    override val labelExportFailed = "Eksport Mislyktes"
    override val labelImportSuccess = "Import Vellykket"
    override val labelImportFailed = "Import Mislyktes"
    
    override val titleImportWarning = "Overskriv Data?"
    override val msgImportWarning = 
        "Dette vil slette din nåværende database permanent og erstatte den med de " +
        "importerte dataene. Denne handlingen kan ikke angres."
    override val labelConfirm = "Bekreft"
    override val labelDeveloperOptions = "Utvikleralternativer" // "Utvikleralternativer" in Norwegian!
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Ukjent øvelse"

    // Developer Options
    override val devColorPalette = "Fargepalett"
    override val devViewColors = "Vis Farger"
    override val devDatabase = "Database"
    override val devRunStressTest = "Kjør Datastresstest"
    override val devStressTestDescription = "Tøm DB & sett inn 1 mill. oppføringer"
    override val devStressTestConfirmTitle = "Kjøre stresstest?"
    override val devStressTestConfirmMessage = 
        "⚠️ ADVARSEL: Dette vil slette ALLE eksisterende data permanent og erstatte dem med ca. 1 million " +
        "genererede oppføringer.\n\nDenne prosessen kan ta et minutt."
    override val devWipeAndGenerate = "Tøm & Generer"
    override val devGeneratingData = "Genererer data..."

    // Validation Errors
    override val errorSetsPositive = "Sett må være større enn 0"
    override val errorRepsPositive = "Reps må være større enn 0"
    override val errorWeightInvalid = "Ugyldig vektverdi"
    
    override val labelGoToCurrentMonth = "Gå til gjeldende måned"
    
    // Graph Screen Translations
    override val labelGraph = "Graf"
    override val labelNoDataForExercise = "Ingen historikk for denne øvelsen ennå"
    override val labelNoExercises = "Ingen øvelser funnet. Opprett en øvelse først!"
    override val labelCompareBy = "Sammenlign etter"
    override val labelGraphMaxWeight = "Vekt"
    override val labelGraphVolume = "Volum"

    // Unsaved Work Dialog
    override val titleNoName = "Uten Navn"
    override val msgNoName = "Vil du forkaste eller fylle ut et navn og lagre?"
    override val titleUnsavedWork = "Ulagret Arbeid"
    override val msgUnsavedWork = "Vil du forkaste eller lagre?"
    override val labelDiscard = "Forkast"
    override val labelEditAction = "Rediger"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Treningsøkter"
    override val labelExercises = "Øvelser"

    // In-App Font Settings
    override val labelInAppFont = "Skrifttype i appen"
    override val labelFontSystemDefault = "Systemstandard"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Avrundet"

    // Auto-Backup
    override val labelAutoBackup = "Automatisk sikkerhetskopiering"
    override val labelAutoBackupOff = "Av"
    override val labelAutoBackupEnabled = "Automatisk sikkerhetskopiering aktivert"
    override val labelAutoBackupDisabled = "Automatisk sikkerhetskopiering slått av"
    override val labelAutoBackupFailed = "Automatisk sikkerhetskopiering mislyktes"
    override val labelAutoBackupFolderError = "Mistet mappetilgang — trykk for å velge på nytt"
    override val labelChangeFolder = "Endre"
    override val labelTurnOff = "Slå av"
    override val msgAutoBackupDescription =
        "Endringer lagres direkte etter hver databaseendring, ingen grunn til bekymring."
    override fun labelAutoBackupFolder(folderName: String): String = "Gjeldende plassering: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Sist lagret: $time"

    override val labelTutorialHelp = "Hjelp"
    override val labelTutorialNew = "Nytt"
    override val labelOk = "OK"
    override val labelHide = "Skjul"
    override val labelResetTutorials = "Tilbakestill veiledninger"
    override val labelTutorialsReset = "Veiledninger tilbakestilt"
    override val titleTimelineTutorial = "Raske tips"
    override val tutorialTimelineTapHint = "Trykk på et kort for å utvide sett og se nøyaktige tider"
    override val tutorialTimelineSwipeHint = "Sveip til venstre på et kort for å slette"
    override val titleExercisePickerTutorial = "Administrer øvelser"
    override val tutorialExerciseHoldHint =
        "Trykk og hold på en øvelse eller økt for å redigere eller slette"
    override val devHideDeveloperOptions = "Skjul utvikleralternativer"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "$steps trykk unna utvikleralternativer"
    override val labelDeveloperOptionsEnabled = "Utvikleralternativer aktivert"
    override val labelDeveloperOptionsAlreadyEnabled = "Utvikleralternativer er allerede aktivert"
    override val labelDeveloperOptionsHidden = "Utvikleralternativer skjult"
    override val titleWorkoutTutorial = "Lage en treningsøkt"
    override val tutorialWorkoutIntro =
        "En treningsøkt er en gjenbrukbar rutine med øvelser du kan logge samtidig fra startskjermen."
    override val tutorialWorkoutReorderHint = "Trykk og hold på et kort, og dra for å endre rekkefølgen"
    override val tutorialSampleSquat = "Knebøy"
    override val tutorialSampleBenchPress = "Benkpress"
    override val tutorialSamplePullUp = "Kroppsheving"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "Flytt 1 sett til" else "Flytt $count sett til"
    override val titleMoveDay = "Flytt dag"
    override val labelExtendFrom = "Utvid fra:"
    override val labelPlaceAtTop = "Øverst"
    override val labelPlaceAtBottom = "Nederst"
    override val errorCannotExtendSameDay = "Kan ikke utvide samme dag"
    override val errorFutureTimestamp = "Kan ikke velge dato eller tid i fremtiden"
    override val errorDailyRecordLimitReached = "Daglig grense for registreringer nådd"
    override val errorHistoryLoad = "Kunne ikke laste inn treningshistorikken"
    override val errorHistoryUpdate = "Kunne ikke oppdatere treningshistorikken"
    override val labelRetry = "Prøv igjen"
    override val labelDone = "Ferdig"
    override val labelPreviousDay = "Forrige dag"
    override val labelNextDay = "Neste dag"
    override val titleMonthlyTutorial = "Månedskalender"
    override val tutorialMonthlyTapHint = "Trykk på en logget dag for å hoppe dit i tidslinjen"
    override val tutorialMonthlyHoldHint = "Trykk og hold på en tidligere eller dagens dato for å legge til eller redigere"
    override val tutorialTimelineDragHint = "Trykk og hold på et kort for å endre rekkefølge eller flytte til nærliggende dager"
    override val tutorialTimelineDateHeaderHint = "Trykk og hold på en datooverskrift for å logge øvelser på den dagen"
    override val tutorialTimelineMoveDayHint = "Trykk og hold en aktiv datooverskrift igjen for å flytte hele dagen"
    override val tutorialTimelineTimestampHint = "Trykk på et kort for å vise tiden, og hold deretter tiden for å endre datoen"
    override val tutorialGraphWeightHint = "Tyngste enkeltvekt løftet i hver økt."
    override val tutorialGraphVolumeHint = "Total vekt løftet i en økt (sett × repetisjoner × vekt)."
    override val tutorialGraphOneRmHint = "Estimert 1RM-styrke fra ditt beste sett, med en liten bonus for ekstra sett."
}
