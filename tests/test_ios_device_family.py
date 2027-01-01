"""v1.0.0 ships for iPhone only (HDT-381). Apple lets a released app add iPad, never drop it."""
import re
import unittest
from pathlib import Path

PROJECT = Path(__file__).resolve().parents[1]/'iosApp/iosApp.xcodeproj/project.pbxproj'


class DeviceFamily(unittest.TestCase):
    def test_every_configuration_targets_iphone_only(self):
        families = re.findall(r'TARGETED_DEVICE_FAMILY = ([^;]+);', PROJECT.read_text())
        self.assertTrue(families)
        self.assertEqual({'1'}, set(families))


if __name__ == '__main__':
    unittest.main()
