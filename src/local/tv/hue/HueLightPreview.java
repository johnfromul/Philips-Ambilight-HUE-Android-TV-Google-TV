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
  // Disabling a focused Android TV button can send the D-pad back to row 1.
  // Keep the focus target alive. show() still rejects any concurrent preview.
  boolean locked=saving.contains(view);
  view.setEnabled(!locked&&(enabled||view.isFocused()));
  view.setAlpha(locked||!enabled?0.45f:1f);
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
   if(previewing)return true;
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
  if(levels.isEmpty()||levels.size()>10){message(activity,"preview_selection");return;}
  if(RootSyncService.sessionActive()||RootSessionGate.busy()){message(activity,"busy");return;}
  if(RootRecovery.pending(activity)){message(activity,"recovery_help");return;}
  Object owner=new Object();
  try{RootSessionGate.claim(owner);}
  catch(IllegalStateException busy){message(activity,"busy");return;}
  View focus=activity.getCurrentFocus();
  View trigger=controls.contains(focus)?focus:null;
  setPreviewing(true);
  Runnable finish=()->{
   setPreviewing(false);
   if(trigger==null||activity.isFinishing()||activity.isDestroyed())return;
   View current=activity.getCurrentFocus();
   if(current==null&&trigger.isEnabled()&&trigger.isAttachedToWindow()
       &&trigger.isShown()&&trigger.hasWindowFocus())trigger.requestFocus();
  };
  Context context=activity.getApplicationContext();
  try{worker.execute(()->{
   String failure=null;
   try{
    Diagnostics.event("lights","lights.preview.begin","lights="+levels.size()+" single="+single);
    pulse(context,host,key,mac,levels,single);
    Diagnostics.event("lights","lights.preview.restored","lights="+levels.size());
   }
   catch(Exception e){
    Diagnostics.error("lights","lights.preview.failed",e);
    failure=previewMessage(e,RootRecovery.pending(context));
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
  Diagnostics.event("lights","lights.preview.blocked","reason="+key);
  new AlertDialog.Builder(activity).setMessage(DirectText.get(activity,key))
      .setPositiveButton(android.R.string.ok,null).show();
 }

 private static final class Blocked extends IOException {
  final String key;
  Blocked(String key){super(key);this.key=key;}
  Blocked(String key,Exception cause){super(key,cause);this.key=key;}
 }

 static String previewMessage(Exception error,boolean restorePending){
  if(restorePending)return "preview_restore_failed";
  if(error instanceof Blocked)return ((Blocked)error).key;
  if(error instanceof HueLightRestorer.MappingFailure)return "preview_mapping";
  if(error instanceof HueLightRestorer.Offline)return "preview_offline";
  if(error instanceof BrightnessCheck.Mismatch)return "preview_changed";
  if(error instanceof HueV2RestorePlan.DynamicScene||error instanceof HueLightRestorer.ActiveEffect)
   return "preview_effect";
  return "preview_unavailable";
 }

 private static void pulse(Context context,String host,String key,String mac,Map<Integer,Double> levels,boolean single)throws Exception{
  HueEntertainmentApi api=new HueEntertainmentApi(context,host,key);
  try{api.verifyBridge(mac);}
  catch(Exception unavailable){throw new Blocked("preview_bridge",unavailable);}
  try(PreviewBatch batch=new PreviewBatch()){
   requireIdle(context,api,batch);
   HueLightRestorer restorer=new HueLightRestorer(api);
   if(levels.size()>1)restorer.prepareBatch();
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
  if("true".equals(active))throw new Blocked("preview_native");
  if(UiStatus.paired(context)){
   String power;
   try{power=new TvApiClient(context).getPower();}
   catch(Exception e){
    if(!JointSpace.privateOnly(context)||!"false".equals(active))throw new Blocked("preview_unknown",e);
    power="Off";
   }
   if(!"Off".equals(power))throw new Blocked("On".equals(power)?"preview_native":"preview_unknown");
  }else if(!"false".equals(active))throw new Blocked("preview_unknown");
 }

 private static void requireAreasIdle(HueEntertainmentApi api)throws Exception{
  JSONArray areas=api.areas();
  for(int i=0;i<areas.length();i++){
   String status=areas.getJSONObject(i).optString("status");
   if(!"inactive".equals(status))throw new Blocked("active".equals(status)?"preview_area":"preview_unknown");
  }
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
