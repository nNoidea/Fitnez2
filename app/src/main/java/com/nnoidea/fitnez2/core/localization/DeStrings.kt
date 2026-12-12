package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object DeStrings : EnStrings(
    appLocale = Locale.forLanguageTag("de"),
    languageName = "Deutsch",
) {
    override val labelSystemLanguage = "Systemsprache"
    override val labelLanguage = "Sprache"

    override val errorExerciseNameBlank = "Übungsname darf nicht leer sein"

    override val errorIdMustBeZero = "Neue Übungen müssen eine ID von 0 haben"

    override fun errorExerciseAlreadyExists(name: String) = "Übung mit dem Namen '$name' existiert bereits"
    override fun errorExerciseRenameConflict(name: String) = "Übungsname '$name' wird bereits verwendet"
    override fun errorExerciseNotFoundById(id: String) = "Übung mit der ID $id existiert nicht"

    override val errorWorkoutNameBlank = "Bitte geben Sie einen Namen ein"
    override fun errorWorkoutAlreadyExists(name: String) = "Workout mit dem Namen '$name' existiert bereits"
    override val errorWorkoutNoExercises = "Bitte fügen Sie mindestens eine Übung hinzu"
    override val errorWorkoutEmpty = "Workout ist leer"
    override val labelCreateExercise = "Übung erstellen"
    override val labelWorkoutName = "Workout-Name"
    override val labelWorkout = "Workout"
    override val labelExercise = "Übung"
    override val labelAdd = "Hinzufügen"
    override val labelExerciseName = "Übungsname"
    override val labelSave = "Speichern"
    override val labelCancel = "Abbrechen"
    override val labelClose = "Schließen"
    override val labelDelete = "Löschen"
    override val labelAiTranslationsDisclaimer = "Übersetzungen wurden durch Künstliche Intelligenz erstellt"

    override val labelTimeline = "Timeline"
    override val labelMonthly = "Monatlich"
    override val labelSettings = "Einstellungen"

    override val labelSets = "Sätze"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "$target bearbeiten"

    override val labelSelectExercise = "Etwas Auswählen"
    override val labelWeightUnit = "Gewichtseinheit"
    override val labelOpenDrawer = "Navigationsmenü Öffnen"
    override val labelHistoryEmpty = "Noch kein Verlauf."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Übung Bearbeiten"

    override val labelRecordDeleted = "Datensatz gelöscht"
    override val labelRecordsDeleted = "Datensätze gelöscht"
    override val labelUndo = "Rückgängig machen"

    override val labelToday = "Heute"
    override val labelYesterday = "Gestern"
    override val labelDeleteExerciseWarning = "Diese Aktion löscht alle Datensätze und kann nicht rückgängig gemacht werden"
    override val labelDeleteWorkoutWarning = "Sind Sie sicher, dass Sie dieses Workout löschen möchten?"
    
    override val labelExerciseNamePlaceholder = "z.B. Bankdrücken"
    
    override val labelDefaultExerciseValues = "Standard-Übungswerte"

    override val labelDefaultSets = "Standard-Sätze"
    override val labelDefaultReps = "Standard-Reps"
    override val labelDefaultWeight = "Standard-Gewicht"
    
    override val labelBack = "Zurück"
    
    override val labelRotation = "Auto-Rotation"
    override val labelRotationSystem = "System Folgen"
    override val labelRotationOn = "An"
    override val labelRotationOff = "Aus"

    override val labelExportData = "Daten Exportieren"
    override val labelImportData = "Daten Importieren"
    override val labelExportSuccess = "Export Erfolgreich"
    override val labelExportFailed = "Export Fehlgeschlagen"
    override val labelImportSuccess = "Import Erfolgreich"
    override val labelImportFailed = "Import Fehlgeschlagen"
    
    override val titleImportWarning = "Daten Überschreiben?"
    override val msgImportWarning = 
        "Dadurch wird Ihre aktuelle Datenbank dauerhaft gelöscht und durch die importierten Daten " +
        "ersetzt. Diese Aktion kann nicht rückgängig gemacht werden."
    override val labelConfirm = "Bestätigen"
    override val labelDeveloperOptions = "Entwickleroptionen"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Unbekannte Übung"

    // Developer Options
    override val devColorPalette = "Farbpalette"
    override val devViewColors = "Farben Anzeigen"
    override val devDatabase = "Datenbank"
    override val devRunStressTest = "Daten-Stresstest Ausführen"
    override val devStressTestDescription = "DB löschen & 1M Datensätze einfügen"
    override val devStressTestConfirmTitle = "Stresstest ausführen?"
    override val devStressTestConfirmMessage = 
        "⚠️ WARNUNG: Dadurch werden alle vorhandenen Daten dauerhaft GELÖSCHT und durch ca. 1 Million " +
        "generierte Datensätze ersetzt.\n\nDieser Vorgang kann eine Minute dauern."
    override val devWipeAndGenerate = "Löschen & Generieren"
    override val devGeneratingData = "Daten werden generiert..."

    // Validation Errors
    override val errorSetsPositive = "Sätze müssen größer als 0 sein"
    override val errorRepsPositive = "Reps müssen größer als 0 sein"
    override val errorWeightInvalid = "Ungültiger Gewichtswert"
    
    override val labelGoToCurrentMonth = "Zum aktuellen Monat gehen"
    
    // Graph Screen Translations
    override val labelGraph = "Grafik"
    override val labelNoDataForExercise = "Noch kein Verlauf für diese Übung"
    override val labelNoExercises = "Keine Übungen gefunden. Erstellen Sie zuerst eine Übung!"
    override val labelCompareBy = "Vergleichen nach"
    override val labelGraphMaxWeight = "Gewicht"
    override val labelGraphVolume = "Volumen"

    // Unsaved Work Dialog
    override val titleNoName = "Kein Name"
    override val msgNoName = "Möchten Sie verwerfen oder einen Namen eingeben und speichern?"
    override val titleUnsavedWork = "Ungespeicherte Arbeit"
    override val msgUnsavedWork = "Möchten Sie verwerfen oder speichern?"
    override val labelDiscard = "Verwerfen"
    override val labelEditAction = "Bearbeiten"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Workouts"
    override val labelExercises = "Übungen"

    // In-App Font Settings
    override val labelInAppFont = "Schriftart in der App"
    override val labelFontSystemDefault = "Systemstandard"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Abgerundet"

    // Auto-Backup
    override val labelAutoBackup = "Auto-Backup"
    override val labelAutoBackupOff = "Aus"
    override val labelAutoBackupEnabled = "Auto-Backup aktiviert"
    override val labelAutoBackupDisabled = "Auto-Backup deaktiviert"
    override val labelAutoBackupFailed = "Auto-Backup fehlgeschlagen"
    override val labelAutoBackupFolderError = "Ordnerzugriff verloren — tippen zum Neuauswählen"
    override val labelChangeFolder = "Ändern"
    override val labelTurnOff = "Ausschalten"
    override val msgAutoBackupDescription =
        "Änderungen werden nach jeder Datenbankänderung direkt übernommen, keine Sorge."
    override fun labelAutoBackupFolder(folderName: String): String = "Aktueller Speicherort: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Zuletzt gespeichert: $time"

    override val labelTutorialHelp = "Hilfe"
    override val labelTutorialNew = "Neu"
    override val labelOk = "OK"
    override val labelHide = "Ausblenden"
    override val labelResetTutorials = "Anleitungen zurücksetzen"
    override val labelTutorialsReset = "Anleitungen zurückgesetzt"
    override val titleTimelineTutorial = "Kurze Tipps"
    override val tutorialTimelineTapHint = "Tippe auf eine Karte, um Sätze aufzuklappen und Zeiten zu sehen"
    override val tutorialTimelineSwipeHint = "Wische eine Karte nach links zum Löschen"
    override val titleExercisePickerTutorial = "Übungen verwalten"
    override val tutorialExerciseHoldHint =
        "Übung oder Training gedrückt halten, um zu bearbeiten oder zu löschen"
    override val devHideDeveloperOptions = "Entwickleroptionen ausblenden"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "Noch $steps× tippen für Entwickleroptionen"
    override val labelDeveloperOptionsEnabled = "Entwickleroptionen aktiviert"
    override val labelDeveloperOptionsAlreadyEnabled = "Entwickleroptionen sind bereits aktiviert"
    override val labelDeveloperOptionsHidden = "Entwickleroptionen ausgeblendet"
    override val titleWorkoutTutorial = "Training erstellen"
    override val tutorialWorkoutIntro =
        "Ein Training ist eine wiederverwendbare Übungsroutine, die du auf dem Startbildschirm auf einmal erfassen kannst."
    override val tutorialWorkoutReorderHint = "Karte gedrückt halten und ziehen, um sie neu anzuordnen"
    override val tutorialSampleSquat = "Kniebeuge"
    override val tutorialSampleBenchPress = "Bankdrücken"
    override val tutorialSamplePullUp = "Klimmzug"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "1 Satz verschieben auf" else "$count Sätze verschieben auf"
    override val titleMoveDay = "Tag verschieben"
    override val labelExtendFrom = "Erweitern ab:"
    override val labelPlaceAtTop = "Oben"
    override val labelPlaceAtBottom = "Unten"
    override val errorCannotExtendSameDay = "Gleicher Tag kann nicht erweitert werden"
    override val errorFutureTimestamp = "Datum oder Uhrzeit darf nicht in der Zukunft liegen"
    override val errorDailyRecordLimitReached = "Tageslimit für Einträge erreicht"
    override val errorHistoryLoad = "Trainingsverlauf konnte nicht geladen werden"
    override val errorHistoryUpdate = "Trainingsverlauf konnte nicht aktualisiert werden"
    override val labelRetry = "Erneut versuchen"
    override val labelDone = "Fertig"
    override val labelPreviousDay = "Vorheriger Tag"
    override val labelNextDay = "Nächster Tag"
    override val titleMonthlyTutorial = "Monatskalender"
    override val tutorialMonthlyTapHint = "Tippe auf einen protokollierten Tag, um dorthin zu springen"
    override val tutorialMonthlyHoldHint = "Halte einen vergangenen oder heutigen Tag gedrückt, um Einträge zu bearbeiten"
    override val tutorialTimelineDragHint = "Halte eine Karte gedrückt, um sie neu zu ordnen oder zu verschieben"
    override val tutorialTimelineDateHeaderHint = "Halte eine Datumsüberschrift gedrückt, um Übungen für diesen Tag zu loggen"
    override val tutorialTimelineMoveDayHint = "Halte eine aktive Datumsüberschrift erneut gedrückt, um den ganzen Tag zu verschieben"
    override val tutorialTimelineTimestampHint = "Tippe auf eine Karte für die Uhrzeit und halte sie gedrückt, um das Datum zu ändern"
    override val tutorialGraphWeightHint = "Höchstes Einzelgewicht pro Trainingseinheit."
    override val tutorialGraphVolumeHint = "Gesamtgewicht einer Einheit (Sätze × Wiederholungen × Gewicht)."
    override val tutorialGraphOneRmHint = "Geschätzte 1RM-Kraft aus deinem besten Satz mit kleinem Bonus für Zusatzsätze."
}
