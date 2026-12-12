package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object TrStrings : EnStrings(
    appLocale = Locale.forLanguageTag("tr"),
    languageName = "Türkçe",
) {
    override val labelSystemLanguage = "Sistem Dili" 
    override val labelLanguage = "Dil"

    override val errorExerciseNameBlank = "Egzersiz adı boş olamaz"

    override val errorIdMustBeZero = "Yeni egzersizler için ID 0 olmalıdır. Varolan egzersizler için update() kullanın."

    override fun errorExerciseAlreadyExists(name: String) = "'$name' adında bir egzersiz zaten mevcut."
    override fun errorExerciseRenameConflict(name: String) = "'$name' ismi başka bir egzersiz tarafından kullanılıyor."
    override fun errorExerciseNotFoundById(id: String) = "$id ID'li egzersiz bulunamadı."

    override val errorWorkoutNameBlank = "Lütfen bir isim girin"
    override fun errorWorkoutAlreadyExists(name: String) = "'$name' adında bir antrenman zaten mevcut."
    override val errorWorkoutNoExercises = "Lütfen en az bir egzersiz ekleyin"
    override val errorWorkoutEmpty = "Antrenman boş"
    override val labelCreateExercise = "Egzersiz Oluştur"
    override val labelWorkoutName = "Antrenman Adı"
    override val labelWorkout = "Antrenman"
    override val labelExercise = "Egzersiz"
    override val labelAdd = "Ekle"
    override val labelExerciseName = "Egzersiz Adı"
    override val labelSave = "Kaydet"
    override val labelCancel = "İptal"
    override val labelClose = "Kapat"
    override val labelDelete = "Sil"
    override val labelAiTranslationsDisclaimer = "Çeviriler Yapay Zeka tarafından yapılmıştır"

    override val labelTimeline = "Zaman Tüneli"
    override val labelMonthly = "Aylık"
    override val labelSettings = "Ayarlar"

    override val labelSets = "Setler"
    override val labelReps = "Tekrar"

    override fun labelEdit(target: String): String = "$target Düzenle"

    override val labelSelectExercise: String = "Bir Şey Seçin"
    override val labelWeightUnit: String = "Ağırlık Birimi"
    override val labelOpenDrawer: String = "Navigasyon Menüsünü Aç"
    override val labelHistoryEmpty: String = "Henüz geçmiş yok."
    override val labelAppName: String = "Fitnez2" // Usually brand names don't change, but good to have control
    override val labelEditExercise: String = "Egzersizi Düzenle"

    override val labelRecordDeleted: String = "Kayıt silindi"
    override val labelRecordsDeleted: String = "Kayıtlar silindi"
    override val labelUndo: String = "Geri Al"

    override val labelToday: String = "Bugün"
    override val labelYesterday: String = "Dün"
    override val labelDeleteExerciseWarning = "Bu işlem tüm kayıtları silecek ve geri alınamaz"
    override val labelDeleteWorkoutWarning = "Bu antrenmanı silmek istediğinizden emin misiniz?"

    override val labelExerciseNamePlaceholder: String = "örn. Bench Press"

    override val labelDefaultExerciseValues: String = "Varsayılan Egzersiz Değerleri"

    override val labelDefaultSets: String = "Varsayılan Set"
    override val labelDefaultReps: String = "Varsayılan Tekrar"
    override val labelDefaultWeight: String = "Varsayılan Ağırlık"
    
    override val labelBack: String = "Geri"

    override val labelRotation: String = "Otomatik Döndürme"
    override val labelRotationSystem: String = "Sistemi İzle"
    override val labelRotationOn: String = "Açık"
    override val labelRotationOff: String = "Kapalı"

    override val labelExportData = "Veriyi Dışa Aktar"
    override val labelImportData = "Veriyi İçe Aktar"
    override val labelExportSuccess = "Dışa Aktarma Başarılı"
    override val labelExportFailed = "Dışa Aktarma Başarısız"
    override val labelImportSuccess = "İçe Aktarma Başarılı"
    override val labelImportFailed = "İçe Aktarma Başarısız"

    override val titleImportWarning = "Verilerin Üzerine Yazılsın Mı?"
    override val msgImportWarning = 
        "Bu işlem mevcut veritabanınızı kalıcı olarak silip yerine içe aktarılan " +
        "verileri koyacaktır. Bu işlem geri alınamaz."
    override val labelConfirm = "Onayla"
    override val labelDeveloperOptions = "Geliştirici Seçenekleri"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Bilinmeyen Egzersiz"

    // Developer Options
    override val devColorPalette = "Renk Paleti"
    override val devViewColors = "Renkleri Görüntüle"
    override val devDatabase = "Veritabanı"
    override val devRunStressTest = "Stres Testi Çalıştır"
    override val devStressTestDescription = "DB'yi Sil & 1M Kayıt Ekle"
    override val devStressTestConfirmTitle = "Stres Testi Çalıştırılsın Mı?"
    override val devStressTestConfirmMessage = 
        "⚠️ UYARI: Bu işlem mevcut tüm verileri (egzersizler ve kayıtlar) kalıcı olarak SİLECEK ve yerine ~1 milyon " +
        "rastgele kayıt (2000-2025) ekleyecektir.\n\nBu işlem bir dakika sürebilir."
    override val devWipeAndGenerate = "Sil ve Oluştur"
    override val devGeneratingData = "Veri Oluşturuluyor..."

    // Validation Errors
    override val errorSetsPositive = "Setler 0'dan büyük olmalıdır"
    override val errorRepsPositive = "Tekrarlar 0'dan büyük olmalıdır"
    override val errorWeightInvalid = "Geçersiz ağırlık değeri"
    
    override val labelGoToCurrentMonth = "Mevcut aya git"
    
    // Graph Screen Translations
    override val labelGraph = "Grafik"
    override val labelNoDataForExercise = "Bu egzersiz için henüz kayıt geçmişi yok"
    override val labelNoExercises = "Egzersiz bulunamadı. Önce bir egzersiz oluşturun!"
    override val labelCompareBy = "Karşılaştırma ölçütü"
    override val labelGraphMaxWeight = "Ağırlık"
    override val labelGraphVolume = "Hacim"

    // Unsaved Work Dialog
    override val titleNoName = "İsim Yok"
    override val msgNoName = "Vazgeçmek mi yoksa bir isim girip kaydetmek mi istersiniz?"
    override val titleUnsavedWork = "Kaydedilmemiş Çalışma"
    override val msgUnsavedWork = "Vazgeçmek mi yoksa kaydetmek mi istersiniz?"
    override val labelDiscard = "Vazgeç"
    override val labelEditAction = "Düzenle"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Antrenmanlar"
    override val labelExercises = "Egzersizler"

    // In-App Font Settings
    override val labelInAppFont = "Uygulama İçi Yazı Tipi"
    override val labelFontSystemDefault = "Sistem Varsayılanı"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Oval"

    // Auto-Backup
    override val labelAutoBackup = "Otomatik yedekleme"
    override val labelAutoBackupOff = "Kapalı"
    override val labelAutoBackupEnabled = "Otomatik yedekleme etkinleştirildi"
    override val labelAutoBackupDisabled = "Otomatik yedekleme kapatıldı"
    override val labelAutoBackupFailed = "Otomatik yedekleme başarısız"
    override val labelAutoBackupFolderError = "Klasör erişimi kaybedildi — yeniden seçmek için dokunun"
    override val labelChangeFolder = "Değiştir"
    override val labelTurnOff = "Kapat"
    override val msgAutoBackupDescription =
        "Veritabanındaki her değişiklikten sonra veriler doğrudan güncellenir, merak etmeyin."
    override fun labelAutoBackupFolder(folderName: String): String = "Mevcut konum: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Son kayıt: $time"

    override val labelTutorialHelp = "Yardım"
    override val labelTutorialNew = "Yeni"
    override val labelOk = "Tamam"
    override val labelHide = "Gizle"
    override val labelResetTutorials = "İpuçlarını sıfırla"
    override val labelTutorialsReset = "İpuçları sıfırlandı"
    override val titleTimelineTutorial = "Hızlı ipuçları"
    override val tutorialTimelineTapHint = "Setleri açmak ve saatleri görmek için bir karta dokunun"
    override val tutorialTimelineSwipeHint = "Silmek için herhangi bir kartı sola kaydırın"
    override val titleExercisePickerTutorial = "Egzersiz yönetimi"
    override val tutorialExerciseHoldHint =
        "Düzenlemek veya silmek için egzersiz ya da antrenmana basılı tutun"
    override val devHideDeveloperOptions = "Geliştirici Seçeneklerini Gizle"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "Geliştirici Seçenekleri için $steps dokunuş kaldı"
    override val labelDeveloperOptionsEnabled = "Geliştirici seçenekleri etkinleştirildi"
    override val labelDeveloperOptionsAlreadyEnabled = "Geliştirici seçenekleri zaten etkin"
    override val labelDeveloperOptionsHidden = "Geliştirici seçenekleri gizlendi"
    override val titleWorkoutTutorial = "Antrenman oluşturma"
    override val tutorialWorkoutIntro =
        "Antrenman, ana ekrandan tek seferde kaydedebileceğin yeniden kullanılabilir bir egzersiz rutinidir."
    override val tutorialWorkoutReorderHint = "Herhangi bir karta basılı tutup sürükleyerek sırasını değiştirin"
    override val tutorialSampleSquat = "Squat"
    override val tutorialSampleBenchPress = "Bench Press"
    override val tutorialSamplePullUp = "Barfiks"

    override fun titleMoveSetsTo(count: Int) = "$count seti şuraya taşı"
    override val titleMoveDay = "Günü taşı"
    override val labelExtendFrom = "Şuradan genişlet:"
    override val labelPlaceAtTop = "Üste"
    override val labelPlaceAtBottom = "Alta"
    override val errorCannotExtendSameDay = "Aynı güne genişletilemez"
    override val errorFutureTimestamp = "Gelecek bir tarih veya saat seçilemez"
    override val errorDailyRecordLimitReached = "Günlük kayıt sınırına ulaşıldı"
    override val errorHistoryLoad = "Antrenman geçmişi yüklenemedi"
    override val errorHistoryUpdate = "Antrenman geçmişi güncellenemedi"
    override val labelRetry = "Tekrar dene"
    override val labelDone = "Bitti"
    override val labelPreviousDay = "Önceki gün"
    override val labelNextDay = "Sonraki gün"
    override val titleMonthlyTutorial = "Aylık takvim"
    override val tutorialMonthlyTapHint = "Zaman akışında o güne gitmek için kayıtlı bir güne dokunun"
    override val tutorialMonthlyHoldHint = "Kayıt eklemek veya düzenlemek için geçmiş veya bugünkü bir güne basılı tutun"
    override val tutorialTimelineDragHint = "Sıralamak veya yakın günlere taşımak için bir karta basılı tutun"
    override val tutorialTimelineDateHeaderHint = "O güne egzersiz eklemek için tarih başlığına basılı tutun"
    override val tutorialTimelineMoveDayHint = "Tüm günü taşımak için aktif tarih başlığına tekrar basılı tutun"
    override val tutorialTimelineTimestampHint = "Saati görmek için karta dokunun, ardından tarihi değiştirmek için saate basılı tutun"
    override val tutorialGraphWeightHint = "Her antrenmanda kaldırılan en yüksek ağırlık."
    override val tutorialGraphVolumeHint = "Bir antrenmanda kaldırılan toplam ağırlık (set × tekrar × ağırlık)."
    override val tutorialGraphOneRmHint = "En iyi setinden tahmini 1RM gücü, ekstra setler için küçük bir bonus ile."
}
