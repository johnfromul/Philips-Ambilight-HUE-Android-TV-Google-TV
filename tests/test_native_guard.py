import subprocess
import tempfile
import unittest
from pathlib import Path

class GuardTest(unittest.TestCase):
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
