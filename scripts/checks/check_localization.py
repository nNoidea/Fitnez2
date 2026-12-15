"""Check localization parity across all *Strings.kt files and forbid hardcoded UI strings."""

from __future__ import annotations

import re

from common import RepoContext, strip_kotlin_comments

INHERITED_LOCALIZATION_MEMBERS = {
    "appLocale",
    "languageName",
    "formatDateShort",
    "formatDayName",
    "labelGraphOneRm",
}

# Existing user-facing keys not yet translated in all 19 languages.
# Do NOT add new entries here; translate new keys in every *Strings.kt file.
LEGACY_UNTRANSLATED_KEYS = {
    "errorRecordNotFoundById",
    "labelClearingDatabase",
    "labelExportingData",
    "labelNightMode",
    "labelNightModeDescription",
    "labelNightModeHour",
}

HARDCODED_UI_STRING_RE = re.compile(
    r"(?:Text\s*\(\s*(?:text\s*=\s*)?"
    r"|showSnackbar\s*\(\s*(?:message\s*=\s*)?"
    r"|contentDescription\s*=\s*"
    r")\"([^\"]+)\"",
    re.S,
)

VERIFIER_REQUIRE_STRING_RE = re.compile(r"\brequire\s*\([^)]*\)\s*\{\s*\"([^\"]+)\"", re.S)

KOTLIN_INTERPOLATION_RE = re.compile(r"\$\{[^}]+\}|\$[A-Za-z_]\w*")


def has_hardcoded_words(literal: str) -> bool:
    """Return True if a Kotlin string literal contains hardcoded words outside $interpolations."""
    stripped = KOTLIN_INTERPOLATION_RE.sub("", literal)
    return bool(re.search(r"[A-Za-z]{2,}", stripped))


def strip_comments_and_previews_preserving_lines(source: str) -> str:
    """Remove Kotlin comments and @Preview function bodies while keeping original line numbers."""
    # Replace block comments with equal number of newlines
    no_block = re.sub(
        r"/\*.*?\*/",
        lambda m: "\n" * m.group(0).count("\n"),
        source,
        flags=re.S,
    )
    lines = [line.split("//", 1)[0] for line in no_block.splitlines()]

    out_lines: list[str] = []
    in_preview = False
    brace_depth = 0
    seen_open_brace = False
    for line in lines:
        if re.search(r"@Preview\b", line):
            in_preview = True
            brace_depth = 0
            seen_open_brace = False
        if in_preview:
            if "{" in line:
                seen_open_brace = True
            brace_depth += line.count("{") - line.count("}")
            out_lines.append("")
            if seen_open_brace and brace_depth <= 0:
                in_preview = False
        else:
            out_lines.append(line)

    return "\n".join(out_lines)


def run(ctx: RepoContext) -> list[str]:
    violations: list[str] = []
    loc_dir = ctx.root / "app/src/main/java/com/nnoidea/fitnez2/core/localization"
    en_file = loc_dir / "EnStrings.kt"
    if not en_file.is_file():
        return ["[localization] EnStrings.kt not found"]

    en_code = strip_kotlin_comments(en_file.read_text(encoding="utf-8"))
    en_members = set(re.findall(r"^\s*open\s+(?:val|fun)\s+(\w+)", en_code, re.M))

    required_members = {
        m
        for m in en_members
        if m not in INHERITED_LOCALIZATION_MEMBERS
        and m not in LEGACY_UNTRANSLATED_KEYS
        and not m.startswith("dev")
    }

    for lang_file in sorted(loc_dir.glob("*Strings.kt")):
        if lang_file.name in ("EnStrings.kt", "AppStrings.kt"):
            continue
        raw_text = lang_file.read_text(encoding="utf-8")
        code = strip_kotlin_comments(raw_text)
        overrides = set(re.findall(r"^\s*override\s+(?:val|fun)\s+(\w+)", code, re.M))
        missing = sorted(required_members - overrides)
        if missing:
            violations.append(
                f"[localization] {lang_file.name} missing {len(missing)} override(s): {', '.join(missing[:8])}"
                + (" ..." if len(missing) > 8 else "")
            )

        for lineno, line in enumerate(raw_text.splitlines(), 1):
            if re.search(r"^\s*override\s+val\s+\w+(?:\s*:\s*String)?\s*=\s*\"\"\s*$", line):
                violations.append(f"[localization] {lang_file.name}:{lineno}: blank translation override")

    # Hardcoded UI strings in ui/ (excluding ui/screens/developer/ and @Preview blocks)
    ui_dir = ctx.root / "app/src/main/java/com/nnoidea/fitnez2/ui"
    if ui_dir.is_dir():
        for kt_file in sorted(ui_dir.rglob("*.kt")):
            rel = kt_file.relative_to(ctx.root).as_posix()
            if "/ui/screens/developer/" in rel:
                continue
            cleaned = strip_comments_and_previews_preserving_lines(kt_file.read_text(encoding="utf-8"))
            for m in HARDCODED_UI_STRING_RE.finditer(cleaned):
                val = m.group(1)
                if has_hardcoded_words(val):
                    lineno = cleaned.count("\n", 0, m.start()) + 1
                    violations.append(
                        f"[localization] {rel}:{lineno}: hardcoded UI string '{val}' — use globalLocalization"
                    )

    # Hardcoded error messages in verification/
    ver_dir = ctx.root / "app/src/main/java/com/nnoidea/fitnez2/verification"
    if ver_dir.is_dir():
        for kt_file in sorted(ver_dir.rglob("*.kt")):
            rel = kt_file.relative_to(ctx.root).as_posix()
            cleaned = strip_comments_and_previews_preserving_lines(kt_file.read_text(encoding="utf-8"))
            for m in VERIFIER_REQUIRE_STRING_RE.finditer(cleaned):
                val = m.group(1)
                if has_hardcoded_words(val):
                    lineno = cleaned.count("\n", 0, m.start()) + 1
                    violations.append(
                        f"[localization] {rel}:{lineno}: hardcoded verifier message '{val}' — use globalLocalization"
                    )

    return violations
