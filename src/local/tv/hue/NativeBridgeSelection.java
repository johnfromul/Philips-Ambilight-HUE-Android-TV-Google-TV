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
  if("BSB002".equalsIgnoreCase(model))return mac.equals(UiStatus.nativeMac(c))&&NativeIdentity.registered(c,mac);
  return UiStatus.pro(model)&&request(c,mac,model,null,null)&&mac.equals(UiStatus.nativeMac(c));
 }

 static boolean moduleHandles(Context c,String mac,String model){
  return UiStatus.pro(model)&&request(c,mac,model,null,null);
 }

 static boolean prepareSave(Context c,String host,String mac,String model){
  return prepareSave(c,host,mac,model,"native");
 }
 static boolean prepareSave(Context c,String host,String mac,String model,String operation){
  if(host.isEmpty())return outcome(operation,"missing_address");
  return request(c,mac,model,host,operation);
 }

 // Pro preparation only checks support. A rejected request leaves V2 intact.
 // V2 preparation itself may write the target, even if its reply times out.
 static boolean prepareSelection(Context c,String host,String mac,String model,
                                 boolean switching,Runnable invalidate){
  return prepareSelection(c,host,mac,model,switching,invalidate,"native");
 }
 static boolean prepareSelection(Context c,String host,String mac,String model,
                                 boolean switching,Runnable invalidate,String operation){
  boolean readOnly=UiStatus.pro(model);
  if(switching&&!readOnly)invalidate.run();
  if(!prepareSave(c,host,mac,model,operation))return false;
  if(switching&&readOnly)invalidate.run();
  return true;
 }

 private static boolean outcome(String operation,String result){
  // Passive menu checks must not overwrite the result of an explicit save.
  if(operation!=null)Diagnostics.event(operation,"native.bridge.selection","result="+result);
  return "accepted".equals(result);
 }

 private static boolean request(Context c,String mac,String model,String expectedHost,String operation){
  try{
   if(JointSpace.privateOnly(c))return outcome(operation,"private_api_only");
   JSONObject profile=new JSONObject(c.getSharedPreferences("bridge_profiles",0).getString(mac,"{}"));
   String host=profile.optString("host");
   String pin=c.getSharedPreferences("bridge_tls",0).getString(host,"");
   String id=profile.optString("bridge_id");
   JSONObject observed=new JSONObject(c.getSharedPreferences("hue_bridge",0).getString("identity_"+mac,"{}"));
   String seenModel=observed.optString("model","");
   String seenId=observed.optString("bridge_id","");
   if(!seenModel.isEmpty()&&!seenModel.equalsIgnoreCase(model))return outcome(operation,"observed_model_mismatch");
   if(!seenId.isEmpty()&&!seenId.equalsIgnoreCase(id))return outcome(operation,"observed_id_mismatch");
   String reason=NativeSelectionPolicy.rejection(mac,expectedHost==null?host:expectedHost,model,host,
      profile.optString("model"),id,pin);
   if(reason!=null)return outcome(operation,reason);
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
   if(!returned.await(1200,TimeUnit.MILLISECONDS))return outcome(operation,"timeout");
   // RESULT_CANCELED can also mean there is no receiver in the Philips service.
   return outcome(operation,accepted.get()?"accepted":"no_confirmation");
  }catch(InterruptedException cancelled){
   Thread.currentThread().interrupt();
   return outcome(operation,"interrupted");
  }catch(org.json.JSONException|RuntimeException unavailable){
   Diagnostics.error(operation==null?"native":operation,"native.bridge.check.failed",unavailable);
   return outcome(operation,unavailable instanceof SecurityException?"permission_denied":
       unavailable instanceof org.json.JSONException?"invalid_profile":"check_failed");
  }
 }
}
