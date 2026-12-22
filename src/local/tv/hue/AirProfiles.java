package local.tv.hue;

/** Philips service state is separate from the panel, selected style and pixel colour. */
final class AirProfiles {
 static final String SLEEP="ambisleep_sync", LOUNGE="lounge_sync";
 static final boolean DEFAULT_SLEEP=true, DEFAULT_LOUNGE=false;
 static final long TRANSITION_MS=60000;
 private long offSince=-1;
 private boolean sleep;

 boolean update(String sleepFlag){
  boolean s="true".equals(sleepFlag);
  boolean changed=sleep!=s;
  if(!s)clearTransition();
  sleep=s;
  return changed;
 }
 private void clearTransition(){offSince=-1;}
 boolean sleeping(){return sleep;}
 // A running Air stream can carry black pixels for the first part of Ambisleep.
 // Only tolerate a temporary style Off. Never suppress the native Hue guard.
 boolean allowTransition(boolean enabled,boolean fresh,String nativePower,String power,long now){
  if(!"Off".equals(power)){if("On".equals(power))clearTransition();return false;}
  if(!enabled||!sleep||!fresh||!"Off".equals(nativePower))return false;
  if(offSince<0)offSince=now;
  return now>=offSince&&now-offSince<TRANSITION_MS;
 }
 // Neutral frames only prompt a check. They cannot establish that the LEDs are off.
 static boolean dimNeutral(int[][] zones){
  if(zones==null||zones.length!=10)return false;
  for(int[] rgb:zones){
   if(rgb==null||rgb.length!=3||rgb[0]>1024||rgb[0]!=rgb[1]||rgb[1]!=rgb[2])return false;
  }
  return true;
 }
 // OLED909 can report static OFF from both legacy endpoints during video.
 // Even a recent ON -> OFF edge can be signal loss. Request a separate
 // menu check once per edge, allowing a brief fade before neutral frames.
 private long lastOn=-1;
 private boolean pendingOff;
 void resetExternal(){lastOn=-1;pendingOff=false;}
 boolean needsOffCheck(String power,boolean dark,long now){
  if("On".equals(power)){
   lastOn=now;pendingOff=false;return false;
  }
  if(!"Off".equals(power)||lastOn<0||now<lastOn||now-lastOn>20000){
   resetExternal();return false;
  }
  if(pendingOff&&dark){resetExternal();return true;}
  pendingOff=dark;
  return false;
 }
 // Philips enters standby before it starts Lounge. Keep the existing stream
 // only during a bounded handover, never start a new one without confirmation.
 static boolean handover(boolean confirmed,boolean fresh,String flag,long elapsed){
  return !confirmed&&fresh&&"false".equals(flag)&&elapsed>=0&&elapsed<4000;
 }
 static boolean standby(boolean air,boolean enabled,String loungeFlag){
  return air&&enabled&&"true".equals(loungeFlag);
 }
}
