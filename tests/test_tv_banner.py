"""Protect Android TV's wide home banner from a square drawable override."""
from pathlib import Path
import struct
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
A = "{http://schemas.android.com/apk/res/android}"


def size(path):
    header = path.read_bytes()[:24]
    if header[:8] != b"\x89PNG\r\n\x1a\n" or header[12:16] != b"IHDR":
        raise ValueError("Expected a PNG banner")
    return struct.unpack(">II", header[16:24])


class TvBanner(unittest.TestCase):
    def test_leanback_and_application_share_wide_banner(self):
        app = ET.parse(ROOT / "AndroidManifest.xml").find("application")
        launchers = [activity for activity in app.findall("activity")
                     if any(category.get(A+"name") == "android.intent.category.LEANBACK_LAUNCHER"
                            for category in activity.findall("intent-filter/category"))]
        self.assertTrue(launchers)
        for node in [app, *launchers]:
            self.assertEqual(node.get(A+"banner"), "@drawable/hue_banner")
        banner = ROOT / "res/drawable-xhdpi/hue_banner.png"
        self.assertEqual(list((ROOT / "res").glob("drawable*/hue_banner.*")), [banner])
        self.assertEqual(size(banner), (320, 180))

    def test_icon_keeps_atv8_compatibility_and_square_variant(self):
        for folder, target in [("values", "hue_banner"), ("values-v28", "hue_icon")]:
            item = ET.parse(ROOT / "res" / folder / "banner.xml").find("item[@name='tv_launcher_icon']")
            self.assertEqual(item.text, "@drawable/" + target)
        self.assertEqual(size(ROOT / "res/drawable-nodpi/hue_icon.png"), (512, 512))

    def test_tv_icon_alias_handles_classic_tiles_and_google_tv_circles(self):
        app = ET.parse(ROOT / "AndroidManifest.xml").find("application")
        self.assertEqual(app.get(A+"icon"), "@drawable/tv_launcher_icon")
        item = ET.parse(ROOT/"res/values-television/banner.xml").find("item[@name='tv_launcher_icon']")
        self.assertEqual(item.text, "@drawable/hue_banner")
        modern = ET.parse(ROOT/"res/values-television-v31/banner.xml").find("item[@name='tv_launcher_icon']")
        self.assertEqual(modern.text, "@drawable/hue_icon")
        for activity in app.findall('activity'):
            for entry in activity.findall("intent-filter"):
                if any(c.get(A+"name") == "android.intent.category.LEANBACK_LAUNCHER"
                       for c in entry.findall("category")):
                    self.assertEqual(activity.get(A+"icon"), "@drawable/tv_launcher_icon")
                    self.assertEqual(entry.get(A+"icon"), "@drawable/tv_launcher_icon")
