#!/usr/bin/env python3
"""Check Fitnez2's release status across GitHub, fdroiddata, F-Droid buildserver, and F-Droid store.

Generates self-contained status artifacts (badge.svg, STATUS.md, status.json)
suitable for publishing to an orphan `fdroid-status` branch.
Stdlib-only: no external Python dependencies required.
"""

from __future__ import annotations

import argparse
import datetime as dt
import html
import http.client
import json
import math
import os
import re
import sys
import urllib.error
import urllib.request
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Callable

REPO = "nNoidea/Fitnez2"
PACKAGE_ID = "com.nnoidea.fitnez2"
USER_AGENT = "Fitnez2-fdroid-status-checker"

GITHUB_RELEASES_URL = f"https://api.github.com/repos/{REPO}/releases?per_page=10"
FDROIDDATA_RAW_URL_TEMPLATE = (
    "https://gitlab.com/fdroid/fdroiddata/-/raw/{ref}/metadata/" + PACKAGE_ID + ".yml"
)
FDROIDDATA_WEB_URL = (
    f"https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadata/{PACKAGE_ID}.yml"
)
FDROID_PKG_API_URL = f"https://f-droid.org/api/v1/packages/{PACKAGE_ID}"
FDROID_STORE_URL = f"https://f-droid.org/en/packages/{PACKAGE_ID}/"
FDROID_RUNNING_URL = "https://f-droid.org/repo/status/running.json"
FDROID_BUILD_URL = "https://f-droid.org/repo/status/build.json"
FDROID_UPDATE_URL = "https://f-droid.org/repo/status/update.json"
FDROID_PUBLISH_URL = "https://f-droid.org/repo/status/publish.json"
FDROID_MONITOR_URL = "https://monitor.f-droid.org/"
FDROID_MONITOR_RUNNING_URL = "https://monitor.f-droid.org/builds/running"

# Whether the target version is part of the in-progress `fdroid build --all` cycle.
# A cycle builds every not-yet-built entry of the fdroiddata snapshot it checked out
# (running.json -> fdroiddata.commitId); anything merged after that commit waits for the next cycle.
RUN_IN_CURRENT = "in_current_run"
RUN_NEXT = "next_run"
RUN_UNKNOWN = "unknown"


@dataclass
class BuildEntry:
    version_name: str
    version_code: int
    commit: str = ""


@dataclass
class MetadataInfo:
    current_version: str | None = None
    current_version_code: int | None = None
    categories: list[str] = field(default_factory=list)
    builds: list[BuildEntry] = field(default_factory=list)
    error: str | None = None


@dataclass
class ReleaseInfo:
    version_name: str
    version_code: int | None
    html_url: str
    published_at: str


def compute_version_code(version_name: str) -> int | None:
    """Compute Fitnez2's semver versionCode (matches scripts/pipeline/sync_version.py)."""
    cleaned = version_name.strip().lstrip("v")
    parts = cleaned.split(".")
    if len(parts) != 3 or not all(p.isdigit() for p in parts):
        return None
    major, minor, patch = (int(p) for p in parts)
    return major * 100_000 + minor * 100 + patch


def fetch_text(url: str, headers: dict[str, str] | None = None, timeout: int = 20) -> str:
    req_headers = {"User-Agent": USER_AGENT}
    if headers:
        req_headers.update(headers)
    req = urllib.request.Request(url, headers=req_headers)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read().decode("utf-8", errors="replace")


def fetch_json(url: str, headers: dict[str, str] | None = None, timeout: int = 20) -> Any:
    return json.loads(fetch_text(url, headers=headers, timeout=timeout))


def url_exists(url: str, timeout: int = 60) -> bool:
    req = urllib.request.Request(url, method="HEAD", headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return 200 <= resp.status < 400
    except (urllib.error.URLError, TimeoutError, OSError, http.client.HTTPException):
        return False


def fetch_github_releases() -> tuple[list[ReleaseInfo], str | None]:
    headers: dict[str, str] = {"Accept": "application/vnd.github+json"}
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if token:
        headers["Authorization"] = f"Bearer {token}"
    try:
        data = fetch_json(GITHUB_RELEASES_URL, headers=headers)
    except Exception as exc:  # noqa: BLE001
        return [], str(exc)

    releases: list[ReleaseInfo] = []
    for item in data:
        if item.get("draft") or item.get("prerelease"):
            continue
        tag = str(item.get("tag_name", "")).strip()
        if not tag:
            continue
        releases.append(
            ReleaseInfo(
                version_name=tag.lstrip("v"),
                version_code=compute_version_code(tag),
                html_url=str(item.get("html_url", "")),
                published_at=str(item.get("published_at", "")),
            )
        )
    return releases, None


def parse_fdroid_yaml(yaml_text: str) -> MetadataInfo:
    info = MetadataInfo()

    cv_match = re.search(r"^CurrentVersion:\s*(.+?)\s*$", yaml_text, re.MULTILINE)
    if cv_match:
        info.current_version = cv_match.group(1).strip().strip("'\"")

    cvc_match = re.search(r"^CurrentVersionCode:\s*(\d+)\s*$", yaml_text, re.MULTILINE)
    if cvc_match:
        info.current_version_code = int(cvc_match.group(1))

    in_categories = False
    in_builds = False
    current_build: dict[str, str] = {}

    def flush_build() -> None:
        if "versionName" in current_build and "versionCode" in current_build:
            info.builds.append(
                BuildEntry(
                    version_name=current_build["versionName"],
                    version_code=int(current_build["versionCode"]),
                    commit=current_build.get("commit", ""),
                )
            )

    for raw_line in yaml_text.splitlines():
        line = raw_line.rstrip()
        if not line or line.lstrip().startswith("#"):
            continue

        # Top-level key
        if not line.startswith(" "):
            if in_builds:
                flush_build()
                current_build = {}
            in_categories = line.startswith("Categories:")
            in_builds = line.startswith("Builds:")
            continue

        if in_categories:
            cat_match = re.match(r"^\s+-\s+(.+?)\s*$", line)
            if cat_match:
                info.categories.append(cat_match.group(1).strip().strip("'\""))
        elif in_builds:
            item_start = re.match(r"^\s{2}-\s+(\w+):\s*(.+?)\s*$", line)
            if item_start:
                flush_build()
                current_build = {
                    item_start.group(1): item_start.group(2).strip().strip("'\"")
                }
                continue
            kv_match = re.match(r"^\s{4}(\w+):\s*(.+?)\s*$", line)
            if kv_match:
                current_build[kv_match.group(1)] = kv_match.group(2).strip().strip("'\"")

    if in_builds:
        flush_build()

    return info


def fdroiddata_raw_url(ref: str = "master") -> str:
    return FDROIDDATA_RAW_URL_TEMPLATE.format(ref=ref)


def fetch_fdroid_metadata(ref: str = "master") -> MetadataInfo:
    try:
        return parse_fdroid_yaml(fetch_text(fdroiddata_raw_url(ref)))
    except Exception as exc:  # noqa: BLE001
        return MetadataInfo(error=str(exc))


def is_build_cycle_running(running_feed: dict[str, Any]) -> bool:
    return bool(
        running_feed.get("startTimestamp")
        and not running_feed.get("endTimestamp")
        and running_feed.get("subcommand") == "build"
    )


def running_cycle_commit(running_feed: dict[str, Any]) -> str | None:
    """Return the fdroiddata commit the in-progress build cycle checked out, if any."""
    if not is_build_cycle_running(running_feed):
        return None
    fdroiddata = running_feed.get("fdroiddata")
    commit = fdroiddata.get("commitId") if isinstance(fdroiddata, dict) else None
    if isinstance(commit, str) and re.fullmatch(r"[0-9a-f]{7,40}", commit):
        return commit
    return None


def classify_run_inclusion(
    running_feed: dict[str, Any],
    version_code: int,
    fetch_metadata: Callable[[str], MetadataInfo] = fetch_fdroid_metadata,
) -> str:
    """Decide whether `version_code` is part of the in-progress F-Droid build cycle.

    A running cycle alone is NOT proof: the version must be present in the fdroiddata
    snapshot the cycle checked out. Otherwise it is queued for the next cycle.
    """
    if not is_build_cycle_running(running_feed):
        return RUN_NEXT
    commit = running_cycle_commit(running_feed)
    if commit is None:
        return RUN_UNKNOWN
    snapshot = fetch_metadata(commit)
    if snapshot.error:
        return RUN_UNKNOWN
    if any(b.version_code == version_code for b in snapshot.builds):
        return RUN_IN_CURRENT
    return RUN_NEXT


def extract_pair_codes(entries: Any, package_id: str) -> set[int]:
    """Extract versionCodes from F-Droid status lists of `[package_id, version_code]`."""
    codes: set[int] = set()
    if isinstance(entries, list):
        for entry in entries:
            if (
                isinstance(entry, list)
                and len(entry) >= 2
                and entry[0] == package_id
                and str(entry[1]).isdigit()
            ):
                codes.add(int(entry[1]))
    elif isinstance(entries, dict):
        pkg_val = entries.get(package_id)
        if isinstance(pkg_val, list):
            for code in pkg_val:
                if str(code).isdigit():
                    codes.add(int(code))
    return codes


def format_ms_timestamp(ms: Any) -> str:
    if not isinstance(ms, (int, float)) or ms <= 0:
        return "—"
    stamp = dt.datetime.fromtimestamp(ms / 1000, tz=dt.timezone.utc)
    return stamp.strftime("%Y-%m-%d %H:%M UTC")


def format_iso_date(iso_str: str) -> str:
    if not iso_str:
        return "—"
    try:
        parsed = dt.datetime.fromisoformat(iso_str.replace("Z", "+00:00"))
        return parsed.astimezone(dt.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    except ValueError:
        return iso_str


def build_log_gz_url(version_code: int) -> str:
    return f"https://f-droid.org/repo/{PACKAGE_ID}_{version_code}.log.gz"


def monitor_log_url(version_code: int) -> str:
    return f"https://monitor.f-droid.org/builds/log/{PACKAGE_ID}/{version_code}"


def _polar_shape_path(
    radius: float,
    amplitude: float,
    lobes: int,
    segments: int = 48,
) -> str:
    """Return a smooth closed SVG cubic-Bézier path for r(θ) = radius + amplitude * cos(lobes * θ).

    Every shape uses the same `segments` count so SVG SMIL `<animate attributeName="d">`
    morphs smoothly between Material 3 Expressive LoadingIndicator shapes.
    """
    step = 2.0 * math.pi / segments

    def pt_and_deriv(theta: float) -> tuple[float, float, float, float]:
        r = radius + amplitude * math.cos(lobes * theta)
        dr = -lobes * amplitude * math.sin(lobes * theta)
        cos_t = math.cos(theta)
        sin_t = math.sin(theta)
        x = r * cos_t
        y = r * sin_t
        dx = dr * cos_t - r * sin_t
        dy = dr * sin_t + r * cos_t
        return x, y, dx, dy

    start_theta = -math.pi / 2.0
    x0, y0, dx0, dy0 = pt_and_deriv(start_theta)
    parts = [f"M{x0:.2f} {y0:.2f}"]
    px, py, pdx, pdy = x0, y0, dx0, dy0
    for i in range(1, segments + 1):
        theta = start_theta + i * step
        nx, ny, ndx, ndy = pt_and_deriv(theta)
        c1x = px + (step / 3.0) * pdx
        c1y = py + (step / 3.0) * pdy
        c2x = nx - (step / 3.0) * ndx
        c2y = ny - (step / 3.0) * ndy
        parts.append(f"C{c1x:.2f} {c1y:.2f} {c2x:.2f} {c2y:.2f} {nx:.2f} {ny:.2f}")
        px, py, pdx, pdy = nx, ny, ndx, ndy
    parts.append("Z")
    return "".join(parts)


# Material 3 Expressive LoadingIndicator morph sequence:
# 12-lobe soft cookie -> rounded pentagon -> oval -> 8-point star -> 4-lobe quatrefoil -> 12-point starburst
_M3_MORPH_SHAPES = [
    _polar_shape_path(9.4, 0.55, 12),
    _polar_shape_path(8.9, 1.15, 5),
    _polar_shape_path(8.9, 1.85, 2),
    _polar_shape_path(9.1, 1.25, 8),
    _polar_shape_path(8.6, 1.85, 4),
    _polar_shape_path(8.7, 1.65, 12),
]
M3_LOADING_INITIAL_PATH = _M3_MORPH_SHAPES[0]
M3_LOADING_MORPH_VALUES = ";".join(_M3_MORPH_SHAPES + [_M3_MORPH_SHAPES[0]])
M3_LOADING_KEY_TIMES = ";".join(
    f"{i / len(_M3_MORPH_SHAPES):.4f}".rstrip("0").rstrip(".") or "0"
    for i in range(len(_M3_MORPH_SHAPES) + 1)
)
M3_LOADING_KEY_SPLINES = ";".join(["0.4 0 0.2 1"] * len(_M3_MORPH_SHAPES))


PHASE_PALETTE = {
    "done": {
        "bg": "#183b22",
        "badge_bg": "#81c784",
        "badge_fg": "#08210f",
        "title": "#a5d6a7",
        "value": "#e8f5e9",
    },
    "active": {
        "bg": "#452b00",
        "badge_bg": "#ffb74d",
        "badge_fg": "#2c1900",
        "title": "#ffcc80",
        "value": "#fff3e0",
    },
    "failed": {
        "bg": "#5c191e",
        "badge_bg": "#ffb4ab",
        "badge_fg": "#690005",
        "title": "#ffb4ab",
        "value": "#ffdad6",
    },
    "pending": {
        "bg": "#2b292d",  # --surface-container-high
        "badge_bg": "#49454e",  # --surface-variant
        "badge_fg": "#cac4cf",
        "title": "#948f99",  # --outline
        "value": "#cac4cf",  # --on-surface-variant
    },
}


def _phase_pill_inner(ph: dict[str, Any], idx: int, px: float, py: float, pill_w: float, pill_h: float) -> str:
    st_key = ph["status"]
    col = PHASE_PALETTE.get(st_key, PHASE_PALETTE["pending"])
    p_label = html.escape(ph["label"])
    p_val = html.escape(ph["display"])
    pill_r = pill_h / 2.0

    dot_cx = px + 22.0
    dot_cy = py + pill_h / 2.0

    if st_key == "done":
        icon_markup = (
            f'<circle cx="{dot_cx:.1f}" cy="{dot_cy:.1f}" r="11" fill="{col["badge_bg"]}"/>'
            f'<path d="M {dot_cx - 4.4:.1f} {dot_cy + 0.3:.1f} l 2.9 3.0 l 5.8 -6.2" '
            f'fill="none" stroke="{col["badge_fg"]}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>'
        )
    elif st_key == "failed":
        icon_markup = (
            f'<circle cx="{dot_cx:.1f}" cy="{dot_cy:.1f}" r="11" fill="{col["badge_bg"]}"/>'
            f'<path d="M {dot_cx - 3.6:.1f} {dot_cy - 3.6:.1f} l 7.2 7.2 M {dot_cx + 3.6:.1f} {dot_cy - 3.6:.1f} l -7.2 7.2" '
            f'fill="none" stroke="{col["badge_fg"]}" stroke-width="2.1" stroke-linecap="round"/>'
        )
    elif st_key == "active":
        icon_markup = (
            f'<g transform="translate({dot_cx:.1f}, {dot_cy:.1f})">'
            f"<g>"
            f'<animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="4.3s" repeatCount="indefinite"/>'
            f'<path d="{M3_LOADING_INITIAL_PATH}" fill="{col["badge_bg"]}">'
            f'<animate attributeName="d" values="{M3_LOADING_MORPH_VALUES}" keyTimes="{M3_LOADING_KEY_TIMES}" '
            f'calcMode="spline" keySplines="{M3_LOADING_KEY_SPLINES}" dur="4.3s" repeatCount="indefinite"/>'
            f"</path>"
            f"</g>"
            f"</g>"
        )
    else:
        icon_markup = (
            f'<circle cx="{dot_cx:.1f}" cy="{dot_cy:.1f}" r="10" fill="{col["badge_bg"]}"/>'
            f'<text x="{dot_cx:.1f}" y="{dot_cy + 3.8:.1f}" text-anchor="middle" fill="{col["badge_fg"]}" font-size="11" font-weight="600">{idx + 1}</text>'
        )

    return f"""  <g>
    <rect x="{px:.1f}" y="{py:.1f}" width="{pill_w:.1f}" height="{pill_h:.1f}" rx="{pill_r:.1f}" fill="{col['bg']}"/>
    {icon_markup}
    <text x="{px + 41:.1f}" y="{py + 18:.1f}" fill="{col['title']}" font-size="10.5" font-weight="600" letter-spacing="0.4">{p_label}</text>
    <text x="{px + 41:.1f}" y="{py + 35:.1f}" fill="{col['value']}" font-size="14" font-weight="600">{p_val}</text>
  </g>"""


def render_phase_pill_svg(ph: dict[str, Any], idx: int) -> str:
    """Render a standalone clickable M3 Expressive phase pill SVG."""
    w = 160.0
    h = 46.0
    aria = html.escape(f"F-Droid {ph['label']}: {ph['display']} ({ph['status']})")
    inner = _phase_pill_inner(ph, idx, 0.0, 0.0, w, h)
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{int(w)}" height="{int(h)}" viewBox="0 0 {int(w)} {int(h)}" role="img" aria-label="{aria}">
  <title>{aria}</title>
  <style>
    text {{ font-family: 'Roboto', -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif; }}
  </style>
{inner}
</svg>
"""


def render_badge_svg(report: dict[str, Any]) -> str:
    """Render the combined Material 3 Expressive 3-phase card SVG (used in STATUS.md)."""
    w = 520
    h = 102
    pad_x = 22
    track_x0 = float(pad_x)
    track_x1 = float(w - pad_x)
    track_len = track_x1 - track_x0

    phases = report["phases"]
    target_ver = report["github"]["versionName"]
    target_text = f"Target v{target_ver}" if target_ver else "No release"

    gap = 10.0
    pill_w = (track_len - gap * 2) / 3.0
    pill_h = 46.0
    pill_y = 38.0
    pill_svgs = [
        _phase_pill_inner(ph, idx, track_x0 + idx * (pill_w + gap), pill_y, pill_w, pill_h)
        for idx, ph in enumerate(phases)
    ]

    aria = html.escape(
        f"F-Droid release pipeline ({target_text}): "
        + ", ".join(f"{p['label']} {p['display']} ({p['status']})" for p in phases)
    )

    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img" aria-label="{aria}">
  <title>{aria}</title>
  <style>
    text {{
      font-family: 'Roboto', -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif;
    }}
  </style>

  <!-- Material 3 Dark Surface Container (#201f22) -->
  <rect x="0" y="0" width="{w}" height="{h}" rx="24" fill="#201f22"/>

  <text x="{pad_x}" y="24" fill="#e6e1e6" font-size="13" font-weight="500">F-Droid release</text>
  <rect x="{w - pad_x - 86}" y="9" width="86" height="20" rx="10" fill="#2b292d"/>
  <text x="{w - pad_x - 43}" y="22.5" text-anchor="middle" fill="#cac4cf" font-size="10.5" font-weight="500">{html.escape(target_text)}</text>

{chr(10).join(pill_svgs)}
</svg>
"""


def collect_status() -> dict[str, Any]:
    checked_at = dt.datetime.now(tz=dt.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")

    releases, gh_err = fetch_github_releases()
    latest_gh = releases[0] if releases else None

    meta = fetch_fdroid_metadata()

    pkg_data: dict[str, Any] = {}
    pkg_err: str | None = None
    try:
        pkg_data = fetch_json(FDROID_PKG_API_URL)
    except Exception as exc:  # noqa: BLE001
        pkg_err = str(exc)

    status_feeds: dict[str, dict[str, Any]] = {}
    feed_errors: dict[str, str] = {}
    for name, url in [
        ("running", FDROID_RUNNING_URL),
        ("build", FDROID_BUILD_URL),
        ("update", FDROID_UPDATE_URL),
        ("publish", FDROID_PUBLISH_URL),
    ]:
        try:
            status_feeds[name] = fetch_json(url)
        except Exception as exc:  # noqa: BLE001
            status_feeds[name] = {}
            feed_errors[name] = str(exc)

    # Live F-Droid packages
    live_packages: dict[int, str] = {}
    for pkg in pkg_data.get("packages", []):
        code = pkg.get("versionCode")
        name = pkg.get("versionName")
        if isinstance(code, int) and isinstance(name, str):
            live_packages[code] = name
    suggested_code = pkg_data.get("suggestedVersionCode")
    live_code: int | None = max(live_packages) if live_packages else None
    if isinstance(suggested_code, int) and (live_code is None or suggested_code > live_code):
        live_code = suggested_code
    live_ver = live_packages.get(live_code) if live_code is not None else None

    # Buildserver outcomes across running / build / update feeds
    succeeded_codes = extract_pair_codes(
        status_feeds["running"].get("successfulBuildIds"), PACKAGE_ID
    ) | extract_pair_codes(
        status_feeds["build"].get("successfulBuildIds"), PACKAGE_ID
    )
    failed_codes = (
        extract_pair_codes(status_feeds["running"].get("failedBuilds"), PACKAGE_ID)
        | extract_pair_codes(status_feeds["build"].get("failedBuilds"), PACKAGE_ID)
        | extract_pair_codes(status_feeds["update"].get("failedBuilds"), PACKAGE_ID)
    )
    # Only treat a build failure as active if it affects the latest GitHub release
    # (older intermediate versions between live and latest are skipped by F-Droid).
    gh_code = latest_gh.version_code if latest_gh else None
    gh_ver = latest_gh.version_name if latest_gh else None
    active_failed_codes = {
        c
        for c in (failed_codes - succeeded_codes - set(live_packages.keys()))
        if gh_code is None or c >= gh_code
    }

    needs_update = PACKAGE_ID in (status_feeds["update"].get("needsUpdate") or [])
    signed_in_publish = PACKAGE_ID in (status_feeds["publish"].get("signedApks") or {})

    # Collect unified version table (recent up to 6 versions)
    versions_by_code: dict[int, dict[str, Any]] = {}

    def ensure_row(code: int, ver_name: str) -> dict[str, Any]:
        if code not in versions_by_code:
            versions_by_code[code] = {
                "versionCode": code,
                "versionName": ver_name,
                "github": False,
                "githubUrl": "",
                "publishedAt": "",
                "inYaml": False,
                "commit": "",
                "buildStatus": "—",
                "logExists": False,
                "live": False,
            }
        return versions_by_code[code]

    for rel in releases[:6]:
        if rel.version_code is None:
            continue
        row = ensure_row(rel.version_code, rel.version_name)
        row["github"] = True
        row["githubUrl"] = rel.html_url
        row["publishedAt"] = rel.published_at

    for b in meta.builds:
        row = ensure_row(b.version_code, b.version_name)
        row["inYaml"] = True
        row["commit"] = b.commit

    for code, ver_name in live_packages.items():
        row = ensure_row(code, ver_name)
        row["live"] = True

    min_fdroid_code = min((b.version_code for b in meta.builds), default=None)
    filtered_codes = [
        c for c in versions_by_code.keys()
        if min_fdroid_code is None or c >= min_fdroid_code
    ]
    sorted_codes = sorted(filtered_codes, reverse=True)[:6]
    version_rows: list[dict[str, Any]] = []
    for code in sorted_codes:
        row = versions_by_code[code]
        has_log = False
        if row["inYaml"] or row["live"] or code in succeeded_codes or code in failed_codes:
            has_log = url_exists(build_log_gz_url(code))
        row["logExists"] = has_log

        if code in active_failed_codes:
            row["buildStatus"] = "failed"
        elif code in succeeded_codes or row["live"] or has_log:
            row["buildStatus"] = "built"
        elif row["inYaml"]:
            row["buildStatus"] = "queued"
        else:
            row["buildStatus"] = "not_in_yaml"

        version_rows.append(row)

    # Compute headline stance
    yaml_code = meta.current_version_code
    yaml_ver = meta.current_version

    yaml_done = gh_code is not None and yaml_code is not None and yaml_code >= gh_code
    live_done = gh_code is not None and live_code is not None and live_code >= gh_code
    gh_built = gh_code is not None and (
        live_done
        or gh_code in succeeded_codes
        or versions_by_code.get(gh_code, {}).get("buildStatus") == "built"
    )

    # Only an fdroiddata snapshot check proves the target is in the running cycle;
    # "a build cycle is running" plus "master YAML has it" is not enough.
    running_feed = status_feeds["running"]
    run_commit = running_cycle_commit(running_feed)
    run_inclusion: str | None = None
    if gh_code is not None and yaml_done and not gh_built and not active_failed_codes:
        run_inclusion = classify_run_inclusion(running_feed, gh_code)
    in_current_run = run_inclusion == RUN_IN_CURRENT

    state = "unknown"
    badge_message = "status unavailable"
    badge_color = "#6c757d"
    summary_line = "Could not determine status due to an upstream fetch error."

    if gh_err or meta.error or pkg_err:
        state = "error"
        badge_message = "check error"
        badge_color = "#6c757d"
        summary_line = "One or more upstream endpoints failed during this check."
    elif active_failed_codes:
        worst_code = max(active_failed_codes)
        worst_ver = versions_by_code.get(worst_code, {}).get("versionName", str(worst_code))
        state = "build_failed"
        badge_message = f"v{worst_ver} build failed"
        badge_color = "#d93025"
        summary_line = (
            f"F-Droid build failed for **v{worst_ver}** (`{worst_code}`). "
            f"Check the [build log]({monitor_log_url(worst_code)})."
        )
    elif gh_code is not None and live_code is not None and live_code >= gh_code:
        state = "live"
        badge_message = f"v{live_ver} live"
        badge_color = "#2e7d32"
        summary_line = f"Latest GitHub release **v{gh_ver}** is built and **live on F-Droid**."
    elif gh_code is not None and (
        gh_code in succeeded_codes
        or versions_by_code.get(gh_code, {}).get("buildStatus") == "built"
    ):
        state = "built_waiting_publish"
        badge_message = f"v{gh_ver} built · publishing"
        badge_color = "#00897b"
        summary_line = (
            f"**v{gh_ver}** built successfully on F-Droid and is waiting for the next publish cycle "
            f"(store currently shows **v{live_ver or 'none'}**)."
        )
    elif yaml_done and in_current_run:
        state = "building"
        badge_message = f"v{gh_ver} in current build run"
        badge_color = "#1a73e8"
        summary_line = (
            f"**v{gh_ver}** (`{gh_code}`) is part of the [running F-Droid build cycle]"
            f"({FDROID_MONITOR_RUNNING_URL}) (fdroiddata `{(run_commit or '')[:12]}`) "
            f"and will be built when the cycle reaches it "
            f"(store currently shows **v{live_ver or 'none'}**)."
        )
    elif yaml_done:
        state = "queued"
        badge_message = f"v{gh_ver} queued"
        badge_color = "#1a73e8"
        if run_inclusion == RUN_UNKNOWN:
            reason = "could not verify whether the running build cycle includes it"
        elif run_commit:
            reason = (
                f"the running build cycle uses an older fdroiddata snapshot "
                f"(`{run_commit[:12]}`), so it waits for the next cycle"
            )
        else:
            reason = "no build cycle is running; it will be picked up by the next one"
        summary_line = (
            f"`fdroiddata` has **v{gh_ver}** (`{gh_code}`), but {reason} "
            f"(store currently shows **v{live_ver or 'none'}**)."
        )
    elif gh_code is not None and (yaml_code is None or gh_code > yaml_code):
        state = "waiting_for_bot"
        badge_message = f"v{gh_ver} waiting for bot"
        badge_color = "#d97706"
        summary_line = (
            f"GitHub released **v{gh_ver}**, while `fdroiddata` is at **v{yaml_ver or 'none'}** "
            f"and F-Droid store is at **v{live_ver or 'none'}**. Waiting for F-Droid's `checkupdates` bot."
        )

    # Build the 3-phase pipeline summary: Phase 1 (YAML) -> Phase 2 (Build) -> Phase 3 (Live)
    latest_built_row = next(
        (r for r in version_rows if r["buildStatus"] == "built" or r["live"]),
        None,
    )
    latest_built_ver = latest_built_row["versionName"] if latest_built_row else None

    phase_yaml = {
        "label": "YAML",
        "display": f"v{yaml_ver}" if yaml_ver else "—",
        "status": "done" if yaml_done else "active",
    }

    if active_failed_codes:
        worst_code = max(active_failed_codes)
        worst_ver = versions_by_code.get(worst_code, {}).get("versionName", str(worst_code))
        phase_build = {
            "label": "Build failed",
            "display": f"v{worst_ver}",
            "status": "failed",
        }
    elif gh_built:
        phase_build = {
            "label": "Built",
            "display": f"v{gh_ver}",
            "status": "done",
        }
    elif yaml_done:
        phase_build = {
            "label": "In current run" if in_current_run else "Queued",
            "display": f"v{gh_ver}",
            "status": "active",
        }
    else:
        phase_build = {
            "label": "Last built",
            "display": f"v{latest_built_ver}" if latest_built_ver else "—",
            "status": "pending",
        }

    if live_done:
        phase_live = {
            "label": "Live",
            "display": f"v{live_ver}",
            "status": "done",
        }
    elif gh_built:
        phase_live = {
            "label": "Publishing",
            "display": f"v{gh_ver}",
            "status": "active",
        }
    else:
        phase_live = {
            "label": "Live",
            "display": f"v{live_ver}" if live_ver else "—",
            "status": "pending",
        }

    phases = [phase_yaml, phase_build, phase_live]

    return {
        "checkedAt": checked_at,
        "packageId": PACKAGE_ID,
        "repo": REPO,
        "state": state,
        "phases": phases,
        "badge": {
            "label": "F-Droid",
            "message": badge_message,
            "color": badge_color,
        },
        "summary": summary_line,
        "github": {
            "versionName": gh_ver,
            "versionCode": gh_code,
            "url": latest_gh.html_url if latest_gh else "",
            "publishedAt": latest_gh.published_at if latest_gh else "",
            "error": gh_err,
        },
        "fdroiddata": {
            "versionName": yaml_ver,
            "versionCode": yaml_code,
            "categories": meta.categories,
            "url": FDROIDDATA_WEB_URL,
            "error": meta.error,
        },
        "buildserver": {
            "succeededCodes": sorted(succeeded_codes),
            "failedCodes": sorted(active_failed_codes),
            "needsUpdate": needs_update,
            "signedInLastPublish": signed_in_publish,
            "runningSubcommand": status_feeds["running"].get("subcommand"),
            "runningActive": bool(
                status_feeds["running"].get("startTimestamp")
                and not status_feeds["running"].get("endTimestamp")
            ),
            "runningFdroiddataCommit": run_commit,
            "targetRunInclusion": run_inclusion,
            "lastBuildEnd": format_ms_timestamp(status_feeds["build"].get("endTimestamp")),
            "lastUpdateEnd": format_ms_timestamp(status_feeds["update"].get("endTimestamp")),
            "lastPublishEnd": format_ms_timestamp(status_feeds["publish"].get("endTimestamp")),
            "errors": feed_errors,
        },
        "store": {
            "versionName": live_ver,
            "versionCode": live_code,
            "url": FDROID_STORE_URL,
            "error": pkg_err,
        },
        "versions": version_rows,
    }


def render_status_markdown(report: dict[str, Any]) -> str:
    gh = report["github"]
    yd = report["fdroiddata"]
    bs = report["buildserver"]
    st = report["store"]

    gh_ver_cell = (
        f"[v{gh['versionName']}]({gh['url']}) (`{gh['versionCode']}`)"
        if gh["versionName"]
        else "—"
    )
    yaml_ver_cell = (
        f"[v{yd['versionName']}]({yd['url']}) (`{yd['versionCode']}`)"
        if yd["versionName"]
        else "—"
    )
    store_ver_cell = (
        f"[v{st['versionName']}]({st['url']}) (`{st['versionCode']}`)"
        if st["versionName"]
        else "—"
    )

    gh_status = f"✅ Published ({format_iso_date(gh['publishedAt'])})" if gh["versionName"] else f"⚠️ {gh['error'] or 'None'}"

    if yd["error"]:
        yaml_status = f"⚠️ Fetch error: `{yd['error']}`"
    elif gh["versionCode"] and yd["versionCode"] and yd["versionCode"] >= gh["versionCode"]:
        yaml_status = "✅ Up to date with GitHub"
    else:
        yaml_status = f"⏳ Waiting for `checkupdates` bot to add v{gh['versionName']}"

    versions_by_code_map = {r["versionCode"]: r["versionName"] for r in report["versions"]}

    def fmt_code_list(codes: list[int]) -> str:
        parts = []
        for c in codes:
            v = versions_by_code_map.get(c)
            label = f"v{v} (`{c}`)" if v else f"`{c}`"
            parts.append(f"[{label}]({monitor_log_url(c)})")
        return ", ".join(parts)

    gh_code = gh["versionCode"]
    gh_ver = gh["versionName"]
    gh_row = next((r for r in report["versions"] if r["versionCode"] == gh_code), None)
    gh_built = gh_row is not None and (gh_row["buildStatus"] == "built" or gh_row["live"])

    if bs["failedCodes"]:
        build_ver_cell = fmt_code_list(bs["failedCodes"])
        build_status = "❌ Build failed (see log)"
    elif gh_code is not None and gh_built:
        build_ver_cell = fmt_code_list([gh_code])
        build_status = f"✅ Built v{gh_ver}"
    elif gh_code is not None and yd["versionCode"] and yd["versionCode"] >= gh_code:
        build_ver_cell = f"v{gh_ver} (`{gh_code}`)"
        if bs["targetRunInclusion"] == RUN_IN_CURRENT:
            build_status = f"🔨 In [current build cycle]({FDROID_MONITOR_RUNNING_URL})"
        else:
            build_status = "⏳ Queued for next F-Droid build cycle"
    else:
        build_ver_cell = "—"
        build_status = f"⏳ Waiting for v{gh_ver} in YAML" if gh_ver else "—"

    if st["error"]:
        store_status = f"⚠️ Fetch error: `{st['error']}`"
    elif gh_code and st["versionCode"] and st["versionCode"] >= gh_code:
        store_status = "✅ Up to date"
    else:
        store_status = f"⏳ Behind latest release (v{gh_ver})"

    # Per-version breakdown rows: only the latest release can be in progress (⏳);
    # older unshipped versions between live and latest are skipped/superseded by F-Droid.
    version_lines: list[str] = []
    for row in report["versions"]:
        code = row["versionCode"]
        ver = row["versionName"]
        superseded = gh_code is not None and code < gh_code and not row["live"]

        gh_cell = f"[✅]({row['githubUrl']})" if row["github"] else "—"
        if row["inYaml"]:
            yaml_cell = "✅"
        elif superseded:
            yaml_cell = "⏭️ Skipped"
        else:
            yaml_cell = "⏳ Waiting for bot"

        b_state = row["buildStatus"]
        if b_state == "failed":
            build_cell = f"❌ Failed ([log]({monitor_log_url(code)}))"
        elif b_state == "built":
            log_part = f" ([log]({monitor_log_url(code)}))" if row["logExists"] else ""
            build_cell = f"✅ Built{log_part}"
        elif b_state == "queued":
            if superseded:
                build_cell = "⏭️ Skipped"
            elif code == gh_code and bs["targetRunInclusion"] == RUN_IN_CURRENT:
                build_cell = "🔨 In current run"
            else:
                build_cell = "⏳ Queued"
        else:
            build_cell = "—"

        if row["live"]:
            live_cell = "✅ Live"
        elif superseded:
            live_cell = "⏭️ Superseded"
        elif b_state == "built":
            live_cell = "⏳ Waiting for publish"
        else:
            live_cell = "—"

        version_lines.append(
            f"| **v{ver}** (`{code}`) | {gh_cell} | {yaml_cell} | {build_cell} | {live_cell} |"
        )

    versions_table = "\n".join(version_lines) if version_lines else "| — | — | — | — | — |"
    categories_str = ", ".join(f"`{c}`" for c in yd["categories"]) if yd["categories"] else "—"
    running_state = (
        f"Active (`{bs['runningSubcommand']}`)"
        if bs["runningActive"]
        else f"Idle (last: `{bs['runningSubcommand'] or 'unknown'}`)"
    )
    if bs["runningFdroiddataCommit"]:
        running_state += f" on fdroiddata `{bs['runningFdroiddataCommit'][:12]}`"

    return f"""# F-Droid Release Status — Fitnez2

![F-Droid Status](./badge.svg)

> {report['summary']}

_Last checked: **{report['checkedAt']}**_

## Pipeline Overview

| Stage | Version | Status |
| :--- | :--- | :--- |
| **1. GitHub Release** | {gh_ver_cell} | {gh_status} |
| **2. `fdroiddata` YAML** | {yaml_ver_cell} | {yaml_status} |
| **3. F-Droid Buildserver** | {build_ver_cell} | {build_status} |
| **4. F-Droid Store (Live)** | {store_ver_cell} | {store_status} |

## Recent Versions

| Version | GitHub | `fdroiddata` YAML | F-Droid Build | F-Droid Store |
| :--- | :---: | :---: | :---: | :---: |
{versions_table}

## F-Droid Metadata & Server Heartbeat

- **Package ID:** `{PACKAGE_ID}`
- **Categories in `fdroiddata`:** {categories_str}
- **Buildserver state:** {running_state}
- **Last build cycle ended:** {bs['lastBuildEnd']}
- **Last update check ended:** {bs['lastUpdateEnd']}
- **Last publish cycle ended:** {bs['lastPublishEnd']}

## Quick Links

- [F-Droid Store Page]({FDROID_STORE_URL})
- [`fdroiddata` Metadata YAML]({FDROIDDATA_WEB_URL})
- [F-Droid Monitor]({FDROID_MONITOR_URL})
- [Running build cycle]({FDROID_MONITOR_RUNNING_URL})
- [GitHub Releases](https://github.com/{REPO}/releases)
"""


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--out-dir",
        type=Path,
        required=True,
        help="Directory where badge.svg, STATUS.md, and status.json will be written.",
    )
    parser.add_argument(
        "--fail-on-build-error",
        action="store_true",
        help="Exit with code 1 if an active F-Droid build failure is detected.",
    )
    args = parser.parse_args()

    report = collect_status()
    args.out_dir.mkdir(parents=True, exist_ok=True)

    badge_svg = render_badge_svg(report)
    status_md = render_status_markdown(report)

    (args.out_dir / "badge.svg").write_text(badge_svg, encoding="utf-8")
    (args.out_dir / "phase-yaml.svg").write_text(
        render_phase_pill_svg(report["phases"][0], 0), encoding="utf-8"
    )
    (args.out_dir / "phase-build.svg").write_text(
        render_phase_pill_svg(report["phases"][1], 1), encoding="utf-8"
    )
    (args.out_dir / "phase-live.svg").write_text(
        render_phase_pill_svg(report["phases"][2], 2), encoding="utf-8"
    )
    (args.out_dir / "STATUS.md").write_text(status_md, encoding="utf-8")
    (args.out_dir / "status.json").write_text(
        json.dumps(report, indent=2) + "\n", encoding="utf-8"
    )

    print(f"State: {report['state']} | Badge: {report['badge']['label']} — {report['badge']['message']}")
    if args.fail_on_build_error and report["state"] == "build_failed":
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
