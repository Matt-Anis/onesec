#!/usr/bin/env python3
"""Compute the next semantic version and Android versionCode from a GitHub PR."""

from __future__ import annotations

import argparse
import re
import sys
from dataclasses import dataclass

SEMVER_RE = re.compile(r"^v?(\d+)\.(\d+)\.(\d+)$")
CONVENTIONAL_PREFIX_RE = re.compile(
    r"^(?P<type>[a-zA-Z]+)(?:\([^)]+\))?(?P<breaking>!)?:\s*"
)

SKIP_LABELS = {"no-release", "skip-release", "norelease"}
MAJOR_LABELS = {"major", "breaking", "breaking-change", "semver:major"}
MINOR_LABELS = {"minor", "feature", "enhancement", "semver:minor"}
PATCH_LABELS = {"patch", "bug", "fix", "hotfix", "semver:patch"}

MINOR_TYPES = {"feat"}
PATCH_TYPES = {"fix", "perf", "refactor", "revert"}


@dataclass(frozen=True)
class VersionBumpResult:
    current_version: str
    bump: str
    next_version: str
    next_version_code: int
    reason: str


def parse_semver(raw: str) -> tuple[int, int, int]:
    match = SEMVER_RE.match(raw.strip())
    if not match:
        raise ValueError(f"Invalid semantic version: {raw!r}")
    return int(match.group(1)), int(match.group(2)), int(match.group(3))


def compute_version_code(major: int, minor: int, patch: int) -> int:
    return major * 10_000 + minor * 100 + patch


def detect_bump(
    pr_title: str,
    pr_labels: list[str],
    pr_body: str = "",
    force_bump: str = "",
) -> tuple[str, str]:
    forced = force_bump.strip().lower()
    if forced in {"major", "minor", "patch"}:
        return forced, f"forced via workflow_dispatch ({forced})"

    normalized_labels = {label.strip().lower() for label in pr_labels if label.strip()}

    if normalized_labels & SKIP_LABELS:
        return "none", "skipped via PR label"
    if normalized_labels & MAJOR_LABELS:
        return "major", "detected major from PR label"
    if normalized_labels & MINOR_LABELS:
        return "minor", "detected minor from PR label"
    if normalized_labels & PATCH_LABELS:
        return "patch", "detected patch from PR label"

    title = pr_title.strip()
    if re.search(r"(?im)^BREAKING[ -]CHANGE:", pr_body or ""):
        return "major", "detected BREAKING CHANGE in PR body"

    match = CONVENTIONAL_PREFIX_RE.match(title)
    if match:
        commit_type = match.group("type").lower()
        is_breaking = bool(match.group("breaking"))
        if is_breaking:
            return "major", f"detected breaking PR title ({commit_type}!)"
        if commit_type in MINOR_TYPES:
            return "minor", f"detected feature PR title ({commit_type})"
        if commit_type in PATCH_TYPES:
            return "patch", f"detected patch PR title ({commit_type})"
        return "none", f"non-release PR type ({commit_type})"

    return "none", "PR title/labels did not request a release bump"


def compute_next_version(
    current_version: str,
    pr_title: str = "",
    pr_labels: list[str] | None = None,
    pr_body: str = "",
    force_bump: str = "",
) -> VersionBumpResult:
    major, minor, patch = parse_semver(current_version)
    normalized_current = f"{major}.{minor}.{patch}"
    bump, reason = detect_bump(
        pr_title=pr_title,
        pr_labels=pr_labels or [],
        pr_body=pr_body,
        force_bump=force_bump,
    )

    if bump == "major":
        next_major, next_minor, next_patch = major + 1, 0, 0
    elif bump == "minor":
        next_major, next_minor, next_patch = major, minor + 1, 0
    elif bump == "patch":
        next_major, next_minor, next_patch = major, minor, patch + 1
    else:
        next_major, next_minor, next_patch = major, minor, patch

    return VersionBumpResult(
        current_version=normalized_current,
        bump=bump,
        next_version=f"{next_major}.{next_minor}.{next_patch}",
        next_version_code=compute_version_code(next_major, next_minor, next_patch),
        reason=reason,
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Compute next SemVer from PR metadata.")
    parser.add_argument("--current-version", required=True)
    parser.add_argument("--pr-title", default="")
    parser.add_argument("--pr-labels", default="")
    parser.add_argument("--pr-body", default="")
    parser.add_argument("--force-bump", default="")
    args = parser.parse_args(argv)

    labels = [item.strip() for item in args.pr_labels.split(",") if item.strip()]
    result = compute_next_version(
        current_version=args.current_version,
        pr_title=args.pr_title,
        pr_labels=labels,
        pr_body=args.pr_body,
        force_bump=args.force_bump,
    )

    print(f"current_version={result.current_version}")
    print(f"bump={result.bump}")
    print(f"should_release={'true' if result.bump != 'none' else 'false'}")
    print(f"next_version={result.next_version}")
    print(f"next_tag=v{result.next_version}")
    print(f"next_version_code={result.next_version_code}")
    print(f"reason={result.reason}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
