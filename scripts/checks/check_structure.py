"""Check canonical screen, state, and logic structure under ui/screens/."""

from __future__ import annotations

import re

from common import RepoContext, strip_kotlin_comments

# Existing screens that predate the strict Screen -> State service boundary.
# Do NOT add new entries here; route service access through <Feature>State.kt.
LEGACY_SERVICE_IN_SCREEN_ALLOWLIST = {
    "app/src/main/java/com/nnoidea/fitnez2/ui/screens/developer/DeveloperOptionsScreen.kt",
    "app/src/main/java/com/nnoidea/fitnez2/ui/screens/monthly/MonthlyScreen.kt",
}


def run(ctx: RepoContext) -> list[str]:
    violations: list[str] = []
    screens_dir = ctx.root / "app/src/main/java/com/nnoidea/fitnez2/ui/screens"
    for kt_file in sorted(screens_dir.rglob("*.kt")):
        rel = kt_file.relative_to(ctx.root).as_posix()
        code = strip_kotlin_comments(kt_file.read_text(encoding="utf-8"))

        if kt_file.name.endswith("Screen.kt"):
            if (
                rel not in LEGACY_SERVICE_IN_SCREEN_ALLOWLIST
                and re.search(r"\bLocal\w+Service\.current\b", code)
            ):
                violations.append(
                    f"[structure] {rel}: Screen must not access Local*Service directly; move to <Feature>State.kt"
                )

        if kt_file.name.endswith("State.kt") and not kt_file.name.startswith("Remember"):
            if "@Stable" not in code:
                violations.append(
                    f"[structure] {rel}: State holder must be annotated with @Stable"
                )

        if kt_file.name.endswith("Logic.kt"):
            if re.search(r"^import\s+android\.", code, re.M):
                violations.append(
                    f"[structure] {rel}: Logic file must not import android.* (keep pure Kotlin)"
                )
            if re.search(r"^import\s+androidx\.compose\.runtime\.", code, re.M) or "@Composable" in code:
                violations.append(
                    f"[structure] {rel}: Logic file must not use @Composable or Compose runtime"
                )

    return violations
