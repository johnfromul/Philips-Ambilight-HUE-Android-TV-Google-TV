package local.tv.hue;

/** The saved switch and the native service report are independent. */
final class NativeStopState {
 static final long GRACE_MS=15000;
 enum State { OFF, STARTING, ACTIVE, INACTIVE, STOPPING, UNKNOWN, ERROR, UNPAIRED }
 private long since=-1,waiting=-1,started=-1;
 static int focus(int saved,boolean start,boolean stop,boolean setup){
  if((saved==0&&start)||(saved==1&&stop)||(saved==2&&setup)||saved==3)return saved;
  return stop?1:start?0:setup?2:3;
 }
 static boolean allowSetup(boolean blocked,boolean recovery,boolean paired,String saved,String active){
  return !blocked&&(recovery||((!paired||"Off".equals(saved))&&!"true".equals(active)));
 }
 void started(long now){started=now;}
 State state(boolean paired,String saved,String active,long now){
  if(!paired)return State.UNPAIRED;
  if(!"On".equals(saved)&&!"Off".equals(saved))return State.ERROR;
  if("Off".equals(saved)||"true".equals(active))started=-1;
  if(!"true".equals(active)&&!"false".equals(active))return State.UNKNOWN;
  if("Off".equals(saved))return "true".equals(active)?State.STOPPING:State.OFF;
  if("true".equals(active))return State.ACTIVE;
  return started>=0&&now>=started&&now-started<GRACE_MS?State.STARTING:State.INACTIVE;
 }
 boolean retryStart(String saved,String active,boolean eligible,long now){
  if(!eligible||!"On".equals(saved)||!"false".equals(active)){waiting=-1;return false;}
  if(waiting<0||now<waiting)waiting=now;
  return now-waiting>=GRACE_MS;
 }
 void reset(){since=waiting=started=-1;}
 boolean retry(String saved,String active,long now){
  if(!"Off".equals(saved)||!"true".equals(active)){since=-1;return false;}
  if(since<0||now<since)since=now;
  return now-since>=GRACE_MS;
 }
}
