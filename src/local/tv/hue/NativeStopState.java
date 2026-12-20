package local.tv.hue;

/** The saved switch and the native service report are independent. */
final class NativeStopState {
 static final long STOP_GRACE_MS=15000,START_GRACE_MS=30000,REACTION_MS=10000;
 enum State { OFF, STARTING, RECOVERING, ACTIVE, REACTING, RETRY, INACTIVE, STOPPING, UNKNOWN, ERROR, UNPAIRED }
 private long since=-1,waiting=-1,started=-1,activeSince=-1;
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
  return started>=0&&now>=started&&now-started<START_GRACE_MS?State.STARTING:State.INACTIVE;
 }
 boolean retryStart(String saved,String active,boolean eligible,long now){
  if(!eligible||!"On".equals(saved)||!"false".equals(active)){waiting=-1;return false;}
  if(waiting<0||now<waiting)waiting=now;
  return now-waiting>=START_GRACE_MS;
 }
 State display(State state,boolean recovering,boolean eligible,boolean retry,long now){
  if(recovering){activeSince=-1;return State.RECOVERING;}
  if(state==State.ACTIVE){
   if(activeSince<0)activeSince=now;
   return now-activeSince<REACTION_MS?State.REACTING:state;
  }
  activeSince=-1;
  if(eligible&&(state==State.INACTIVE||state==State.STARTING))return retry?State.RETRY:State.STARTING;
  return state;
 }
 void reset(){since=waiting=started=activeSince=-1;}
 boolean retry(String saved,String active,long now){
  if(!"Off".equals(saved)||!"true".equals(active)){since=-1;return false;}
  if(since<0||now<since)since=now;
  return now-since>=STOP_GRACE_MS;
 }
}
