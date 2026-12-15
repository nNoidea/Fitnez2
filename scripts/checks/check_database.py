"""Check Room exported schema files and Migration completeness."""

from __future__ import annotations

import re

from common import RepoContext, strip_kotlin_comments

# Room schema tracking started at version 4.
MIN_EXPORTED_SCHEMA_VERSION = 4


def run(ctx: RepoContext) -> list[str]:
    violations: list[str] = []
    db_file = ctx.root / "app/src/main/java/com/nnoidea/fitnez2/data/AppDatabase.kt"
    if not db_file.is_file():
        return ["[database] AppDatabase.kt not found"]

    db_code = strip_kotlin_comments(db_file.read_text(encoding="utf-8"))
    m = re.search(r"\bversion\s*=\s*(\d+)", db_code)
    if not m:
        return ["[database] Could not parse Room version from AppDatabase.kt"]

    current_version = int(m.group(1))
    schema_dir = ctx.root / "app/schemas/com.nnoidea.fitnez2.data.AppDatabase"

    for v in range(MIN_EXPORTED_SCHEMA_VERSION, current_version + 1):
        schema_file = schema_dir / f"{v}.json"
        if not schema_file.is_file():
            violations.append(
                f"[database] Missing exported Room schema: {schema_file.relative_to(ctx.root).as_posix()}"
            )

    if current_version > MIN_EXPORTED_SCHEMA_VERSION:
        data_dir = ctx.root / "app/src/main/java/com/nnoidea/fitnez2/data"
        all_data_code = "\n".join(
            strip_kotlin_comments(f.read_text(encoding="utf-8"))
            for f in data_dir.rglob("*.kt")
        )
        for v in range(MIN_EXPORTED_SCHEMA_VERSION + 1, current_version + 1):
            mig_re = re.compile(rf"\bMigration\s*\(\s*{v - 1}\s*,\s*{v}\s*\)")
            if not mig_re.search(all_data_code):
                violations.append(
                    f"[database] Missing Room Migration({v - 1}, {v}) in data/ for schema version {current_version}"
                )

    return violations
