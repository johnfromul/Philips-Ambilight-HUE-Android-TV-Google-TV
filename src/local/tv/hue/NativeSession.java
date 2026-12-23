package local.tv.hue;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.SystemClock;
import java.io.IOException;
import java.util.TreeSet;
import org.json.JSONObject;

/** Extra checks for the Philips service. Never change the Direct Sync selection. */
final class NativeSession {
 private NativeSession(){}
 private static final String STORE="native_light_state";
 private static TreeSet<Integer> selected(Context c)throws IOException{
  TreeSet<Integer> lights=new TreeSet<>();
  try(Cursor rows=c.getContentResolver().query(Uri.withAppendedPath(NativeLink.BASE,"HueLampsInfo"),
       new String[]{"LampID"},"ConfigureStatus=?",new String[]{"1"},null)){
   if(rows==null)throw new IOException("Missing lamp data");
   while(rows.moveToNext()){
    int id=rows.getInt(0);
    if(id<=0||!lights.add(id)||lights.size()>10)throw new IOException("Invalid lamp selection");
   }
  }
  if(lights.isEmpty())throw new IOException("Empty lamp selection");
  return lights;
 }
 private static boolean same(Context c,long token,String mac,String lights)throws Exception{
  return NativeObservation.current(token)&&!RootSyncService.sessionActive()&&!RootRecovery.pending(c)
      &&!SettingsBackup.hasInterruptedRestore(c)&&!AirSetupActivity.isRunning()
      &&NativeGuard.matches(mac,lights,UiStatus.nativeMac(c),selected(c).toString());
 }
 private static HueEntertainmentApi api(Context c,String mac)throws Exception{
  JSONObject p=new JSONObject(c.getSharedPreferences("bridge_profiles",0).getString(mac,"{}"));
  HueEntertainmentApi api=new HueEntertainmentApi(c,p.getString("host"),p.getString("token"));
  api.verifyBridge(mac);
  return api;
 }
 // Called off the UI and streaming threads. No lamp identifiers or Bridge data in the log.
 static void timing(Context c,String id){
  if(JointSpace.privateOnly(c)||!JointSpace.knownBlack()){
   Diagnostics.event(id,"native.timing","model=unsupported");return;
  }
  try{
   int immersion=PhilipsStatus.immersion(c);
   int lamps=0,min=Integer.MAX_VALUE,max=-1,fall=-1;
   try(Cursor rows=c.getContentResolver().query(Uri.withAppendedPath(NativeLink.BASE,"HueLampsInfo"),
       new String[]{"Placement"},"ConfigureStatus=?",new String[]{"1"},null)){
    if(rows!=null)while(rows.moveToNext()&&lamps<10){
     lamps++;
     if(rows.isNull(0))continue;
     int placement=rows.getInt(0);
     int rise=NativeTiming.transition(immersion,placement,false);
     if(rise<0)continue;
     min=Math.min(min,rise);max=Math.max(max,rise);
     fall=Math.max(fall,NativeTiming.transition(immersion,placement,true));
    }
   }
   Diagnostics.event(id,"native.timing","immersion="+(immersion<0?"unavailable":immersion)+" reader_enabled="+PhilipsStatus.enabled(c)+
       " selected="+lamps+" estimated_setup_sleep_ms="+lamps*250+
       (max<0?" transition=unknown":" per_lamp_estimate_rise_ms="+min+"-"+max+" max_fall_ms="+fall));
  }catch(InterruptedException e){Thread.currentThread().interrupt();}
  catch(Exception unavailable){Diagnostics.error(id,"native.timing.unavailable",unavailable);}
 }
 // Capture independently of LastStatus. A failed DTLS attempt can suppress its next fetch.
 static void capture(Context c,String id,long token)throws Exception{
  if(JointSpace.privateOnly(c)||!NativeDiscovery.guarded(c))return;
  String mac=UiStatus.nativeMac(c);
  if(NativeDiscovery.monitorOnly(c)&&!"BSB002".equals(UiStatus.bridgeModel(c,mac)))return;
  TreeSet<Integer> selection=selected(c);
  JSONObject states=new JSONObject();
  HueLightRestorer restorer=new HueLightRestorer(api(c,mac));
  for(int lamp:selection)states.put(String.valueOf(lamp),new JSONObject(restorer.capture(lamp)));
  if(!same(c,token,mac,selection.toString())||!"Off".equals(new TvApiClient(c,id).getPower())
      ||"true".equals(UiStatus.nativeActiveValue()))throw new IOException("Native start superseded");
  JSONObject data=new JSONObject().put("mac",mac).put("selection",selection.toString()).put("states",states)
      .put("boot",android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-1));
  if(!c.getSharedPreferences(STORE,0).edit().putString("snapshot",data.toString()).commit())
    throw new IOException("Cannot store lighting state");
  Diagnostics.event(id,"native.snapshot.saved","lights="+selection.size());
 }
 static void watch(Context context,String id,long token){
  Context c=context.getApplicationContext();
  new Thread(()->{
   try{
    if(JointSpace.privateOnly(c)||!NativeDiscovery.guarded(c))return;
    String mac=UiStatus.nativeMac(c);
    if(!"BSB002".equalsIgnoreCase(UiStatus.bridgeModel(c,mac)))return;
    String lights=selected(c).toString();
    NativeGuard guard=new NativeGuard();
    try(NativeLink link=new NativeLink(c)){
     long start=SystemClock.elapsedRealtime();
     NativeGuard.Window window=new NativeGuard.Window(start);
     int previous=-1;
     long nextCheck=start;
     boolean retried=false;
     try{
      while(NativeObservation.current(token)&&window.open(SystemClock.elapsedRealtime())){
       int status=link.bridgeStatus();
       long now=SystemClock.elapsedRealtime();
       if(previous!=status)Diagnostics.event(id,"native.v2.lease","status="+status);
       previous=status;
       boolean active="true".equals(UiStatus.nativeActiveValue());
       if(window.stable(now,status,active)&&now>=nextCheck){
        if(!same(c,token,mac,lights))return;
        if(!NativeWarmStart.supported(c)||NativeWarmStart.remember(c,id,token,mac,link))return;
        // A transient verification failure must not trigger a restart or a tight loop.
        nextCheck=SystemClock.elapsedRealtime()+NativeGuard.Window.HOLD_MS;
       }
       if(guard.sample(status,active)){
        if(NativeDiscovery.monitorOnly(c)){
         Diagnostics.event(id,"native.v2.lease_lost","action=observe_only profile=107");
         return;
        }
        if(!canRetry(c,id,token,mac,lights,link)||!window.open(SystemClock.elapsedRealtime())
            ||!NativeObservation.startRecovery(token))return;
        // Preserve the saved switch and the service's in-memory transport state.
        if(!NativeObservation.current(token))return;
        Diagnostics.event(id,"native.v2.transport.retry","reason=lease_lost");
        NativeLink.notifyService(c,false,id);
        Thread.sleep(1000);
        if(!canRetry(c,id,token,mac,lights,link))return;
        NativeLink.notifyService(c,true,id);
        retried=true;
       }
       Thread.sleep(350);
      }
      if(NativeObservation.current(token))Diagnostics.event(id,"native.v2.watch.expired",
          "elapsed_ms="+(SystemClock.elapsedRealtime()-start));
     }finally{
      NativeObservation.finishRecovery(token);
      if(retried&&NativeObservation.current(token))Diagnostics.event(id,"native.v2.transport.result",
          "lease_held="+(link.bridgeStatus()==NativeGuard.ACQUIRED)+" native_active="+UiStatus.nativeActiveValue());
     }
    }
   }catch(Exception e){Diagnostics.error(id,"native.v2.watch.failed",e);}
  },"NativeV2Lease").start();
 }
 private static boolean canRetry(Context c,String id,long token,String mac,String lights,NativeLink link)throws Exception{
  if(!same(c,token,mac,lights)||!"BSB002".equalsIgnoreCase(UiStatus.bridgeModel(c,mac)))return false;
  return NativeGuard.verify(()->{
   if(!NativeObservation.current(token)||link.bridgeStatus()!=NativeGuard.FREE)return false;
   TvApiClient tv=new TvApiClient(c,id);
   tv.limitOperationTime(2100);
   if(!"On".equals(tv.getAmbilightPower()))return false;
   tv.limitOperationTime(2000);
   return NativeGuard.safe(true,tv.getPower(),UiStatus.nativeActiveValue(),
      link.bridgeStatus(),same(c,token,mac,lights))&&NativeObservation.current(token);
  },()->Diagnostics.event(id,"native.v2.verify.retry","transient=true"));
 }
 static void stop(Context c,String id,long token)throws Exception{
  if(JointSpace.privateOnly(c))return;
  String mac=UiStatus.nativeMac(c);
  if(mac.isEmpty())return;
  boolean restore=c.getSharedPreferences(STORE,0).contains("snapshot");
  if(!restore&&!"true".equals(UiStatus.nativeActiveValue()))return;
  String lights=selected(c).toString();
  long until=SystemClock.elapsedRealtime()+9500;
  long freeSince=-1;
  try(NativeLink link=new NativeLink(c)){
   while(NativeObservation.current(token)&&SystemClock.elapsedRealtime()<until){
    if(link.bridgeStatus()==NativeGuard.FREE){
     if("false".equals(UiStatus.nativeActiveValue()))break;
     if(freeSince<0)freeSince=SystemClock.elapsedRealtime();
     if(SystemClock.elapsedRealtime()-freeSince>=2000)break;
    }else freeSince=-1;
    Thread.sleep(300);
   }
   if(!same(c,token,mac,lights))return;
   TvApiClient tv=new TvApiClient(c,id);
   if(!NativeDiscovery.monitorOnly(c)&&freeSince>=0 && SystemClock.elapsedRealtime()-freeSince>=2000
       &&NativeGuard.safe(false,tv.getPower(),UiStatus.nativeActiveValue(),link.bridgeStatus(),same(c,token,mac,lights))){
    Thread.sleep(500);
    if(!NativeGuard.safe(false,tv.getPower(),UiStatus.nativeActiveValue(),link.bridgeStatus(),same(c,token,mac,lights)))return;
    Intent service=new Intent().setComponent(new ComponentName("org.droidtv.alhuewizard","org.droidtv.ambihue.HueService"));
    Diagnostics.event(id,"native.stop.recover","switch=Off lease=free");
    NativeWarmStart.forget(c);
    if(!c.stopService(service))throw new IOException("Philips service stop not confirmed");
    Thread.sleep(650);
    service.setAction("org.droidtv.ambihue.HueService.NOACTION");
    if(c.startForegroundService(service)==null)throw new IOException("Philips service unavailable");
    for(int i=0;i<16&&!"false".equals(UiStatus.nativeActiveValue());i++)Thread.sleep(250);
    Diagnostics.event(id,"native.stop.rechecked","native_active="+UiStatus.nativeActiveValue());
   }
   if(!restore)return;
   // The released state follows the Philips restoration commands. Only wait longer
   // if a light still differs from the snapshot or is leaving streaming mode.
   Thread.sleep(300);
   if(!safeToRestore(c,id,token,mac,lights,link))throw new IOException("Stop not confirmed");
   JSONObject data=new JSONObject(c.getSharedPreferences(STORE,0).getString("snapshot","{}"));
   if(!NativeGuard.matches(mac,lights,data.optString("mac"),data.optString("selection"))
       ||data.getInt("boot")!=android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-2)){
    Diagnostics.event(id,"native.restore.skipped","reason=selection_or_boot_changed");
    discard(c);return;
   }
   HueEntertainmentApi api=api(c,mac);
   HueLightRestorer restorer=new HueLightRestorer(api);
   int corrected=0;
   for(int lamp:selected(c)){
    JSONObject state=data.getJSONObject("states").getJSONObject(String.valueOf(lamp));
    if(!restorer.matchesSnapshot(lamp,state.toString())){
     Thread.sleep(450);
     if(!restorer.matchesSnapshot(lamp,state.toString())){
      if(!safeToRestore(c,id,token,mac,lights,link))throw new IOException("Selection changed");
      restorer.restore(lamp,state.toString());
      corrected++;
     }
    }
    Diagnostics.event(id,"native.restore.verified","lamp="+lamp+" on="+state.getBoolean("on"));
   }
   discard(c);
   Diagnostics.event(id,"native.restore.complete","corrected="+corrected);
  }
 }
 private static boolean safeToRestore(Context c,String id,long token,String mac,String lights,NativeLink link)throws Exception{
  return "Off".equals(new TvApiClient(c,id).getPower())&&"false".equals(UiStatus.nativeActiveValue())
      &&link.bridgeStatus()==NativeGuard.FREE&&same(c,token,mac,lights);
 }
 static void discard(Context c){c.getSharedPreferences(STORE,0).edit().remove("snapshot").apply();}
}
