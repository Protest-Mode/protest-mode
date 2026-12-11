#!/usr/bin/env python3
"""Tests of scripts/aosp-labels.py, on small AOSP files and without network.

Usage: python3 -I scripts/test_aosp_labels.py
"""

import importlib.util
import sys
import unittest
from pathlib import Path

sys.dont_write_bytecode = True  # keep scripts/ free of __pycache__
spec = importlib.util.spec_from_file_location("aosp_labels", Path(__file__).resolve().parent / "aosp-labels.py")
labels = importlib.util.module_from_spec(spec)
spec.loader.exec_module(labels)


def xml(body):
    return f'<?xml version="1.0" encoding="utf-8"?><resources xmlns:xliff="urn:x">{body}</resources>'.encode()


class FakeFetcher:
    """Serves {(repo, tag, directory, file): xml bytes}."""

    def __init__(self, files):
        self.files = files

    def strings(self, repo, tag, directory, file="strings.xml"):
        data = self.files.get((repo, tag, directory, file))
        return None if data is None else labels.parse_strings(data)


class EscapingTest(unittest.TestCase):
    def test_reads_android_escapes(self):
        self.assertEqual(labels.unescape(r'"Délai de l\'écran"'), "Délai de l'écran")
        self.assertEqual(labels.unescape(r"Wi‑Fi scanning"), "Wi‑Fi scanning")
        self.assertEqual(labels.unescape("  Lock\n   now "), "Lock now")

    def test_writes_android_escapes(self):
        self.assertEqual(labels.escape("l'appareil"), r"l\'appareil")
        self.assertEqual(labels.escape('a "b"'), r"a \"b\"")
        self.assertEqual(labels.escape("@home"), r"\@home")

    def test_renders_xml_safely(self):
        text = labels.render({"privacy": "Security & privacy <x>"}, "android-17.0.0_r2", False)
        self.assertIn("Security &amp; privacy &lt;x&gt;", text)
        self.assertIn(labels.HEADER, text)

    def test_reads_array_items(self):
        strings = labels.parse_strings(xml('<string-array name="a"><item>"One"</item><item>Two</item></string-array>'))
        self.assertEqual(strings["a[0]"], "One")
        self.assertEqual(strings["a[1]"], "Two")
        self.assertEqual(labels.file_of("a[0]"), "arrays.xml")

    def test_refuses_markup_and_format_characters(self):
        strings = labels.parse_strings(xml('<string name="m">Hi <xliff:g id="n">%1$s</xliff:g></string>'))
        self.assertIsNone(strings["m"])
        self.assertIsNotNone(labels.check_value("Use 100% of it"))
        self.assertIsNotNone(labels.check_value("x" * (labels.MAX_LENGTH + 1)))
        self.assertIsNotNone(labels.check_value("?attr"))
        self.assertIsNone(labels.check_value("Screen timeout"))


CONFIG = {
    "versions": {23: "android-6.0.1_r1", 31: "android-12.0.0_r1"},
    "locales": {"values": "values", "values-fr": "values-fr"},
    "labels": {
        "timeout": {"sources": ["settings:screen_timeout"], "min_api": 23, "max_api": 31},
        "switch": {"sources": ["settings:main_switch", "settings:title"], "min_api": 23, "max_api": 31},
        "uwb": {"sources": ["settings:uwb"], "min_api": 31, "max_api": 31},
    },
}

FILES = {
    ("settings", "android-6.0.1_r1", "values", "strings.xml"): xml(
        '<string name="screen_timeout">Sleep</string><string name="title">Developer options</string>'),
    ("settings", "android-6.0.1_r1", "values-fr", "strings.xml"): xml(
        '<string name="screen_timeout">"Veille"</string><string name="title">Options pour les développeurs</string>'),
    ("settings", "android-12.0.0_r1", "values", "strings.xml"): xml(
        '<string name="screen_timeout">Screen timeout</string><string name="main_switch">Use developer options</string>'
        '<string name="title">Developer options</string><string name="uwb">UWB</string>'),
    ("settings", "android-12.0.0_r1", "values-fr", "strings.xml"): xml(
        '<string name="screen_timeout">Délai</string><string name="main_switch">Utiliser</string>'
        '<string name="title">Options</string><string name="uwb">UWB</string>'),
}


def lock_of(files):
    fetcher = FakeFetcher(files)
    lock = {"versions": {}, "labels": {}}
    for api, tag in CONFIG["versions"].items():
        lock["versions"][str(api)] = {"tag": tag, "commits": {}}
        for name, entry in labels.read_version(fetcher, CONFIG, api, tag).items():
            lock["labels"].setdefault(name, {})[str(api)] = entry
    return lock


class GenerationTest(unittest.TestCase):
    def test_takes_the_first_source_that_exists(self):
        lock = lock_of(FILES)
        self.assertEqual(lock["labels"]["switch"]["23"]["source"], "settings:title")
        self.assertEqual(lock["labels"]["switch"]["31"]["source"], "settings:main_switch")

    def test_writes_a_versioned_file_with_only_what_changes(self):
        files = labels.resource_files(CONFIG, lock_of(FILES))
        self.assertEqual(
            sorted(files),
            ["values-fr-v31/aosp_labels.xml", "values-fr/aosp_labels.xml", "values-v31/aosp_labels.xml",
             "values/aosp_labels.xml"],
        )
        base, versioned = files["values/aosp_labels.xml"], files["values-v31/aosp_labels.xml"]
        self.assertIn('name="aosp_timeout">Sleep<', base)
        # A label shown from API 31 on still exists below it, with its first value.
        self.assertIn('name="aosp_uwb">UWB<', base)
        self.assertIn('name="aosp_timeout">Screen timeout<', versioned)
        self.assertNotIn("aosp_uwb", versioned)

    def test_a_missing_translation_stops_the_script(self):
        files = dict(FILES)
        files[("settings", "android-12.0.0_r1", "values-fr", "strings.xml")] = xml(
            '<string name="screen_timeout">Délai</string><string name="main_switch">Utiliser</string>')
        with self.assertRaises(SystemExit):
            lock_of(files)

    def test_a_lock_is_complete_only_for_its_tag(self):
        lock = lock_of(FILES)
        self.assertTrue(labels.is_complete(lock, CONFIG, 31, "android-12.0.0_r1"))
        self.assertFalse(labels.is_complete(lock, CONFIG, 31, "android-12.0.0_r2"))

    def test_lists_changes_and_flags_large_ones(self):
        old = lock_of(FILES)
        new = lock_of(FILES)
        new["labels"]["timeout"]["31"]["values"]["values"] = "Display timeout"
        found = labels.changes(old, new, CONFIG["locales"])
        self.assertEqual(found, [("timeout", "values", 31, "Screen timeout", "Display timeout")])
        self.assertTrue(labels.is_large("Sleep", "Screen timeout"))
        self.assertFalse(labels.is_large("Screen timeout", "Display timeout"))


if __name__ == "__main__":
    unittest.main()
