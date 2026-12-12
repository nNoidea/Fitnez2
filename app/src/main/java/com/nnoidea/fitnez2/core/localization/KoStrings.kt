package com.nnoidea.fitnez2.core.localization

import java.util.Locale

object KoStrings : EnStrings(
    appLocale = Locale.forLanguageTag("ko"),
    languageName = "한국어",
) {
    override val labelSystemLanguage = "시스템 언어"
    override val labelLanguage = "언어"

    override val errorExerciseNameBlank = "운동 이름은 비워둘 수 없습니다"

    override val errorIdMustBeZero = "새 운동의 ID는 0이어야 합니다"

    override fun errorExerciseAlreadyExists(name: String) = "'$name' 이라는 이름의 운동이 이미 존재합니다"
    override fun errorExerciseRenameConflict(name: String) = "운동 이름 '$name'은(는) 이미 사용 중입니다"
    override fun errorExerciseNotFoundById(id: String) = "ID가 ${id}인 운동이 존재하지 않습니다"

    override val errorWorkoutNameBlank = "이름을 입력해주세요"
    override fun errorWorkoutAlreadyExists(name: String) = "'$name' 이라는 이름의 운동 프로그램이 이미 존재합니다"
    override val errorWorkoutNoExercises = "최소 하나의 운동을 추가해주세요"
    override val errorWorkoutEmpty = "운동 프로그램이 비어 있습니다"
    override val labelCreateExercise = "운동 생성"
    override val labelWorkoutName = "프로그램 이름"
    override val labelWorkout = "프로그램"
    override val labelExercise = "운동"
    override val labelAdd = "추가"
    override val labelExerciseName = "운동 이름"
    override val labelSave = "저장"
    override val labelCancel = "취소"
    override val labelClose = "닫기"
    override val labelDelete = "삭제"
    override val labelAiTranslationsDisclaimer = "번역은 인공지능에 의해 수행됩니다"

    override val labelTimeline = "타임라인"
    override val labelMonthly = "월별"
    override val labelSettings = "설정"

    override val labelSets = "세트"
    override val labelReps = "횟수"

    override fun labelEdit(target: String) = "$target 수정"

    override val labelSelectExercise = "항목 선택"
    override val labelWeightUnit = "무게 단위"
    override val labelOpenDrawer = "탐색 창 열기"
    override val labelHistoryEmpty = "아직 기록이 없습니다."
    override val labelAppName = "Fitnez2"
    override val labelEditExercise = "운동 수정"

    override val labelRecordDeleted = "기록이 삭제되었습니다"
    override val labelRecordsDeleted = "기록이 삭제되었습니다"
    override val labelUndo = "실행 취소"

    override val labelToday = "오늘"
    override val labelYesterday = "어제"
    override val labelDeleteExerciseWarning = "이 작업은 모든 기록을 삭제하며 되돌릴 수 없습니다"
    override val labelDeleteWorkoutWarning = "이 운동 프로그램을 삭제하시겠습니까?"
    
    override val labelExerciseNamePlaceholder = "예: 벤치 프레스"
    
    override val labelDefaultExerciseValues = "기본 운동 값"

    override val labelDefaultSets = "기본 세트"
    override val labelDefaultReps = "기본 횟수"
    override val labelDefaultWeight = "기본 무게"
    
    override val labelBack = "뒤로"
    
    override val labelRotation = "자동 회전"
    override val labelRotationSystem = "시스템 따르기"
    override val labelRotationOn = "켜짐"
    override val labelRotationOff = "꺼짐"

    override val labelExportData = "데이터 내보내기"
    override val labelImportData = "데이터 가져오기"
    override val labelExportSuccess = "내보내기 성공"
    override val labelExportFailed = "내보내기 실패"
    override val labelImportSuccess = "가져오기 성공"
    override val labelImportFailed = "가져오기 실패"
    
    override val titleImportWarning = "데이터를 덮어쓰시겠습니까?"
    override val msgImportWarning = "이렇게 하면 현재 데이터베이스가 영구적으로 삭제되고 가져온 데이터로 대체됩니다. 이 작업은 되돌릴 수 없습니다."
    override val labelConfirm = "확인"
    override val labelDeveloperOptions = "개발자 옵션"
    override val unitKg = "kg"
    override val unitLb = "lb"
    override val labelUnknownExercise = "알 수 없는 운동"

    // Developer Options
    override val devColorPalette = "색상 팔레트"
    override val devViewColors = "색상 보기"
    override val devDatabase = "데이터베이스"
    override val devRunStressTest = "데이터 스트레스 테스트 실행"
    override val devStressTestDescription = "DB 초기화 및 100만 개 레코드 삽입"
    override val devStressTestConfirmTitle = "스트레스 테스트를 실행하시겠습니까?"
    override val devStressTestConfirmMessage = "⚠️ 경고: 이렇게 하면 모든 기존 데이터가 영구적으로 삭제되고 생성된 약 100만 개의 레코드로 대체됩니다.\n\n이 프로세스는 1분 정도 걸릴 수 있습니다."
    override val devWipeAndGenerate = "초기화 및 생성"
    override val devGeneratingData = "데이터 생성 중..."

    // Validation Errors
    override val errorSetsPositive = "세트는 0보다 커야 합니다"
    override val errorRepsPositive = "횟수는 0보다 커야 합니다"
    override val errorWeightInvalid = "잘못된 무게 값"
    
    override val labelGoToCurrentMonth = "현재 달로 이동"
    
    // Graph Screen Translations
    override val labelGraph = "그래프"
    override val labelNoDataForExercise = "이 운동에 대한 기록이 아직 없습니다"
    override val labelNoExercises = "운동을 찾을 수 없습니다. 먼저 운동을 생성하세요!"
    override val labelCompareBy = "비교 기준"
    override val labelGraphMaxWeight = "무게"
    override val labelGraphVolume = "볼륨"

    // Unsaved Work Dialog
    override val titleNoName = "이름 없음"
    override val msgNoName = "취소하시겠습니까, 아니면 이름을 입력하고 저장하시겠습니까?"
    override val titleUnsavedWork = "저장되지 않은 작업"
    override val msgUnsavedWork = "취소하시겠습니까, 아니면 저장하시겠습니까?"
    override val labelDiscard = "취소"
    override val labelEditAction = "편집"

    // Exercise Selection Dialog Separators
    override val labelWorkouts = "프로그램"
    override val labelExercises = "운동"

    // In-App Font Settings
    override val labelInAppFont = "앱 글꼴"
    override val labelFontSystemDefault = "시스템 기본값"
    override val labelFontGoogleSansFlexRounded = "구글 산스 플렉스 라운드"

    // Auto-Backup
    override val labelAutoBackup = "자동 백업"
    override val labelAutoBackupOff = "끄기"
    override val labelAutoBackupEnabled = "자동 백업 사용 설정됨"
    override val labelAutoBackupDisabled = "자동 백업 해제됨"
    override val labelAutoBackupFailed = "자동 백업 실패"
    override val labelAutoBackupFolderError = "폴더 접근 권한 손실 — 탭하여 다시 선택"
    override val labelChangeFolder = "변경"
    override val labelTurnOff = "끄기"
    override val msgAutoBackupDescription =
        "데이터베이스가 변경될 때마다 변경 사항이 바로 반영되니 걱정하지 마세요."
    override fun labelAutoBackupFolder(folderName: String): String = "현재 위치: $folderName"
    override fun labelAutoBackupLastSaved(time: String): String = "마지막 저장: $time"

    override val labelTutorialHelp = "도움말"
    override val labelTutorialNew = "신규"
    override val labelOk = "확인"
    override val labelHide = "숨기기"
    override val labelResetTutorials = "튜토리얼 초기화"
    override val labelTutorialsReset = "튜토리얼이 초기화되었습니다"
    override val titleTimelineTutorial = "빠른 팁"
    override val tutorialTimelineTapHint = "카드를 탭하여 세트를 펼치고 정확한 시간을 확인하세요"
    override val tutorialTimelineSwipeHint = "카드를 왼쪽으로 스와이프하여 삭제"
    override val titleExercisePickerTutorial = "운동 관리"
    override val tutorialExerciseHoldHint =
        "운동이나 워크아웃을 길게 눌러 편집하거나 삭제하세요"
    override val devHideDeveloperOptions = "개발자 옵션 숨기기"
    override fun labelDeveloperOptionsStepsAway(steps: Int) = "개발자 옵션까지 ${steps}회 남음"
    override val labelDeveloperOptionsEnabled = "개발자 옵션이 활성화되었습니다"
    override val labelDeveloperOptionsAlreadyEnabled = "개발자 옵션이 이미 활성화되어 있습니다"
    override val labelDeveloperOptionsHidden = "개발자 옵션이 숨겨졌습니다"
    override val titleWorkoutTutorial = "워크아웃 만들기"
    override val tutorialWorkoutIntro =
        "워크아웃은 홈 화면에서 한 번에 기록할 수 있는 재사용 가능한 운동 루틴입니다."
    override val tutorialWorkoutReorderHint = "카드를 길게 누른 다음 드래그하여 순서를 바꾸세요"
    override val tutorialSampleSquat = "스쿼트"
    override val tutorialSampleBenchPress = "벤치 프레스"
    override val tutorialSamplePullUp = "풀업"

    override fun titleMoveSetsTo(count: Int) = "${count}세트를 이동"
    override val titleMoveDay = "날짜 이동"
    override val labelExtendFrom = "추가 위치:"
    override val labelPlaceAtTop = "위쪽"
    override val labelPlaceAtBottom = "아래쪽"
    override val errorCannotExtendSameDay = "같은 날로는 이동할 수 없습니다"
    override val errorFutureTimestamp = "미래의 날짜나 시간은 설정할 수 없습니다"
    override val errorDailyRecordLimitReached = "일일 기록 한도에 도달했습니다"
    override val errorHistoryLoad = "운동 기록을 불러오지 못했습니다"
    override val errorHistoryUpdate = "운동 기록을 업데이트하지 못했습니다"
    override val labelRetry = "다시 시도"
    override val labelDone = "완료"
    override val labelPreviousDay = "이전 날"
    override val labelNextDay = "다음 날"
    override val titleMonthlyTutorial = "월간 캘린더"
    override val tutorialMonthlyTapHint = "기록된 날짜를 탭하면 타임라인에서 해당 날짜로 이동합니다"
    override val tutorialMonthlyHoldHint = "과거 또는 오늘 날짜를 길게 눌러 기록을 추가하거나 편집하세요"
    override val tutorialTimelineDragHint = "카드를 길게 눌러 순서를 바꾸거나 가까운 날짜로 이동하세요"
    override val tutorialTimelineDateHeaderHint = "날짜 헤더를 길게 눌러 해당 날짜에 운동을 기록하세요"
    override val tutorialTimelineMoveDayHint = "활성화된 날짜 헤더를 다시 길게 눌러 하루 전체를 이동하세요"
    override val tutorialTimelineTimestampHint = "카드를 탭해 시간을 표시한 뒤 시간을 길게 눌러 날짜를 변경하세요"
    override val tutorialGraphWeightHint = "각 세션에서 들어 올린 최고 무게."
    override val tutorialGraphVolumeHint = "한 세션에서 들어 올린 총 무게 (세트 × 횟수 × 무게)."
    override val tutorialGraphOneRmHint = "최고 세트 기준 추정 1RM 근력에 추가 세트 보너스를 소폭 반영."
}
