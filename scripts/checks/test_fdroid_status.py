"""Regression tests for scripts/pipeline/fdroid_status.py build-cycle detection.

A running F-Droid build cycle only builds entries present in the fdroiddata snapshot it
checked out (running.json -> fdroiddata.commitId). The status must not claim a version is
being built just because *some* cycle is running.
"""

from __future__ import annotations

import http.client
import sys
import unittest
import urllib.error
from pathlib import Path
from typing import Any
from unittest import mock

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
PIPELINE_DIR = REPO_ROOT / "scripts" / "pipeline"
if str(PIPELINE_DIR) not in sys.path:
    sys.path.insert(0, str(PIPELINE_DIR))

import fdroid_status as fs  # noqa: E402

RUN_COMMIT = "3330575a21949e795f687cd691a60a122519d1ff"


def yaml_with(*codes: int) -> str:
    builds = "".join(
        f"  - versionName: 0.{c // 100}.{c % 100}\n    versionCode: {c}\n    commit: v0.{c // 100}.{c % 100}\n"
        for c in codes
    )
    top = max(codes)
    return (
        "Categories:\n  - Sports & Health\n"
        f"Builds:\n{builds}"
        f"CurrentVersion: 0.{top // 100}.{top % 100}\nCurrentVersionCode: {top}\n"
    )


def running_feed(active: bool = True, commit: str | None = RUN_COMMIT, done: list[Any] | None = None) -> dict[str, Any]:
    feed: dict[str, Any] = {
        "subcommand": "build",
        "startTimestamp": 1797503795000,
        "successfulBuildIds": done or [],
        "failedBuilds": [],
    }
    if commit is not None:
        feed["fdroiddata"] = {"commitId": commit}
    if not active:
        feed["endTimestamp"] = 1797600000000
    return feed


def snapshot_fetcher(codes: tuple[int, ...] | None):
    def fetch(_commit: str) -> fs.MetadataInfo:
        if codes is None:
            return fs.MetadataInfo(error="HTTP 500")
        return fs.parse_fdroid_yaml(yaml_with(*codes))

    return fetch


class ClassifyRunInclusionTest(unittest.TestCase):
    def test_in_current_run_only_when_snapshot_contains_version(self) -> None:
        self.assertEqual(
            fs.RUN_IN_CURRENT,
            fs.classify_run_inclusion(running_feed(), 603, snapshot_fetcher((600, 603))),
        )

    def test_running_cycle_with_older_snapshot_means_next_run(self) -> None:
        self.assertEqual(
            fs.RUN_NEXT,
            fs.classify_run_inclusion(running_feed(), 603, snapshot_fetcher((500, 600))),
        )

    def test_idle_buildserver_means_next_run_without_fetching(self) -> None:
        def boom(_commit: str) -> fs.MetadataInfo:
            raise AssertionError("must not fetch snapshot when no cycle is running")

        self.assertEqual(fs.RUN_NEXT, fs.classify_run_inclusion(running_feed(active=False), 603, boom))
        self.assertEqual(fs.RUN_NEXT, fs.classify_run_inclusion({}, 603, boom))

    def test_missing_commit_or_fetch_error_is_unknown(self) -> None:
        self.assertEqual(
            fs.RUN_UNKNOWN,
            fs.classify_run_inclusion(running_feed(commit=None), 603, snapshot_fetcher((603,))),
        )
        self.assertEqual(
            fs.RUN_UNKNOWN,
            fs.classify_run_inclusion(running_feed(commit="not-a-sha"), 603, snapshot_fetcher((603,))),
        )
        self.assertEqual(fs.RUN_UNKNOWN, fs.classify_run_inclusion(running_feed(), 603, snapshot_fetcher(None)))

    def test_snapshot_is_fetched_at_running_commit(self) -> None:
        seen: list[str] = []

        def fetch(commit: str) -> fs.MetadataInfo:
            seen.append(commit)
            return fs.parse_fdroid_yaml(yaml_with(603))

        fs.classify_run_inclusion(running_feed(), 603, fetch)
        self.assertEqual([RUN_COMMIT], seen)
        self.assertIn(f"/-/raw/{RUN_COMMIT}/metadata/", fs.fdroiddata_raw_url(RUN_COMMIT))


class CollectStatusBuildPhaseTest(unittest.TestCase):
    """End-to-end: master YAML has v0.6.3, store is at v0.6.0, a build cycle is running."""

    def collect(self, snapshot_codes: tuple[int, ...], feed: dict[str, Any]) -> dict[str, Any]:
        master_yaml = yaml_with(500, 600, 603)

        def fake_text(url: str, **_kw: Any) -> str:
            if "/-/raw/master/" in url:
                return master_yaml
            if f"/-/raw/{RUN_COMMIT}/" in url:
                return yaml_with(*snapshot_codes)
            raise AssertionError(f"unexpected fetch_text {url}")

        def fake_json(url: str, **_kw: Any) -> Any:
            if url == fs.FDROID_PKG_API_URL:
                return {"packages": [{"versionCode": 600, "versionName": "0.6.0"}], "suggestedVersionCode": 600}
            if url == fs.FDROID_RUNNING_URL:
                return feed
            return {}

        release = fs.ReleaseInfo("0.6.3", 603, "https://example.invalid/r", "2026-12-16T00:00:00Z")
        with (
            mock.patch.object(fs, "fetch_github_releases", return_value=([release], None)),
            mock.patch.object(fs, "fetch_text", side_effect=fake_text),
            mock.patch.object(fs, "fetch_json", side_effect=fake_json),
            mock.patch.object(fs, "url_exists", return_value=False),
        ):
            return fs.collect_status()

    def test_running_cycle_with_older_snapshot_reports_queued_not_building(self) -> None:
        report = self.collect((500, 600), running_feed())
        self.assertEqual("queued", report["state"])
        self.assertEqual("Queued", report["phases"][1]["label"])
        self.assertEqual(fs.RUN_NEXT, report["buildserver"]["targetRunInclusion"])
        self.assertIn("next cycle", report["summary"])
        self.assertNotIn("In current run", fs.render_status_markdown(report))

    def test_running_cycle_whose_snapshot_has_version_reports_in_current_run(self) -> None:
        report = self.collect((500, 600, 603), running_feed())
        self.assertEqual("building", report["state"])
        self.assertEqual("In current run", report["phases"][1]["label"])
        self.assertEqual(RUN_COMMIT, report["buildserver"]["runningFdroiddataCommit"])
        self.assertIn("In current run", fs.render_status_markdown(report))

    def test_idle_buildserver_reports_queued(self) -> None:
        report = self.collect((500, 600, 603), running_feed(active=False))
        self.assertEqual("queued", report["state"])
        self.assertEqual("Queued", report["phases"][1]["label"])

    def test_success_in_running_cycle_reports_built(self) -> None:
        feed = running_feed(done=[[fs.PACKAGE_ID, 603]])
        report = self.collect((500, 600, 603), feed)
        self.assertEqual("built_waiting_publish", report["state"])
        self.assertEqual("Built", report["phases"][1]["label"])


class UrlExistsTest(unittest.TestCase):
    def test_default_timeout_is_60_seconds(self) -> None:
        resp = mock.MagicMock()
        resp.status = 200
        resp.__enter__.return_value = resp
        with mock.patch("urllib.request.urlopen", return_value=resp) as urlopen:
            self.assertTrue(fs.url_exists("https://f-droid.org/repo/example.log.gz"))
        self.assertEqual(60, urlopen.call_args.kwargs["timeout"])

    def test_transient_network_errors_return_false(self) -> None:
        errors = [
            TimeoutError("The read operation timed out"),
            urllib.error.URLError("temporary failure in name resolution"),
            http.client.RemoteDisconnected("Remote end closed connection without response"),
            OSError("connection reset by peer"),
        ]
        for exc in errors:
            with self.subTest(exc=type(exc).__name__):
                with mock.patch("urllib.request.urlopen", side_effect=exc):
                    self.assertFalse(fs.url_exists("https://f-droid.org/repo/example.log.gz"))


class ReadmeBuildLinkTest(unittest.TestCase):
    def test_build_pill_links_to_running_cycle_not_last_finished_cycle(self) -> None:
        readme = (REPO_ROOT / "README.md").read_text(encoding="utf-8")
        self.assertIn(f'<a href="{fs.FDROID_MONITOR_RUNNING_URL}">', readme)
        self.assertNotIn("monitor.f-droid.org/builds/build\"", readme)


if __name__ == "__main__":
    unittest.main()
