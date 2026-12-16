from pathlib import Path
import subprocess
import tempfile
import unittest


class DevelopmentUpdates(unittest.TestCase):
    def test_release_order_and_channel_filter(self):
        source = Path(__file__).resolve().parents[1] / 'src/local/tv/hue/UpdateVersion.java'
        with tempfile.TemporaryDirectory() as work:
            harness = Path(work) / 'UpdateHarness.java'
            harness.write_text('''package local.tv.hue;
class UpdateHarness {
    private static void check(boolean expected) {
        if (!expected) throw new AssertionError();
    }
    public static void main(String[] args) {
        check(!UpdateVersion.eligible("hue-notifications-v1.0.0", false, false));
        check(!UpdateVersion.eligible("hue-notifications-v1.0.0", false, true));
        check(UpdateVersion.compare("v1.15-test36", "1.15-test35") > 0);
        check(UpdateVersion.eligible("v1.15-test36", true, true));
        check(!UpdateVersion.eligible("v1.15-test36", true, false));
        check(UpdateVersion.preview("1.15-test26a"));
        check(UpdateVersion.compare("v1.15-test27", "1.15-test26a") > 0);
        check(UpdateVersion.compare("v1.15-test26a", "1.15-test26") > 0);
        check(UpdateVersion.compare("v1.15-test10", "1.15-test9") > 0);
        check(UpdateVersion.compare("v1.15", "1.15-test27") > 0);
        check(UpdateVersion.compare("v1.12", "1.15-test27") < 0);
        check(UpdateVersion.compare("v1.15-test27", "1.15-test27") == 0);
        check(UpdateVersion.eligible("v1.15-test27", true, true));
        check(!UpdateVersion.eligible("v1.15-test27", true, false));
        check(!UpdateVersion.eligible("v1.15-test27", false, false));
        check(!UpdateVersion.eligible("v1.15-legacy7", true, true));
        check(!UpdateVersion.eligible("v1.15-test27-v3-diagnostic", true, true));
        check(UpdateVersion.eligible("v1.15", false, true));
        check(UpdateVersion.eligible("v1.15", false, false));
    }
}''')
            subprocess.run(['javac', '-d', work, str(source), str(harness)], check=True)
            subprocess.run(['java', '-cp', work, 'local.tv.hue.UpdateHarness'], check=True)
