package local.tv.hue;

import java.net.SocketTimeoutException;
import java.util.concurrent.TimeUnit;

/** One socket owner, one Hue writer. Never queue frames from an earlier scene. */
final class JointSpaceFrames extends Thread {
 interface Input {
  int[][][] read(boolean reopen) throws Exception;
  void cancel();
  void close();
 }
 static final long LIMIT_MS=10000;
 private static final long PERIOD=40_000_000L;
 private final Input input;
 private final String id;
 private volatile boolean closed;
 private int[][][] latest;
 private Exception fatal;
 private long last,held;
 private int failures;
 private boolean reported;
 JointSpaceFrames(Input input,String id){
  super("direct-jointspace-reader");
  this.input=input;this.id=id;
 }
 private static long now(){return System.nanoTime()/1_000_000L;}
 private static DirectTvApiSource.Disconnected expired(){
  return new DirectTvApiSource.Disconnected(new SocketTimeoutException("JointSpace colour deadline"));
 }
 // Access to the slot is short. No socket operation takes place under this lock.
 private final Object slot=new Object();
 int[][][] take()throws Exception{
  int[][][] frame;
  String event=null,detail=null;
  synchronized(slot){
   if(last==0&&fatal==null&&!closed){
    long until=now()+1000;
    for(long wait=1000;last==0&&fatal==null&&!closed&&wait>0;wait=until-now())slot.wait(wait);
   }
   if(closed)throw new InterruptedException();
   if(fatal!=null)throw fatal;
   long age=now()-last;
   if(last==0||age>=LIMIT_MS){
    frame=null;event="direct.joint.expired";detail="age_ms="+(last==0?-1:age)+" held="+held+" errors="+failures;
   }else if((frame=latest)==null){
    held++;
    if(!reported&&age>=200){
     reported=true;
     event="direct.joint.hold";detail="age_ms="+age+" limit_ms="+LIMIT_MS;
    }
   }else{latest=null;held=0;}
  }
  if(event!=null)Diagnostics.event(id,event,detail);
  if("direct.joint.expired".equals(event))throw expired();
  return frame;
 }
 void shutdown(){
  synchronized(slot){closed=true;latest=null;slot.notifyAll();}
  interrupt();
  input.cancel();
 }
 @Override public void run(){
  try{
   boolean reopen=false;
   while(!closed){
    long start=System.nanoTime();
    try{
     int[][][] value=input.read(reopen);
     String resumed=null;
     synchronized(slot){
      if(closed)return;
      long t=now(),gap=t-last;
      if(last!=0&&gap>=LIMIT_MS)throw expired();
      if(reported||failures>0||last!=0&&gap>=200)
       resumed="gap_ms="+gap+" held="+held+" errors="+failures;
      latest=value;last=t;held=0;failures=0;reported=false;reopen=false;
      slot.notifyAll();
     }
     if(resumed!=null)Diagnostics.event(id,"direct.joint.resumed",resumed);
    }catch(DirectTvApiSource.Disconnected e){
     if(closed)return;
     int attempt;
     synchronized(slot){
      if(last==0||now()-last>=LIMIT_MS)throw e;
      attempt=++failures;
     }
     long delay=Math.min(1000,100L<<Math.min(4,attempt-1));
     Diagnostics.event(id,"direct.joint.retry","attempt="+attempt+" delay_ms="+delay+" cause="+e.getCause().getClass().getSimpleName());
     reopen=true;
     Thread.sleep(delay);
     continue;
    }
    long remaining=PERIOD-(System.nanoTime()-start);
    if(remaining>0)TimeUnit.NANOSECONDS.sleep(remaining);
   }
  }catch(Exception e){
   synchronized(slot){if(!closed)fatal=e;slot.notifyAll();}
  }finally{input.close();}
 }
}
