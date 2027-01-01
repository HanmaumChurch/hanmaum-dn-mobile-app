"""iOS permission texts: complete in every app language, no unused background mode (HDT-385)."""
import plistlib
import re
import unittest
from pathlib import Path

APP = Path(__file__).resolve().parents[1]/'iosApp/iosApp'


class PurposeStrings(unittest.TestCase):
    def setUp(self):
        self.info = plistlib.loads((APP/'Info.plist').read_bytes())

    def test_every_language_translates_every_purpose_string(self):
        keys = {key for key in self.info if key.endswith('UsageDescription')}
        self.assertTrue(keys)
        for language in ['en', 'ko']:
            with self.subTest(language=language):
                text = (APP/f'{language}.lproj/InfoPlist.strings').read_text()
                self.assertEqual(keys, set(re.findall(r'^"(\w+)" = ".+";$', text, re.M)))

    def test_no_location_background_mode(self):
        # Region monitoring does not need it, and Apple rejects apps that declare it without use.
        self.assertNotIn('location', self.info.get('UIBackgroundModes', []))


if __name__ == '__main__':
    unittest.main()
