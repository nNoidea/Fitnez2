package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object UkStrings : EnStrings(
    appLocale = Locale.forLanguageTag("uk"),
    languageName = "Українська",
) {
    override val labelSystemLanguage = "Системна мова"
    override val labelLanguage = "Мова"

    override val errorExerciseNameBlank = "Назва вправи не може бути порожньою"

    override val errorIdMustBeZero = "Нові вправи повинні мати ID 0"

    override fun errorExerciseAlreadyExists(name: String) = "Вправа з назвою '$name' вже існує"
    override fun errorExerciseRenameConflict(name: String) = "Назва вправи '$name' вже використовується"
    override fun errorExerciseNotFoundById(id: String) = "Вправа з ID $id не існує"

    override val errorWorkoutNameBlank = "Будь ласка, введіть назву"
    override fun errorWorkoutAlreadyExists(name: String) = "Тренування з назвою '$name' вже існує"
    override val errorWorkoutNoExercises = "Будь ласка, додайте хоча б одну вправу"
    override val errorWorkoutEmpty = "Тренування порожнє"
    override val labelCreateExercise = "Створити вправу"
    override val labelWorkoutName = "Назва Тренування"
    override val labelWorkout = "Тренування"
    override val labelExercise = "Вправа"
    override val labelAdd = "Додати"
    override val labelExerciseName = "Назва Вправи"
    override val labelSave = "Зберегти"
    override val labelCancel = "Скасувати"
    override val labelClose = "Закрити"
    override val labelDelete = "Видалити"
    override val labelAiTranslationsDisclaimer = "Переклади виконані штучним інтелектом"
    
    override val labelTimeline = "Хронологія"
    override val labelMonthly = "Щомісяця"
    override val labelSettings = "Налаштування"

    override val labelSets = "Підходи"
    override val labelReps = "Повтори"

    override fun labelEdit(target: String) = "Редагувати $target"

    override val labelSelectExercise = "Виберіть Що-небудь"
    override val labelWeightUnit = "Одиниця Ваги"
    override val labelOpenDrawer = "Відкрити Панель Навігації"
    override val labelHistoryEmpty = "Історії ще немає."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Редагувати вправу"

    override val labelRecordDeleted = "Запис видалено"
    override val labelRecordsDeleted = "Записи видалено"
    override val labelUndo = "Скасувати"

    override val labelToday = "Сьогодні"
    override val labelYesterday = "Вчора"
    override val labelDeleteExerciseWarning = "Ця дія видалить всі записи і її не можна скасувати"
    override val labelDeleteWorkoutWarning = "Ви впевнені, що хочете видалити це тренування?"
    
    override val labelExerciseNamePlaceholder = "наприклад, Жим лежачи"
    
    override val labelDefaultExerciseValues = "Значення Вправи За Замовчуванням"

    override val labelDefaultSets = "Підходи За Замовчуванням"
    override val labelDefaultReps = "Повтори За Замовчуванням"
    override val labelDefaultWeight = "Вага За Замовчуванням"
    
    override val labelBack = "Назад"
    
    override val labelRotation = "Автоповорот"
    override val labelRotationSystem = "Як У Системі"
    override val labelRotationOn = "Увімк"
    override val labelRotationOff = "Вимк"

    override val labelExportData = "Експорт Даних"
    override val labelImportData = "Імпорт Даних"
    override val labelExportSuccess = "Експорт Успішний"
    override val labelExportFailed = "Помилка Експорту"
    override val labelImportSuccess = "Імпорт Успішний"
    override val labelImportFailed = "Помилка Імпорту"
    
    override val titleImportWarning = "Перезаписати Дані?"
    override val msgImportWarning = 
        "Це назавжди видалить вашу поточну базу даних і замінить її імпортованими " +
        "даними. Цю дію не можна скасувати."
    override val labelConfirm = "Підтвердити"
    override val labelDeveloperOptions = "Параметри розробника"
    override val unitKg = "кг"
    override val unitLb = "фунт"
    override val labelUnknownExercise = "Невідома вправа"

    // Developer Options
    override val devColorPalette = "Колірна палітра"
    override val devViewColors = "Перегляд Кольорів"
    override val devDatabase = "База даних"
    override val devRunStressTest = "Запустити Стрес-Тест Даних"
    override val devStressTestDescription = "Очистити БД і вставити 1 млн записів"
    override val devStressTestConfirmTitle = "Запустити стрес-тест?"
    override val devStressTestConfirmMessage = 
        "⚠️ ПОПЕРЕДЖЕННЯ: Це назавжди ВИДАЛИТЬ ВСІ існуючі дані і замінить їх приблизно 1 мільйоном " +
        "згенерованих записів.\n\nЦей процес може зайняти хвилину."
    override val devWipeAndGenerate = "Очистити і згенерувати"
    override val devGeneratingData = "Генерація даних..."

    // Validation Errors
    override val errorSetsPositive = "Підходи повинні бути більшими за 0"
    override val errorRepsPositive = "Повтори повинні бути більшими за 0"
    override val errorWeightInvalid = "Невірне значення ваги"
    
    override val labelGoToCurrentMonth = "Перейти до поточного місяця"
    
    // Graph Screen Translations
    override val labelGraph = "Графік"
    override val labelNoDataForExercise = "Історії записів для цієї вправи ще немає"
    override val labelNoExercises = "Вправи не знайдені. Спочатку створіть вправу!"
    override val labelCompareBy = "Порівняти за"
    override val labelGraphMaxWeight = "Вага"
    override val labelGraphVolume = "Об'єм"

    // Unsaved Work Dialog
    override val titleNoName = "Без Назви"
    override val msgNoName = "Хочете закрити чи ввести назву і зберегти?"
    override val titleUnsavedWork = "Незбережена Робота"
    override val msgUnsavedWork = "Хочете закрити чи зберегти?"
    override val labelDiscard = "Скасувати"
    override val labelEditAction = "Редагувати"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Тренування"
    override val labelExercises = "Вправи"

    // In-App Font Settings
    override val labelInAppFont = "Шрифт програми"
    override val labelFontSystemDefault = "Системний за замовчуванням"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Закруглений"

    // Auto-Backup
    override val labelAutoBackup = "Авторезервування"
    override val labelAutoBackupOff = "Вимк."
    override val labelAutoBackupEnabled = "Авторезервування увімкнено"
    override val labelAutoBackupDisabled = "Авторезервування вимкнено"
    override val labelAutoBackupFailed = "Помилка авторезервування"
    override val labelAutoBackupFolderError = "Втрачено доступ до теки — торкніться для вибору"
    override val labelChangeFolder = "Змінити"
    override val labelTurnOff = "Вимкнути"
    override val msgAutoBackupDescription =
        "Зміни зберігаються одразу після кожного оновлення бази даних, не хвилюйтеся."
    override fun labelAutoBackupFolder(folderName: String): String = "Поточне розташування: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Останнє збереження: $time"

    override val labelTutorialHelp = "Довідка"
    override val labelTutorialNew = "Нове"
    override val labelOk = "ОК"
    override val labelHide = "Сховати"
    override val labelResetTutorials = "Скинути підказки"
    override val labelTutorialsReset = "Підказки скинуто"
    override val titleTimelineTutorial = "Швидкі поради"
    override val tutorialTimelineTapHint = "Торкніться картки, щоб розгорнути підходи та час"
    override val tutorialTimelineSwipeHint = "Змахніть картку ліворуч для видалення"
    override val titleExercisePickerTutorial = "Керування вправами"
    override val tutorialExerciseHoldHint =
        "Утримуйте вправу або тренування для редагування чи видалення"
    override val devHideDeveloperOptions = "Приховати параметри розробника"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "Залишилося $steps дотиків до параметрів розробника"
    override val labelDeveloperOptionsEnabled = "Параметри розробника ввімкнено"
    override val labelDeveloperOptionsAlreadyEnabled = "Параметри розробника вже ввімкнено"
    override val labelDeveloperOptionsHidden = "Параметри розробника приховано"
    override val titleWorkoutTutorial = "Створення тренування"
    override val tutorialWorkoutIntro =
        "Тренування — це багаторазова програма вправ, яку можна записати одразу з головного екрана."
    override val tutorialWorkoutReorderHint = "Утримуйте картку та перетягніть її, щоб змінити порядок"
    override val tutorialSampleSquat = "Присідання"
    override val tutorialSampleBenchPress = "Жим лежачи"
    override val tutorialSamplePullUp = "Підтягування"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "Перенести 1 підхід на" else "Перенести $count підх. на"
    override val titleMoveDay = "Перемістити день"
    override val labelExtendFrom = "Додати:"
    override val labelPlaceAtTop = "Зверху"
    override val labelPlaceAtBottom = "Знизу"
    override val errorCannotExtendSameDay = "Не можна перенести на той самий день"
    override val errorFutureTimestamp = "Не можна обрати дату чи час у майбутньому"
    override val errorDailyRecordLimitReached = "Досягнуто денний ліміт записів"
    override val errorHistoryLoad = "Не вдалося завантажити історію тренувань"
    override val errorHistoryUpdate = "Не вдалося оновити історію тренувань"
    override val labelRetry = "Повторити"
    override val labelDone = "Готово"
    override val labelPreviousDay = "Попередній день"
    override val labelNextDay = "Наступний день"
    override val titleMonthlyTutorial = "Місячний календар"
    override val tutorialMonthlyTapHint = "Торкніться дня із записом, щоб перейти до нього у стрічці"
    override val tutorialMonthlyHoldHint = "Утримуйте будь-який минулий або поточний день, щоб додати чи змінити записи"
    override val tutorialTimelineDragHint = "Утримуйте картку, щоб змінити порядок або перенести на сусідні дні"
    override val tutorialTimelineDateHeaderHint = "Утримуйте заголовок дати, щоб записувати вправи на цей день"
    override val tutorialTimelineMoveDayHint = "Утримуйте активний заголовок дати ще раз, щоб перенести весь день"
    override val tutorialTimelineTimestampHint = "Торкніться картки, щоб побачити час, а потім утримуйте час для зміни дати"
    override val tutorialGraphWeightHint = "Найбільша вага, піднята за одне тренування."
    override val tutorialGraphVolumeHint = "Загальна піднята вага за тренування (підходи × повторення × вага)."
    override val tutorialGraphOneRmHint = "Орієнтовний 1ПМ за найкращим підходом із невеликим бонусом за додаткові підходи."
}
