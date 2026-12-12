package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object IdStrings : EnStrings(
    appLocale = Locale.forLanguageTag("id"),
    languageName = "Bahasa Indonesia",
) {
    override val labelSystemLanguage = "Bahasa Sistem"
    override val labelLanguage = "Bahasa"

    override val errorExerciseNameBlank = "Nama latihan tidak boleh kosong"

    override val errorIdMustBeZero = "Latihan baru harus memiliki ID 0"

    override fun errorExerciseAlreadyExists(name: String) = "Latihan dengan nama '$name' sudah ada"
    override fun errorExerciseRenameConflict(name: String) = "Nama latihan '$name' sudah digunakan"
    override fun errorExerciseNotFoundById(id: String) = "Latihan dengan ID $id tidak ada"

    override val errorWorkoutNameBlank = "Silakan isi nama"
    override fun errorWorkoutAlreadyExists(name: String) = "Latihan dengan nama '$name' sudah ada"
    override val errorWorkoutNoExercises = "Silakan tambahkan setidaknya satu latihan"
    override val errorWorkoutEmpty = "Latihan kosong"
    override val labelCreateExercise = "Buat Latihan"
    override val labelWorkoutName = "Nama Program"
    override val labelWorkout = "Program"
    override val labelExercise = "Latihan"
    override val labelAdd = "Tambah"
    override val labelExerciseName = "Nama Latihan"
    override val labelSave = "Simpan"
    override val labelCancel = "Batal"
    override val labelClose = "Tutup"
    override val labelDelete = "Hapus"
    override val labelAiTranslationsDisclaimer = "Terjemahan dilakukan oleh Kecerdasan Buatan"

    override val labelTimeline = "Linimasa"
    override val labelMonthly = "Bulanan"
    override val labelSettings = "Pengaturan"

    override val labelSets = "Set"
    override val labelReps = "Rep"

    override fun labelEdit(target: String) = "Edit $target"

    override val labelSelectExercise = "Pilih Sesuatu"
    override val labelWeightUnit = "Unit Beban"
    override val labelOpenDrawer = "Buka Menu Navigasi"
    override val labelHistoryEmpty = "Belum ada riwayat."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "Edit Latihan"

    override val labelRecordDeleted = "Rekor dihapus"
    override val labelRecordsDeleted = "Rekor dihapus"
    override val labelUndo = "Urungkan"

    override val labelToday = "Hari Ini"
    override val labelYesterday = "Kemarin"
    override val labelDeleteExerciseWarning = "Tindakan ini akan menghapus semua rekor dan tidak dapat dibatalkan"
    override val labelDeleteWorkoutWarning = "Apakah Anda yakin ingin menghapus program latihan ini?"
    
    override val labelExerciseNamePlaceholder = "misal: Bench Press"
    
    override val labelDefaultExerciseValues = "Nilai Latihan Default"

    override val labelDefaultSets = "Set Default"
    override val labelDefaultReps = "Rep Default"
    override val labelDefaultWeight = "Beban Default"
    
    override val labelBack = "Kembali"
    
    override val labelRotation = "Putar Otomatis"
    override val labelRotationSystem = "Ikuti Sistem"
    override val labelRotationOn = "Aktif"
    override val labelRotationOff = "Nonaktif"

    override val labelExportData = "Ekspor Data"
    override val labelImportData = "Impor Data"
    override val labelExportSuccess = "Ekspor Berhasil"
    override val labelExportFailed = "Ekspor Gagal"
    override val labelImportSuccess = "Impor Berhasil"
    override val labelImportFailed = "Impor Gagal"
    
    override val titleImportWarning = "Timpa Data?"
    override val msgImportWarning = 
        "Ini akan menghapus database Anda saat ini secara permanen e menggantinya dengan data " +
        "yang diimpor. Tindakan ini tidak dapat dibatalkan."
    override val labelConfirm = "Konfirmasi"
    override val labelDeveloperOptions = "Opsi Pengembang"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "Latihan Tidak Dikenal"

    // Developer Options
    override val devColorPalette = "Palet Warna"
    override val devViewColors = "Lihat Warna"
    override val devDatabase = "Database"
    override val devRunStressTest = "Jalankan Tes Stres Data"
    override val devStressTestDescription = "Hapus DB & Masukkan 1 Juta Rekor"
    override val devStressTestConfirmTitle = "Jalankan Tes Stres?"
    override val devStressTestConfirmMessage = 
        "⚠️ PERINGATAN: Ini akan MENGHAPUS SEMUA data yang ada secara permanen dan menggantinya dengan sekitar 1 juta " +
        "rekor yang dihasilkan.\n\nProses ini mungkin memakan waktu satu menit."
    override val devWipeAndGenerate = "Hapus & Hasilkan"
    override val devGeneratingData = "Menghasilkan Data..."

    // Validation Errors
    override val errorSetsPositive = "Set harus lebih besar dari 0"
    override val errorRepsPositive = "Rep harus lebih besar dari 0"
    override val errorWeightInvalid = "Nilai beban tidak valid"
    
    override val labelGoToCurrentMonth = "Buka bulan saat ini"
    
    // Graph Screen Translations
    override val labelGraph = "Grafik"
    override val labelNoDataForExercise = "Belum ada riwayat rekor untuk latihan ini"
    override val labelNoExercises = "Tidak ada latihan yang ditemukan. Buat latihan terlebih dahulu!"
    override val labelCompareBy = "Bandingkan berdasarkan"
    override val labelGraphMaxWeight = "Berat"
    override val labelGraphVolume = "Volume"

    // Unsaved Work Dialog
    override val titleNoName = "Tanpa Nama"
    override val msgNoName = "Apakah Anda ingin mengabaikan atau mengisi nama dan menyimpan?"
    override val titleUnsavedWork = "Pekerjaan Belum Disimpan"
    override val msgUnsavedWork = "Apakah Anda ingin mengabaikan atau menyimpan?"
    override val labelDiscard = "Abaikan"
    override val labelEditAction = "Edit"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "Program"
    override val labelExercises = "Latihan"

    // In-App Font Settings
    override val labelInAppFont = "Font Aplikasi"
    override val labelFontSystemDefault = "Default Sistem"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex Bulat"

    // Auto-Backup
    override val labelAutoBackup = "Cadangan otomatis"
    override val labelAutoBackupOff = "Mati"
    override val labelAutoBackupEnabled = "Cadangan otomatis diaktifkan"
    override val labelAutoBackupDisabled = "Cadangan otomatis dimatikan"
    override val labelAutoBackupFailed = "Cadangan otomatis gagal"
    override val labelAutoBackupFolderError = "Akses folder hilang — ketuk untuk memilih lagi"
    override val labelChangeFolder = "Ubah"
    override val labelTurnOff = "Matikan"
    override val msgAutoBackupDescription =
        "Perubahan langsung diterapkan setelah setiap perubahan database, jangan khawatir."
    override fun labelAutoBackupFolder(folderName: String): String = "Lokasi saat ini: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "Terakhir disimpan: $time"

    override val labelTutorialHelp = "Bantuan"
    override val labelTutorialNew = "Baru"
    override val labelOk = "OK"
    override val labelHide = "Sembunyikan"
    override val labelResetTutorials = "Atur ulang panduan"
    override val labelTutorialsReset = "Panduan diatur ulang"
    override val titleTimelineTutorial = "Tips singkat"
    override val tutorialTimelineTapHint = "Ketuk kartu untuk membuka set dan melihat waktu pastinya"
    override val tutorialTimelineSwipeHint = "Geser kartu ke kiri untuk menghapus"
    override val titleExercisePickerTutorial = "Mengelola latihan"
    override val tutorialExerciseHoldHint =
        "Tekan dan tahan latihan atau program apa pun untuk mengedit atau menghapus"
    override val devHideDeveloperOptions = "Sembunyikan Opsi Pengembang"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "$steps ketukan lagi untuk Opsi Pengembang"
    override val labelDeveloperOptionsEnabled = "Opsi pengembang diaktifkan"
    override val labelDeveloperOptionsAlreadyEnabled = "Opsi pengembang sudah aktif"
    override val labelDeveloperOptionsHidden = "Opsi pengembang disembunyikan"
    override val titleWorkoutTutorial = "Membuat program latihan"
    override val tutorialWorkoutIntro =
        "Program latihan adalah rutinitas latihan pakai ulang yang dapat dicatat sekaligus dari layar beranda."
    override val tutorialWorkoutReorderHint = "Tekan dan tahan kartu lalu seret untuk mengurutkan ulang"
    override val tutorialSampleSquat = "Squat"
    override val tutorialSampleBenchPress = "Bench Press"
    override val tutorialSamplePullUp = "Pull Up"

    override fun titleMoveSetsTo(count: Int) = "Pindahkan $count set ke"
    override val titleMoveDay = "Pindahkan hari"
    override val labelExtendFrom = "Tambahkan dari:"
    override val labelPlaceAtTop = "Atas"
    override val labelPlaceAtBottom = "Bawah"
    override val errorCannotExtendSameDay = "Tidak bisa menambahkan ke hari yang sama"
    override val errorFutureTimestamp = "Tidak dapat memilih tanggal atau waktu di masa depan"
    override val errorDailyRecordLimitReached = "Batas catatan harian tercapai"
    override val errorHistoryLoad = "Gagal memuat riwayat latihan"
    override val errorHistoryUpdate = "Gagal memperbarui riwayat latihan"
    override val labelRetry = "Coba lagi"
    override val labelDone = "Selesai"
    override val labelPreviousDay = "Hari sebelumnya"
    override val labelNextDay = "Hari berikutnya"
    override val titleMonthlyTutorial = "Kalender bulanan"
    override val tutorialMonthlyTapHint = "Ketuk hari yang tercatat untuk melompat ke tanggal tersebut"
    override val tutorialMonthlyHoldHint = "Tekan dan tahan hari lalu atau hari ini untuk menambah atau mengedit"
    override val tutorialTimelineDragHint = "Tekan dan tahan kartu untuk mengurutkan atau memindahkan ke hari terdekat"
    override val tutorialTimelineDateHeaderHint = "Tekan dan tahan judul tanggal untuk mencatat latihan ke hari tersebut"
    override val tutorialTimelineMoveDayHint = "Tekan dan tahan header tanggal aktif lagi untuk memindahkan seluruh hari"
    override val tutorialTimelineTimestampHint = "Ketuk kartu untuk melihat waktu, lalu tekan dan tahan waktu untuk mengubah tanggalnya"
    override val tutorialGraphWeightHint = "Beban terberat yang diangkat di setiap sesi."
    override val tutorialGraphVolumeHint = "Total beban yang diangkat dalam satu sesi (set × repetisi × beban)."
    override val tutorialGraphOneRmHint = "Perkiraan kekuatan 1RM dari set terbaik, ditambah sedikit bonus untuk set tambahan."
}
