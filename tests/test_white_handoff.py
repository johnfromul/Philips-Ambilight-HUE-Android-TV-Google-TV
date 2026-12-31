"""Exercise the same epoch and wait used when Ambilight is toggled quickly."""
import subprocess, tempfile, unittest
from pathlib import Path
src=Path(__file__).resolve().parents[1]/"src/local/tv/hue"
class WhiteHandoff(unittest.TestCase):
 def test_wait_before_snapshot(self):
  with tempfile.TemporaryDirectory() as work:
   h=Path(work)/'Handoff.java'
   h.write_text("""package local.tv.hue;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
class Handoff {
 public static void main(String[] args)throws Exception{
  AtomicInteger ct=new AtomicInteger(368);
  CountDownLatch running=new CountDownLatch(1),proceed=new CountDownLatch(1);
  assert !RootSessionGate.awaitWhite(()->false);
  Object owner=new Object();RootSessionGate.claim(owner);
  long original=RootSessionGate.epoch();
  RootSessionGate.settleWhite(()->{
   running.countDown();
   try{proceed.await();}catch(InterruptedException e){throw new AssertionError();}
   if(RootSessionGate.idleSince(original))ct.set(369);
  });
  RootSessionGate.release(owner);
  running.await();
  assert RootSessionGate.awaitWhite(()->true);
  assert ct.get()==368;
  Thread on=new Thread(()->{
   try{RootSessionGate.awaitWhite(()->false);}catch(InterruptedException e){throw new AssertionError();}
   RootSessionGate.claim(owner);
  });
  on.start();Thread.sleep(150);
  assert !RootSessionGate.busy()&&on.isAlive();
  proceed.countDown();on.join(2000);
  assert !on.isAlive()&&ct.get()==369&&RootSessionGate.busy();
  assert !RootSessionGate.idleSince(original);
  RootSessionGate.release(owner);
  assert !RootSessionGate.awaitWhite(()->false);
 }
}""")
   subprocess.run(['javac','-d',work,str(src/'RootSessionGate.java'),str(h)],check=True)
   subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Handoff'],check=True,timeout=5)
