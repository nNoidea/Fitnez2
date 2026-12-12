package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object EsStrings : EnStrings(
    appLocale = Locale.forLanguageTag("es"),
    languageName = "Español",
) {
    override val labelSystemLanguage = "Idioma del sistema"
    override val labelLanguage = "Idioma"

    override val errorExerciseNameBlank = "El nombre del ejercicio no puede estar vacío"

    override val errorIdMustBeZero = "Los nuevos ejercicios deben tener un ID de 0"

    override fun errorExerciseAlreadyExists(name: String) = "El ejercicio con nombre '$name' ya existe"
    override fun errorExerciseRenameConflict(name: String) = "El nombre del ejercicio '$name' ya está en uso"
    override fun errorExerciseNotFoundById(id: String) = "El ejercicio con ID $id no existe"

    override val errorWorkoutNameBlank = "Por favor, introduce un nombre"
    override fun errorWorkoutAlreadyExists(name: String) = "El entrenamiento con nombre '$name' ya existe"
    override val errorWorkoutNoExercises = "Por favor, añade al menos un ejercicio"
    override val errorWorkoutEmpty = "El entrenamiento está vacío"
    override val labelCreateExercise = "Crear un ejercicio" // English is "Create an exercise" (Sentence Case).
    override val labelWorkoutName = "Nombre Del Entrenamiento"
    override val labelWorkout = "Entrenamiento"
    override val labelExercise = "Ejercicio"
    override val labelAdd = "Añadir"
    override val labelExerciseName = "Nombre Del Ejercicio"
    override val labelSave = "Guardar"
    override val labelCancel = "Cancelar"
    override val labelClose = "Cerrar"
    override val labelDelete = "Eliminar"
    override val labelAiTranslationsDisclaimer = "Las traducciones son realizadas por Inteligencia Artificial"

    override val labelTimeline = "Cronología"
    override val labelMonthly = "Mensual"
    override val labelSettings = "Ajustes"

    override val labelSets = "Series"
    override val labelReps = "Reps"

    override fun labelEdit(target: String) = "Editar $target"

    override val labelSelectExercise = "Seleccionar Algo"
    override val labelWeightUnit = "Unidad De Peso"
    override val labelOpenDrawer = "Abrir Menú De Navegación"
    override val labelHistoryEmpty = "Aún no hay historial."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Editar ejercicio"

    override val labelRecordDeleted = "Registro eliminado"
    override val labelRecordsDeleted = "Registros eliminados"
    override val labelUndo = "Deshacer"

    override val labelToday = "Hoy"
    override val labelYesterday = "Ayer"
    override val labelDeleteExerciseWarning = "Esta acción eliminará todos los registros y no se puede deshacer"
    override val labelDeleteWorkoutWarning = "¿Estás seguro de que deseas eliminar este entrenamiento?"
    
    override val labelExerciseNamePlaceholder = "ej. Press de banca"
    
    override val labelDefaultExerciseValues = "Valores predeterminados del ejercicio"

    override val labelDefaultSets = "Series predeterminadas"
    override val labelDefaultReps = "Reps predeterminadas"
    override val labelDefaultWeight = "Peso predeterminado"
    
    override val labelBack = "Atrás"
    
    override val labelRotation = "Rotación automática"
    override val labelRotationSystem = "Seguir sistema"
    override val labelRotationOn = "Activado"
    override val labelRotationOff = "Desactivado"

    override val labelExportData = "Exportar datos"
    override val labelImportData = "Importar datos"
    override val labelExportSuccess = "Exportación exitosa"
    override val labelExportFailed = "Error en la exportación"
    override val labelImportSuccess = "Importación exitosa"
    override val labelImportFailed = "Error en la importación"
    
    override val titleImportWarning = "¿Sobrescribir datos?"
    override val msgImportWarning = 
        "Esto eliminará permanentemente tu base de datos actual y la reemplazará con los " +
        "datos importados. Esta acción no se puede deshacer."
    override val labelConfirm = "Confirmar"
    override val labelDeveloperOptions = "Opciones de desarrollador"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Ejercicio desconocido"

    // Developer Options
    override val devColorPalette = "Paleta de colores"
    override val devViewColors = "Ver colores"
    override val devDatabase = "Base de datos"
    override val devRunStressTest = "Ejecutar prueba de estrés"
    override val devStressTestDescription = "Borrar BD e insertar 1M de registros"
    override val devStressTestConfirmTitle = "¿Ejecutar prueba de estrés?"
    override val devStressTestConfirmMessage = 
        "⚠️ ADVERTENCIA: Esto eliminará permanentemente TODOS los datos existentes y los reemplazará con ~1 " +
        "millón de registros generados.\n\nEste proceso puede tardar un minuto."
    override val devWipeAndGenerate = "Borrar y generar"
    override val devGeneratingData = "Generando datos..."

    // Validation Errors
    override val errorSetsPositive = "Las series deben ser mayores que 0"
    override val errorRepsPositive = "Las reps deben ser mayores que 0"
    override val errorWeightInvalid = "Valor de peso inválido"
    
    override val labelGoToCurrentMonth = "Ir al mes actual"
    
    // Graph Screen Translations
    override val labelGraph = "Gráfico"
    override val labelNoDataForExercise = "Aún no hay historial de registros para este ejercicio"
    override val labelNoExercises = "No se encontraron ejercicios. ¡Crea un ejercicio primero!"
    override val labelCompareBy = "Comparar por"
    override val labelGraphMaxWeight = "Peso"
    override val labelGraphVolume = "Volumen"

    // Unsaved Work Dialog
    override val titleNoName = "Sin nombre"
    override val msgNoName = "¿Quieres descartar o completar un nombre y guardar?"
    override val titleUnsavedWork = "Trabajo no guardado"
    override val msgUnsavedWork = "¿Quieres descartar o guardar?"
    override val labelDiscard = "Descartar"
    override val labelEditAction = "Editar"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Entrenamientos"
    override val labelExercises = "Ejercicios"

    // In-App Font Settings
    override val labelInAppFont = "Fuente de la aplicación"
    override val labelFontSystemDefault = "Predeterminado del sistema"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Redondeado"

    // Auto-Backup
    override val labelAutoBackup = "Copia automática"
    override val labelAutoBackupOff = "Desactivada"
    override val labelAutoBackupEnabled = "Copia automática activada"
    override val labelAutoBackupDisabled = "Copia automática desactivada"
    override val labelAutoBackupFailed = "Error en la copia automática"
    override val labelAutoBackupFolderError = "Acceso a la carpeta perdido — toca para volver a elegir"
    override val labelChangeFolder = "Cambiar"
    override val labelTurnOff = "Desactivar"
    override val msgAutoBackupDescription =
        "Los cambios se aplican directamente tras cada cambio en la base de datos, no te preocupes."
    override fun labelAutoBackupFolder(folderName: String): String = "Ubicación actual: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Último guardado: $time"

    override val labelTutorialHelp = "Ayuda"
    override val labelTutorialNew = "Nuevo"
    override val labelOk = "Aceptar"
    override val labelHide = "Ocultar"
    override val labelResetTutorials = "Restablecer tutoriales"
    override val labelTutorialsReset = "Tutoriales restablecidos"
    override val titleTimelineTutorial = "Consejos rápidos"
    override val tutorialTimelineTapHint = "Toca una tarjeta para desplegar las series y ver las horas"
    override val tutorialTimelineSwipeHint = "Desliza una tarjeta a la izquierda para eliminar"
    override val titleExercisePickerTutorial = "Gestionar ejercicios"
    override val tutorialExerciseHoldHint =
        "Mantén pulsado cualquier ejercicio o entrenamiento para editar o eliminar"
    override val devHideDeveloperOptions = "Ocultar opciones de desarrollador"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "A $steps toques de las opciones de desarrollador"
    override val labelDeveloperOptionsEnabled = "Opciones de desarrollador activadas"
    override val labelDeveloperOptionsAlreadyEnabled = "Las opciones de desarrollador ya están activadas"
    override val labelDeveloperOptionsHidden = "Opciones de desarrollador ocultas"
    override val titleWorkoutTutorial = "Crear un entrenamiento"
    override val tutorialWorkoutIntro =
        "Un entrenamiento es una rutina reutilizable de ejercicios que puedes registrar de una sola vez desde la pantalla de inicio."
    override val tutorialWorkoutReorderHint = "Mantén pulsada una tarjeta y arrástrala para reordenar"
    override val tutorialSampleSquat = "Sentadilla"
    override val tutorialSampleBenchPress = "Press de banca"
    override val tutorialSamplePullUp = "Dominada"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "Mover 1 serie a" else "Mover $count series a"
    override val titleMoveDay = "Mover día"
    override val labelExtendFrom = "Extender desde:"
    override val labelPlaceAtTop = "Arriba"
    override val labelPlaceAtBottom = "Abajo"
    override val errorCannotExtendSameDay = "No se puede extender el mismo día"
    override val errorFutureTimestamp = "No se puede elegir una fecha u hora futura"
    override val errorDailyRecordLimitReached = "Límite diario de registros alcanzado"
    override val errorHistoryLoad = "No se pudo cargar el historial de entrenamientos"
    override val errorHistoryUpdate = "No se pudo actualizar el historial de entrenamientos"
    override val labelRetry = "Reintentar"
    override val labelDone = "Listo"
    override val labelPreviousDay = "Día anterior"
    override val labelNextDay = "Día siguiente"
    override val titleMonthlyTutorial = "Calendario mensual"
    override val tutorialMonthlyTapHint = "Toca cualquier día registrado para ir a esa fecha"
    override val tutorialMonthlyHoldHint = "Mantén pulsado cualquier día pasado o actual para añadir o editar"
    override val tutorialTimelineDragHint = "Mantén pulsada una tarjeta para reordenarla o moverla a días cercanos"
    override val tutorialTimelineDateHeaderHint = "Mantén pulsado un encabezado de fecha para registrar ejercicios en ese día"
    override val tutorialTimelineMoveDayHint = "Mantén pulsado un encabezado de fecha activo de nuevo para mover todo el día"
    override val tutorialTimelineTimestampHint = "Toca una tarjeta para ver la hora y mantenla pulsada para cambiar su fecha"
    override val tutorialGraphWeightHint = "El peso máximo levantado en cada sesión."
    override val tutorialGraphVolumeHint = "Peso total levantado en una sesión (series × repeticiones × peso)."
    override val tutorialGraphOneRmHint =
        "Fuerza máxima estimada (1RM) de tu mejor serie, con un pequeño extra por series adicionales."
}
