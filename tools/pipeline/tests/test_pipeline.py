"""Run from the repo root: python -m unittest discover -s tools/pipeline/tests"""
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))

import docs_check
import health
import inspect_apk
import settings

GOOD = pathlib.Path(__file__).resolve().parents[3].joinpath("config/pipelines.yml").read_text("utf-8")


class SettingsTest(unittest.TestCase):
    def assert_error(self, text, message):
        with self.assertRaises(settings.SettingsError) as caught:
            settings.parse(text)
        self.assertIn(message, str(caught.exception))

    def test_the_real_file_is_valid(self):
        self.assertEqual(set(settings.parse(GOOD)), set(settings.SCHEMA))

    def test_off_is_kept_as_a_word(self):
        self.assertEqual(settings.parse(GOOD.replace("lint: warn", "lint: off"))["check.lint"], "off")

    def test_misspelled_setting_names_its_line(self):
        line = next(i for i, l in enumerate(GOOD.splitlines(), 1) if "lint:" in l)
        self.assert_error(GOOD.replace("lint:", "lnt:"), f"line {line}: unknown setting 'check.lnt'")

    def test_misspelled_section(self):
        self.assert_error(GOOD.replace("toolchain:", "toolchian:"), "unknown setting 'toolchian'")

    def test_wrong_values(self):
        self.assert_error(GOOD.replace("java: 17", "java: 8"), "'toolchain.java' must be 17 or 21")
        self.assert_error(GOOD.replace("max_apk_mb: 25", "max_apk_mb: 0"), "from 1 to 200")
        self.assert_error(GOOD.replace("max_apk_mb: 25", "max_apk_mb: [1]"), "from 1 to 200")

    def test_missing_duplicate_empty_and_broken(self):
        self.assert_error("characters: family", "missing setting")
        self.assert_error(GOOD + "\ncharacters: family\n", "set twice")
        self.assert_error("", "empty")
        self.assert_error("a: [", "not valid YAML")

    def test_hard_rules_cannot_be_switched_off(self):
        self.assert_error(GOOD.replace("  lint:", "  unit_tests: off\n  lint:"), "unknown setting")


class HealthTest(unittest.TestCase):
    def broken(self, path, text, characters="family"):
        return [name for name, places in health.run({path: text}, characters, [path]).items() if places]

    def test_each_rule_catches_a_violation(self):
        ui = health.APP + "ui/Home.kt"
        cases = [
            ("app/src/main/AndroidManifest.xml", '<uses-permission android:name="x"/>', "No permissions in the manifest"),
            ("app/src/debug/AndroidManifest.xml", "<uses-permission-sdk-23/>", "No permissions in the manifest"),
            ("app/build.gradle.kts", 'implementation("com.squareup.okhttp3:okhttp:4.0")', "No network, analytics or ads libraries"),
            ("app/build.gradle.kts", 'implementation("com.google.android.gms:play-services-ads:1.0")', "No network, analytics or ads libraries"),
            (ui, "val u = java.net.URI(x)", "No network code"),
            (ui, "getSharedPreferences(a, b)", "Storage only in ProgressStore"),
            (ui, "BasicTextField(x)", "No child input is captured"),
            (ui, 'Text("Chase")', "Show names only where allowed"),
            (health.APP + "game/Town.kt", "import android.util.Log", "Pure logic has no Android imports"),
            ("gradle/libs.versions.toml", 'junit = "4.+"', "No dynamic dependency versions"),
            ("notes.txt", "-----BEGIN RSA " + "PRIVATE KEY-----", "No secrets in the repo"),
            ("app/release.jks", "", "No secrets in the repo"),
        ]
        for path, text, rule in cases:
            with self.subTest(rule=rule, path=path):
                self.assertEqual(self.broken(path, text), [rule])

    def test_allowed_places(self):
        self.assertEqual(self.broken(health.STORE, "import android.content.Context\nputInt(k, 1)"), [])
        self.assertEqual(self.broken("app/build.gradle.kts", "// loads and pads the threads"), [])

    def test_show_names_follow_the_characters_setting(self):
        self.assertEqual(self.broken(health.CREW, '"Marshall"', "family"), [])
        self.assertEqual(self.broken(health.CREW, '"Marshall"', "own_crew"), ["Show names only where allowed"])

    def test_show_names_are_found_for_the_public_guard(self):
        self.assertTrue(health.uses_show_names({health.CREW: '"Marshall"'}))
        self.assertFalse(health.uses_show_names({health.CREW: '"Bolt"', "docs/x.md": "Marshall"}))


class DocsTest(unittest.TestCase):
    def test_docs_missing(self):
        self.assertTrue(docs_check.docs_missing(["app/src/main/A.kt"]))
        self.assertFalse(docs_check.docs_missing(["app/src/main/A.kt", "REQUIREMENTS.md"]))
        self.assertFalse(docs_check.docs_missing(["tools/x.py"]))


class ApkTest(unittest.TestCase):
    OWN = ("package: app.kinderread\n"
           "permission: app.kinderread.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION\n"
           "uses-permission: name='app.kinderread.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'\n")

    def test_clean_apk(self):
        self.assertEqual(inspect_apk.problems(self.OWN, 10 * 1024 * 1024, 25), [])

    def test_problems(self):
        added = self.OWN + "uses-permission: name='android.permission.INTERNET'\n"
        self.assertEqual(inspect_apk.problems(added, 1, 25), ["asks for permission android.permission.INTERNET"])
        sdk23 = self.OWN + "uses-permission-sdk-23: name='android.permission.CAMERA'\n"
        self.assertEqual(inspect_apk.problems(sdk23, 1, 25), ["asks for permission android.permission.CAMERA"])
        self.assertIn("over the 25 MB limit", inspect_apk.problems(self.OWN, 30 * 1024 * 1024, 25)[0])
        self.assertIn("expected package", inspect_apk.problems("", 1, 25)[0])


if __name__ == "__main__":
    unittest.main()
