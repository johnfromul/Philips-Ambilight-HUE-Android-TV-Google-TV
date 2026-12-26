package local.tv.hue;

import android.content.Context;

/** Direct Sync needs native Hue to be off and Ambilight to be on.
 * Air alone supplies colours, never the state of the native Hue switch. */
final class DirectStatus {
 final String nativePower,ambilight;
 final boolean unverified;
 private DirectStatus(String nativePower,String ambilight){
  this(nativePower,ambilight,false);
 }
 private DirectStatus(String nativePower,String ambilight,boolean unverified){
  this.nativePower=nativePower;this.ambilight=ambilight;this.unverified=unverified;
 }
 boolean nativeClear(){return unverified||"Off".equals(nativePower);}
 boolean ambilightActive(){return unverified||"On".equals(ambilight);}
 static DirectStatus whileWaiting(Context c,String id,boolean retry)throws Exception{
  return read(c,id,retry,null,true);
 }
 static DirectStatus read(Context c,String id,boolean retry,PhilipsSession session)throws Exception{
  return read(c,id,retry,session,false);
 }
 private static DirectStatus read(Context c,String id,boolean retry,PhilipsSession session,boolean awaitingAmbilight)throws Exception{
  if(TvApiClient.legacyTv()){
   if(!LegacySyncGuard.allowed(c))throw new java.io.IOException("Unverified legacy synchronization is not enabled");
   TvApiClient tv=new TvApiClient(c,id);
   tv.openMeasuredStream();
   try{tv.readFrame(false).getJSONObject("layer1");}
   finally{tv.closeMeasuredStream();}
   Diagnostics.event(id,"direct.status.unverified","native_hue=unknown ambilight=unknown");
   return new DirectStatus("unknown","unknown",true);
  }
  if("true".equals(UiStatus.nativeActiveValue()))return new DirectStatus("On","unknown");
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  PhilipsStatus root=PhilipsStatus.read(c,false,session);
  if(root!=null){
   if(root.hue)return new DirectStatus("On","unknown");
   if(JointSpace.useAir(c)&&!root.configured&&!UiStatus.paired(c))
    throw new IllegalStateException("Air setup required");
   Diagnostics.event(id,"direct.status.philips","air="+root.air+" configured="+root.configured+
       " hue="+root.hue+" light="+root.light+" style="+root.style+" music="+root.music);
   // Eco screen-off can leave the Philips master switch (688) enabled even
   // while the selected Ambilight style is Off. Only a paired TV can tell us.
   if(root.light&&UiStatus.paired(c)&&(awaitingAmbilight||UiStatus.panelOff())){
    try{
     TvApiClient tv=new TvApiClient(c,id);
     tv.limitOperationTime(2500);
     String style=tv.getAmbilightPower(retry);
     if("Off".equals(style)||"On".equals(style)){
      Diagnostics.event(id,"direct.panel.style","power="+style);
      return new DirectStatus("Off",style);
     }
    }catch(InterruptedException interrupted){throw interrupted;}
    catch(Exception unavailable){Diagnostics.error(id,"direct.panel.style_unavailable",unavailable);}
    // Preserve a running Air stream during a JointSpace outage. Never wake
    // a session that already observed Off until the TV confirms On again.
    if(awaitingAmbilight)return new DirectStatus("Off","unknown");
   }
   return new DirectStatus("Off",root.light?"On":"Off");
  }
  if(!UiStatus.paired(c))throw new java.io.IOException("Philips status unavailable without pairing");
  TvApiClient tv=new TvApiClient(c,id);
  tv.limitOperationTime(2500);
  String nativePower=tv.getPower();
  if(!"Off".equals(nativePower))return new DirectStatus(nativePower,"unknown");
  tv.limitOperationTime(2500);
  return new DirectStatus(nativePower,tv.getAmbilightPower(retry));
 }
}
