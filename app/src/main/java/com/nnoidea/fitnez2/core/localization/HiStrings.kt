package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object HiStrings : EnStrings(
    appLocale = Locale.forLanguageTag("hi"),
    languageName = "हिन्दी",
) {
    override val labelSystemLanguage = "सिस्टम की भाषा"
    override val labelLanguage = "भाषा"

    override val errorExerciseNameBlank = "व्यायाम का नाम खाली नहीं हो सकता"

    override val errorIdMustBeZero = "नए व्यायाम का ID 0 होना चाहिए"

    override fun errorExerciseAlreadyExists(name: String) = "'$name' नाम का व्यायाम पहले से मौजूद है"
    override fun errorExerciseRenameConflict(name: String) = "व्यायाम का नाम '$name' पहले से उपयोग में है"
    override fun errorExerciseNotFoundById(id: String) = "ID $id वाला व्यायाम मौजूद नहीं है"

    override val errorWorkoutNameBlank = "कृपया एक नाम भरें"
    override fun errorWorkoutAlreadyExists(name: String) = "'$name' नाम का वर्कआउट पहले से मौजूद है"
    override val errorWorkoutNoExercises = "कृपया कम से कम एक व्यायाम जोड़ें"
    override val errorWorkoutEmpty = "वर्कआउट खाली है"
    override val labelCreateExercise = "व्यायाम बनाएं"
    override val labelWorkoutName = "वर्कआउट का नाम"
    override val labelWorkout = "वर्कआउट"
    override val labelExercise = "व्यायाम"
    override val labelAdd = "जोड़ें"
    override val labelExerciseName = "व्यायाम का नाम"
    override val labelSave = "सहेजें"
    override val labelCancel = "रद्द करें"
    override val labelClose = "बंद करें"
    override val labelDelete = "हटाएं"
    override val labelAiTranslationsDisclaimer = "अनुवाद आर्टिफिशियल इंटेलिजेंस द्वारा किए गए हैं"

    override val labelTimeline = "टाइमलाइन"
    override val labelMonthly = "मासिक"
    override val labelSettings = "सेटिंग्स"

    override val labelSets = "सेट"
    override val labelReps = "रेप्स"

    override fun labelEdit(target: String) = "$target संपादित करें"

    override val labelSelectExercise = "कुछ चुनें"
    override val labelWeightUnit = "वजन की इकाई"
    override val labelOpenDrawer = "नेविगेशन ड्रॉअर खोलें"
    override val labelHistoryEmpty = "अभी तक कोई इतिहास नहीं है।"
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "व्यायाम संपादित करें"

    override val labelRecordDeleted = "रिकॉर्ड हटाया गया"
    override val labelRecordsDeleted = "रिकॉर्ड हटाए गए"
    override val labelUndo = "पूर्ववत करें"

    override val labelToday = "आज"
    override val labelYesterday = "कल"
    override val labelDeleteExerciseWarning = "यह क्रिया सभी रिकॉर्ड मिटा देगी और इसे पूर्ववत नहीं किया जा सकता"
    override val labelDeleteWorkoutWarning = "क्या आप वाकई इस वर्कआउट को हटाना चाहते हैं?"
    
    override val labelExerciseNamePlaceholder = "जैसे: बेंच प्रेस"
    
    override val labelDefaultExerciseValues = "डिफ़ॉल्ट व्यायाम मान"

    override val labelDefaultSets = "डिफ़ॉल्ट सेट"
    override val labelDefaultReps = "डिफ़ॉल्ट रेप्स"
    override val labelDefaultWeight = "डिफ़ॉल्ट वजन"
    
    override val labelBack = "पीछे"
    
    override val labelRotation = "ऑटो-रोटेट"
    override val labelRotationSystem = "सिस्टम का पालन करें"
    override val labelRotationOn = "चालू"
    override val labelRotationOff = "बंद"

    override val labelExportData = "डेटा निर्यात करें"
    override val labelImportData = "डेटा आयात करें"
    override val labelExportSuccess = "निर्यात सफल"
    override val labelExportFailed = "निर्यात विफल"
    override val labelImportSuccess = "आयात सफल"
    override val labelImportFailed = "आयात विफल"
    
    override val titleImportWarning = "डेटा अधिलेखित करें?"
    override val msgImportWarning = 
        "यह आपके वर्तमान डेटाबेस को स्थायी रूप से हटा देगा और इसे आयातित डेटा से बदल " +
        "देगा। इस क्रिया को पूर्ववत नहीं किया जा सकता।"
    override val labelConfirm = "पुष्टि करें"
    override val labelDeveloperOptions = "डेवलपर विकल्प"
    override val unitKg = "किग्रा"
    override val unitLb = "पाउंड"
    override val labelUnknownExercise = "अज्ञात व्यायाम"

    // Developer Options
    override val devColorPalette = "रंग पट्टिका"
    override val devViewColors = "रंग देखें"
    override val devDatabase = "डेटाबेस"
    override val devRunStressTest = "डेटा तनाव परीक्षण चलाएं"
    override val devStressTestDescription = "DB मिटाएं और 1M रिकॉर्ड डालें"
    override val devStressTestConfirmTitle = "तनाव परीक्षण चलाएं?"
    override val devStressTestConfirmMessage = 
        "⚠️ चेतावनी: यह स्थायी रूप से सभी मौजूदा डेटा को हटा देगा और इसे ~1 मिलियन उत्पन्न रिकॉर्ड " +
        "से बदल देगा।\n\nइस प्रक्रिया में एक मिनट लग सकता है।"
    override val devWipeAndGenerate = "मिटाएं और उत्पन्न करें"
    override val devGeneratingData = "डेटा उत्पन्न किया जा रहा है..."

    // Validation Errors
    override val errorSetsPositive = "सेट 0 से अधिक होने चाहिए"
    override val errorRepsPositive = "रेप्स 0 से अधिक होने चाहिए"
    override val errorWeightInvalid = "अमान्य वजन मान"
    
    override val labelGoToCurrentMonth = "वर्तमान महीने पर जाएं"
    
    // Graph Screen Translations
    override val labelGraph = "ग्राफ"
    override val labelNoDataForExercise = "इस व्यायाम के लिए अभी तक कोई रिकॉर्ड इतिहास नहीं है"
    override val labelNoExercises = "कोई व्यायाम नहीं मिला। पहले एक व्यायाम बनाएं!"
    override val labelCompareBy = "तुलना करें"
    override val labelGraphMaxWeight = "वजन"
    override val labelGraphVolume = "वॉल्यूम"

    // Unsaved Work Dialog
    override val titleNoName = "कोई नाम नहीं"
    override val msgNoName = "क्या आप छोड़ना चाहते हैं या नाम भरकर सहेजना चाहते हैं?"
    override val titleUnsavedWork = "असुरक्षित कार्य"
    override val msgUnsavedWork = "क्या आप छोड़ना चाहते हैं या सहेजना चाहते हैं?"
    override val labelDiscard = "खारिज करें"
    override val labelEditAction = "संपादित करें"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "वर्कआउट"
    override val labelExercises = "व्यायाम"

    // In-App Font Settings
    override val labelInAppFont = "ऐप फ़ॉन्ट"
    override val labelFontSystemDefault = "सिस्टम डिफ़ॉल्ट"
    override val labelFontGoogleSansFlexRounded = "गूगल सेन्स फ्लेक्स राउंडेड"

    // Auto-Backup
    override val labelAutoBackup = "ऑटो-बैकअप"
    override val labelAutoBackupOff = "बंद"
    override val labelAutoBackupEnabled = "ऑटो-बैकअप चालू किया गया"
    override val labelAutoBackupDisabled = "ऑटो-बैकअप बंद किया गया"
    override val labelAutoBackupFailed = "ऑटो-बैकअप विफल"
    override val labelAutoBackupFolderError = "फ़ोल्डर एक्सेस खो गया — फिर से चुनने के लिए टैप करें"
    override val labelChangeFolder = "बदलें"
    override val labelTurnOff = "बंद करें"
    override val msgAutoBackupDescription =
        "डेटाबेस में हर बदलाव के बाद परिवर्तन सीधे सहेजे जाते हैं, चिंता न करें।"
    override fun labelAutoBackupFolder(folderName: String): String = "वर्तमान स्थान: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "अंतिम सहेजा गया: $time"

    override val labelTutorialHelp = "सहायता"
    override val labelTutorialNew = "नया"
    override val labelOk = "ठीक है"
    override val labelHide = "छिपाएं"
    override val labelResetTutorials = "ट्यूटोरियल रीसेट करें"
    override val labelTutorialsReset = "ट्यूटोरियल रीसेट हो गए"
    override val titleTimelineTutorial = "त्वरित सुझाव"
    override val tutorialTimelineTapHint = "सेट खोलने और सटीक समय देखने के लिए कार्ड पर टैप करें"
    override val tutorialTimelineSwipeHint = "हटाने के लिए किसी भी कार्ड को बाईं ओर स्वाइप करें"
    override val titleExercisePickerTutorial = "व्यायाम प्रबंधित करें"
    override val tutorialExerciseHoldHint =
        "संपादित करने या हटाने के लिए किसी भी व्यायाम या वर्कआउट को दबाकर रखें"
    override val devHideDeveloperOptions = "डेवलपर विकल्प छिपाएं"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "डेवलपर विकल्प से $steps टैप दूर"
    override val labelDeveloperOptionsEnabled = "डेवलपर विकल्प सक्षम हो गए हैं"
    override val labelDeveloperOptionsAlreadyEnabled = "डेवलपर विकल्प पहले से सक्षम हैं"
    override val labelDeveloperOptionsHidden = "डेवलपर विकल्प छिपा दिए गए"
    override val titleWorkoutTutorial = "वर्कआउट बनाना"
    override val tutorialWorkoutIntro =
        "वर्कआउट व्यायामों का एक पुन: उपयोग योग्य रूटीन है जिसे आप होम स्क्रीन से एक साथ लॉग कर सकते हैं।"
    override val tutorialWorkoutReorderHint = "किसी कार्ड को दबाकर रखें, फिर क्रम बदलने के लिए खींचें"
    override val tutorialSampleSquat = "स्क्वाट"
    override val tutorialSampleBenchPress = "बेंच प्रेस"
    override val tutorialSamplePullUp = "पुल-अप"

    override fun titleMoveSetsTo(count: Int) = "$count सेट यहाँ ले जाएँ"
    override val titleMoveDay = "दिन बदलें"
    override val labelExtendFrom = "यहाँ से जोड़ें:"
    override val labelPlaceAtTop = "ऊपर"
    override val labelPlaceAtBottom = "नीचे"
    override val errorCannotExtendSameDay = "उसी दिन में नहीं जोड़ा जा सकता"
    override val errorFutureTimestamp = "भविष्य की तारीख या समय नहीं चुना जा सकता"
    override val errorDailyRecordLimitReached = "दैनिक रिकॉर्ड सीमा पूरी हो गई"
    override val errorHistoryLoad = "वर्कआउट का इतिहास लोड नहीं हो सका"
    override val errorHistoryUpdate = "वर्कआउट का इतिहास अपडेट नहीं हो सका"
    override val labelRetry = "फिर कोशिश करें"
    override val labelDone = "हो गया"
    override val labelPreviousDay = "पिछला दिन"
    override val labelNextDay = "अगला दिन"
    override val titleMonthlyTutorial = "मासिक कैलेंडर"
    override val tutorialMonthlyTapHint = "टाइमलाइन में उस दिन पर जाने के लिए लॉग किए गए दिन पर टैप करें"
    override val tutorialMonthlyHoldHint = "रिकॉर्ड जोड़ने या संपादित करने के लिए किसी भी पिछले या आज के दिन को दबाए रखें"
    override val tutorialTimelineDragHint = "कार्ड का क्रम बदलने या पास के दिनों में ले जाने के लिए दबाए रखें"
    override val tutorialTimelineDateHeaderHint = "उस दिन व्यायाम लॉग करने के लिए तारीख हेडर को दबाए रखें"
    override val tutorialTimelineMoveDayHint = "पूरे दिन को बदलने के लिए सक्रिय तारीख शीर्षक को फिर से दबाकर रखें"
    override val tutorialTimelineTimestampHint = "समय देखने के लिए कार्ड पर टैप करें, फिर तारीख बदलने के लिए समय को दबाए रखें"
    override val tutorialGraphWeightHint = "हर सेशन में उठाया गया सबसे भारी वजन।"
    override val tutorialGraphVolumeHint = "एक सेशन में उठाया गया कुल वजन (सेट × रेप्स × वजन)।"
    override val tutorialGraphOneRmHint = "आपके सर्वश्रेष्ठ सेट से अनुमानित 1RM ताकत, अतिरिक्त सेट के लिए छोटे बोनस के साथ।"
}
