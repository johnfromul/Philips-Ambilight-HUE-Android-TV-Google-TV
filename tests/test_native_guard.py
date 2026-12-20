import subprocess
import tempfile
import unittest
from pathlib import Path

class GuardTest(unittest.TestCase):
 def test_slow_v2_lease_and_single_recovery(self):
  with tempfile.TemporaryDirectory() as work:
   check=Path(work)/'Timeline.java'
   check.write_text("""package local.tv.hue;
class Timeline {
 // Inputs from a slow start, a lost lease and a service that stays inactive.
 static long simulate(long activeAt,long heldAt,long lostAt,long regainedAt,int expectedRetries) {
  NativeGuard guard=new NativeGuard();
  NativeGuard.Window window=new NativeGuard.Window(0);
  int retries=0;
  for(long ms=0;window.open(ms);ms+=350){
   boolean active=ms>=activeAt;
   int lease=ms>=heldAt&&(ms<lostAt||ms>=regainedAt)?NativeGuard.ACQUIRED:NativeGuard.FREE;
   if(window.stable(ms,lease,active)){
    assert retries==expectedRetries;
    return ms;
   }
   if(guard.sample(lease,active))retries++;
  }
  assert retries==expectedRetries;
  return -1;
 }
 public static void main(String[] args) {
  assert simulate(23318,23318,50000,50000,0)==28700;
  assert simulate(2000,2300,6800,9150,1)==14700;
  assert simulate(2000,2300,6800,50000,1)==-1;
  assert simulate(50000,0,50000,50000,0)==-1;
  assert simulate(0,50000,50000,50000,0)==-1;
  assert simulate(0,41000,50000,50000,0)==-1;
  assert simulate(0,0,50000,50000,0)==5250;
 }
}""")
   src=Path(__file__).resolve().parents[1]/'src/local/tv/hue/NativeGuard.java'
   subprocess.run(['javac','-d',work,src,src.with_name("PowerController.java"),check],check=True)
   subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Timeline'],check=True)

 def test_release_and_cancel(self):
  with tempfile.TemporaryDirectory() as work:
   check=Path(work)/'Check.java'
   check.write_text("""package local.tv.hue;
class Check {
 public static void main(String[] args)throws Exception {
  int[] nRead={0};
  assert NativeGuard.verify(()->{
   if(nRead[0]++==0)throw new java.net.SocketTimeoutException();
   return true;
  },()->{});
  assert nRead[0]==2;
  assert !NativeGuard.verify(()->false,()->{throw new AssertionError();});
  try{NativeGuard.verify(()->{throw new java.io.IOException();},()->{throw new AssertionError();});
      throw new AssertionError();}catch(java.io.IOException ok){}

  NativeGuard.Window w=new NativeGuard.Window(0);
  assert !w.stable(12500,2,false);
  assert !w.stable(23318,0,true);
  assert !w.stable(28517,0,true);
  assert w.stable(28518,0,true);
  assert !w.stable(29000,2,true);
  assert !w.stable(30000,0,true);
  assert !w.stable(34000,0,false);
  assert !w.stable(35000,0,true);
  assert !w.stable(40199,0,true);
  assert w.stable(40200,0,true);
  assert w.open(44999)&&!w.open(45000);
  assert !w.stable(45000,0,true);
  NativeGuard g=new NativeGuard();
  for(int n=0;n<10;n++)assert !g.sample(2,true);
  assert !g.sample(0,true);
  assert !g.sample(2,true);
  assert !g.sample(1,true);
  assert !g.sample(2,true);
  assert !g.sample(2,false);
  assert !g.sample(2,true);
  assert g.sample(2,true);
  assert !g.sample(0,true);
  for(int n=0;n<10;n++)assert !g.sample(2,true);
  for(boolean desired:new boolean[]{false,true}){
   String power=desired?"On":"Off";
   assert NativeGuard.safe(desired,power,"true",2,true);
   assert !NativeGuard.safe(desired,power,"true",2,false);
   assert !NativeGuard.safe(desired,power,"unknown",2,true);
   assert !NativeGuard.safe(desired,power,"true",1,true);
   assert !NativeGuard.safe(desired,power,"true",0,true);
   assert !NativeGuard.safe(desired,"unknown","true",2,true);
   assert !NativeGuard.safe(!desired,power,"true",2,true);
  }
  assert !NativeGuard.matches("a","1","b","1");
  assert !NativeGuard.matches("a","1","a","2");
  assert NativeGuard.matches("a","1","a","1");
 }
}""")
   src=Path(__file__).resolve().parents[1]/'src/local/tv/hue/NativeGuard.java'
   subprocess.run(['javac','-d',work,src,src.with_name("PowerController.java"),check],check=True)
   subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Check'],check=True)
