package local.tv.hue;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

/** Only an explicit user request opens the wizard. Never start or stop a receiver here. */
final class AirSetupLauncher {
 enum Route { SETTINGS, WIZARD, MANUAL }

 static boolean directFirst(){
  String firmware=MainMenuFooter.firmware();
  return firmware.matches("(?i)TPM191E([._-].*)?")
      ||(firmware.isEmpty()&&"TPM191E".equalsIgnoreCase(android.os.Build.MODEL));
 }

 // TPM191E Philips settings launch the public LAUNCHWIZARD action without extras.
 // Limit dispatch to Philips and verify the resolved class before using the action.
 private static boolean wizard(Activity host,String id,boolean vendorAction){
  if(!AirCapability.available(host))return false;
  Intent explicit=AirCapability.wizardIntent();
  if(vendorAction){
   Intent action=new Intent(explicit.getAction()).setPackage(explicit.getComponent().getPackageName());
   try{
    ResolveInfo found=host.getPackageManager().resolveActivity(action,PackageManager.MATCH_DEFAULT_ONLY);
    ActivityInfo target=found==null?null:found.activityInfo;
    if(target!=null&&explicit.getComponent().getPackageName().equals(target.packageName)
        &&explicit.getComponent().getClassName().equals(target.name)
        &&AirCapability.accessible(host,target)){
     host.startActivity(action);
     Diagnostics.event(id,"air.setup.dispatch","method=philips_action");
     return true;
    }
   }catch(RuntimeException error){
    Diagnostics.error(id,"air.setup.action.error",error);
   }
  }
  try{
   host.startActivity(explicit);
   Diagnostics.event(id,"air.setup.dispatch","method=philips_component");
   return true;
  }catch(RuntimeException error){
   Diagnostics.error(id,"air.setup.wizard.error",error);
   return false;
  }
 }

 // The physical speaker menu must not start Hue pairing. Only the confirmed
 // TPM191E system wizard is shared between these two entry points.
 static boolean openSpeakerWizard(Activity host){
  return wizard(host,"speakers",true);
 }

 static Route open(Activity host,String id){
  boolean first=directFirst();
  if(first&&wizard(host,id,true))return Route.WIZARD;
  try{
   if(SpeakerSettings.openForAirSetup(host)==SpeakerSettings.Result.OPENED)return Route.SETTINGS;
  }catch(RuntimeException error){
   Diagnostics.error(id,"air.setup.settings.error",error);
  }
  Diagnostics.event(id,"air.setup.fallback","settings=unavailable");
  if(!first&&wizard(host,id,false))return Route.WIZARD;
  return Route.MANUAL;
 }
 private AirSetupLauncher(){}
}
