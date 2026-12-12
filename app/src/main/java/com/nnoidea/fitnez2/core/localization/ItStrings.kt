package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object ItStrings : EnStrings(
    appLocale = Locale.forLanguageTag("it"),
    languageName = "Italiano",
) {
    override val labelSystemLanguage = "Lingua di sistema"
    override val labelLanguage = "Lingua"

    override val errorExerciseNameBlank = "Il nome dell'esercizio non può essere vuoto"

    override val errorIdMustBeZero = "I nuovi esercizi devono avere un ID pari a 0"

    override fun errorExerciseAlreadyExists(name: String) = "L'esercizio con il nome '$name' esiste già"
    override fun errorExerciseRenameConflict(name: String) = "Il nome dell'esercizio '$name' è già in uso"
    override fun errorExerciseNotFoundById(id: String) = "L'esercizio con ID $id non esiste"

    override val errorWorkoutNameBlank = "Inserisci un nome"
    override fun errorWorkoutAlreadyExists(name: String) = "L'allenamento con il nome '$name' esiste già"
    override val errorWorkoutNoExercises = "Aggiungi almeno un esercizio"
    override val errorWorkoutEmpty = "L'allenamento è vuoto"
    override val labelCreateExercise = "Crea esercizio"
    override val labelWorkoutName = "Nome Allenamento"
    override val labelWorkout = "Allenamento"
    override val labelExercise = "Esercizio"
    override val labelAdd = "Aggiungi"
    override val labelExerciseName = "Nome Esercizio"
    override val labelSave = "Salva"
    override val labelCancel = "Annulla"
    override val labelClose = "Chiudi"
    override val labelDelete = "Elimina"
    override val labelAiTranslationsDisclaimer = "Le traduzioni sono effettuate dall'Intelligenza Artificiale"

    override val labelTimeline = "Cronologia"
    override val labelMonthly = "Mensile"
    override val labelSettings = "Impostazioni"

    override val labelSets = "Serie"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "Modifica $target"

    override val labelSelectExercise = "Seleziona Qualcosa"
    override val labelWeightUnit = "Unità Di Peso"
    override val labelOpenDrawer = "Apri Menu Di Navigazione"
    override val labelHistoryEmpty = "Nessuna cronologia ancora."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Modifica esercizio"

    override val labelRecordDeleted = "Record eliminato"
    override val labelRecordsDeleted = "Record eliminati"
    override val labelUndo = "Annulla"

    override val labelToday = "Oggi"
    override val labelYesterday = "Ieri"
    override val labelDeleteExerciseWarning = "Questa azione eliminerà tutti i record e non può essere annullata"
    override val labelDeleteWorkoutWarning = "Sei sicuro di voler eliminare questo allenamento?"
    
    override val labelExerciseNamePlaceholder = "es. Panca piana"
    
    override val labelDefaultExerciseValues = "Valori Predefiniti Esercizio"

    override val labelDefaultSets = "Serie Predefinite"
    override val labelDefaultReps = "Reps Predefinite"
    override val labelDefaultWeight = "Peso Predefinito"
    
    override val labelBack = "Indietro"
    
    override val labelRotation = "Rotazione automatica"
    override val labelRotationSystem = "Segui Il Sistema"
    override val labelRotationOn = "Attivo"
    override val labelRotationOff = "Disattivo"

    override val labelExportData = "Esporta Dati"
    override val labelImportData = "Importa Dati"
    override val labelExportSuccess = "Esportazione Completata"
    override val labelExportFailed = "Esportazione Fallita"
    override val labelImportSuccess = "Importazione Completata"
    override val labelImportFailed = "Importazione Fallita"
    
    override val titleImportWarning = "Sovrascrivere I Dati?"
    override val msgImportWarning = 
        "Questo eliminerà permanentemente il database corrente e lo sostituirà con i dati " +
        "importati. Questa azione non può essere annullata."
    override val labelConfirm = "Conferma"
    override val labelDeveloperOptions = "Opzioni sviluppatore"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Esercizio sconosciuto"

    // Developer Options
    override val devColorPalette = "Tavolozza colori"
    override val devViewColors = "Visualizza Colori"
    override val devDatabase = "Database"
    override val devRunStressTest = "Esegui Stress Test Dati"
    override val devStressTestDescription = "Cancella DB e inserisci 1 milione di record"
    override val devStressTestConfirmTitle = "Eseguire lo stress test?"
    override val devStressTestConfirmMessage = 
        "⚠️ AVVERTIMENTO: Questo eliminerà permanentemente TUTTI i dati esistenti e li sostituirà con circa 1 milione " +
        "di record generati.\n\nQuesto processo potrebbe richiedere un minuto."
    override val devWipeAndGenerate = "Cancella e genera"
    override val devGeneratingData = "Generazione dati..."

    // Validation Errors
    override val errorSetsPositive = "Le serie devono essere maggiori di 0"
    override val errorRepsPositive = "Le reps devono essere maggiori di 0"
    override val errorWeightInvalid = "Valore peso non valido"
    
    override val labelGoToCurrentMonth = "Vai al mese corrente"
    
    // Graph Screen Translations
    override val labelGraph = "Grafico"
    override val labelNoDataForExercise = "Nessuna cronologia record per questo esercizio ancora"
    override val labelNoExercises = "Nessun esercizio trovato. Crea prima un esercizio!"
    override val labelCompareBy = "Confronta per"
    override val labelGraphMaxWeight = "Peso"
    override val labelGraphVolume = "Volume"

    // Unsaved Work Dialog
    override val titleNoName = "Senza Nome"
    override val msgNoName = "Vuoi scartare o inserire un nome e salvare?"
    override val titleUnsavedWork = "Lavoro Non Salvato"
    override val msgUnsavedWork = "Vuoi scartare o salvare?"
    override val labelDiscard = "Scarta"
    override val labelEditAction = "Modifica"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Allenamenti"
    override val labelExercises = "Esercizi"

    // In-App Font Settings
    override val labelInAppFont = "Carattere dell'app"
    override val labelFontSystemDefault = "Predefinito di sistema"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Arrotondato"

    // Auto-Backup
    override val labelAutoBackup = "Backup automatico"
    override val labelAutoBackupOff = "Disattivato"
    override val labelAutoBackupEnabled = "Backup automatico attivato"
    override val labelAutoBackupDisabled = "Backup automatico disattivato"
    override val labelAutoBackupFailed = "Backup automatico non riuscito"
    override val labelAutoBackupFolderError = "Accesso alla cartella perso — tocca per riselezionare"
    override val labelChangeFolder = "Cambia"
    override val labelTurnOff = "Disattiva"
    override val msgAutoBackupDescription =
        "Le modifiche vengono applicate direttamente dopo ogni aggiornamento del database, non preoccuparti."
    override fun labelAutoBackupFolder(folderName: String): String = "Posizione attuale: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Ultimo salvataggio: $time"

    override val labelTutorialHelp = "Aiuto"
    override val labelTutorialNew = "Novità"
    override val labelOk = "OK"
    override val labelHide = "Nascondi"
    override val labelResetTutorials = "Ripristina tutorial"
    override val labelTutorialsReset = "Tutorial ripristinati"
    override val titleTimelineTutorial = "Consigli rapidi"
    override val tutorialTimelineTapHint = "Tocca una scheda per aprire le serie e vedere gli orari"
    override val tutorialTimelineSwipeHint = "Scorri una scheda a sinistra per eliminare"
    override val titleExercisePickerTutorial = "Gestione esercizi"
    override val tutorialExerciseHoldHint =
        "Tieni premuto un esercizio o allenamento per modificare o eliminare"
    override val devHideDeveloperOptions = "Nascondi opzioni sviluppatore"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "Mancano $steps tocchi alle opzioni sviluppatore"
    override val labelDeveloperOptionsEnabled = "Opzioni sviluppatore attivate"
    override val labelDeveloperOptionsAlreadyEnabled = "Le opzioni sviluppatore sono già attive"
    override val labelDeveloperOptionsHidden = "Opzioni sviluppatore nascoste"
    override val titleWorkoutTutorial = "Creare un allenamento"
    override val tutorialWorkoutIntro =
        "Un allenamento è una routine riutilizzabile di esercizi che puoi registrare tutta insieme dalla schermata principale."
    override val tutorialWorkoutReorderHint = "Tieni premuta una scheda e trascina per riordinare"
    override val tutorialSampleSquat = "Squat"
    override val tutorialSampleBenchPress = "Panca piana"
    override val tutorialSamplePullUp = "Trazioni"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "Sposta 1 serie a" else "Sposta $count serie a"
    override val titleMoveDay = "Sposta giorno"
    override val labelExtendFrom = "Estendi da:"
    override val labelPlaceAtTop = "In alto"
    override val labelPlaceAtBottom = "In basso"
    override val errorCannotExtendSameDay = "Impossibile estendere lo stesso giorno"
    override val errorFutureTimestamp = "Non puoi impostare una data o un'ora futura"
    override val errorDailyRecordLimitReached = "Limite giornaliero di registrazioni raggiunto"
    override val errorHistoryLoad = "Impossibile caricare la cronologia degli allenamenti"
    override val errorHistoryUpdate = "Impossibile aggiornare la cronologia degli allenamenti"
    override val labelRetry = "Riprova"
    override val labelDone = "Fatto"
    override val labelPreviousDay = "Giorno precedente"
    override val labelNextDay = "Giorno successivo"
    override val titleMonthlyTutorial = "Calendario mensile"
    override val tutorialMonthlyTapHint = "Tocca un giorno registrato per andare a quella data nella cronologia"
    override val tutorialMonthlyHoldHint = "Tieni premuto un giorno passato o oggi per aggiungere o modificare"
    override val tutorialTimelineDragHint = "Tieni premuta una scheda per riordinarla o spostarla nei giorni vicini"
    override val tutorialTimelineDateHeaderHint = "Tieni premuta un'intestazione data per registrare gli esercizi in quel giorno"
    override val tutorialTimelineMoveDayHint = "Tieni premuta di nuovo un'intestazione data attiva per spostare l'intera giornata"
    override val tutorialTimelineTimestampHint = "Tocca una scheda per mostrare l'orario, poi tienilo premuto per cambiare la data"
    override val tutorialGraphWeightHint = "Il peso più alto sollevato in ogni sessione."
    override val tutorialGraphVolumeHint = "Peso totale sollevato in una sessione (serie × ripetizioni × peso)."
    override val tutorialGraphOneRmHint = "Massimale 1RM stimato dalla tua serie migliore, con un piccolo bonus per le serie extra."
}
