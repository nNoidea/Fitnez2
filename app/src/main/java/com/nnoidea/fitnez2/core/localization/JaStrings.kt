package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object JaStrings : EnStrings(
    appLocale = Locale.forLanguageTag("ja"),
    languageName = "日本語",
) {
    override val labelSystemLanguage = "システム言語"
    override val labelLanguage = "言語"

    override val errorExerciseNameBlank = "種目名は空にできません"

    override val errorIdMustBeZero = "新しい種目のIDは0である必要があります"

    override fun errorExerciseAlreadyExists(name: String) = "'$name' という名前の種目は既に存在します"
    override fun errorExerciseRenameConflict(name: String) = "種目名 '$name' は既に使用されています"
    override fun errorExerciseNotFoundById(id: String) = "ID $id の種目は存在しません"

    override val errorWorkoutNameBlank = "名前を入力してください"
    override fun errorWorkoutAlreadyExists(name: String) = "'$name' という名前のワークアウトは既に存在します"
    override val errorWorkoutNoExercises = "少なくとも1つの種目を追加してください"
    override val errorWorkoutEmpty = "ワークアウトが空です"
    override val labelCreateExercise = "種目を作成"
    override val labelWorkoutName = "ワークアウト名"
    override val labelWorkout = "ワークアウト"
    override val labelExercise = "種目"
    override val labelAdd = "追加"
    override val labelExerciseName = "種目名"
    override val labelSave = "保存"
    override val labelCancel = "キャンセル"
    override val labelClose = "閉じる"
    override val labelDelete = "削除"
    override val labelAiTranslationsDisclaimer = "翻訳は人工知能によって行われます"

    override val labelTimeline = "タイムライン"
    override val labelMonthly = "月別"
    override val labelSettings = "設定"

    override val labelSets = "セット数"
    override val labelReps = "レップ数"

    override fun labelEdit(target: String) = "$target を編集"

    override val labelSelectExercise = "何かを選択"
    override val labelWeightUnit = "重量単位"
    override val labelOpenDrawer = "ナビゲーションドロワーを開く"
    override val labelHistoryEmpty = "履歴はまだありません。"
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "種目を編集"

    override val labelRecordDeleted = "レコードが削除されました"
    override val labelRecordsDeleted = "レコードが削除されました"
    override val labelUndo = "元に戻す"

    override val labelToday = "今日"
    override val labelYesterday = "昨日"
    override val labelDeleteExerciseWarning = "この操作はすべてのレコードを削除し、元に戻すことはできません"
    override val labelDeleteWorkoutWarning = "このワークアウトを削除してもよろしいですか？"
    
    override val labelExerciseNamePlaceholder = "例: ベンチプレス"
    
    override val labelDefaultExerciseValues = "デフォルトの種目値"

    override val labelDefaultSets = "デフォルトのセット数"
    override val labelDefaultReps = "デフォルトのレップ数"
    override val labelDefaultWeight = "デフォルトの重量"
    
    override val labelBack = "戻る"
    
    override val labelRotation = "自動回転"
    override val labelRotationSystem = "システムに従う"
    override val labelRotationOn = "オン"
    override val labelRotationOff = "オフ"

    override val labelExportData = "データをエクスポート"
    override val labelImportData = "データをインポート"
    override val labelExportSuccess = "エクスポートに成功しました"
    override val labelExportFailed = "エクスポートに失敗しました"
    override val labelImportSuccess = "インポートに成功しました"
    override val labelImportFailed = "インポートに失敗しました"
    
    override val titleImportWarning = "データを上書きしますか？"
    override val msgImportWarning = "これにより、現在のデータベースが完全に削除され、インポートされたデータに置き換えられます。この操作は元に戻せません。"
    override val labelConfirm = "確認"
    override val labelDeveloperOptions = "開発者向けオプション"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "不明な種目"

    // Developer Options
    override val devColorPalette = "カラーパレット"
    override val devViewColors = "カラーを表示"
    override val devDatabase = "データベース"
    override val devRunStressTest = "データストレステストを実行"
    override val devStressTestDescription = "DBをクリアして100万件のレコードを挿入"
    override val devStressTestConfirmTitle = "ストレステストを実行しますか？"
    override val devStressTestConfirmMessage = "⚠️ 警告: これにより、既存のデータがすべて完全に削除され、生成された約100万件のレコードに置き換えられます。\n\nこのプロセスには1分ほどかかる場合があります。"
    override val devWipeAndGenerate = "クリアして生成"
    override val devGeneratingData = "データを生成中..."
    override val devHapticsTest = "触覚テスト"
    override val devMoveSlider = "スライダーを動かして異なる振動を感じてください"

    // Validation Errors
    override val errorSetsPositive = "セット数は0より大きい必要があります"
    override val errorRepsPositive = "レップ数は0より大きい必要があります"
    override val errorWeightInvalid = "重量の値が無効です"
    
    override val labelGoToCurrentMonth = "現在の月に移動"
    
    // Graph Screen Translations
    override val labelGraph = "グラフ"
    override val labelNoDataForExercise = "この種目の記録履歴はまだありません"
    override val labelNoExercises = "種目が見つかりません。まず種目を作成してください！"
    override val labelCompareBy = "比較基準"
    override val labelGraphMaxWeight = "重量"
    override val labelGraphVolume = "ボリューム"

    // Unsaved Work Dialog
    override val titleNoName = "名前なし"
    override val msgNoName = "破棄しますか、それとも名前を入力して保存しますか？"
    override val titleUnsavedWork = "未保存の作業"
    override val msgUnsavedWork = "破棄しますか、それとも保存しますか？"
    override val labelDiscard = "破棄"
    override val labelEditAction = "編集"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "ワークアウト"
    override val labelExercises = "種目"

    // In-App Font Settings
    override val labelInAppFont = "アプリのフォント"
    override val labelFontSystemDefault = "システムデフォルト"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex 丸ゴシック"

    // Auto-Backup
    override val labelAutoBackup = "自動バックアップ"
    override val labelAutoBackupOff = "オフ"
    override val labelAutoBackupEnabled = "自動バックアップを有効にしました"
    override val labelAutoBackupDisabled = "自動バックアップをオフにしました"
    override val labelAutoBackupFailed = "自動バックアップに失敗しました"
    override val labelAutoBackupFolderError = "フォルダへのアクセスが失われました — タップして再選択"
    override val labelChangeFolder = "変更"
    override val labelTurnOff = "オフにする"
    override val msgAutoBackupDescription =
        "データベースの変更ごとに変更が直接反映されますのでご安心ください。"
    override fun labelAutoBackupFolder(folderName: String): String = "現在の保存先: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "最終保存: $time"

    override val labelTutorialHelp = "ヘルプ"
    override val labelGotIt = "了解"
    override val labelResetTutorials = "チュートリアルをリセット"
    override val labelTutorialsReset = "チュートリアルをリセットしました"
    override val titleTimelineTutorial = "クイックヒント"
    override val tutorialTimelineTapHint = "カードをタップしてセットを展開し時刻を確認"
    override val tutorialTimelineSwipeHint = "カードを左にスワイプして削除"
    override val titleExercisePickerTutorial = "種目の管理"
    override val tutorialExerciseHoldHint =
        "種目やワークアウトを長押しして編集または削除"
    override val devHideDeveloperOptions = "開発者向けオプションを非表示"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "開発者向けオプションまであと${steps}回"
    override val labelDeveloperOptionsEnabled = "開発者向けオプションが有効になりました"
    override val labelDeveloperOptionsAlreadyEnabled = "開発者向けオプションはすでに有効です"
    override val labelDeveloperOptionsHidden = "開発者向けオプションを非表示にしました"
    override val titleWorkoutTutorial = "ワークアウトの作成"
    override val tutorialWorkoutIntro =
        "ワークアウトはホーム画面からまとめて記録できる再利用可能な種目ルーティンです。"
    override val tutorialWorkoutReorderHint = "カードを長押ししてドラッグすると並べ替えられます"
    override val tutorialSampleSquat = "スクワット"
    override val tutorialSampleBenchPress = "ベンチプレス"
    override val tutorialSamplePullUp = "懸垂"
}
