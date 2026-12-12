package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object ArStrings : EnStrings(
    appLocale = Locale.forLanguageTag("ar"),
    languageName = "العربية",
) {
    override val labelSystemLanguage = "لغة النظام"
    override val labelLanguage = "اللغة"

    override val errorExerciseNameBlank = "لا يمكن أن يكون اسم التمرين فارغًا"

    override val errorIdMustBeZero = "يجب أن يكون معرف التمرين الجديد 0"

    override fun errorExerciseAlreadyExists(name: String) = "التمرين بالاسم '$name' موجود بالفعل"
    override fun errorExerciseRenameConflict(name: String) = "اسم التمرين '$name' قيد الاستخدام بالفعل"
    override fun errorExerciseNotFoundById(id: String) = "التمرين ذو المعرف $id غير موجود"

    override val errorWorkoutNameBlank = "يرجى إدخال اسم"
    override fun errorWorkoutAlreadyExists(name: String) = "التمرين بالاسم '$name' موجود بالفعل"
    override val errorWorkoutNoExercises = "يرجى إضافة تمرين واحد على الأقل"
    override val errorWorkoutEmpty = "التمرين فارغ"
    override val labelCreateExercise = "إنشاء تمرين"
    override val labelWorkoutName = "اسم التدريب"
    override val labelWorkout = "تدريب"
    override val labelExercise = "تمرين"
    override val labelAdd = "إضافة"
    override val labelExerciseName = "اسم التمرين"
    override val labelSave = "حفظ"
    override val labelCancel = "إلغاء"
    override val labelClose = "إغلاق"
    override val labelDelete = "حذف"
    override val labelAiTranslationsDisclaimer = "الترجمات تمت بواسطة الذكاء الاصطناعي"

    override val labelTimeline = "الجدول الزمني"
    override val labelMonthly = "شهريًا"
    override val labelSettings = "الإعدادات"

    override val labelSets = "مجموعات"
    override val labelReps = "تكرارات"

    override fun labelEdit(target: String) = "تعديل $target"

    override val labelSelectExercise = "اختر شيئًا"
    override val labelWeightUnit = "وحدة الوزن"
    override val labelOpenDrawer = "افتح درج التنقل"
    override val labelHistoryEmpty = "لا يوجد سجل بعد."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "تعديل التمرين"

    override val labelRecordDeleted = "تم حذف السجل"
    override val labelRecordsDeleted = "تم حذف السجلات"
    override val labelUndo = "تراجع"

    override val labelToday = "اليوم"
    override val labelYesterday = "أمس"
    override val labelDeleteExerciseWarning = "سيؤدي هذا الإجراء إلى حذف جميع السجلات ولا يمكن التراجع عنه"
    override val labelDeleteWorkoutWarning = "هل أنت متأكد أنك تريد حذف هذا التدريب؟"
    
    override val labelExerciseNamePlaceholder = "مثال: بنش برس"
    
    override val labelDefaultExerciseValues = "القيم الافتراضية للتمرين"

    override val labelDefaultSets = "المجموعات الافتراضية"
    override val labelDefaultReps = "التكرارات الافتراضية"
    override val labelDefaultWeight = "الوزن الافتراضي"
    
    override val labelBack = "رجوع"
    
    override val labelRotation = "تدوير تلقائي"
    override val labelRotationSystem = "اتبع النظام"
    override val labelRotationOn = "تشغيل"
    override val labelRotationOff = "إيقاف"

    override val labelExportData = "تصدير البيانات"
    override val labelImportData = "استيراد البيانات"
    override val labelExportSuccess = "تم التصدير بنجاح"
    override val labelExportFailed = "فشل التصدير"
    override val labelImportSuccess = "تم الاستيراد بنجاح"
    override val labelImportFailed = "فشل الاستيراد"
    
    override val titleImportWarning = "استبدال البيانات؟"
    override val msgImportWarning = 
        "سيؤدي هذا إلى حذف قاعدة البيانات الحالية نهائيًا واستبدالها بالبيانات " +
        "المستوردة. لا يمكن التراجع عن هذا الإجراء."
    override val labelConfirm = "تأكيد"
    override val labelDeveloperOptions = "خيارات المطور"
    override val unitKg = "كجم"
    override val unitLb = "رطل"
    override val labelUnknownExercise = "تمرين غير معروف"

    // Developer Options
    override val devColorPalette = "لوحة الألوان"
    override val devViewColors = "عرض الألوان"
    override val devDatabase = "قاعدة البيانات"
    override val devRunStressTest = "تشغيل اختبار إجهاد البيانات"
    override val devStressTestDescription = "مسح قاعدة البيانات وإدخال 1 مليون سجل"
    override val devStressTestConfirmTitle = "تشغيل اختبار الإجهاد؟"
    override val devStressTestConfirmMessage = 
        "⚠️ تحذير: سيؤدي هذا إلى حذف جميع البيانات الحالية نهائيًا واستبدالها بحوالي مليون " +
        "سجل تم إنشاؤه.\n\nقد تستغرق هذه العملية دقيقة."
    override val devWipeAndGenerate = "مسح وإنشاء"
    override val devGeneratingData = "جاري إنشاء البيانات..."

    // Validation Errors
    override val errorSetsPositive = "يجب أن تكون المجموعات أكبر من 0"
    override val errorRepsPositive = "يجب أن تكون التكرارات أكبر من 0"
    override val errorWeightInvalid = "قيمة وزن غير صالحة"
    
    override val labelGoToCurrentMonth = "الانتقال إلى الشهر الحالي"
    
    // Graph Screen Translations
    override val labelGraph = "الرسم البياني"
    override val labelNoDataForExercise = "لا يوجد سجل سجلات لهذا التمرين بعد"
    override val labelNoExercises = "لم يتم العثور على تمارين. أنشئ تمرينًا أولاً!"
    override val labelCompareBy = "قارن حسب"
    override val labelGraphMaxWeight = "الوزن"
    override val labelGraphVolume = "الحجم"

    // Unsaved Work Dialog
    override val titleNoName = "بدون اسم"
    override val msgNoName = "هل تريد التجاهل أم ملء الاسم والحفظ؟"
    override val titleUnsavedWork = "عمل غير محفوظ"
    override val msgUnsavedWork = "هل تريد التجاهل أم الحفظ؟"
    override val labelDiscard = "تجاهل"
    override val labelEditAction = "تعديل"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "التدريبات"
    override val labelExercises = "التمارين"

    // In-App Font Settings
    override val labelInAppFont = "خط التطبيق"
    override val labelFontSystemDefault = "افتراضي النظام"
    override val labelFontGoogleSansFlexRounded = "جوجل سانس فليكس المستدير"

    // Auto-Backup
    override val labelAutoBackup = "النسخ الاحتياطي التلقائي"
    override val labelAutoBackupOff = "متوقف"
    override val labelAutoBackupEnabled = "تم تفعيل النسخ الاحتياطي التلقائي"
    override val labelAutoBackupDisabled = "تم إيقاف النسخ الاحتياطي التلقائي"
    override val labelAutoBackupFailed = "فشل النسخ الاحتياطي التلقائي"
    override val labelAutoBackupFolderError = "تم فقدان الوصول إلى المجلد — اضغط لإعادة الاختيار"
    override val labelChangeFolder = "تغيير"
    override val labelTurnOff = "إيقاف"
    override val msgAutoBackupDescription =
        "تُحفظ التغييرات مباشرة بعد كل تعديل في قاعدة البيانات، لا تقلق."
    override fun labelAutoBackupFolder(folderName: String): String = "الموقع الحالي: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "آخر حفظ: $time"

    override val labelTutorialHelp = "مساعدة"
    override val labelTutorialNew = "جديد"
    override val labelOk = "حسناً"
    override val labelHide = "إخفاء"
    override val labelResetTutorials = "إعادة تعيين الشروحات"
    override val labelTutorialsReset = "تمت إعادة تعيين الشروحات"
    override val titleTimelineTutorial = "نصائح سريعة"
    override val tutorialTimelineTapHint = "اضغط على أي بطاقة لعرض المجموعات والأوقات الدقيقة"
    override val tutorialTimelineSwipeHint = "اسحب لليسار على أي بطاقة للحذف"
    override val titleExercisePickerTutorial = "إدارة التمارين"
    override val tutorialExerciseHoldHint =
        "اضغط مطولاً على أي تمرين أو تدريب للتعديل أو الحذف"
    override val devHideDeveloperOptions = "إخفاء خيارات المطور"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "تبقى $steps نقرات لتفعيل خيارات المطور"
    override val labelDeveloperOptionsEnabled = "تم تفعيل خيارات المطور"
    override val labelDeveloperOptionsAlreadyEnabled = "خيارات المطور مفعّلة بالفعل"
    override val labelDeveloperOptionsHidden = "تم إخفاء خيارات المطور"
    override val titleWorkoutTutorial = "إنشاء تدريب"
    override val tutorialWorkoutIntro =
        "التدريب عبارة عن روتين تمارين قابل لإعادة الاستخدام يمكنك تسجيله دفعة واحدة من الشاشة الرئيسية."
    override val tutorialWorkoutReorderHint = "اضغط مطولاً على أي بطاقة ثم اسحبها لإعادة الترتيب"
    override val tutorialSampleSquat = "سكوات"
    override val tutorialSampleBenchPress = "بنش برس"
    override val tutorialSamplePullUp = "عقلة"

    override fun titleMoveSetsTo(count: Int) = if (count == 1) "نقل مجموعة 1 إلى" else "نقل $count مجموعات إلى"
    override val titleMoveDay = "نقل اليوم"
    override val labelExtendFrom = "تمديد من:"
    override val labelPlaceAtTop = "في الأعلى"
    override val labelPlaceAtBottom = "في الأسفل"
    override val errorCannotExtendSameDay = "لا يمكن التمديد في نفس اليوم"
    override val errorFutureTimestamp = "لا يمكن تعيين تاريخ أو وقت في المستقبل"
    override val errorDailyRecordLimitReached = "تم الوصول إلى الحد اليومي للسجلات"
    override val errorHistoryLoad = "تعذّر تحميل سجل التمارين"
    override val errorHistoryUpdate = "تعذّر تحديث سجل التمارين"
    override val labelRetry = "إعادة المحاولة"
    override val labelDone = "تم"
    override val labelPreviousDay = "اليوم السابق"
    override val labelNextDay = "اليوم التالي"
    override val titleMonthlyTutorial = "التقويم الشهري"
    override val tutorialMonthlyTapHint = "اضغط على أي يوم مسجل للانتقال إليه في السجل"
    override val tutorialMonthlyHoldHint = "اضغط مطولاً على أي يوم سابق أو حالي لإضافة أو تعديل السجلات"
    override val tutorialTimelineDragHint = "اضغط مطولاً على البطاقة لإعادة ترتيبها أو نقلها لأيام قريبة"
    override val tutorialTimelineDateHeaderHint = "اضغط مطولاً على عنوان التاريخ لتسجيل التمارين في ذلك اليوم"
    override val tutorialTimelineMoveDayHint = "اضغط مطولاً على عنوان اليوم النشط مرة أخرى لنقل اليوم بالكامل"
    override val tutorialTimelineTimestampHint = "اضغط على البطاقة لإظهار الوقت، ثم اضغط مطولاً على الوقت لتغيير التاريخ"
    override val tutorialGraphWeightHint = "أثقل وزن تم رفعه في كل جلسة."
    override val tutorialGraphVolumeHint = "إجمالي الوزن المرفوع في الجلسة (المجموعات × التكرارات × الوزن)."
    override val tutorialGraphOneRmHint = "تقدير أقصى وزن لتكرار واحد من أفضل مجموعة، مع مكافأة صغيرة للمجموعات الإضافية."
}
