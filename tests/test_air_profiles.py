"""Air profile transitions and independent menu check triggers."""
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
  // Session started with a stale OFF, including a ten-minute black scene.
  for(int i=0;i<120;i++)assert !p.needsOffCheck("Off",i!=1,5000L*i);
  assert !p.needsOffCheck("On",false,600000);
  assert !p.needsOffCheck("Off",false,605000);
  assert !p.needsOffCheck("Off",true,610000);
  assert p.needsOffCheck("Off",true,615000);
  assert !p.needsOffCheck("Off",true,619000); // only one check per edge
  // A stale OFF during colour must not arm a movie blackout minutes later.
  assert !p.needsOffCheck("On",false,620000);
  assert !p.needsOffCheck("Off",false,625000);
  assert !p.needsOffCheck("Off",true,655000);
  assert !p.needsOffCheck("Off",true,660000);
  for(String interruption:new String[]{"unknown","reset","colour","On"}){
   assert !p.needsOffCheck("On",true,700000);
   assert !p.needsOffCheck("Off",true,705000);
   if("reset".equals(interruption))p.resetExternal();
   else if("colour".equals(interruption))assert !p.needsOffCheck("Off",false,710000);
   else assert !p.needsOffCheck(interruption,true,710000);
   assert !p.needsOffCheck("Off",true,715000);
  }
  assert !p.needsOffCheck("On",false,720000);
  assert !p.needsOffCheck("Off",true,725000);
  assert p.needsOffCheck("Off",true,730000);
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
