#!/usr/bin/env python3
"""Git pre-push guard: requires a non-empty Fastlane changelog when VERSION changes."""

import re
import subprocess
import sys
from pathlib import Path

from sync_version import compute_version_code, get_repo_root

ZERO_OID = "0" * 40
MIN_NON_WHITESPACE_CHARS = 6
CHANGELOG_DIR = "fastlane/metadata/android/en-US/changelogs"


def git_show_file(repo_root: Path, oid: str, rel_path: str) -> str | None:
    result = subprocess.run(
        ["git", "show", f"{oid}:{rel_path}"],
        cwd=repo_root,
        capture_output=True,
        text=True,
        check=False,
    )
    return result.stdout if result.returncode == 0 else None


def check_ref_update(
    repo_root: Path,
    local_ref: str,
    local_oid: str,
    remote_oid: str,
) -> list[str]:
    if local_oid == ZERO_OID or not local_ref.startswith("refs/heads/"):
        return []

    new_version_raw = git_show_file(repo_root, local_oid, "VERSION")
    if not new_version_raw:
        return []
    new_version = new_version_raw.strip()

    old_version = None
    if remote_oid != ZERO_OID:
        old_raw = git_show_file(repo_root, remote_oid, "VERSION")
        old_version = old_raw.strip() if old_raw else None

    if old_version == new_version:
        return []

    # For brand-new branches, skip if a tag already exists for this version.
    if remote_oid == ZERO_OID:
        tag_check = subprocess.run(
            ["git", "rev-parse", f"refs/tags/{new_version}"],
            cwd=repo_root,
            capture_output=True,
            check=False,
        )
        if tag_check.returncode == 0:
            return []

    try:
        version_code = compute_version_code(new_version)
    except ValueError as err:
        return [f"[pre-push] Invalid VERSION '{new_version}': {err}"]

    changelog_rel = f"{CHANGELOG_DIR}/{version_code}.txt"
    changelog_content = git_show_file(repo_root, local_oid, changelog_rel)

    if changelog_content is None:
        hint = (
            " (file exists on disk — did you forget to commit it?)"
            if (repo_root / changelog_rel).exists()
            else ""
        )
        return [
            f"[pre-push] VERSION changed ({old_version or 'new'} -> {new_version}), "
            f"but committed changelog '{changelog_rel}' is missing{hint}."
        ]

    non_ws_len = len(re.sub(r"\s+", "", changelog_content))
    if non_ws_len < MIN_NON_WHITESPACE_CHARS:
        return [
            f"[pre-push] VERSION changed ({old_version or 'new'} -> {new_version}), "
            f"but '{changelog_rel}' has only {non_ws_len} non-whitespace character(s) "
            f"(minimum {MIN_NON_WHITESPACE_CHARS})."
        ]

    return []


def main() -> int:
    repo_root = get_repo_root()
    errors: list[str] = []

    for line in sys.stdin:
        parts = line.strip().split()
        if len(parts) != 4:
            continue
        local_ref, local_oid, _remote_ref, remote_oid = parts
        errors.extend(check_ref_update(repo_root, local_ref, local_oid, remote_oid))

    if errors:
        for err in errors:
            print(err, file=sys.stderr)
        print(
            "[pre-push] Push aborted. Add/commit the changelog (or pass --no-verify to bypass).",
            file=sys.stderr,
        )
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
