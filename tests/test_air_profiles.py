"""Air remains live through black input only on a verified Ambisleep transition."""
import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'

class AirProfilesTest(unittest.TestCase):
    def test_profiles(self):
        with tempfile.TemporaryDirectory() as d:
            probe = Path(d) / 'AirChecks.java'
            probe.write_text("""package local.tv.hue;
class AirChecks {
 public static void main(String[] args) {
  AirProfiles p=new AirProfiles();
  int[][] pixels=new int[10][3];
  assert AirProfiles.dimNeutral(pixels);
  pixels[9]=new int[]{0,1,0};
  assert !AirProfiles.dimNeutral(pixels);
  pixels[9]=new int[]{2048,2048,2048};
  assert !AirProfiles.dimNeutral(pixels);
  assert !p.confirmedOff(true,false,true);
  assert !p.confirmedOff(true,true,true);
  assert !p.confirmedOff(false,true,true);
  assert !p.confirmedOff(true,true,true);
  assert !p.confirmedOff(true,true,false);
  assert !p.confirmedOff(true,true,true);
  assert p.confirmedOff(true,true,true);
  assert AirProfiles.DEFAULT_SLEEP && !AirProfiles.DEFAULT_LOUNGE;
  assert !p.allowTransition(true,true,"Off","Off",10);
  assert p.update("true");
  assert !p.allowTransition(false,true,"Off","Off",20);
  assert !p.allowTransition(true,false,"Off","Off",30);
  assert !p.allowTransition(true,true,"On","Off",40);
  assert !p.allowTransition(true,true,"unknown","Off",50);
  assert p.allowTransition(true,true,"Off","Off",100);
  assert p.allowTransition(true,true,"Off","Off",59999);
  assert !p.allowTransition(true,true,"Off","Off",60100);
  assert !p.allowTransition(true,true,"Off","On",61000);
  assert p.allowTransition(true,true,"Off","Off",62000);
  assert p.update("unknown");
  assert !p.allowTransition(true,true,"Off","Off",62001);
  assert !AirProfiles.standby(false,true,"true");
  assert !AirProfiles.standby(true,false,"true");
  assert !AirProfiles.standby(true,true,"unknown");
  assert !AirProfiles.standby(true,true,"false");
  assert AirProfiles.standby(true,true,"true");
  assert AirProfiles.handover(false,true,"false",3999);
  assert !AirProfiles.handover(false,true,"false",4000);
  assert !AirProfiles.handover(true,true,"false",500);
  assert !AirProfiles.handover(false,false,"false",500);
  assert !AirProfiles.handover(false,true,"unknown",500);
 }
}
""")
            subprocess.run(['javac','-d',d,str(SRC/'AirProfiles.java'),str(probe)],check=True)
            subprocess.run(['java','-ea','-cp',d,'local.tv.hue.AirChecks'],check=True)
