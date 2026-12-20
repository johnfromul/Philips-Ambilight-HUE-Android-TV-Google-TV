package local.tv.hue;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

/** Explain a skipped automatic start only for this boot and this native Bridge.
 * This marker never grants permission to start sync. */
final class NativeBootNotice {
 private NativeBootNotice(){}
 private static int boot(Context c){
  return Settings.Global.getInt(c.getContentResolver(),"boot_count",-1);
 }
 static void record(Context c,String mac){
  int now=boot(c);
  if(now<0||mac.isEmpty())return;
  c.getSharedPreferences(NativeWarmStart.STORE,0).edit()
      .putInt("skip_boot",now).putString("skip_mac",mac).apply();
 }
 // Called on the status worker. A transient read failure must not clear the notice.
 static boolean visible(Context c,String power,String active,String mac){
  SharedPreferences p=c.getSharedPreferences(NativeWarmStart.STORE,0);
  if(!p.contains("skip_boot"))return false;
  int saved=p.getInt("skip_boot",-1),now=boot(c);
  String target=p.getString("skip_mac","");
  if("Off".equals(power)||"true".equals(active)||(now>=0&&saved!=now)
      ||(!mac.isEmpty()&&!mac.equals(target))){
   p.edit().remove("skip_boot").remove("skip_mac").apply();
   return false;
  }
  return now>=0&&saved==now&&!mac.isEmpty()&&mac.equals(target)&&"On".equals(power);
 }
}
