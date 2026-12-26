package local.tv.hue;
import android.content.*;import android.database.Cursor;import android.net.Uri;import java.util.concurrent.TimeUnit;
final class UiStatus {
 static boolean paired(Context c){android.content.SharedPreferences p=c.getSharedPreferences(TvApiClient.PREFS,0);return !p.getString("user","").isEmpty()&&!p.getString("password","").isEmpty()&&p.getString("certificate","").matches("[a-f0-9]{64}");}
 static String nativeMac(Context c){return NativeIdentity.effective(c,recordedMac(c));}
 static String recordedMac(Context c){
  try(Cursor row=c.getContentResolver().query(Uri.withAppendedPath(NativeLink.BASE,"HueBridgeInfo"),new String[]{"MacAddr"},null,null,null)){
   return row!=null&&row.moveToFirst()?DirectBridgeProfiles.mac(row.getString(0)):"";
  }catch(RuntimeException unavailable){return "";}
 }
 static String bridgeModel(Context c,String mac){
  if(mac.isEmpty())return "";
  try{
   org.json.JSONObject paired=new org.json.JSONObject(c.getSharedPreferences("bridge_profiles",0).getString(mac,"{}"));
   org.json.JSONObject observed=new org.json.JSONObject(c.getSharedPreferences("hue_bridge",0).getString("identity_"+mac,"{}"));
   String model=observed.optString("model","");
   String saved=paired.optString("model","");
   // A conflicting discovery record must not turn a paired Pro into a regular V2.
   return pro(saved)||model.isEmpty()?saved:model;
  }catch(org.json.JSONException malformed){return "";}
 }
 static boolean pro(String model){return NativeSelectionPolicy.pro(model);}
 static String configuredBridge(Context c){
  try(Cursor cursor=c.getContentResolver().query(Uri.withAppendedPath(NativeLink.BASE,"HueBridgeInfo"),new String[]{"MacAddr"},null,null,null)){
   if(cursor!=null&&cursor.moveToFirst()){String mac=NativeIdentity.effective(c,DirectBridgeProfiles.mac(cursor.getString(0)));android.content.SharedPreferences p=c.getSharedPreferences("hue_bridge",0);
    if(mac.equals(p.getString("configured_mac",""))){String host=p.getString("configured_host","");try{org.json.JSONArray results=new org.json.JSONArray(p.getString("discovery_results","[]"));for(int i=0;i<results.length();i++){org.json.JSONObject row=results.getJSONObject(i);if(mac.equals(row.optString("id").replace(":","").toLowerCase(java.util.Locale.ROOT))&&host.equals(row.optString("host")))return row.getString("label");}}catch(org.json.JSONException e){Diagnostics.error("status","bridge.cache.invalid",e);}return p.getString("configured_name",mac)+" · "+host+" · MAC: "+mac;}
    if(mac.equals(p.getString("mac",""))){String host=p.getString("host","");String name=p.getString("name",mac);if(name.equals(mac)&&System.currentTimeMillis()-p.getLong("name_attempt",0)>60000){p.edit().putLong("name_attempt",System.currentTimeMillis()).apply();String found=lookupName(host,mac);if(found!=null){name=found;p.edit().putString("configured_name",name).putString("configured_host",host).putString("configured_mac",mac).apply();}}return name+" · "+host+" · "+mac;}
    return mac;
   }
  }catch(Exception e){Diagnostics.error("status","bridge.read.failed",e);return FeatureStrings.get(c,"unknown");}
  return FeatureStrings.get(c,"not_ready");
 }
 private static String lookupName(String host,String mac){java.net.HttpURLConnection c=null;try{if(!host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))return null;c=(java.net.HttpURLConnection)new java.net.URL("http://"+host+"/api/config").openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(2000);c.setReadTimeout(2000);try(java.io.InputStream in=c.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[2048];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>65536)return null;}org.json.JSONObject info=new org.json.JSONObject(out.toString("UTF-8"));if(!mac.equals(info.optString("mac").replace(":","").toLowerCase(java.util.Locale.ROOT)))return null;return info.optString("name",mac);}}catch(Exception e){return null;}finally{if(c!=null)c.disconnect();}}
 static String nativeActiveValue(){return property("odm.tpv.sys.HueIsActive");}
 // TPM191E sets HueService on process lifecycle and HueStream during setup.
 // Neither is proof of live colours. Use them only for diagnostic correlation.
 static String tpm191eDiagnostics(){
  if(!TvFeedback.legacy(MainMenuFooter.firmware()))return "";
  return "HueService="+property("odm.tpv.sys.HueService")+" HueStream="+property("odm.tpv.sys.HueStream");
 }
 static String ambisleep(){return property("odm.tpv.sys.AmbiSleepService");}
 static String lounge(){return property("odm.tpv.sys.LoungeMode");}
 static boolean ecoPanel(){
  return panelOff()&&!"true".equals(lounge())&&!"true".equals(ambisleep());
 }
 static boolean panelOff(){return "true".equals(property("odm.tpv.sys.GreenMutePowerPress"));}
 private static String property(String key){
  Process p=null;try{p=new ProcessBuilder("/system/bin/getprop",key).start();if(!p.waitFor(2,TimeUnit.SECONDS))return "unknown";byte[] b=new byte[64];int n=p.getInputStream().read(b);String v=n<0?"":new String(b,0,n,"UTF-8").trim();return "true".equals(v)||"false".equals(v)?v:"unknown";}catch(InterruptedException e){Thread.currentThread().interrupt();return "unknown";}catch(Exception e){return "unknown";}finally{if(p!=null)p.destroy();}
 }
 static String nativeActive(Context c){return nativeActiveLabel(c,nativeActiveValue());}
 static String nativeActiveLabel(Context c,String value){return FeatureStrings.get(c,"true".equals(value)?"active":"false".equals(value)?"inactive":"service_unknown");}
}
