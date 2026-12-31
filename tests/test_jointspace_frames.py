"""Exercise the actual one-slot handoff with an independent, blocked producer."""
from pathlib import Path
import tempfile,subprocess,unittest
SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
class JointFrames(unittest.TestCase):
 def test_stream(self):
  with tempfile.TemporaryDirectory() as tmp:
   p=Path(tmp)
   (p/'JointSpaceFrames.java').write_text((SRC/'JointSpaceFrames.java').read_text().replace('return System.nanoTime()/1_000_000L;', 'return Proof.time;'))
   (p/'Proof.java').write_text(r"""
package local.tv.hue;
import java.io.*;
import java.util.concurrent.*;
class Diagnostics {static void event(String a,String b,String c){}}
class DirectTvApiSource {static final class Disconnected extends IOException{
 Disconnected(IOException e){super(e);}
}}
class Proof implements JointSpaceFrames.Input {
 static volatile long time=100;
 BlockingQueue<Integer> q=new LinkedBlockingQueue<>();
 volatile int reads,closes,reopens;
 boolean cancelled;
 public int[][][] read(boolean reopen)throws Exception{
  if(reopen)reopens++;
  reads++;
  int n=q.take();
  if(n==-1)throw new DirectTvApiSource.Disconnected(new java.net.SocketException());
  if(n==-2)throw new IOException("invalid topology");
  return new int[][][]{{{n,0,0}}};
 }
 public void cancel(){cancelled=true;}
 public void close(){closes++;}
 void await(int n)throws Exception{
  for(int i=0;i<500&&reads<n;i++)Thread.sleep(5);
  assert reads>=n;
 }
 void test(int mode)throws Exception{
  JointSpaceFrames f=new JointSpaceFrames(this,"test");
  f.start();
  try{
   if(mode==0){
    q.add(-1);
    try{f.take();throw new AssertionError();}catch(DirectTvApiSource.Disconnected expected){}
    return;
   }
   q.add(1); assert f.take()[0][0][0]==1;
   await(2);
   if(mode==1){
    for(int i=1;i<250;i++){time+=40;assert f.take()==null;}
    time+=40;
    try{f.take();throw new AssertionError();}catch(DirectTvApiSource.Disconnected expected){}
   }else if(mode==2){
    time+=7500;q.add(-1);q.add(-1);q.add(7);q.add(9);await(6);
    assert f.take()[0][0][0]==9&&reopens==2;
    assert f.take()==null;
   }else if(mode==3){
    q.add(-2);f.join(1000);
    try{f.take();throw new AssertionError();}catch(IOException e){assert e.getMessage().equals("invalid topology");}
   }else if(mode==4){
    time+=10005;q.add(2);f.join(1000);
    try{f.take();throw new AssertionError();}catch(DirectTvApiSource.Disconnected expected){}
   }
  }finally{f.shutdown();f.join(500);assert !f.isAlive()&&cancelled&&closes==1;}
 }
 public static void main(String[] args)throws Exception{for(int i=0;i<=5;i++)new Proof().test(i);}
}
""")
   subprocess.run(['javac','-d',tmp,*p.glob('*.java')],check=True)
   subprocess.run(['java','-ea','-cp',tmp,'local.tv.hue.Proof'],timeout=12,check=True)
 def test_held_frames_dont_extend_status(self):
  s=(SRC/'RootSyncService.java').read_text()
  self.assertIn('if(jointSource!=null&&!jointSource.holding()&&engine.delivered()>beforeSend)',s)
  self.assertLess(s.index('String bridgeStop=ownership.stopReason()'),s.index('engine.tickUnlessPaused(pause)'))
  self.assertLess(s.index('jointSource.stopStreaming()'),s.index('engine.stop(normal,dark'))
