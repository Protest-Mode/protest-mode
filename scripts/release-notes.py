#!/usr/bin/env python3
"""Prints the GitHub release notes of a version: the changes of every language in one table,
then how to verify the APK.

Usage:
    scripts/release-notes.py --version-code <n> --version-name <name> --certificate <SHA-256>

A language whose notes are the same as an earlier one is left out.
"""

import argparse
import sys
from pathlib import Path

METADATA = Path(__file__).resolve().parent.parent / "fastlane" / "metadata" / "android"

# Play locale -> name shown in the table, in display order.
LANGUAGES = {
    "en-US": "English",
    "fr-FR": "Français",
    "fr-CA": "Français (Canada)",
    "es-ES": "Español",
    "es-419": "Español (Latinoamérica)",
    "es-US": "Español (Estados Unidos)",
    "it-IT": "Italiano",
}


def changes(locale, version_code):
    file = METADATA / locale / "changelogs" / f"{version_code}.txt"
    if not file.is_file():
        sys.exit(f"missing release notes: {file}")
    lines = [line.strip() for line in file.read_text().splitlines() if line.strip()]
    return "<br>".join(line.replace("|", "\\|") for line in lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--version-code", required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--certificate", required=True)
    args = parser.parse_args()

    missing = {path.name for path in METADATA.iterdir() if path.is_dir()} - LANGUAGES.keys()
    if missing:
        sys.exit(f"no display name for: {', '.join(sorted(missing))}")

    rows, seen = [], set()
    for locale, name in LANGUAGES.items():
        text = changes(locale, args.version_code)
        if text not in seen:
            seen.add(text)
            rows.append(f"| **{name}** | {text} |")

    apk = f"protest-mode-{args.version_name}.apk"
    print("\n".join([
        "| | |",
        "|---|---|",
        *rows,
        "",
        "<details>",
        "<summary>If you want to verify a downloaded APK</summary>",
        "",
        f"> It must be signed with the certificate whose SHA-256 is: `{args.certificate}`",
        ">",
        f"> - With Java: `keytool -printcert -jarfile {apk}`",
        f"> - With the Android SDK: `apksigner verify --print-certs {apk}`",
        "</details>",
    ]))


if __name__ == "__main__":
    main()
