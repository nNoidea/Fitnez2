package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object ZhStrings : EnStrings(
    appLocale = Locale.forLanguageTag("zh"),
    languageName = "中文",
) {
    override val labelSystemLanguage = "系统语言"
    override val labelLanguage = "语言"

    override val errorExerciseNameBlank = "动作名称不能为空"

    override val errorIdMustBeZero = "新动作的 ID 必须为 0"

    override fun errorExerciseAlreadyExists(name: String) = "名称为 '$name' 的动作已存在"
    override fun errorExerciseRenameConflict(name: String) = "动作名称 '$name' 已被使用"
    override fun errorExerciseNotFoundById(id: String) = "ID 为 $id 的动作不存在"

    override val errorWorkoutNameBlank = "请输入名称"
    override fun errorWorkoutAlreadyExists(name: String) = "名称为 '$name' 的训练已存在"
    override val errorWorkoutNoExercises = "请至少添加一个动作"
    override val errorWorkoutEmpty = "训练内容为空"
    override val labelCreateExercise = "创建动作"
    override val labelWorkoutName = "训练名称"
    override val labelWorkout = "训练"
    override val labelExercise = "动作"
    override val labelAdd = "添加"
    override val labelExerciseName = "动作名称"
    override val labelSave = "保存"
    override val labelCancel = "取消"
    override val labelClose = "关闭"
    override val labelDelete = "删除"
    override val labelAiTranslationsDisclaimer = "翻译由人工智能完成"

    override val labelTimeline = "时间线"
    override val labelMonthly = "每月"
    override val labelSettings = "设置"

    override val labelSets = "组数"
    override val labelReps = "次数"

    override fun labelEdit(target: String) = "编辑 $target"

    override val labelSelectExercise = "选择一项"
    override val labelWeightUnit = "重量单位"
    override val labelOpenDrawer = "打开导航抽屉"
    override val labelHistoryEmpty = "暂无历史记录。"
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "编辑动作"

    override val labelRecordDeleted = "记录已删除"
    override val labelRecordsDeleted = "记录已删除"
    override val labelUndo = "撤销"

    override val labelToday = "今天"
    override val labelYesterday = "昨天"
    override val labelDeleteExerciseWarning = "此操作将删除所有记录且无法撤销"
    override val labelDeleteWorkoutWarning = "您确定要删除此训练吗？"
    
    override val labelExerciseNamePlaceholder = "例如：卧推"
    
    override val labelDefaultExerciseValues = "默认动作值"

    override val labelDefaultSets = "默认组数"
    override val labelDefaultReps = "默认次数"
    override val labelDefaultWeight = "默认重量"
    
    override val labelBack = "返回"
    
    override val labelRotation = "自动旋转"
    override val labelRotationSystem = "跟随系统"
    override val labelRotationOn = "开启"
    override val labelRotationOff = "关闭"

    override val labelExportData = "导出数据"
    override val labelImportData = "导入数据"
    override val labelExportSuccess = "导出成功"
    override val labelExportFailed = "导出失败"
    override val labelImportSuccess = "导入成功"
    override val labelImportFailed = "导入失败"
    
    override val titleImportWarning = "覆盖数据？"
    override val msgImportWarning = "这将永久删除您当前的数据库并替换为导入的数据。此操作无法撤销。"
    override val labelConfirm = "确认"
    override val labelDeveloperOptions = "开发者选项"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "未知动作"

    // Developer Options
    override val devColorPalette = "调色板"
    override val devViewColors = "查看颜色"
    override val devDatabase = "数据库"
    override val devRunStressTest = "运行数据压力测试"
    override val devStressTestDescription = "清空数据库并插入 100 万条记录"
    override val devStressTestConfirmTitle = "运行压力测试？"
    override val devStressTestConfirmMessage = "⚠️ 警告：这将永久删除所有现有数据并替换为约 100 万条生成的记录。\n\n此过程可能需要一分钟。"
    override val devWipeAndGenerate = "清空并生成"
    override val devGeneratingData = "正在生成数据..."

    // Validation Errors
    override val errorSetsPositive = "组数必须大于 0"
    override val errorRepsPositive = "次数必须大于 0"
    override val errorWeightInvalid = "重量值无效"
    
    override val labelGoToCurrentMonth = "转到当前月份"
    
    // Graph Screen Translations
    override val labelGraph = "图表"
    override val labelNoDataForExercise = "该动作暂无记录历史"
    override val labelNoExercises = "未找到动作。请先创建一个动作！"
    override val labelCompareBy = "比较依据"
    override val labelGraphMaxWeight = "重量"
    override val labelGraphVolume = "训练量"

    // Unsaved Work Dialog
    override val titleNoName = "未命名"
    override val msgNoName = "您想放弃还是填写名称并保存？"
    override val titleUnsavedWork = "未保存的工作"
    override val msgUnsavedWork = "您想放弃还是保存？"
    override val labelDiscard = "放弃"
    override val labelEditAction = "编辑"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "训练"
    override val labelExercises = "动作"

    // In-App Font Settings
    override val labelInAppFont = "应用字体"
    override val labelFontSystemDefault = "系统默认"
    override val labelFontGoogleSansFlexRounded = "Google Sans Flex 圆体"

    // Auto-Backup
    override val labelAutoBackup = "自动备份"
    override val labelAutoBackupOff = "关闭"
    override val labelAutoBackupEnabled = "自动备份已开启"
    override val labelAutoBackupDisabled = "自动备份已关闭"
    override val labelAutoBackupFailed = "自动备份失败"
    override val labelAutoBackupFolderError = "文件夹访问权限丢失 — 点击重新选择"
    override val labelChangeFolder = "更改"
    override val labelTurnOff = "关闭"
    override val msgAutoBackupDescription =
        "每次数据库更改后都会直接应用更改，请放心。"
    override fun labelAutoBackupFolder(folderName: String): String = "当前位置: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "上次保存: $time"

    override val labelTutorialHelp = "帮助"
    override val labelTutorialNew = "新增"
    override val labelOk = "确定"
    override val labelHide = "隐藏"
    override val labelResetTutorials = "重置教程"
    override val labelTutorialsReset = "教程已重置"
    override val titleTimelineTutorial = "快速提示"
    override val tutorialTimelineTapHint = "点击卡片可展开组数并查看具体时间"
    override val tutorialTimelineSwipeHint = "向左滑动任意卡片即可删除"
    override val titleExercisePickerTutorial = "管理动作"
    override val tutorialExerciseHoldHint =
        "长按任意动作或训练计划即可编辑或删除"
    override val devHideDeveloperOptions = "隐藏开发者选项"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "还差 $steps 次点击即可开启开发者选项"
    override val labelDeveloperOptionsEnabled = "开发者选项已开启"
    override val labelDeveloperOptionsAlreadyEnabled = "开发者选项已处于开启状态"
    override val labelDeveloperOptionsHidden = "开发者选项已隐藏"
    override val titleWorkoutTutorial = "创建训练计划"
    override val tutorialWorkoutIntro =
        "训练计划是一组可重复使用的动作编排，可在主界面一键记录整套动作。"
    override val tutorialWorkoutReorderHint = "长按任意卡片并拖动即可调整顺序"
    override val tutorialSampleSquat = "深蹲"
    override val tutorialSampleBenchPress = "卧推"
    override val tutorialSamplePullUp = "引体向上"

    override fun titleMoveSetsTo(count: Int) = "将 $count 组移动到"
    override val titleMoveDay = "移动日期"
    override val labelExtendFrom = "扩展位置:"
    override val labelPlaceAtTop = "顶部"
    override val labelPlaceAtBottom = "底部"
    override val errorCannotExtendSameDay = "无法扩展到同一天"
    override val errorFutureTimestamp = "不能选择未来的日期或时间"
    override val errorDailyRecordLimitReached = "已达到每日记录上限"
    override val errorHistoryLoad = "无法加载训练记录"
    override val errorHistoryUpdate = "无法更新训练记录"
    override val labelRetry = "重试"
    override val labelDone = "完成"
    override val labelPreviousDay = "前一天"
    override val labelNextDay = "后一天"
    override val titleMonthlyTutorial = "月历"
    override val tutorialMonthlyTapHint = "点击已记录的日期即可跳转到时间线中的当天"
    override val tutorialMonthlyHoldHint = "长按任意过去或当天日期即可添加或编辑记录"
    override val tutorialTimelineDragHint = "长按卡片即可重新排序或拖到附近的日期"
    override val tutorialTimelineDateHeaderHint = "长按日期标题即可将训练记录添加到当天"
    override val tutorialTimelineMoveDayHint = "再次长按当前日期标题可移动一整天的记录"
    override val tutorialTimelineTimestampHint = "点击卡片显示时间，然后长按时间即可更改日期或时间"
    override val tutorialGraphWeightHint = "每次训练举起的最大单次重量。"
    override val tutorialGraphVolumeHint = "单次训练举起的总重量（组数 × 次数 × 重量）。"
    override val tutorialGraphOneRmHint = "根据最佳一组估算的 1RM 力量，并为额外组数提供少量加成。"
}
