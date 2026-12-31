package local.tv.hue;

/** Serializes root sync and recovery within the app process. */
final class RootSessionGate {
 private static Object owner;
 private static long epoch;
 private static volatile Thread settling;
 // Register before releasing the streaming session. Never hold the gate
 // monitor while waiting for an observer which also checks the epoch.
 static void settleWhite(Runnable check){
  Thread task=new Thread(()->{
   try{check.run();}
   finally{clearSettling(Thread.currentThread());}
  },"HueOffWhiteCheck");
  settling=task;
  task.start();
 }
 private static synchronized void clearSettling(Thread task){if(settling==task)settling=null;}
 static boolean settlingWhite(){return settling!=null;}
 static boolean awaitWhite(java.util.function.BooleanSupplier cancelled)throws InterruptedException{
  Thread pending=settling;
  if(pending==null)return false;
  long until=System.nanoTime()+18000000000L;
  while(pending.isAlive()&&!cancelled.getAsBoolean()&&System.nanoTime()<until)pending.join(100);
  return true;
 }
 static synchronized long epoch(){return epoch;}
 static synchronized boolean idleSince(long expected){return owner==null&&epoch==expected;}
 static synchronized void claim(Object token){if(token==null||owner!=null)throw new IllegalStateException("Root session is busy");owner=token;epoch++;}
 static synchronized void release(Object token){if(owner==token)owner=null;}
 static synchronized boolean busy(){return owner!=null;}
}
