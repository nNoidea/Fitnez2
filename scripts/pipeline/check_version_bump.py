#!/usr/bin/env python3
"""
Git pre-push pipeline guard: warns and blocks push when app code changes
without a VERSION bump.

Only flags files that actually ship in the APK (app/src/main/, app/build.gradle.kts,
app/proguard-rules.pro, gradle/libs.versions.toml). Pure workflow, script, doc,
config, or unit-test changes are ignored.

Bypass for intentional non-release pushes:
    SKIP_VERSION_CHECK=1 git push
"""

from __future__ import annotations

import os
import subprocess
import sys
from pathlib import Path

from sync_version import get_repo_root

ZERO_OID = "0" * 40

APP_CODE_PREFIXES = (
    "app/src/main/",
)

APP_CODE_EXACT_PATHS = {
    "app/build.gradle.kts",
    "app/proguard-rules.pro",
    "gradle/libs.versions.toml",
}

USE_COLOR = (
    os.environ.get("NO_COLOR") is None
    and (os.environ.get("FORCE_COLOR") == "1" or sys.stderr.isatty())
)
YELLOW = "\033[1;33m" if USE_COLOR else ""
DIM = "\033[2m" if USE_COLOR else ""
RESET = "\033[0m" if USE_COLOR else ""


def is_app_code_path(rel_path: str) -> bool:
    if rel_path in APP_CODE_EXACT_PATHS:
        return True
    return any(rel_path.startswith(prefix) for prefix in APP_CODE_PREFIXES)


def git_show_file(repo_root: Path, oid: str, rel_path: str) -> str | None:
    result = subprocess.run(
        ["git", "show", f"{oid}:{rel_path}"],
        cwd=repo_root,
        capture_output=True,
        text=True,
        check=False,
    )
    return result.stdout if result.returncode == 0 else None


def git_changed_files(repo_root: Path, old_oid: str, new_oid: str) -> list[str]:
    result = subprocess.run(
        ["git", "diff", "--name-only", f"{old_oid}..{new_oid}"],
        cwd=repo_root,
        capture_output=True,
        text=True,
        check=False,
    )
    if result.returncode != 0:
        return []
    return [line.strip() for line in result.stdout.splitlines() if line.strip()]


def check_ref_update(
    repo_root: Path,
    local_ref: str,
    local_oid: str,
    remote_oid: str,
) -> tuple[str | None, list[str]]:
    """Return (current_version, changed_app_files) if app code changed without a VERSION bump."""
    if local_oid == ZERO_OID or remote_oid == ZERO_OID:
        return None, []
    if not local_ref.startswith("refs/heads/"):
        return None, []

    old_version = (git_show_file(repo_root, remote_oid, "VERSION") or "").strip()
    new_version = (git_show_file(repo_root, local_oid, "VERSION") or "").strip()

    if old_version != new_version:
        return None, []

    changed = git_changed_files(repo_root, remote_oid, local_oid)
    app_changes = [f for f in changed if is_app_code_path(f)]
    if not app_changes:
        return None, []

    return new_version or "unknown", app_changes


def format_warning(version: str, app_changes: list[str]) -> str:
    shown = app_changes[:8]
    lines = [
        f"{YELLOW}[pre-push] Watch out: app code changed without updating VERSION (still {version}):{RESET}"
    ]
    for path in shown:
        lines.append(f"  - {path}")
    if len(app_changes) > len(shown):
        lines.append(f"  {DIM}... and {len(app_changes) - len(shown)} more file(s){RESET}")
    lines.append("")
    lines.append("Bump with `make version v=<new>` (and add its changelog), or push anyway with:")
    lines.append("  SKIP_VERSION_CHECK=1 git push")
    return "\n".join(lines)


def main() -> int:
    if os.environ.get("SKIP_VERSION_CHECK") == "1":
        return 0

    repo_root = get_repo_root()
    had_warning = False

    for line in sys.stdin:
        parts = line.strip().split()
        if len(parts) != 4:
            continue
        local_ref, local_oid, _remote_ref, remote_oid = parts
        version, app_changes = check_ref_update(repo_root, local_ref, local_oid, remote_oid)
        if version is not None and app_changes:
            had_warning = True
            print(format_warning(version, app_changes), file=sys.stderr)

    return 1 if had_warning else 0


if __name__ == "__main__":
    sys.exit(main())
