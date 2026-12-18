"""Use the OLED909 wire format with a fake clock and no Android permissions."""
from pathlib import Path
import tempfile
import subprocess
import unittest

SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'

class PhilipsTest(unittest.TestCase):
 def test_philips(self):
  with tempfile.TemporaryDirectory() as d:
   src=(SRC/'PhilipsStatus.java').read_text()
   test=Path(d)/'Probe.java'
   test.write_text('''package local.tv.hue;
import java.util.regex.*;
class SystemClock {static long elapsedRealtime(){return 10;}}
'''+src[src.index('final class PhilipsStatus'):src.index(' static boolean enabled')]+'}\n'+'''
class Probe {
 public static void main(String[] args)throws Exception{
  String line="OK 577=1 575=1 120=0 688=1 689=111 699=0 695=0 1433=0 1464=101 batch_us=[111, 330, 420]";
  PhilipsStatus value=PhilipsStatus.parse(line);
  assert value.configured&&value.air&&!value.hue&&value.light&&value.style==111&&value.music==101;
  assert PhilipsStatus.parse(line.replace("120=0","120=1")).hue;
  assert !PhilipsStatus.parse(line.replace("688=1","688=0")).light;
  assert PhilipsStatus.parse(line.replace("1433=0","1433=1")).style!=111;
  String ai=line.replace("1433=0","1433=1");
  assert PhilipsStatus.parse(ai.replace(" batch_us"," mode=2 batch_us")).style==2;
  assert PhilipsStatus.parse(ai.replace(" batch_us"," mode=255 batch_us")).style==-1;
  assert PhilipsStatus.parse(line.replace(" batch_us"," mode=2 batch_us")).style==111;
  assert PhilipsStatus.parse(ai.replace(" batch_us"," mode=111 batch_us")).style==111;
  for(String invalid:new String[]{null,"",line+" tail",line.replace("688=1","688=2"),
   line.replace("575=1 ",""),line.replace("120=0","120=-1"),line.replace("111","123456789012345")})
    assert PhilipsStatus.parse(invalid)==null;
  try{
   int[] i={0};
   PhilipsRead.snapshot(key -> i[0]++,new PhilipsRead.Key[]{PhilipsRead.Key.HUE});
   throw new AssertionError();
  }catch(java.io.IOException expected){}
 }
}
''')
   subprocess.run(['javac','-d',d,str(test),str(SRC/'PhilipsRead.java')],check=True)
   subprocess.run(['java','-ea','-cp',d,'local.tv.hue.Probe'],check=True)
