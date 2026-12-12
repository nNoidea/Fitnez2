package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object FrStrings : EnStrings(
    appLocale = Locale.forLanguageTag("fr"),
    languageName = "Français",
) {
    override val labelSystemLanguage = "Langue du système"
    override val labelLanguage = "Langue"

    override val errorExerciseNameBlank = "Le nom de l'exercice ne peut pas être vide"

    override val errorIdMustBeZero = "Les nouveaux exercices doivent avoir un ID de 0"

    override fun errorExerciseAlreadyExists(name: String) = "L'exercice avec le nom '$name' existe déjà"
    override fun errorExerciseRenameConflict(name: String) = "Le nom de l'exercice '$name' est déjà utilisé"
    override fun errorExerciseNotFoundById(id: String) = "L'exercice avec l'ID $id n'existe pas"

    override val errorWorkoutNameBlank = "Veuillez entrer un nom"
    override fun errorWorkoutAlreadyExists(name: String) = "L'entraînement avec le nom '$name' existe déjà"
    override val errorWorkoutNoExercises = "Veuillez ajouter au moins un exercice"
    override val errorWorkoutEmpty = "L'entraînement est vide"
    override val labelCreateExercise = "Créer un exercice"
    override val labelWorkoutName = "Nom De L'Entraînement"
    override val labelWorkout = "Entraînement"
    override val labelExercise = "Exercice"
    override val labelAdd = "Ajouter"
    override val labelExerciseName = "Nom De L'Exercice"
    override val labelSave = "Enregistrer"
    override val labelCancel = "Annuler"
    override val labelClose = "Fermer"
    override val labelDelete = "Supprimer"
    override val labelAiTranslationsDisclaimer = "Les traductions sont effectuées par Intelligence Artificielle"

    override val labelTimeline = "Chronologie"
    override val labelMonthly = "Mensuel"
    override val labelSettings = "Paramètres"

    override val labelSets = "Séries"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "Modifier $target"

    override val labelSelectExercise = "Sélectionner Quelque Chose"
    override val labelWeightUnit = "Unité De Poids"
    override val labelOpenDrawer = "Ouvrir Le Menu De Navigation"
    override val labelHistoryEmpty = "Pas encore d'historique."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Modifier l'exercice"

    override val labelRecordDeleted = "Enregistrement supprimé"
    override val labelRecordsDeleted = "Enregistrements supprimés"
    override val labelUndo = "Annuler"

    override val labelToday = "Aujourd'hui"
    override val labelYesterday = "Hier"
    override val labelDeleteExerciseWarning = "Cette action supprimera tous les enregistrements et ne peut pas être annulée"
    override val labelDeleteWorkoutWarning = "Êtes-vous sûr de vouloir supprimer cet entraînement ?"
    
    override val labelExerciseNamePlaceholder = "ex. Développé couché"
    
    override val labelDefaultExerciseValues = "Valeurs Par Défaut De L'Exercice"

    override val labelDefaultSets = "Séries Par Défaut"
    override val labelDefaultReps = "Reps Par Défaut"
    override val labelDefaultWeight = "Poids Par Défaut"
    
    override val labelBack = "Retour"
    
    override val labelRotation = "Rotation automatique"
    override val labelRotationSystem = "Suivre Le Système"
    override val labelRotationOn = "Activé"
    override val labelRotationOff = "Désactivé"

    override val labelExportData = "Exporter Les Données"
    override val labelImportData = "Importer Les Données"
    override val labelExportSuccess = "Exportation Réussie"
    override val labelExportFailed = "Échec De L'Exportation"
    override val labelImportSuccess = "Importation Réussie"
    override val labelImportFailed = "Échec De L'Importation"
    
    override val titleImportWarning = "Remplacer Les Données ?"
    override val msgImportWarning = 
        "Cela supprimera définitivement votre base de données actuelle et la remplacera par les " +
        "données importées. Cette action ne peut pas être annulée."
    override val labelConfirm = "Confirmer"
    override val labelDeveloperOptions = "Options de développement"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Exercice inconnu"

    // Developer Options
    override val devColorPalette = "Palette de couleurs"
    override val devViewColors = "Voir Les Couleurs"
    override val devDatabase = "Base de données"
    override val devRunStressTest = "Exécuter Le Test De Stress"
    override val devStressTestDescription = "Effacer la BD et insérer 1M d'enregistrements"
    override val devStressTestConfirmTitle = "Exécuter le test de stress ?"
    override val devStressTestConfirmMessage = 
        "⚠️ AVERTISSEMENT : Cela supprimera définitivement TOUTES les données existantes et les remplacera par ~1 " +
        "million d'enregistrements générés.\n\nCe processus peut prendre une minute."
    override val devWipeAndGenerate = "Effacer et générer"
    override val devGeneratingData = "Génération des données..."

    // Validation Errors
    override val errorSetsPositive = "Les séries doivent être supérieures à 0"
    override val errorRepsPositive = "Les reps doivent être supérieures à 0"
    override val errorWeightInvalid = "Valeur de poids invalide"
    
    override val labelGoToCurrentMonth = "Aller au mois actuel"
    
    // Graph Screen Translations
    override val labelGraph = "Graphique"
    override val labelNoDataForExercise = "Pas encore d'historique d'enregistrement pour cet exercice"
    override val labelNoExercises = "Aucun exercice trouvé. Créez d'abord un exercice !"
    override val labelCompareBy = "Comparer par"
    override val labelGraphMaxWeight = "Poids"
    override val labelGraphVolume = "Volume"

    // Unsaved Work Dialog
    override val titleNoName = "Sans Nom"
    override val msgNoName = "Voulez-vous abandonner ou entrer un nom et enregistrer ?"
    override val titleUnsavedWork = "Travail Non Enregistré"
    override val msgUnsavedWork = "Voulez-vous abandonner ou enregistrer ?"
    override val labelDiscard = "Abandonner"
    override val labelEditAction = "Modifier"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Entraînements"
    override val labelExercises = "Exercices"

    // In-App Font Settings
    override val labelInAppFont = "Police de l'application"
    override val labelFontSystemDefault = "Par défaut du système"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Arrondi"

    // Auto-Backup
    override val labelAutoBackup = "Sauvegarde automatique"
    override val labelAutoBackupOff = "Désactivée"
    override val labelAutoBackupEnabled = "Sauvegarde automatique activée"
    override val labelAutoBackupDisabled = "Sauvegarde automatique désactivée"
    override val labelAutoBackupFailed = "Échec de la sauvegarde automatique"
    override val labelAutoBackupFolderError = "Accès au dossier perdu — appuyez pour resélectionner"
    override val labelChangeFolder = "Changer"
    override val labelTurnOff = "Désactiver"
    override val msgAutoBackupDescription =
        "Les modifications sont appliquées directement après chaque changement de base de données, ne vous inquiétez pas."
    override fun labelAutoBackupFolder(folderName: String): String = "Emplacement actuel : $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Dernier enregistrement : $time"

    override val labelTutorialHelp = "Aide"
    override val labelTutorialNew = "Nouveau"
    override val labelOk = "OK"
    override val labelHide = "Masquer"
    override val labelResetTutorials = "Réinitialiser les tutoriels"
    override val labelTutorialsReset = "Tutoriels réinitialisés"
    override val titleTimelineTutorial = "Astuces rapides"
    override val tutorialTimelineTapHint = "Appuyez sur une carte pour déplier les séries et voir l'heure"
    override val tutorialTimelineSwipeHint = "Glissez une carte vers la gauche pour supprimer"
    override val titleExercisePickerTutorial = "Gérer les exercices"
    override val tutorialExerciseHoldHint =
        "Maintenez appuyé un exercice ou une séance pour modifier ou supprimer"
    override val devHideDeveloperOptions = "Masquer les options de développement"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "Plus que $steps appuis pour les options de développement"
    override val labelDeveloperOptionsEnabled = "Options de développement activées"
    override val labelDeveloperOptionsAlreadyEnabled = "Les options de développement sont déjà activées"
    override val labelDeveloperOptionsHidden = "Options de développement masquées"
    override val titleWorkoutTutorial = "Créer une séance"
    override val tutorialWorkoutIntro =
        "Une séance est une routine d'exercices réutilisable que vous pouvez enregistrer en une seule fois depuis l'accueil."
    override val tutorialWorkoutReorderHint = "Maintenez appuyée une carte puis faites glisser pour réorganiser"
    override val tutorialSampleSquat = "Squat"
    override val tutorialSampleBenchPress = "Développé couché"
    override val tutorialSamplePullUp = "Traction"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "Déplacer 1 série vers" else "Déplacer $count séries vers"
    override val titleMoveDay = "Déplacer le jour"
    override val labelExtendFrom = "Étendre depuis :"
    override val labelPlaceAtTop = "En haut"
    override val labelPlaceAtBottom = "En bas"
    override val errorCannotExtendSameDay = "Impossible d'étendre le même jour"
    override val errorFutureTimestamp = "Impossible de choisir une date ou une heure future"
    override val errorDailyRecordLimitReached = "Limite quotidienne d'enregistrements atteinte"
    override val errorHistoryLoad = "Impossible de charger l’historique des entraînements"
    override val errorHistoryUpdate = "Impossible de mettre à jour l’historique des entraînements"
    override val labelRetry = "Réessayer"
    override val labelDone = "Terminé"
    override val labelPreviousDay = "Jour précédent"
    override val labelNextDay = "Jour suivant"
    override val titleMonthlyTutorial = "Calendrier mensuel"
    override val tutorialMonthlyTapHint = "Touchez un jour enregistré pour y accéder dans la chronologie"
    override val tutorialMonthlyHoldHint = "Appuyez longuement sur un jour passé ou actuel pour ajouter ou modifier"
    override val tutorialTimelineDragHint = "Appuyez longuement sur une carte pour la réorganiser ou la déplacer"
    override val tutorialTimelineDateHeaderHint = "Appuyez longuement sur un en-tête de date pour enregistrer des exercices ce jour-là"
    override val tutorialTimelineMoveDayHint = "Maintenez à nouveau un en-tête de date actif pour déplacer toute la journée"
    override val tutorialTimelineTimestampHint = "Touchez une carte pour afficher l'heure, puis maintenez l'heure pour changer la date"
    override val tutorialGraphWeightHint = "Poids le plus lourd soulevé lors de chaque séance."
    override val tutorialGraphVolumeHint = "Poids total soulevé sur une séance (séries × répétitions × poids)."
    override val tutorialGraphOneRmHint = "1RM estimé à partir de votre meilleure série, avec un léger bonus pour les séries en plus."
}
