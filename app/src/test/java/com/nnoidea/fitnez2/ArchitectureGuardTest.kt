package com.nnoidea.fitnez2

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Mechanical guardrails enforcing the architectural boundaries and "one way only" rules
 * documented in ARCHITECTURE.md.
 */
class ArchitectureGuardTest {

    private val rootDir: File by lazy { locateRootDir() }
    private val mainSrcDir: File by lazy { File(rootDir, "app/src/main/java/com/nnoidea/fitnez2") }
    private val unitTestSrcDir: File by lazy { File(rootDir, "app/src/test/java") }

    @Test
    fun architectureDocExists_andDocumentsAllTopLevelPackages() {
        val docFile = File(rootDir, "ARCHITECTURE.md")
        assertTrue("ARCHITECTURE.md must exist at repository root", docFile.exists())
        val docText = docFile.readText()

        val actualPackages = mainSrcDir.listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()

        val expectedPackages = setOf("core", "data", "service", "ui", "verification")
        assertTrue(
            "Unexpected top-level package(s): ${actualPackages - expectedPackages}. " +
                "Update ARCHITECTURE.md and ArchitectureGuardTest before adding new packages.",
            actualPackages == expectedPackages
        )

        expectedPackages.forEach { pkg ->
            assertTrue(
                "ARCHITECTURE.md must document top-level package '$pkg/'",
                docText.contains("$pkg/")
            )
        }
    }

    @Test
    fun detektBaselineIsDeleted() {
        val baseline = File(rootDir, "app/detekt-baseline.xml")
        assertFalse("app/detekt-baseline.xml must stay deleted (zero-baseline enforced)", baseline.exists())
    }

    @Test
    fun layerBoundaries_areStrictlyOneWay() {
        val violations = mutableListOf<String>()

        kotlinFilesIn("core").forEach { file ->
            val code = stripComments(file.readText())
            checkForbiddenTokens(
                file = file,
                code = code,
                forbidden = listOf(
                    "com.nnoidea.fitnez2.data",
                    "com.nnoidea.fitnez2.service",
                    "com.nnoidea.fitnez2.ui",
                    "com.nnoidea.fitnez2.verification",
                    "com.nnoidea.fitnez2.MainActivity"
                ),
                violations = violations
            )
            if (file.name != "AppStrings.kt" && code.contains("androidx.compose.")) {
                violations += "${relativePath(file)}: core/ must not import androidx.compose.* (except AppStrings.kt)"
            }
        }

        kotlinFilesIn("data").forEach { file ->
            val code = stripComments(file.readText())
            checkForbiddenTokens(
                file = file,
                code = code,
                forbidden = listOf(
                    "com.nnoidea.fitnez2.service",
                    "com.nnoidea.fitnez2.ui",
                    "com.nnoidea.fitnez2.MainActivity",
                    "androidx.compose."
                ),
                violations = violations
            )
        }

        kotlinFilesIn("verification").forEach { file ->
            val code = stripComments(file.readText())
            checkForbiddenTokens(
                file = file,
                code = code,
                forbidden = listOf(
                    "com.nnoidea.fitnez2.data",
                    "com.nnoidea.fitnez2.service",
                    "com.nnoidea.fitnez2.ui",
                    "com.nnoidea.fitnez2.MainActivity",
                    "androidx.compose."
                ),
                violations = violations
            )
        }

        kotlinFilesIn("service").forEach { file ->
            val code = stripComments(file.readText())
            checkForbiddenTokens(
                file = file,
                code = code,
                forbidden = listOf(
                    "com.nnoidea.fitnez2.ui",
                    "com.nnoidea.fitnez2.MainActivity",
                    "androidx.compose."
                ),
                violations = violations
            )
        }

        kotlinFilesIn("ui").forEach { file ->
            val code = stripComments(file.readText())
            checkForbiddenTokens(
                file = file,
                code = code,
                forbidden = listOf(
                    "com.nnoidea.fitnez2.data.AppDatabase",
                    "com.nnoidea.fitnez2.data.dao",
                    "com.nnoidea.fitnez2.data.SettingsRepository",
                    "com.nnoidea.fitnez2.data.DatabaseSeeder",
                    "com.nnoidea.fitnez2.data.StressTestManager",
                    "com.nnoidea.fitnez2.MainActivity"
                ),
                violations = violations
            )
        }

        assertTrue(
            "Layer boundary violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun history_usesRoomPagingWithoutManualRecordNotifications() {
        val dao = stripComments(File(mainSrcDir, "data/dao/RecordDao.kt").readText())
        val service = stripComments(File(mainSrcDir, "service/RecordService.kt").readText())
        val signals = stripComments(File(mainSrcDir, "ui/common/UiSignal.kt").readText())
        assertTrue(dao.contains("PagingSource<Int, Record>"))
        assertTrue(service.contains("Pager("))
        assertFalse(signals.contains("data.entities.Record"))
        assertFalse(Regex("class Record(Inserted|Updated|Deleted)|class RecordsUpdated").containsMatchIn(signals))
    }

    @Test
    fun haptics_useComposeWithoutVibrationPermission() {
        val manifest = File(rootDir, "app/src/main/AndroidManifest.xml")
        assertFalse(manifest.readText().contains("android.permission.VIBRATE"))
        val engine = File(mainSrcDir, "ui/components/haptics/HapticEngine.kt")
        assertTrue(stripComments(engine.readText()).contains("LocalHapticFeedback.current"))
    }

    @Test
    fun oneWayOnlyRules_noToastNoRawHapticsAndRoomSafe() {
        val violations = mutableListOf<String>()
        val allMainFiles = mainSrcDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

        val platformHaptics = listOf(
            "android.os.Vibration",
            "android.os.Vibrator",
            "android.view.HapticFeedbackConstants",
            "androidx.core.view.HapticFeedbackConstantsCompat"
        )
        allMainFiles.forEach { file ->
            val code = stripComments(file.readText())
            checkForbiddenTokens(file, code, platformHaptics, violations)
            if (code.contains("Toast.makeText")) {
                violations += "${relativePath(file)}: Toast.makeText is forbidden; use GlobalUiState.showSnackbar or inline error"
            }
            if (file.name != "HapticEngine.kt" &&
                (code.contains(".performHapticFeedback(") || code.contains("LocalHapticFeedback"))
            ) {
                violations += "${relativePath(file)}: route explicit feedback through HapticEngine"
            }
        }

        val appDbFile = File(mainSrcDir, "data/AppDatabase.kt")
        assertTrue("AppDatabase.kt must exist", appDbFile.exists())
        val dbCode = stripComments(appDbFile.readText())
        if (!dbCode.contains("exportSchema = true")) {
            violations += "${relativePath(appDbFile)}: must set exportSchema = true"
        }
        if (dbCode.contains("fallbackToDestructiveMigration")) {
            violations += "${relativePath(appDbFile)}: fallbackToDestructiveMigration is forbidden"
        }

        assertTrue(
            "Architecture rule violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun testingContract_singleTestSuiteAndNoIgnoredTests() {
        val violations = mutableListOf<String>()

        val androidTestDir = File(rootDir, "app/src/androidTest")
        if (androidTestDir.exists()) {
            val strayAndroidTests = androidTestDir.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .map { relativePath(it) }
                .toList()
            if (strayAndroidTests.isNotEmpty()) {
                violations += "app/src/androidTest/ is deprecated; move tests to app/src/test/: $strayAndroidTests"
            }
        }

        unitTestSrcDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "ArchitectureGuardTest.kt" }
            .forEach { file ->
                val code = stripComments(file.readText())
                if (Regex("""@Ignore\b""").containsMatchIn(code)) {
                    violations += "${relativePath(file)}: @Ignore tests are forbidden; fix or delete them"
                }
            }

        assertTrue(
            "Testing contract violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun deterministicTests_forbidRealThreadPoolsAndDiskDataStore() {
        val violations = mutableListOf<String>()
        val realRoomSmokeTests = setOf(
            "DatabaseIntegrationTest.kt",
            "DatabaseSeederTest.kt",
            "StressTestManagerTest.kt"
        )
        val alwaysForbidden = listOf(
            "Dispatchers.IO/Default" to Regex("""\bDispatchers\.(IO|Default)\b"""),
            "delay(...)" to Regex("""\bdelay\s*\("""),
            "Thread.sleep" to Regex("""\bThread\.sleep\s*\("""),
            "context.dataStore" to Regex("""\bcontext\.dataStore\b"""),
            "SettingsService(context)" to Regex("""\bSettingsService\s*\(\s*context\s*\)""")
        )
        val rawRoomPattern = Regex("""\binMemoryDatabaseBuilder\b""")

        unitTestSrcDir.walkTopDown()
            .filter {
                it.isFile &&
                    it.extension == "kt" &&
                    it.name != "ArchitectureGuardTest.kt" &&
                    it.name != "TestHarness.kt"
            }
            .forEach { file ->
                val code = stripCommentsAndStrings(file.readText())
                alwaysForbidden.forEach { (label, regex) ->
                    if (regex.containsMatchIn(code)) {
                        violations += "${relativePath(file)}: forbidden nondeterministic test primitive '$label' (use TestHarness.kt)"
                    }
                }
                if (file.name !in realRoomSmokeTests && rawRoomPattern.containsMatchIn(code)) {
                    violations += "${relativePath(file)}: raw inMemoryDatabaseBuilder is forbidden " +
                        "outside data/ smoke tests (use createTestDatabase)"
                }
            }

        assertTrue(
            "Deterministic test violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun productionCode_forbidsUnsafePrimitives() {
        val violations = mutableListOf<String>()
        val forbiddenPatterns = listOf(
            "GlobalScope" to Regex("""\bGlobalScope\b"""),
            "Thread.sleep" to Regex("""\bThread\.sleep\s*\("""),
            "runBlocking" to Regex("""\brunBlocking\b"""),
            "print/println" to Regex("""\bprint(?:ln)?\s*\("""),
            "non-null assertion (!!)" to Regex("""!!""")
        )

        mainSrcDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val code = stripCommentsAndStrings(file.readText())
                forbiddenPatterns.forEach { (label, regex) ->
                    if (regex.containsMatchIn(code)) {
                        violations += "${relativePath(file)}: forbidden production primitive '$label'"
                    }
                }
            }

        assertTrue(
            "Unsafe primitive violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    private fun kotlinFilesIn(subDir: String): List<File> {
        val dir = File(mainSrcDir, subDir)
        if (!dir.exists()) return emptyList()
        return dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    private fun checkForbiddenTokens(
        file: File,
        code: String,
        forbidden: List<String>,
        violations: MutableList<String>
    ) {
        forbidden.forEach { token ->
            if (code.contains(token)) {
                violations += "${relativePath(file)}: forbidden dependency '$token'"
            }
        }
    }

    private fun stripComments(source: String): String {
        val withoutBlock = Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL).replace(source, "")
        return Regex("//.*").replace(withoutBlock, "")
    }

    private fun stripCommentsAndStrings(source: String): String {
        val withoutComments = stripComments(source)
        return Regex("\"(?:\\\\.|[^\"\\\\])*\"").replace(withoutComments, "\"\"")
    }

    private fun relativePath(file: File): String = file.relativeTo(rootDir).path

    private fun locateRootDir(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null) {
            if (File(dir, "VERSION").exists() && File(dir, "settings.gradle.kts").exists()) {
                return dir
            }
            dir = dir.parentFile
        }
        error("Could not locate repository root directory")
    }
}
