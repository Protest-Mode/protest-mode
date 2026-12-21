#!/usr/bin/env python3
"""Publishes a signed AAB to a Google Play track with the release notes of every language,
or syncs the store listing texts.

Usage:
    scripts/play-publish.py --aab <file> --version-code <n> --version-name <name> [--track production]
    scripts/play-publish.py --check
    scripts/play-publish.py --listings [--apply]

The service account key is read from PLAY_SERVICE_ACCOUNT_JSON (its content), or from the file named
by PLAY_SERVICE_ACCOUNT_FILE. It is signed with openssl: no third-party library is needed.
--check only opens an edit, prints the current state of the track and discards the edit.
A version already on the track is left as is, so that the release workflow can be run again.
--listings prints how the title and descriptions on Google Play differ from fastlane/metadata;
with --apply, it sends the texts of the repository.
"""

import argparse
import base64
import difflib
import json
import os
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

PACKAGE = "app.protestmode"
API = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}"
UPLOAD = f"https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE}"
SCOPE = "https://www.googleapis.com/auth/androidpublisher"
METADATA = Path(__file__).resolve().parent.parent / "fastlane" / "metadata" / "android"
NOTES_LIMIT = 500


def fail(message):
    print(f"error: {message}", file=sys.stderr)
    sys.exit(1)


def service_account():
    content = os.environ.get("PLAY_SERVICE_ACCOUNT_JSON")
    if not content and os.environ.get("PLAY_SERVICE_ACCOUNT_FILE"):
        content = Path(os.environ["PLAY_SERVICE_ACCOUNT_FILE"]).read_text()
    if not content:
        fail("set PLAY_SERVICE_ACCOUNT_JSON or PLAY_SERVICE_ACCOUNT_FILE")
    return json.loads(content)


def b64url(data):
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode()


def token(account):
    now = int(time.time())
    header = b64url(json.dumps({"alg": "RS256", "typ": "JWT"}).encode())
    claims = b64url(json.dumps({
        "iss": account["client_email"],
        "scope": SCOPE,
        "aud": account["token_uri"],
        "iat": now,
        "exp": now + 3600,
    }).encode())
    unsigned = f"{header}.{claims}".encode()
    with tempfile.TemporaryDirectory() as work:
        key = Path(work) / "key.pem"
        key.touch(mode=0o600)
        key.write_text(account["private_key"])
        signature = subprocess.run(
            ["openssl", "dgst", "-sha256", "-sign", str(key)],
            input=unsigned, capture_output=True, check=True,
        ).stdout
    assertion = f"{header}.{claims}.{b64url(signature)}"
    body = urllib.parse.urlencode({
        "grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer",
        "assertion": assertion,
    }).encode()
    return call("POST", account["token_uri"], body, "application/x-www-form-urlencoded")["access_token"]


def call(method, url, body=None, content_type="application/json", access=None):
    request = urllib.request.Request(url, data=body, method=method)
    if body is not None:
        request.add_header("Content-Type", content_type)
    if access:
        request.add_header("Authorization", f"Bearer {access}")
    try:
        with urllib.request.urlopen(request, timeout=300) as response:
            data = response.read()
    except urllib.error.HTTPError as error:
        fail(f"{method} {url.split('?')[0]}: HTTP {error.code}: {error.read().decode(errors='replace')}")
    return json.loads(data) if data else {}


# Listing field -> (file in fastlane/metadata/android/<locale>, Play limit in characters).
LISTING_FIELDS = {
    "title": ("title.txt", 30),
    "shortDescription": ("short_description.txt", 80),
    "fullDescription": ("full_description.txt", 4000),
}


def sync_listings(access, edit, apply):
    changed = 0
    for folder in sorted(METADATA.iterdir()):
        current = call("GET", f"{API}/edits/{edit}/listings/{folder.name}", access=access)
        wanted = {}
        for field, (name, limit) in LISTING_FIELDS.items():
            text = (folder / name).read_text().strip()
            if len(text) > limit:
                fail(f"{folder / name} is longer than {limit} characters")
            wanted[field] = text
            diff = [line for line in difflib.unified_diff(
                current.get(field, "").strip().splitlines(), text.splitlines(), lineterm="", n=0)
                if line[:1] in "+-" and line[:3] not in ("+++", "---")]
            if diff:
                print(f"{folder.name} {field}:")
                print("\n".join(f"  {line}" for line in diff))
        if any(current.get(field, "").strip() != text for field, text in wanted.items()):
            changed += 1
            if apply:
                call("PATCH", f"{API}/edits/{edit}/listings/{folder.name}", json.dumps(wanted).encode(), access=access)
    if apply and changed:
        call("POST", f"{API}/edits/{edit}:commit", b"", access=access)
        print(f"{changed} listings updated")
    else:
        call("DELETE", f"{API}/edits/{edit}", access=access)
        print(f"{changed} listings differ" + ("" if changed == 0 or apply else ": run again with --apply to send them"))


def release_notes(version_code):
    notes = []
    for folder in sorted(METADATA.iterdir()):
        file = folder / "changelogs" / f"{version_code}.txt"
        if not file.is_file():
            fail(f"missing release notes: {file}")
        text = file.read_text().strip()
        if len(text) > NOTES_LIMIT:
            fail(f"{file} is longer than {NOTES_LIMIT} characters")
        notes.append({"language": folder.name, "text": text})
    return notes


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--aab")
    parser.add_argument("--version-code")
    parser.add_argument("--version-name")
    parser.add_argument("--track", default="production")
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--listings", action="store_true")
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    if args.apply and not args.listings:
        fail("--apply only goes with --listings")

    if not (args.check or args.listings):
        if not (args.aab and args.version_code and args.version_name):
            fail("--aab, --version-code and --version-name are required")
        notes = release_notes(args.version_code)
        aab = Path(args.aab).read_bytes()

    access = token(service_account())
    edit = call("POST", f"{API}/edits", b"{}", access=access)["id"]

    if args.listings:
        sync_listings(access, edit, args.apply)
        return

    if args.check:
        track = call("GET", f"{API}/edits/{edit}/tracks/{args.track}", access=access)
        call("DELETE", f"{API}/edits/{edit}", access=access)
        for release in track.get("releases", []):
            print(f"{args.track}: {release.get('name')} {release.get('versionCodes')} {release.get('status')}")
        print("Access to Google Play checked")
        return

    # A rerun of the release workflow (after a later step failed) must not fail here: the version is already out.
    track = call("GET", f"{API}/edits/{edit}/tracks/{args.track}", access=access)
    if any(str(args.version_code) in release.get("versionCodes", []) for release in track.get("releases", [])):
        call("DELETE", f"{API}/edits/{edit}", access=access)
        print(f"{args.version_name} ({args.version_code}) is already on the {args.track} track: nothing to do")
        return

    bundle = call("POST", f"{UPLOAD}/edits/{edit}/bundles?uploadType=media", aab,
                  "application/octet-stream", access)
    if str(bundle.get("versionCode")) != str(args.version_code):
        fail(f"uploaded bundle has versionCode {bundle.get('versionCode')}, expected {args.version_code}")
    print(f"Bundle {bundle['versionCode']} uploaded")

    release = {
        "name": args.version_name,
        "versionCodes": [str(args.version_code)],
        "status": "completed",
        "releaseNotes": notes,
    }
    call("PUT", f"{API}/edits/{edit}/tracks/{args.track}",
         json.dumps({"track": args.track, "releases": [release]}).encode(), access=access)
    call("POST", f"{API}/edits/{edit}:commit", b"", access=access)
    print(f"{args.version_name} ({args.version_code}) sent to the {args.track} track, rolled out to 100%")


if __name__ == "__main__":
    main()
