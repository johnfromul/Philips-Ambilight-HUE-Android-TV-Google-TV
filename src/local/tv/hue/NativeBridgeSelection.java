package local.tv.hue;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/** Worker thread only. The receiver lives in the running Philips service.
 * Its Pro request is read-only. V2 preparation writes a profile and must
 * only be used for an explicit bridge change with synchronization off. */
final class NativeBridgeSelection {
 private static final String ACTION="local.tv.hue.PREPARE_NATIVE_BRIDGE";
 private NativeBridgeSelection(){}

 static boolean hasLamps(Context c){
  try(Cursor rows=c.getContentResolver().query(Uri.withAppendedPath(NativeLink.BASE,"HueLampsInfo"),
       new String[]{"LampID"},"ConfigureStatus=?",new String[]{"1"},null)){
   return rows!=null&&rows.moveToFirst();
  }catch(RuntimeException unavailable){return false;}
 }

 // Probe only the native selection. A confirmation never survives a change of bridge.
 static boolean confirmed(Context c,String mac,String model){
  if(!mac.matches("[0-9a-f]{12}"))return false;
  if("BSB002".equalsIgnoreCase(model))return mac.equals(UiStatus.nativeMac(c));
  return UiStatus.pro(model)&&request(c,mac,model,null)&&mac.equals(UiStatus.nativeMac(c));
 }

 static boolean moduleHandles(Context c,String mac,String model){
  return UiStatus.pro(model)&&request(c,mac,model,null);
 }

 static boolean prepareSave(Context c,String host,String mac,String model){
  return !host.isEmpty()&&request(c,mac,model,host);
 }

 // Pro preparation only checks support. A rejected request leaves V2 intact.
 // V2 preparation itself may write the target, even if its reply times out.
 static boolean prepareSelection(Context c,String host,String mac,String model,
                                 boolean switching,Runnable invalidate){
  boolean readOnly=UiStatus.pro(model);
  if(switching&&!readOnly)invalidate.run();
  if(!prepareSave(c,host,mac,model))return false;
  if(switching&&readOnly)invalidate.run();
  return true;
 }

 private static boolean request(Context c,String mac,String model,String expectedHost){
  try{
   if(JointSpace.privateOnly(c))return false;
   JSONObject profile=new JSONObject(c.getSharedPreferences("bridge_profiles",0).getString(mac,"{}"));
   String host=profile.optString("host");
   String pin=c.getSharedPreferences("bridge_tls",0).getString(host,"");
   String id=profile.optString("bridge_id");
   JSONObject observed=new JSONObject(c.getSharedPreferences("hue_bridge",0).getString("identity_"+mac,"{}"));
   String seenModel=observed.optString("model","");
   String seenId=observed.optString("bridge_id","");
   if((!seenModel.isEmpty()&&!seenModel.equalsIgnoreCase(model))||
      (!seenId.isEmpty()&&!seenId.equalsIgnoreCase(id)))return false;
   if(!NativeSelectionPolicy.matches(mac,expectedHost==null?host:expectedHost,model,host,
      profile.optString("model"),id,pin))return false;
   Intent intent=new Intent(ACTION).setPackage("org.droidtv.alhuewizard")
       .putExtra("host",host).putExtra("mac",mac).putExtra("model",model)
       .putExtra("bridgeId",id).putExtra("pin",pin);
   CountDownLatch returned=new CountDownLatch(1);
   AtomicBoolean accepted=new AtomicBoolean();
   c.getApplicationContext().sendOrderedBroadcast(intent,null,new BroadcastReceiver(){
    @Override public void onReceive(Context context,Intent result){
     accepted.set(getResultCode()==Activity.RESULT_OK);
     returned.countDown();
    }
   },null,Activity.RESULT_CANCELED,null,null);
   return returned.await(1200,TimeUnit.MILLISECONDS)&&accepted.get();
  }catch(InterruptedException cancelled){
   Thread.currentThread().interrupt();
  }catch(org.json.JSONException|RuntimeException unavailable){
   Diagnostics.error("native","native.bridge.check.failed",unavailable);
  }
  return false;
 }
}
