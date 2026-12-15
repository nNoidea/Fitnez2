"""Comprehensive self-tests verifying that all repo checks catch real regressions."""

from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

PIPELINE_DIR = Path(__file__).resolve().parent.parent / "pipeline"
if str(PIPELINE_DIR) not in sys.path:
    sys.path.insert(0, str(PIPELINE_DIR))

import check_database
import check_docs
import check_localization
import check_privacy
import check_structure
import check_version_bump
from common import RepoContext


def make_temp_repo(files: dict[str, str | bytes]) -> tuple[tempfile.TemporaryDirectory[str], RepoContext]:
    tmp = tempfile.TemporaryDirectory()
    root = Path(tmp.name)
    rel_paths: list[str] = []
    for rel, content in files.items():
        target = root / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        if isinstance(content, bytes):
            target.write_bytes(content)
        else:
            target.write_text(content, encoding="utf-8")
        rel_paths.append(rel)
    return tmp, RepoContext(root=root, files=tuple(sorted(rel_paths)))


class PrivacyCheckTest(unittest.TestCase):
    def test_catches_absolute_home_windows_and_file_urls(self) -> None:
        self.assertTrue(check_privacy.scan_line("README.md", 1, "path = /home/alice/secret"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, "/home/"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, "path = /Users/alice/secret"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, "/Users/"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, r"C:\Users\alice\Desktop"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, "C:/Users/alice/Desktop"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, "[doc](file:///Users/alice/a.md)"))
        self.assertEqual([], check_privacy.scan_line("README.md", 1, "https://example.com/home/page"))

    def test_catches_unallowlisted_tilde_paths_and_allows_explicit_ones(self) -> None:
        self.assertTrue(check_privacy.scan_line("Makefile", 1, "cp a.apk ~/Mutual/a.apk"))
        self.assertTrue(check_privacy.scan_line("MainActivity.kt", 1, "~/"))
        self.assertEqual([], check_privacy.scan_line("EnStrings.kt", 1, "replaces with ~1 million records"))
        self.assertEqual([], check_privacy.scan_line(".github/workflows/ci.yml", 1, "path: ~/.m2/repository"))
        self.assertEqual([], check_privacy.scan_line("AGENTS.md", 1, "use ~/.local/bin/android"))

    def test_catches_parent_directory_escapes_only_when_leaving_repo(self) -> None:
        self.assertTrue(check_privacy.scan_line("Makefile", 1, "cat ../outside.txt"))
        self.assertTrue(check_privacy.scan_line("Makefile", 1, r"type ..\outside.txt"))
        self.assertTrue(check_privacy.scan_line("scripts/tools/a.sh", 1, "cd ../../../outside"))
        self.assertEqual([], check_privacy.scan_line("scripts/tools/a.sh", 1, 'ROOT="$(cd "$(dirname "$0")/../.." && pwd)"'))

    def test_catches_host_paths_but_allows_shebangs_and_urls(self) -> None:
        self.assertTrue(check_privacy.scan_line("Makefile", 1, "cat /opt/private/key"))
        self.assertTrue(check_privacy.scan_line("Makefile", 1, "echo /tmp/"))
        self.assertEqual([], check_privacy.scan_line("scripts/tools/a.sh", 1, "#!/usr/bin/env bash"))
        self.assertEqual([], check_privacy.scan_line("README.md", 1, "https://example.com/opt/page"))

    def test_catches_emails_and_secrets_with_allowlist(self) -> None:
        self.assertTrue(check_privacy.scan_line("README.md", 1, "mail alice@personal.dev"))
        self.assertTrue(check_privacy.scan_line("README.md", 1, "mailto:user+tag@proton.me"))
        self.assertEqual([], check_privacy.scan_line(".github/workflows/ci.yml", 1, "41898282+github-actions[bot]@users.noreply.github.com"))
        self.assertTrue(check_privacy.scan_line("foo.txt", 1, "-----BEGIN OPENSSH PRIVATE KEY-----"))
        self.assertTrue(check_privacy.scan_line("foo.txt", 1, "token = ghp_" + "A" * 36))
        self.assertTrue(check_privacy.scan_line("foo.txt", 1, "key = sk-proj-" + "aB1_" * 10))
        self.assertTrue(check_privacy.scan_line("foo.txt", 1, "slack = xoxb-1234567890-abcdef"))

    def test_catches_forbidden_tracked_files_and_denylist_and_skips_binaries(self) -> None:
        tmp, ctx = make_temp_repo({
            "keys/release.jks": b"\x00binary",
            "export.json": "{}",
            "local.properties": "sdk.dir=/foo",
            "app/schemas/com.nnoidea.fitnez2.data.AppDatabase/4.json": "{}",
            "notes.txt": "SuperSecretPersonalHandle",
            "binary.png": b"\x89PNG\x00/home/alice",
        })
        try:
            (ctx.root / ".privacy-denylist").write_text("# comment\nSuperSecretPersonalHandle\n", encoding="utf-8")
            violations = check_privacy.run(ctx)
            joined = "\n".join(violations)
            self.assertIn("keys/release.jks", joined)
            self.assertIn("export.json", joined)
            self.assertIn("local.properties", joined)
            self.assertIn("notes.txt", joined)
            self.assertNotIn("4.json", joined)
            self.assertNotIn("binary.png", joined)
        finally:
            tmp.cleanup()


class LocalizationCheckTest(unittest.TestCase):
    def test_catches_single_and_multiline_hardcoded_strings_and_interpolated_text(self) -> None:
        tmp, ctx = make_temp_repo({
            "app/src/main/java/com/nnoidea/fitnez2/core/localization/EnStrings.kt": (
                "sealed class EnStrings {\n"
                "    open val labelSave: String = \"Save\"\n"
                "    open val labelCancel: String = \"Cancel\"\n"
                "}\n"
            ),
            "app/src/main/java/com/nnoidea/fitnez2/core/localization/DeStrings.kt": (
                "object GermanStrings : EnStrings() {\n"
                "    override val labelSave = \"\"\n"
                "}\n"
            ),
            "app/src/main/java/com/nnoidea/fitnez2/ui/Sample.kt": (
                "fun Demo() {\n"
                "    Text(\n"
                "        text = \"Multiline Hardcoded\"\n"
                "    )\n"
                "    Text(\"$count items left\")\n"
                "    Text(\"($percentText)\")\n"
                "}\n"
                "@Preview\n"
                "@Composable\n"
                "fun DemoPreview() {\n"
                "    Text(\"Allowed Inside Preview\")\n"
                "}\n"
            ),
            "app/src/main/java/com/nnoidea/fitnez2/verification/SampleVerifier.kt": (
                "fun verify(x: Int) {\n"
                "    require(x > 0) {\n"
                "        \"Must be positive\"\n"
                "    }\n"
                "}\n"
            ),
        })
        try:
            violations = check_localization.run(ctx)
            joined = "\n".join(violations)
            self.assertIn("DeStrings.kt missing 1 override(s): labelCancel", joined)
            self.assertIn("DeStrings.kt:2: blank translation override", joined)
            self.assertIn("Multiline Hardcoded", joined)
            self.assertIn("$count items left", joined)
            self.assertIn("Must be positive", joined)
            self.assertNotIn("$percentText", joined)
            self.assertNotIn("Allowed Inside Preview", joined)
        finally:
            tmp.cleanup()


class StructureCheckTest(unittest.TestCase):
    def test_enforces_screen_state_and_logic_boundaries(self) -> None:
        tmp, ctx = make_temp_repo({
            "app/src/main/java/com/nnoidea/fitnez2/ui/screens/foo/FooScreen.kt": (
                "fun FooScreen() { val s = LocalRecordService.current }\n"
            ),
            "app/src/main/java/com/nnoidea/fitnez2/ui/screens/foo/FooState.kt": (
                "/* @Stable */ class FooState\n"
            ),
            "app/src/main/java/com/nnoidea/fitnez2/ui/screens/foo/RememberFooState.kt": (
                "fun rememberFooState() = Unit\n"
            ),
            "app/src/main/java/com/nnoidea/fitnez2/ui/screens/foo/FooLogic.kt": (
                "import android.content.Context\n"
                "@Composable fun bad() {}\n"
            ),
        })
        try:
            violations = check_structure.run(ctx)
            joined = "\n".join(violations)
            self.assertIn("FooScreen.kt", joined)
            self.assertIn("FooState.kt", joined)
            self.assertNotIn("RememberFooState.kt", joined)
            self.assertIn("must not import android.*", joined)
            self.assertIn("must not use @Composable", joined)
        finally:
            tmp.cleanup()


class DatabaseCheckTest(unittest.TestCase):
    def test_requires_exported_schema_and_migration_on_version_bump(self) -> None:
        tmp, ctx = make_temp_repo({
            "app/src/main/java/com/nnoidea/fitnez2/data/AppDatabase.kt": (
                "@Database(entities = [], version = 5, exportSchema = true)\n"
                "abstract class AppDatabase\n"
            ),
            "app/schemas/com.nnoidea.fitnez2.data.AppDatabase/4.json": "{}",
        })
        try:
            violations = check_database.run(ctx)
            joined = "\n".join(violations)
            self.assertIn("5.json", joined)
            self.assertIn("Migration(4, 5)", joined)
        finally:
            tmp.cleanup()


class DocsCheckTest(unittest.TestCase):
    def test_catches_broken_links_and_unknown_make_targets(self) -> None:
        tmp, ctx = make_temp_repo({
            "Makefile": "test:\n\t@echo ok\n",
            "AGENTS.md": "See [missing](no/such/file.md) and run `make nonexistent` and `make test`.\n",
            "ARCHITECTURE.md": "See [site](https://example.com) and [makefile](Makefile).\n",
        })
        try:
            violations = check_docs.run(ctx)
            joined = "\n".join(violations)
            self.assertIn("no/such/file.md", joined)
            self.assertIn("make nonexistent", joined)
            self.assertNotIn("make test", joined)
            self.assertNotIn("https://example.com", joined)
        finally:
            tmp.cleanup()


class VersionBumpCheckTest(unittest.TestCase):
    def test_classifies_app_code_vs_non_app_paths(self) -> None:
        self.assertTrue(check_version_bump.is_app_code_path("app/src/main/java/com/nnoidea/fitnez2/MainActivity.kt"))
        self.assertTrue(check_version_bump.is_app_code_path("app/src/main/res/values/strings.xml"))
        self.assertTrue(check_version_bump.is_app_code_path("app/build.gradle.kts"))
        self.assertTrue(check_version_bump.is_app_code_path("gradle/libs.versions.toml"))
        self.assertFalse(check_version_bump.is_app_code_path(".github/workflows/ci.yml"))
        self.assertFalse(check_version_bump.is_app_code_path("scripts/checks/run.py"))
        self.assertFalse(check_version_bump.is_app_code_path("app/src/test/java/FooTest.kt"))
        self.assertFalse(check_version_bump.is_app_code_path("AGENTS.md"))

    def test_flags_app_code_change_without_version_bump_and_allows_others(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)

            def git(*args: str) -> str:
                return subprocess.check_output(["git", *args], cwd=root, text=True).strip()

            git("init", "-q")
            git("config", "user.name", "Test")
            git("config", "user.email", "test@example.com")

            (root / "VERSION").write_text("0.6.2\n", encoding="utf-8")
            (root / "app/src/main").mkdir(parents=True)
            (root / "app/src/main/App.kt").write_text("val x = 1\n", encoding="utf-8")
            (root / ".github/workflows").mkdir(parents=True)
            (root / ".github/workflows/ci.yml").write_text("name: CI\n", encoding="utf-8")
            git("add", ".")
            git("commit", "-q", "-m", "initial")
            base = git("rev-parse", "HEAD")

            # 1. Workflow-only change without VERSION bump -> allowed
            (root / ".github/workflows/ci.yml").write_text("name: CI v2\n", encoding="utf-8")
            git("add", ".")
            git("commit", "-q", "-m", "ci tweak")
            ci_only = git("rev-parse", "HEAD")
            ver, changes = check_version_bump.check_ref_update(root, "refs/heads/main", ci_only, base)
            self.assertIsNone(ver)
            self.assertEqual([], changes)

            # 2. App code change without VERSION bump -> flagged
            (root / "app/src/main/App.kt").write_text("val x = 2\n", encoding="utf-8")
            git("add", ".")
            git("commit", "-q", "-m", "app change")
            app_no_bump = git("rev-parse", "HEAD")
            ver, changes = check_version_bump.check_ref_update(root, "refs/heads/main", app_no_bump, base)
            self.assertEqual("0.6.2", ver)
            self.assertEqual(["app/src/main/App.kt"], changes)

            # 3. App code change WITH VERSION bump -> allowed
            (root / "VERSION").write_text("0.6.3\n", encoding="utf-8")
            git("add", ".")
            git("commit", "-q", "-m", "bump version")
            app_with_bump = git("rev-parse", "HEAD")
            ver, changes = check_version_bump.check_ref_update(root, "refs/heads/main", app_with_bump, base)
            self.assertIsNone(ver)
            self.assertEqual([], changes)


if __name__ == "__main__":
    unittest.main()
