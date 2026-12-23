package local.tv.hue;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityEvent;

/** Optional remote-control assistance for the Philips Ambilight Air setup wizard. */
public final class PairingAccessibility extends AccessibilityService {
 private static PairingAccessibility instance;
 private AirWizardRemote airRemote;
 private static Runnable readinessListener;

 static boolean ready(){return instance!=null;}

 static void setReadinessListener(Runnable listener){readinessListener=listener;}
 static void removeReadinessListener(Runnable listener){
  if(readinessListener==listener)readinessListener=null;
 }
 private static void reportReadiness(){if(readinessListener!=null)readinessListener.run();}

 static void disableAfterPairing(){
  PairingAccessibility service=instance;
  if(service==null)return;
  try{Diagnostics.event("air","air.helper.disable","reason=temporary_session_end");service.disableSelf();}
  catch(RuntimeException error){Diagnostics.error("pairing","accessibility.disable.failed",error);}
 }

 @Override protected void onServiceConnected(){
  instance=this;
  Diagnostics.event("air","air.helper.connected","bound=true");
  configureWindowAccess(false);
  reportReadiness();
 }

 private void configureWindowAccess(boolean active){
  AccessibilityServiceInfo info=getServiceInfo();
  if(info==null)return;
  info.eventTypes=active?AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED|AccessibilityEvent.TYPE_WINDOWS_CHANGED:0;
  info.flags=active?AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS|AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS:0;
  info.packageNames=null;
  setServiceInfo(info);
 }

 static void setAirRemote(boolean active){
  PairingAccessibility service=instance;
  if(service==null)return;
  if(!active){service.closeAirRemote();return;}
  if(service.airRemote!=null&&service.airRemote.isClosed())service.closeAirRemote();
  if(service.airRemote==null)service.startRemote(false,false);
 }

 // Both setup paths go through Philips settings. Never borrow another wizard session.
 static AirWizardRemote startSpeakerRemote(boolean temporary){
  PairingAccessibility service=instance;
  if(service==null||(service.airRemote!=null&&!service.airRemote.isClosed()))return null;
  return service.startRemote(true,temporary);
 }

 private AirWizardRemote startRemote(boolean speakers,boolean temporary){
  configureWindowAccess(true);
  airRemote=new AirWizardRemote(this,()->{
   try{configureWindowAccess(false);}
   finally{if(temporary&&instance==this)disableAfterPairing();}
  },speakers);
  airRemote.start();
  return airRemote;
 }

 private void closeAirRemote(){
  if(airRemote!=null){airRemote.close();airRemote=null;}
 }

 @Override public void onAccessibilityEvent(AccessibilityEvent event){if(airRemote!=null)airRemote.windowChanged();}
 @Override public void onInterrupt(){closeAirRemote();}

 @Override public void onDestroy(){
  Diagnostics.event("air","air.helper.disconnected","bound=false");
  if(instance==this){instance=null;reportReadiness();}
  closeAirRemote();
  super.onDestroy();
 }
}
