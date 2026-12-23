"""Known Philips profiles, scoped transition diagnostics and the native handoff clock."""
from pathlib import Path
import tempfile
import subprocess
import unittest

SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'

class HandoffTest(unittest.TestCase):
 def run_case(self,case):
  with tempfile.TemporaryDirectory() as work:
   check=Path(work)/'ProfileTest.java'
   check.write_text("""package local.tv.hue;
class NativeObservation {
 static boolean current(long token){return token==5;}
}
class ProfileTest {
 public static void main(String[] args)throws Exception{
 """+case+"""
 }
}""")
   files=['NativeGuard','PowerController','NativeHandoff','EntertainmentLease','PhilipsRead','NativeTiming']
   subprocess.run(['javac','-d',work,*[SRC/(f+'.java') for f in files],check],check=True)
   subprocess.run(['java','-ea','-cp',work,'local.tv.hue.ProfileTest'],check=True)

 def test_firmware_pair(self):
  self.run_case("""
  String fw="TPM231WW_R.201.100.107.002",so=NativeGuard.JNI107,apk=NativeGuard.APK107;
  assert NativeGuard.pair107(fw,so,apk);
  assert !NativeGuard.pair107(fw+"0",so,apk);
  assert !NativeGuard.pair107(fw,so.substring(1),apk);
  assert !NativeGuard.pair107(fw,so,"");
  assert !NativeGuard.pair107(fw,so,"0e865164982b371e24496a543c3c79670a51e96f2d1cbc41c0e8011b2ff197f4");
  """)

 def test_release(self):
  self.run_case("""
  NativeHandoff.stopped("abcd",4,50);
  assert NativeHandoff.age("abcd",100)<0;
  NativeHandoff.stopped("abcd",5,1000);
  assert NativeHandoff.age("abcd",999)<0;
  assert NativeHandoff.age("ABCD",1020)==20;
  assert NativeHandoff.age("other",1020)<0;
  assert NativeHandoff.age("abcd",10500)<0;
  for(int n=1;n<9;n++){
   assert NativeHandoff.delay(EntertainmentLease.Owner.OTHER,n,100)==0;
   assert NativeHandoff.delay(EntertainmentLease.Owner.FREE,n,100)==0;
   assert NativeHandoff.delay(EntertainmentLease.Owner.UNKNOWN,n,100)==(n==1?600:0);
   assert NativeHandoff.delay(EntertainmentLease.Owner.OURS,n,-1)==(n==1?600:0);
   assert NativeHandoff.delay(EntertainmentLease.Owner.OURS,n,100)==(n<6?600:0);
  }
  assert NativeHandoff.delay(EntertainmentLease.Owner.OURS,2,9000)==0;
  """)

 def test_optional_timing(self):
  self.run_case("""
  assert PhilipsRead.statusKeys().length==9;
  for(PhilipsRead.Key key:PhilipsRead.statusKeys())assert key!=PhilipsRead.Key.IMMERSION;
  assert PhilipsRead.snapshot(k->10,new PhilipsRead.Key[]{PhilipsRead.Key.IMMERSION}).startsWith("OK 122=10 ");
  try{PhilipsRead.snapshot(k->11,new PhilipsRead.Key[]{PhilipsRead.Key.IMMERSION});throw new AssertionError();}
  catch(java.io.IOException expected){}
  assert NativeTiming.transition(-1,1,true)==-1 && NativeTiming.transition(1,4,false)==-1;
  int[] rise={18,14,10,11,9,6,5,4,3}, fall={29,22,16,18,14,10,8,6,5};
  int i=0;
  for(int level:new int[]{2,6,10})for(int y=1;y<=3;y++){
   assert NativeTiming.transition(level,y,false)==rise[i]*100;
   assert NativeTiming.transition(level,y,true)==fall[i]*100;i++;
  }
  """)
