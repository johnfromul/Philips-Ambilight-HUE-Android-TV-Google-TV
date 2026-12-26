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
  JSONObject p=NativeIdentity.profile(c,mac);
  HueEntertainmentApi api=new HueEntertainmentApi(c,p.getString("host"),p.getString("token"));
  api.verifyBridge(mac);
  return api;
 }
 // Local DUMP diagnostics only. Check capture and comparison without a
 // stream, restoration, journal, power request or any lamp write.
 static android.os.Bundle inspect(Context c,String op){
  android.os.Bundle report=new android.os.Bundle();
  report.putString("id",op);
  try{
   if(RootSessionGate.busy()||RootSyncService.sessionActive()||RootRecovery.pending(c)
       ||"true".equals(UiStatus.nativeActiveValue())||!"Off".equals(new TvApiClient(c,op).getPower())){
    report.putString("result","busy_or_unknown");return report;
   }
   NativeIdentity.refresh(c,op,true);
   String mac=UiStatus.nativeMac(c),model=UiStatus.bridgeModel(c,mac);
   if("BSB002".equals(model)){
    report.putString("registration",NativeIdentity.registration(c,mac));
    report.putBoolean("bridge_verified",!"identity_unverified".equals(NativeIdentity.registration(c,mac)));
   }
   report.putBoolean("alias",!mac.equals(UiStatus.recordedMac(c)));
   report.putBoolean("supported",NativeBridgeSelection.confirmed(c,mac,model));
   report.putBoolean("configured",NativeBridgeSelection.hasLamps(c));
   if(!"BSB002".equals(model)){report.putString("result","not_v2");return report;}
   if("identity_unverified".equals(NativeIdentity.registration(c,mac))){
    report.putString("result","identity_unverified");return report;
   }
   TreeSet<Integer> lamps=selected(c);
   HueEntertainmentApi bridge=api(c,mac);
   report.putString("lights",NativeLightReport.describe(lamps,bridge.readAfterStop()));
   HueLightRestorer restorer=new HueLightRestorer(bridge);
   int matched=0,hs=0;
   for(int lamp:lamps){
    String raw=restorer.capture(lamp);
    if("hs".equals(new JSONObject(raw).optString("mode")))hs++;
    if(restorer.matchesSnapshot(lamp,raw))matched++;
   }
   report.putInt("hs",hs);report.putInt("matched",matched);
   report.putString("result",!NativeIdentity.registered(c,mac)?"registration_unconfirmed":matched==lamps.size()&&mac.equals(UiStatus.nativeMac(c))
       &&lamps.equals(selected(c))?"verified":"changed");
  }catch(Exception e){
   report.putString("result",NativeIdentity.reason(e));report.putString("type",e.getClass().getSimpleName());
  }
  return report;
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
 // A new process can inherit an unfinished stop. Persist intent, never a proof of release.
 private static volatile StartCheck released;
 private static int boot(Context c){
  return android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-1);
 }
 private static boolean priorStop(Context c){
  int marked=c.getSharedPreferences(STORE,0).getInt("settling_boot",-2);
  // One-time migration for old installations. Only inspect the modification
  // time of our own preferences. Leave the normal guard intact if unavailable.
  long modified=marked==-2?new java.io.File(c.getApplicationInfo().dataDir,
      "shared_prefs/"+STORE+".xml").lastModified():0L;
  return NativeQuietPeriod.priorBoot(marked,boot(c),modified,System.currentTimeMillis()-SystemClock.elapsedRealtime());
 }
 static void stopping(Context c){
  released=null;
  c.getSharedPreferences(STORE,0).edit().putBoolean("settling",true).putInt("settling_boot",boot(c)).apply();
 }
 static final class StartCheck implements TvApiClient.Preflight {
  final Context app;
  final long token;
  final String mac,lights;
  final NativeQuietPeriod period;
  boolean cold;
  StartCheck(Context c,long token,StartCheck prior)throws Exception{
   app=c.getApplicationContext();this.token=token;mac=UiStatus.nativeMac(app);
   lights=selected(app).toString();
   long now=SystemClock.elapsedRealtime(),active=HueEpoch.active(),service=HueEpoch.service();
   period=prior!=null&&service>0&&prior.token+1==token&&mac.equals(prior.mac)&&lights.equals(prior.lights)
       &&prior.period.valid(now,active,service,true,true,true)
       ?prior.period:new NativeQuietPeriod(now,active,service);
  }
  void verify(NativeLink link)throws Exception{
   boolean current=same(app,token,mac,lights);
   boolean free=link.bridgeStatus()==NativeGuard.FREE;
   if(Thread.currentThread().isInterrupted())throw new InterruptedException();
   String state=UiStatus.nativeActiveValue();
   boolean stable=current&&NativeObservation.current(token);
   long now=SystemClock.elapsedRealtime(),epoch=HueEpoch.active(),service=HueEpoch.service();
   boolean valid=cold?period.coldValid(now,epoch,service,"unknown".equals(state),free,
       stable&&NativeIdentity.registered(app,mac)&&app.getSharedPreferences(STORE,0).getInt("settling_boot",-2)!=boot(app)):
       period.valid(now,epoch,service,"false".equals(state),free,stable);
   if(!valid)throw new IOException("Native release changed");
  }
  public void check()throws Exception{
   try(NativeLink link=new NativeLink(app)){verify(link);}
  }
 }
 static StartCheck settle(Context c,String id,long token,boolean force)throws Exception{
  if((!force&&!c.getSharedPreferences(STORE,0).getBoolean("settling",false))
      ||JointSpace.privateOnly(c)||!NativeDiscovery.guarded(c))return null;
  try(NativeLink link=new NativeLink(c)){
   String mac=UiStatus.nativeMac(c),lights=selected(c).toString();
   link.awaitFree();
   if(!same(c,token,mac,lights))throw new IOException("Native selection changed during release");
   StartCheck check=new StartCheck(c,token,force?null:released);
   if(!mac.equals(check.mac)||!lights.equals(check.lights))throw new IOException("Native selection changed during release");
   // An Off from an older boot cannot be confirmed by HueIsActive on a
   // never-started service. Still require the whole quiet period and preflight.
   check.cold=!force&&check.period.active==0&&check.period.service==0&&HueEpoch.readable()
       &&NativeGuard.affected()&&NativeIdentity.registered(c,mac)&&priorStop(c);
   Diagnostics.event(id,"native.release.guard","previous_boot_cold="+check.cold
       +" active_observed="+(check.period.active!=0)+" service_observed="+(check.period.service!=0));
   check.verify(link);
   Diagnostics.event(id,"native.release.wait","remaining_ms="+check.period.remaining(SystemClock.elapsedRealtime()));
   for(;;){
    long left=check.period.remaining(SystemClock.elapsedRealtime());
    if(left==0)break;
    Thread.sleep(Math.min(left,250));
    check.verify(link);
   }
   TvApiClient tv=new TvApiClient(c,id);
   tv.limitOperationTime(3500);
   if(!"Off".equals(tv.getPower()))throw new IOException("Native switch changed");
   check.verify(link);
   Diagnostics.event(id,"native.release.ready","verified=true");
   return check;
  }
 }
 static void started(Context c,long token){
  synchronized(NativeObservation.class){
   if(NativeObservation.current(token))c.getSharedPreferences(STORE,0).edit().remove("settling").remove("settling_boot").apply();
  }
 }
 // Capture independently of LastStatus. A failed DTLS attempt can suppress its next fetch.
 static void capture(Context c,String id,long token)throws Exception{
  if(JointSpace.privateOnly(c)||!NativeDiscovery.guarded(c))return;
  String mac=UiStatus.nativeMac(c);
  if(NativeDiscovery.monitorOnly(c)&&!"BSB002".equals(UiStatus.bridgeModel(c,mac)))return;
  if("BSB002".equals(UiStatus.bridgeModel(c,mac))&&!NativeIdentity.registered(c,mac))
   throw new IOException("Native registration not confirmed");
  TreeSet<Integer> selection=selected(c);
  JSONObject states=new JSONObject();
  HueLightRestorer restorer=new HueLightRestorer(api(c,mac));
  for(int lamp:selection)states.put(String.valueOf(lamp),new JSONObject(restorer.capture(lamp)));
  if(!same(c,token,mac,selection.toString())||!"Off".equals(new TvApiClient(c,id).getPower())
      ||"true".equals(UiStatus.nativeActiveValue()))throw new IOException("Native start superseded");
  JSONObject data=new JSONObject().put("captureId",id).put("mac",mac).put("selection",selection.toString()).put("states",states)
      .put("boot",android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-1));
  if(!c.getSharedPreferences(STORE,0).edit().putString("snapshot",data.toString()).commit())
    throw new IOException("Cannot store lighting state");
  Diagnostics.event(id,"native.snapshot.saved","lights="+selection.size());
 }
 // Bind only the snapshot just captured by this explicit start. A boot,
 // recovery, or automatic reactivation cannot adopt an older snapshot.
 private static boolean bindSession(Context c,String id,long token){
  long sample=HueEpoch.active();
  if(!NativeRestoreEpoch.active(sample))return false;
  try{
   synchronized(NativeObservation.class){
    if(!NativeObservation.current(token))return true;
    android.content.SharedPreferences prefs=c.getSharedPreferences(STORE,0);
    String raw=prefs.getString("snapshot",null);
    if(raw==null)return true;
    JSONObject data=new JSONObject(raw);
    if(!id.equals(data.optString("captureId"))||data.has("activeEpoch"))return true;
    data.put("activeEpoch",sample);
    if(!prefs.edit().putString("snapshot",data.toString()).commit())throw new IOException("Snapshot binding failed");
   }
   Diagnostics.event(id,"native.snapshot.bound","active=true");
  }catch(Exception e){Diagnostics.error(id,"native.snapshot.unconfirmed",e);}
  return true;
 }
 static void watch(Context context,String id,long token){
  Context c=context.getApplicationContext();
  new Thread(()->{
   try{
    if(JointSpace.privateOnly(c)||!NativeDiscovery.guarded(c))return;
    String mac=UiStatus.nativeMac(c);
    boolean bound=bindSession(c,id,token);
    if(!"BSB002".equalsIgnoreCase(UiStatus.bridgeModel(c,mac))){
     // Pro has no V2 lease watcher. Only wait for this start, never rebind.
     long until=SystemClock.elapsedRealtime()+NativeGuard.Window.WATCH_MS;
     while(!bound&&NativeObservation.current(token)&&SystemClock.elapsedRealtime()<until){
      Thread.sleep(350);
      bound=bindSession(c,id,token);
     }
     return;
    }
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
       if(!bound&&active)bound=bindSession(c,id,token);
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
        long epoch=HueEpoch.active(),service=HueEpoch.service();
        if(!NativeRestoreEpoch.active(epoch))return;
        NativeLink.notifyService(c,false,id);
        Thread.sleep(NativeQuietPeriod.QUIET_MS);
        if(!window.open(SystemClock.elapsedRealtime())||!canRetry(c,id,token,mac,lights,link)||epoch!=HueEpoch.active()
           ||service!=HueEpoch.service()||!NativeObservation.current(token)||UiStatus.ecoPanel())return;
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
  if(UiStatus.ecoPanel()||!same(c,token,mac,lights)||!"BSB002".equalsIgnoreCase(UiStatus.bridgeModel(c,mac)))return false;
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
 static void stop(Context c,String id,long token,long beforeStop)throws Exception{
  if(JointSpace.privateOnly(c))return;
  NativeIdentity.refresh(c,id,true);
  String mac=UiStatus.nativeMac(c);
  if(mac.isEmpty())return;
  boolean restore=c.getSharedPreferences(STORE,0).contains("snapshot");
  Diagnostics.event(id,"native.stop.begin","snapshot="+restore+" native_active="+UiStatus.nativeActiveValue());
  observeStop(c.getApplicationContext(),id,token,mac);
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
   if(!NativeObservation.current(token))return;
   if(NativeDiscovery.guarded(c)&&"false".equals(UiStatus.nativeActiveValue())&&link.bridgeStatus()==NativeGuard.FREE){
    try{
     StartCheck proof=new StartCheck(c,token,null);
     proof.verify(link);
     released=proof;
    }catch(InterruptedException interrupted){throw interrupted;}
    catch(Exception unavailable){Diagnostics.error(id,"native.release.unverified",unavailable);}
   }
   if(!restore)return;
   if("BSB002".equals(UiStatus.bridgeModel(c,mac))&&!NativeIdentity.registered(c,mac)){
    Diagnostics.event(id,"native.restore.skipped","reason=registration_unconfirmed");
    discard(c,token);return;
   }
   JSONObject data=new JSONObject(c.getSharedPreferences(STORE,0).getString("snapshot","{}"));
   String reason=NativeRestoreEpoch.skipReason(data.optLong("activeEpoch",0),beforeStop);
   if(reason!=null){
    Diagnostics.event(id,"native.restore.skipped","reason="+reason);
    discard(c,token);return;
   }
   // Give Philips a moment to publish the first post-stream readings.
   Thread.sleep(300);
   if(!safeToRestore(c,id,token,mac,lights,link))throw new IOException("Stop not confirmed");
   if(!NativeGuard.matches(mac,lights,data.optString("mac"),data.optString("selection"))
       ||data.getInt("boot")!=android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-2)){
    Diagnostics.event(id,"native.restore.skipped","reason=selection_or_boot_changed");
    discard(c,token);return;
   }
   HueEntertainmentApi api=api(c,mac);
   HueLightRestorer restorer=new HueLightRestorer(api);
   // A discrepancy can also be a new user command or an automation.
   // Observe it without replacing the new state with an old snapshot.
   int changed=0;
   for(int lamp:selected(c)){
    if(!NativeObservation.current(token))return;
    JSONObject state=data.getJSONObject("states").getJSONObject(String.valueOf(lamp));
    boolean match=restorer.matchesSnapshot(lamp,state.toString());
    if(!match)changed++;
    Diagnostics.event(id,"native.restore.observed","match="+match);
   }
   discard(c,token);
   Diagnostics.event(id,"native.restore.complete","changed="+changed+" action=observe_only");
  }
 }
 // The TV may restore its own state after the app releases the Bridge.
 // Observe only. A later change may also be a manual action or an automation.
 private static void observeStop(Context app,String id,long token,String mac){
  try{
   TreeSet<Integer> lamps=selected(app);
   long started=SystemClock.elapsedRealtime();
   NativeObservation.afterStop(token,seconds->{
    String phase="after_seconds="+seconds;
    try{
     if(!same(app,token,mac,lamps.toString()))return;
     HueEntertainmentApi bridge=api(app,mac);
     if(!same(app,token,mac,lamps.toString()))return;
     String report=NativeLightReport.describe(lamps,bridge.readAfterStop());
     if(same(app,token,mac,lamps.toString()))
      Diagnostics.event(id,"native.stop.lights",phase+" elapsed_ms="+(SystemClock.elapsedRealtime()-started)+
          " native_active="+UiStatus.nativeActiveValue()+" "+report);
    }catch(Exception e){
     if(NativeObservation.current(token))
      Diagnostics.event(id,"native.stop.lights",phase+" result=unavailable reason="+NativeIdentity.reason(e));
    }
   });
  }catch(Exception unavailable){Diagnostics.error(id,"native.stop.observe.failed",unavailable);}
 }

 private static boolean safeToRestore(Context c,String id,long token,String mac,String lights,NativeLink link)throws Exception{
  return "Off".equals(new TvApiClient(c,id).getPower())&&"false".equals(UiStatus.nativeActiveValue())
      &&link.bridgeStatus()==NativeGuard.FREE&&same(c,token,mac,lights);
 }
 private static void discard(Context c,long token){
  synchronized(NativeObservation.class){
   if(NativeObservation.current(token))c.getSharedPreferences(STORE,0).edit().remove("snapshot").apply();
  }
 }
}
