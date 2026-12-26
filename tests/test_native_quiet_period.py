from pathlib import Path
import tempfile
import subprocess
import unittest

SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'

class NativeReleaseTests(unittest.TestCase):
 def test_continuous_release_and_cancellation(self):
  with tempfile.TemporaryDirectory() as d:
   j=Path(d)/'Release.java'
   j.write_text('''package local.tv.hue;
class Release {
 public static void main(String[] args){
  assert NativeQuietPeriod.priorBoot(221,222,0,0);
  assert !NativeQuietPeriod.priorBoot(222,222,1,100000);
  assert !NativeQuietPeriod.priorBoot(223,222,1,100000);
  assert !NativeQuietPeriod.priorBoot(-1,222,1,100000);
  assert !NativeQuietPeriod.priorBoot(-2,-1,1,100000);
  assert !NativeQuietPeriod.priorBoot(-2,222,0,100000);
  assert !NativeQuietPeriod.priorBoot(-2,222,90000,100000);
  assert NativeQuietPeriod.priorBoot(-2,222,1000,100000);
  NativeQuietPeriod cold=new NativeQuietPeriod(10,0,0);
  assert cold.coldValid(3510,0,0,true,true,true);
  assert !cold.coldValid(3510,1,0,true,true,true);
  assert !cold.coldValid(3510,0,1,true,true,true);
  assert !cold.coldValid(3510,0,0,false,true,true);
  assert !cold.coldValid(3510,0,0,true,false,true);
  assert !cold.coldValid(3510,0,0,true,true,false);
  assert !cold.coldValid(9,0,0,true,true,true);
  assert !cold.valid(3510,0,0,true,true,true);
  long off=(31L<<2)|2, service=21;
  NativeQuietPeriod p=new NativeQuietPeriod(2892,off,service);
  assert p.remaining(5000)==1392;
  assert p.remaining(6391)==1;
  assert p.remaining(6392)==0;
  assert p.remaining(11048)==0;
  assert p.valid(6392,off,service,true,true,true);
  assert !p.valid(2800,off,service,true,true,true);
  assert !p.valid(6392,off+4,service,true,true,true);
  assert !p.valid(6392,off,service+4,true,true,true);
  assert !p.valid(6392,off,service,false,true,true);
  assert !p.valid(6392,off,service,true,false,true);
  assert !p.valid(6392,off,service,true,true,false);
  assert !new NativeQuietPeriod(1,0,service).valid(2,0,service,true,true,true);
  assert !new NativeQuietPeriod(1,5,service).valid(2,5,service,true,true,true);
 }
}''')
   subprocess.run(['javac','-d',d,SRC/'NativeQuietPeriod.java',j],check=True)
   subprocess.run(['java','-ea','-cp',d,'local.tv.hue.Release'],check=True)

 def test_stop_observes_without_overwriting_manual_lights(self):
  code=(SRC/'NativeSession.java').read_text()
  stop=code[code.index('static void stop('):]
  self.assertNotIn('restorer.restore(',stop)
  self.assertIn('matchesSnapshot(',stop)
  self.assertIn('observeStop(',stop)
  main=(SRC/'MainActivity.java').read_text()
  self.assertLess(main.index('tv.guardRelease('),main.index('NativeSession.capture('))
  api=(SRC/'TvApiClient.java').read_text()
  self.assertLess(api.index('releaseCheck.check()'),api.index('output.write(packet'))
