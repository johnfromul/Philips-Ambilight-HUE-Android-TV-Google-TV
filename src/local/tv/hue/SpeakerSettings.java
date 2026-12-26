package local.tv.hue;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

/** Physical speaker setup stays inside Philips UI. Never start the Hue receiver. */
final class SpeakerSettings {
 static final String SETTINGS="com.android.tv.settings";
 private static final String ACTION="android.settings.AMBILIGHT_AIR";
 enum Result { READY, BUSY, UNAVAILABLE, OPENED }

 static Result check(Activity host,boolean pairing){
  return speakers(host,pairing,false);
 }

 static Result openForAirSetup(Activity host){
  return settings(host,true);
 }

 static Result open(Activity host,boolean pairing){
  // The target or the Hue pairing state can change while the instructions are visible.
  return speakers(host,pairing,true);
 }

 private static Result speakers(Activity host,boolean pairing,boolean launch){
  if(pairing)return Result.BUSY;
  if(AirSetupLauncher.directFirst()){
   if(!launch&&AirCapability.available(host))return Result.READY;
   if(launch&&AirSetupLauncher.openSpeakerWizard(host))return Result.OPENED;
  }
  return settings(host,launch);
 }

 private static Result settings(Activity host,boolean launch){
  Intent menu=new Intent(ACTION).setPackage(SETTINGS);
  try{
   ResolveInfo resolved=host.getPackageManager().resolveActivity(menu,PackageManager.MATCH_DEFAULT_ONLY);
   ActivityInfo info=resolved==null?null:resolved.activityInfo;
   if(info==null||!SETTINGS.equals(info.packageName)||!info.exported||!info.enabled
       ||info.applicationInfo==null||!info.applicationInfo.enabled
       ||(info.permission!=null&&host.checkSelfPermission(info.permission)!=PackageManager.PERMISSION_GRANTED))
    return Result.UNAVAILABLE;
   if(!launch)return Result.READY;
   host.startActivity(menu);
   return Result.OPENED;
  }catch(ActivityNotFoundException|SecurityException e){
   return Result.UNAVAILABLE;
  }
 }
}
