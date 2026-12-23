package local.tv.hue;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

/** The TV owns physical speaker pairing. Never fall back to the Hue Air wizard. */
final class SpeakerSettings {
 static final String SETTINGS="com.android.tv.settings";
 private static final String ACTION="android.settings.AMBILIGHT_AIR";
 enum Result { READY, BUSY, UNAVAILABLE, OPENED }

 static Result check(Activity host,boolean pairing){
  return access(host,pairing,false);
 }

 static Result open(Activity host,boolean pairing){
  // The target or the Hue pairing state can change while the instructions are visible.
  return access(host,pairing,true);
 }

 private static Result access(Activity host,boolean pairing,boolean launch){
  if(pairing)return Result.BUSY;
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
