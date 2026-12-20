package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.ImageButton;
import android.view.View;
import java.util.concurrent.ConcurrentHashMap;
import android.widget.LinearLayout;
import android.widget.Spinner;
import java.util.function.IntConsumer;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executor;
import org.json.JSONArray;
import org.json.JSONObject;

/** Brief, explicit light preview, with the same durable snapshots as Direct Sync. */
final class HueLightPreview {
 static final String MARKER="light-preview";

 // Only access the preview controls on the main thread. Editors can rebuild rows mid-preview.
 private static final java.util.Set<View> controls=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
 private static boolean previewing;
 static void register(View view){
  controls.add(view);
  setAvailable(view,!previewing);
 }
 private static final java.util.Set<View> saving=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
 static void lockForSave(View view,boolean locked){
  if(locked)saving.add(view);else saving.remove(view);
  setAvailable(view,!previewing);
 }
 private static void setAvailable(View view,boolean enabled){
  enabled=enabled&&!saving.contains(view);
  view.setEnabled(enabled);
  view.setAlpha(enabled?1f:0.45f);
 }
 private static void setPreviewing(boolean value){
  previewing=value;
  for(View view:controls)setAvailable(view,!value);
 }
 static void addButtons(LinearLayout row,boolean first,String name,Spinner level,IntConsumer preview){
  addButton(row,first,name,"identify_light","ic_identify",()->preview.accept(100));
  addButton(row,first,name,"preview_brightness","ic_brightness",()->preview.accept(10*(level.getSelectedItemPosition()+1)));
 }

 private static void addButton(LinearLayout row,boolean first,String name,String label,String icon,Runnable action){
  Context context=row.getContext();
  ImageButton button=new ImageButton(context);
  MenuStyle.apply(button);
  button.setImageResource(context.getResources().getIdentifier(icon,"drawable",context.getPackageName()));
  String description=DirectText.get(context,label);
  button.setContentDescription(description+" · "+name);
  if(first)InfoBadge.attach(button,12);
  attachHelp(button,label);
  register(button);
  button.setOnClickListener(v->action.run());
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,100,1);
  params.setMarginStart(8);
  row.addView(button,"identify_light".equals(label)?1:row.getChildCount(),params);
 }

 static void attachHelp(View button,String label){
  Context context=button.getContext();
  String description=DirectText.get(context,label);
  button.setOnLongClickListener(v->{
   new AlertDialog.Builder(context).setTitle(description)
       .setMessage(DirectText.get(context,label+"_help"))
       .setPositiveButton(android.R.string.ok,null).show();
   return true;
  });
 }

 static void single(Activity activity,Executor worker,String host,String key,String mac,int id,int percent){
  show(activity,worker,host,key,mac,java.util.Collections.singletonMap(id,(double)percent),true);
 }

 static void show(Activity activity,Executor worker,String host,String key,String mac,Map<Integer,Double> levels){
  show(activity,worker,host,key,mac,levels,false);
 }

 private static void show(Activity activity,Executor worker,String host,String key,String mac,Map<Integer,Double> levels,boolean single){
  if(previewing)return;
  if(levels.isEmpty()||levels.size()>10||RootSyncService.sessionActive()||RootSessionGate.busy()||RootRecovery.pending(activity)){
   message(activity,"preview_unavailable");
   return;
  }
  Object owner=new Object();
  try{RootSessionGate.claim(owner);}
  catch(IllegalStateException busy){message(activity,"preview_unavailable");return;}
  View focus=activity.getCurrentFocus();
  View trigger=controls.contains(focus)?focus:null;
  setPreviewing(true);
  View fallback=activity.getCurrentFocus();
  Runnable finish=()->{
   setPreviewing(false);
   if(trigger==null||activity.isFinishing()||activity.isDestroyed())return;
   View current=activity.getCurrentFocus();
   if(trigger.isAttachedToWindow()&&trigger.isShown()&&trigger.hasWindowFocus()
       &&(current==null||current==fallback||current==trigger))trigger.requestFocus();
  };
  Context context=activity.getApplicationContext();
  try{worker.execute(()->{
   String failure=null;
   try{
    pulse(context,host,key,mac,levels,single);
    Diagnostics.event("lights","lights.preview.restored","lights="+levels.size());
   }
   catch(Exception e){
    Diagnostics.error("lights","lights.preview.failed",e);
    failure=RootRecovery.pending(context)?"preview_restore_failed":"preview_unavailable";
   }finally{RootSessionGate.release(owner);activity.runOnUiThread(finish);}
   String result=failure;
   if(result!=null)activity.runOnUiThread(()->{
    if(!activity.isFinishing()&&!activity.isDestroyed())message(activity,result);
   });
  });}catch(java.util.concurrent.RejectedExecutionException closed){
   RootSessionGate.release(owner);
   finish.run();
  }
 }

 private static void message(Activity activity,String key){
  new AlertDialog.Builder(activity).setMessage(DirectText.get(activity,key))
      .setPositiveButton(android.R.string.ok,null).show();
 }

 private static void pulse(Context context,String host,String key,String mac,Map<Integer,Double> levels,boolean single)throws Exception{
  HueEntertainmentApi api=new HueEntertainmentApi(context,host,key);
  api.verifyBridge(mac);
  try(PreviewBatch batch=new PreviewBatch()){
   requireIdle(context,api,batch);
   HueLightRestorer restorer=new HueLightRestorer(api);
   Map<Integer,String> snapshots=new ConcurrentHashMap<>();
   batch.each(levels.keySet(),id->snapshots.put(id,restorer.capture(id)));
   requireIdle(context,api,batch);
   RootSyncPreferences store=new RootSyncPreferences(context,mac);
   store.save(snapshots,MARKER);
   try{
    batch.pulse(levels.keySet(),single,
        id->off(api,snapshots.get(id)),
        id->white(api,snapshots.get(id),levels.get(id)),Thread::sleep);
   }finally{
    restore(context,api,store,batch);
   }
  }
 }

 private static void off(HueEntertainmentApi api,String snapshot)throws Exception{
  String uuid=new JSONObject(snapshot).getString("uuid");
  api.updateLight(uuid,new JSONObject().put("on",new JSONObject().put("on",false))
      .put("dynamics",new JSONObject().put("duration",0)));
 }

 private static void white(HueEntertainmentApi api,String snapshot,double percent)throws Exception{
  String uuid=new JSONObject(snapshot).getString("uuid");
  JSONObject white=new JSONObject().put("xy",new JSONObject().put("x",.3127).put("y",.3290));
  api.updateLight(uuid,new JSONObject().put("on",new JSONObject().put("on",true))
      .put("color",white).put("dimming",new JSONObject().put("brightness",percent))
      .put("dynamics",new JSONObject().put("duration",0)));
 }

 private static void requireIdle(Context context,HueEntertainmentApi api,PreviewBatch batch)throws Exception{
  batch.together(()->requireNativeIdle(context),()->requireAreasIdle(api));
 }

 private static void requireNativeIdle(Context context)throws Exception{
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
 }

 private static void requireAreasIdle(HueEntertainmentApi api)throws Exception{
  JSONArray areas=api.areas();
  for(int i=0;i<areas.length();i++)
   if(!"inactive".equals(areas.getJSONObject(i).optString("status")))throw new IOException("Entertainment area in use");
 }

 static void restore(Context context,HueEntertainmentApi api,RootSyncPreferences store)throws Exception{
  try(PreviewBatch batch=new PreviewBatch()){
   restore(context,api,store,batch);
  }
 }

 private static void restore(Context context,HueEntertainmentApi api,RootSyncPreferences store,PreviewBatch batch)throws Exception{
  requireIdle(context,api,batch);
  Map<Integer,String> saved=store.load();
  HueLightRestorer restorer=new HueLightRestorer(api);
  batch.each(saved.keySet(),id->restorer.restore(id,saved.get(id)));
  store.clear();
 }
}
