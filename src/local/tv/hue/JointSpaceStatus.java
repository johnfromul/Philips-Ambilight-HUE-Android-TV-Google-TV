package local.tv.hue;

/**
 * Per running JointSpace session. All times are elapsedRealtime milliseconds.
 * Only a successful status read resets the deadline. Colour traffic can justify
 * a bounded extension but cannot establish that the native Hue switch is off.
 */
final class JointSpaceStatus {
 static final long NORMAL_MS=15000, LIVE_MS=45000;
 // Native Hue and Ambilight each have a 2500 ms read budget.
 static final long READ_MS=5500;
 // One monitor thread. Back off for the next 30 s if a status call is
 // expensive or the frame worker stalls, even if the image is static.
 private long slowUntil;
 synchronized long pollDelay(long now,boolean recovered){
  if(recovered||checking<0||now-checking>=800||lastFrame<0||now-lastFrame>=500)
   slowUntil=now+30000;
  return now<slowUntil?5000:2000;
 }
 private long verified,checking=-1,lastFrame=-1,lastChange=-1,lastLive=-1;
 enum Decision {OK, LIVE, FINISH_READ, EXPIRED}

 JointSpaceStatus(long now){verified=now;}
 synchronized void begin(long now){checking=now;}
 synchronized void finish(){checking=-1;}
 synchronized void verified(long now){verified=now;checking=lastLive=-1;}

 // Called by the frame worker only after the Bridge transport accepted the frame.
 synchronized void delivered(long now,boolean changed){
  if(lastFrame>=0&&now-lastFrame>=500)slowUntil=now+30000;
  lastFrame=now;
  if(changed)lastChange=now;
 }

 synchronized Decision evaluate(long now,boolean owned){
  long age=now-verified;
  if(age<NORMAL_MS)return Decision.OK;
  boolean live=owned&&lastFrame>=0&&now-lastFrame<=1000&&lastChange>=0&&now-lastChange<=5000;
  long limit=live?LIVE_MS:NORMAL_MS;
  if(age<limit){
   lastLive=now;
   return Decision.LIVE;
  }
  // Only the check already running at the deadline can finish. A subsequent
  // retry, a hung read or more colour frames must not renew this allowance.
  // If motion stopped during the extended window, honour the read that
  // was already in progress while the stream was still considered live.
  if(checking>=verified&&(checking-verified<limit||checking<=lastLive)&&now-checking<READ_MS)
   return Decision.FINISH_READ;
  return Decision.EXPIRED;
 }
}
