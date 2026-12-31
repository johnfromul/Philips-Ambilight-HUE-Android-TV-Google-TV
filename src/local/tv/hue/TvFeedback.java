package local.tv.hue;

/** Presentation choices only. Never used to authorize pairing, streaming or a retry. */
final class TvFeedback {
 private TvFeedback(){}
 static boolean legacy(String firmware){
  return firmware!=null&&firmware.matches("(?i)TPM191E([._-].*)?");
 }
 static boolean remotePin(String firmware,String model){
  return legacy(firmware)||((firmware==null||firmware.trim().isEmpty())&&"TPM191E".equalsIgnoreCase(model));
 }
 static boolean preferPc(String firmware,String failure){
  return !legacy(firmware)&&("pin_timeout".equals(failure)||"pin_cancelled".equals(failure));
 }
 static boolean switchOnly(String firmware,String saved,NativeStopState.State state){
  return legacy(firmware)&&state==NativeStopState.State.UNKNOWN&&("On".equals(saved)||"Off".equals(saved));
 }
 // A wizard may read the virtual receiver and test its LED without writing configured=1.
 // Keep this evidence separate from the persisted configured bit, scoped to one setup visit.
 static boolean finishSetup(boolean legacy,boolean directWizard,boolean paused,boolean confirmed,boolean detected){
  return legacy&&directWizard&&paused&&(confirmed||detected);
 }
 static final class Receiver {
  private long readAt=-1;
  private boolean detected;
  synchronized boolean detected(){return detected;}
  synchronized boolean observe(String method,String route,long now){
   boolean before=detected;
   if("GET".equals(method)&&"/1/ambiair/multicast/config".equals(route)){
    readAt=now;
   }else if("POST".equals(method)){
    if("/1/ambiair/multicast/clearkey".equals(route)||"/1/ambiair/multicast/configured".equals(route)){
     detected=false;
     readAt=-1;
    }else if("/1/ambiair/light/state".equals(route)&&readAt>=0&&now>=readAt&&now-readAt<=30000){
     detected=true;
     readAt=-1;
    }
   }
   return detected!=before;
  }
 }
}
