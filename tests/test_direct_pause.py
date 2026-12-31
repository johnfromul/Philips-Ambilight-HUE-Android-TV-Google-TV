import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class DirectPauseTests(unittest.TestCase):
    def test_resume_and_black_frames(self):
        with tempfile.TemporaryDirectory() as work:
            harness = Path(work) / "PauseHarness.java"
            harness.write_text("""package local.tv.hue;
import static local.tv.hue.DirectPause.*;
import static local.tv.hue.DirectPause.Decision.*;
public class PauseHarness {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  check(airOff("Off","Off",false,false,false));
  for(String missing:new String[]{"On","unknown",null}){
   check(!airOff(missing,"Off",false,false,false));
   check(!airOff("Off",missing,false,false,false));
  }
  check(!airOff("Off","Off",true,false,false));
  check(!airOff("Off","Off",false,true,false));
  check(!airOff("Off","Off",false,false,true));
  check(decide(true,false,false,false,"Off","On",false)==RESUME);
  check(decide(false,false,false,false,"Off","On",false)==CANCEL);
  check(decide(true,true,false,false,"Off","On",false)==CANCEL);
  check(decide(true,false,true,false,"Off","On",false)==CANCEL);
  check(decide(true,false,false,true,"Off","On",false)==CANCEL);
  check(decide(true,false,false,false,"On","On",false)==CANCEL);
  check(decide(true,false,false,false,"unknown","On",false)==WAIT);
  check(decide(true,false,false,false,"Off","On",true)==WAIT);
  for(String ambilight:new String[]{"Off","unknown",null})
   check(decide(true,false,false,false,"Off",ambilight,false)==WAIT);
  for(String why:new String[]{"screen_not_interactive","ambilight_off"}){
   check(needsBlack(why,true,false,false));
   check(!needsBlack(why,false,false,false));
   check(!needsBlack(why,true,true,false));
   check(!needsBlack(why,true,false,true));
  }
  for(String why:new String[]{"requested","native_sync_enabled","bridge_owner_changed","air_frames_lost","lounge"})
   check(!needsBlack(why,true,false,false));
  for(int n=1;n<=10;n++){
   EntertainmentMapping.Entry[] map=new EntertainmentMapping.Entry[n];
   for(int i=0;i<n;i++)map[i]=new EntertainmentMapping.Entry(19-i,i+1,i+1);
   int[] calls={0};
   check(sendBlack(pixels->{
    HueStreamV2Frame.Channel[] channels=EntertainmentMapping.channels(map,pixels);
    check(channels.length==map.length);
    for(int i=0;i<channels.length;i++){
     HueStreamV2Frame.Channel c=channels[i];
     check(c.id==19-i&&c.red==0&&c.green==0&&c.blue==0);
    }
    return ++calls[0]>2;
   })==4&&calls[0]==6);
  }
  int[] count={0};
  check(sendBlack(p->{count[0]++;return false;})==0&&count[0]==6);
  try{sendBlack(p->{throw new java.io.IOException();});throw new AssertionError();}
  catch(java.io.IOException expected){}
 }
}""")
            files = [SRC / (name + ".java") for name in
                     ("DirectPause", "EntertainmentMapping", "HueStreamV2Frame")]
            subprocess.run(["javac", "-d", work, *files, harness], check=True)
            subprocess.run(["java", "-cp", work, "local.tv.hue.PauseHarness"], check=True)
