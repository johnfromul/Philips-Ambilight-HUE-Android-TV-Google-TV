package local.tv.hue;

import android.content.Context;
import android.graphics.Color;
import android.widget.LinearLayout;
import android.widget.TextView;

final class MainMenuFooter extends LinearLayout {
 private final TextView deviceDetails,credits;
 private final String versionLine;
 private String lastHint;
 private boolean rooted;
 void setRooted(boolean value){
  if(rooted!=value){rooted=value;refreshDeviceDetails();}
 }
 private final String deviceFirmware,deviceModel,deviceUnavailable;

 MainMenuFooter(Context context){
  super(context);
  String lang=getResources().getConfiguration().locale.getLanguage();
  String version="";try{version=context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
  versionLine="v"+version;
  credits=new TextView(context);
  setUpdateHint("");
  credits.setTextColor(Color.LTGRAY);credits.setTextSize(12);credits.setGravity(android.view.Gravity.START);credits.setPadding(24,4,24,12);
  setBaselineAligned(false);setOrientation(HORIZONTAL);setGravity(android.view.Gravity.BOTTOM);
  addView(credits,new LinearLayout.LayoutParams(0,-2,1));
  String firmware=Firmware.VALUE;
  String model=readProperty("persist.sys.set_type");if(model.isEmpty())model=android.os.Build.MODEL;
  String firmwareLabel="cs".equals(lang)?"Verze firmwaru":"de".equals(lang)?"Firmware-Version":"fr".equals(lang)?"Version du firmware":"es".equals(lang)?"Versión de firmware":"pl".equals(lang)?"Wersja oprogramowania":"Firmware version";
  String modelLabel="cs".equals(lang)?"Model zařízení":"de".equals(lang)?"Gerätemodell":"fr".equals(lang)?"Modèle":"es".equals(lang)?"Modelo":"pl".equals(lang)?"Model urządzenia":"Device model";
  String unavailable="cs".equals(lang)?"nedostupné":"de".equals(lang)?"nicht verfügbar":"fr".equals(lang)?"indisponible":"es".equals(lang)?"no disponible":"pl".equals(lang)?"niedostępne":"unavailable";
  deviceFirmware=firmwareLabel+": "+(firmware.isEmpty()?unavailable:firmware);
  deviceModel=modelLabel+": "+(model==null||model.isEmpty()?unavailable:model);
  deviceUnavailable=unavailable;
  TextView device=deviceDetails=new TextView(context);device.setTextColor(Color.LTGRAY);device.setTextSize(12);device.setGravity(android.view.Gravity.END);device.setPadding(24,4,24,12);
  refreshDeviceDetails();
  addView(device,new LinearLayout.LayoutParams(0,-2,1));
 }
 void setUpdateHint(String hint){
  if(hint.equals(lastHint))return;
  lastHint=hint;
  android.text.SpannableStringBuilder lines=new android.text.SpannableStringBuilder(versionLine);
  if(!hint.isEmpty()){
   lines.append("   ");
   lines.append(hint,new android.text.style.ForegroundColorSpan(UiColors.YELLOW),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  }
  lines.append("\norfin22 (fromul)\nToengel (https://toengel.net/philipsblog)");
  credits.setText(lines);
 }
 void refreshDeviceDetails(){
  if(deviceDetails==null)return;
  String ip=deviceUnavailable;
  try{
   android.net.ConnectivityManager connectivity=(android.net.ConnectivityManager)getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
   android.net.LinkProperties links=android.os.Build.VERSION.SDK_INT>=23?connectivity.getLinkProperties(connectivity.getActiveNetwork()):null;
   if(links!=null){
    for(android.net.LinkAddress link:links.getLinkAddresses()){
     if(link.getAddress() instanceof java.net.Inet4Address){ip=link.getAddress().getHostAddress();break;}
    }
   }
  }catch(RuntimeException ignored){}
  android.text.SpannableStringBuilder details=new android.text.SpannableStringBuilder(deviceFirmware);
  if(rooted)details.append("  rooted",new android.text.style.ForegroundColorSpan(0xffffa640),
      android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  deviceDetails.setText(details.append("\n").append(deviceModel).append("\nIP: ").append(ip));
 }
 private static final class Firmware {
  static final String VALUE=detect();
  static String detect(){
   String value=readProperty("ro.odm.tpvision.product.swver");
   return value.isEmpty()?readProperty("ro.tpvision.product.swversion"):value;
  }
 }
 static boolean qm161(){return Firmware.VALUE.matches("(?i)QM161E([._-].*)?");}
 private static String readProperty(String key){if(android.os.Build.VERSION.SDK_INT<26)return "";Process process=null;try{process=new ProcessBuilder("/system/bin/getprop",key).start();if(!process.waitFor(1,java.util.concurrent.TimeUnit.SECONDS))return "";byte[] b=new byte[256];int n=process.getInputStream().read(b);return n<0?"":new String(b,0,n,"UTF-8").trim();}catch(Exception e){return "";}finally{if(process!=null)process.destroy();}}
}
