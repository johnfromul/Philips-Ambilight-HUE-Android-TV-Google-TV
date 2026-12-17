"""Use unprivileged fixtures to test how the app evaluates the helper's output."""
import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class AccessTest(unittest.TestCase):
    def test_uid_exit_timeout_and_revocation(self):
        with tempfile.TemporaryDirectory() as tmp:
            harness = Path(tmp) / 'Probe.java'
            harness.write_text(r"""package local.tv.hue;
import static local.tv.hue.RootAccess.Status.*;
public class Probe {
  static RootAccess.Status result(String fixture) throws Exception {
    return RootAccess.verify(new ProcessBuilder("sh","-c",fixture).start(),2000);
  }
  public static void main(String[] args) throws Exception {
    assert result("exit 13")==UNAVAILABLE;
    assert result("echo 0")==GRANTED;
    assert result("echo 0; exit 13")==UNAVAILABLE;
    assert result("echo 10000")==UNAVAILABLE;
    assert result("echo 01")==UNAVAILABLE;
    assert result("echo 0; echo 0")==UNAVAILABLE;
    assert result("exit 0")==UNAVAILABLE;
    Process slow = new ProcessBuilder("sleep","3").start();
    assert RootAccess.verify(slow,25)==TIMEOUT;
    assert slow.waitFor(1,java.util.concurrent.TimeUnit.SECONDS);
    assert result("printf 0")==GRANTED;
    assert result("exit 13")==UNAVAILABLE;
  }
}
""")
            subprocess.run(['javac','-d',tmp,str(SRC/'RootAccess.java'),str(harness)],check=True)
            subprocess.run(['java','-ea','-cp',tmp,'local.tv.hue.Probe'],check=True,timeout=10)
