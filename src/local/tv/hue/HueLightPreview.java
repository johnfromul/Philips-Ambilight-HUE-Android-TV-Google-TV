package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import org.json.JSONArray;
import org.json.JSONObject;

/** Brief, explicit light preview, with the same durable snapshots as Direct Sync. */
final class HueLightPreview {
 static final String MARKER="light-preview";

 static void choose(Activity activity,Executor worker,String host,String key,String mac,int id,int level){
  String[] options={DirectText.get(activity,"identify_light"),DirectText.get(activity,"preview_brightness")};
  new AlertDialog.Builder(activity).setTitle(DirectText.get(activity,"light_preview"))
      .setItems(options,(dialog,item)->show(activity,worker,host,key,mac,java.util.Collections.singletonMap(id,item==0?100.0:level*10.0)))
      .setNegativeButton(Strings.get(activity,"back"),null).show();
 }

 static void show(Activity activity,Executor worker,String host,String key,String mac,Map<Integer,Double> levels){
  if(levels.isEmpty()||levels.size()>10||RootSyncService.sessionActive()||RootSessionGate.busy()||RootRecovery.pending(activity)){
   message(activity,"preview_unavailable");
   return;
  }
  Object owner=new Object();
  RootSessionGate.claim(owner);
  Context context=activity.getApplicationContext();
  worker.execute(()->{
   String failure=null;
   try{
    pulse(context,host,key,mac,levels);
    Diagnostics.event("lights","lights.preview.restored","lights="+levels.size());
   }
   catch(Exception e){
    Diagnostics.error("lights","lights.preview.failed",e);
    failure=RootRecovery.pending(context)?"preview_restore_failed":"preview_unavailable";
   }finally{RootSessionGate.release(owner);}
   String result=failure;
   if(result!=null)activity.runOnUiThread(()->{
    if(!activity.isFinishing()&&!activity.isDestroyed())message(activity,result);
   });
  });
 }

 private static void message(Activity activity,String key){
  new AlertDialog.Builder(activity).setMessage(DirectText.get(activity,key))
      .setPositiveButton(android.R.string.ok,null).show();
 }

 private static void pulse(Context context,String host,String key,String mac,Map<Integer,Double> levels)throws Exception{
  HueEntertainmentApi api=new HueEntertainmentApi(context,host,key);
  api.verifyBridge(mac);
  requireIdle(context,api);
  HueLightRestorer restorer=new HueLightRestorer(api);
  Map<Integer,String> snapshots=new LinkedHashMap<>();
  for(int id:levels.keySet())snapshots.put(id,restorer.capture(id));
  requireIdle(context,api);
  RootSyncPreferences store=new RootSyncPreferences(context,mac);
  store.save(snapshots,MARKER);
  try{
   for(Map.Entry<Integer,Double> lamp:levels.entrySet()){
    String uuid=new JSONObject(snapshots.get(lamp.getKey())).getString("uuid");
    JSONObject white=new JSONObject().put("xy",new JSONObject().put("x",.3127).put("y",.3290));
    api.updateLight(uuid,new JSONObject().put("on",new JSONObject().put("on",true))
        .put("color",white).put("dimming",new JSONObject().put("brightness",lamp.getValue()))
        .put("dynamics",new JSONObject().put("duration",0)));
   }
   Thread.sleep(1000);
  }finally{
   restore(context,api,store);
  }
 }

 private static void requireIdle(Context context,HueEntertainmentApi api)throws Exception{
  String active=UiStatus.nativeActiveValue();
  if("true".equals(active))throw new IOException("Native sync is active");
  if(UiStatus.paired(context)){
   String power;
   try{power=new TvApiClient(context).getPower();}
   catch(Exception e){
    if(!JointSpace.privateOnly(context)||!"false".equals(active))throw e;
    power="Off";
   }
   if(!"Off".equals(power))throw new IOException("Native sync must be off");
  }else if(!"false".equals(active))throw new IOException("Native sync state unavailable");
  JSONArray areas=api.areas();
  for(int i=0;i<areas.length();i++)
   if(!"inactive".equals(areas.getJSONObject(i).optString("status")))throw new IOException("Entertainment area in use");
 }

 static void restore(Context context,HueEntertainmentApi api,RootSyncPreferences store)throws Exception{
  requireIdle(context,api);
  HueLightRestorer restorer=new HueLightRestorer(api);
  Exception failure=null;
  for(Map.Entry<Integer,String> lamp:store.load().entrySet()){
   try{restorer.restore(lamp.getKey(),lamp.getValue());}
   catch(Exception e){if(failure==null)failure=e;else failure.addSuppressed(e);}
  }
  if(failure!=null)throw failure;
  store.clear();
 }
}
