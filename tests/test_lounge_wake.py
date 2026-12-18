import subprocess
import tempfile
import unittest
from pathlib import Path

class WakeTest(unittest.TestCase):
    def test_loss_budget(self):
        src = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'
        with tempfile.TemporaryDirectory() as d:
            probe = Path(d) / 'WakeTest.java'
            probe.write_text("""package local.tv.hue;
class WakeTest {
 public static void main(String[] args) {
  LoungeWake w=new LoungeWake();
  assert !w.drop(100,true);
  w.arm(100);
  assert !w.drop(99,true) && !w.drop(4600,false);
  assert w.drop(5100,true) && w.drop(5999,true) && !w.drop(6000,true);
  w.arm(12000);
  assert w.recovered(12005)==0;
  assert w.drop(15000,true);
  assert w.recovered(15040)==40 && w.recovered(15080)==0;
  assert !w.drop(15080,true);
  w.arm(18000);
  assert !w.drop(28000,true);
  w.arm(30000);
  for(int i=0;i<24;i++)assert w.drop(30001,true);
  assert !w.drop(30001,true);
 }
}
""")
            subprocess.run(['javac','-d',d,str(src/'LoungeWake.java'),str(probe)],check=True)
            subprocess.run(['java','-ea','-cp',d,'local.tv.hue.WakeTest'],check=True)
