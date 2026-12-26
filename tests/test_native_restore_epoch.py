import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class NativeRestoreEpochTests(unittest.TestCase):
    def test_native_session_identity(self):
        with tempfile.TemporaryDirectory() as work:
            runner = Path(work) / "RestoreCheck.java"
            runner.write_text("""
package local.tv.hue;
public class RestoreCheck {
 public static void main(String[] args) {
  long first=(0x04000002L<<2)|1;
  long inactive=(0x05000004L<<2)|2;
  long resumed=(0x04000006L<<2)|1;
  assert NativeRestoreEpoch.skipReason(first,first)==null;
  assert "session_changed".equals(NativeRestoreEpoch.skipReason(first,resumed));
  assert "session_inactive_or_unknown".equals(NativeRestoreEpoch.skipReason(first,inactive));
  assert "session_inactive_or_unknown".equals(NativeRestoreEpoch.skipReason(first,0));
  assert "session_unconfirmed".equals(NativeRestoreEpoch.skipReason(0,resumed));
  assert "session_unconfirmed".equals(NativeRestoreEpoch.skipReason(inactive,inactive));
  assert !NativeRestoreEpoch.active(-3);
  assert NativeRestoreEpoch.skipReason(first,first+(1L<<32))!=null;
 }
}
""")
            subprocess.run(["javac", "-d", work, SRC / "NativeRestoreEpoch.java", runner], check=True)
            subprocess.run(["java", "-ea", "-cp", work, "local.tv.hue.RestoreCheck"], check=True)
