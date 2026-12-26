package local.tv.hue;

import android.content.Context;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Explicit assembly of the root source, Bridge session and durable recovery record. */
final class RootSyncEngine {
 private final Context app;
 private final HueEntertainmentSession session;
 private final HueEntertainmentApi api;
 private final RootSyncPreferences store;
 private boolean ownsGate;
 private final String bridgeId,areaId;
 private final EntertainmentMapping.Entry[] channels;
 void loungeWake(long now){session.loungeWake(now);}
 long delivered(){return session.delivered();}
 EntertainmentAreaSelection.ChannelWatch watchChannels(){return session.watchChannels();}
 private final RootSyncCore core;private final List<RootSyncCore.Lamp> lamps;
 RootSyncEngine(Context activity,String host,String appKey,String clientKey,String bridgeId,String areaId,
                List<RootSyncCore.Lamp> selection,EntertainmentMapping.Entry[] mapping,RootSyncCore.Source source,String diagnosticId){
  if(activity==null||selection==null)throw new IllegalArgumentException("Missing session configuration");
  app=activity.getApplicationContext();
  this.bridgeId=bridgeId;this.areaId=areaId;
  lamps=Collections.unmodifiableList(new ArrayList<>(selection));
  store=new RootSyncPreferences(activity,bridgeId);
  api=new HueEntertainmentApi(activity,host,appKey);
  channels=mapping.clone();
  HueLightRestorer restorer=new HueLightRestorer(api);
  session=new HueEntertainmentSession(activity,host,appKey,clientKey,bridgeId,areaId);
  core=new RootSyncCore(store,new RootSyncLights(restorer,session,mapping,new LampCalibration(activity,bridgeId,diagnosticId)),source);
 }
 // All operations belong on one background worker. A failed recovery must be retried.
 void start()throws Exception{RootSessionGate.claim(this);try{core.start(lamps);ownsGate=true;}catch(Exception e){RootSessionGate.release(this);throw e;}}
 void tick()throws Exception{core.tick();}
 void stop(boolean normal,boolean dark,boolean inspect,String id)throws Exception{
  // Failed starts release the gate in start(). Another owner may already have a journal.
  if(!ownsGate)return;
  try{
   if(!normal){core.stop();return;}
   if(dark){
    long before=delivered();
    try{
     int count=DirectPause.sendBlack(pixels->session.send(channels,pixels));
     Diagnostics.event(id,"direct.blackout.sent","frames="+count+" lights="+lamps.size());
    }catch(Exception e){
     Diagnostics.event(id,"direct.blackout.incomplete","frames="+(delivered()-before));
     Diagnostics.error(id,"direct.blackout.error",e);
    }
   }
   java.util.Map<Integer,String> before=null;
   if(inspect&&!dark&&delivered()>0){
    try{before=store.load();}catch(Exception e){Diagnostics.error(id,"direct.stop.snapshot_unavailable",e);}
   }
   long guard=NativeObservation.token();
   boolean ownWhite=false;
   if(before!=null)try{
    if(HueWhiteRestore.hasWhite(before))ownWhite=session.ownsAreaBeforeStop();
   }catch(Exception e){Diagnostics.error(id,"direct.stop.white_precheck",e);}
   core.stopNormally();
   if(before!=null){
    compareModes(id,before);
    if(ownWhite){
     try{
      HueWhiteRestore.check(id,api.forStop(),bridgeId,areaId,before,
          ()->whiteAllowed(guard,id),Thread::sleep);
     }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
     catch(Exception failure){Diagnostics.error(id,"direct.stop.white_error",failure);}
    }
   }
   if(dark){
    long epoch=RootSessionGate.epoch(),token=NativeObservation.token();
    observeBlackout(id,0,epoch,token);
    NativeObservation.afterStop(token,seconds->observeBlackout(id,seconds,epoch,token));
   }
  }finally{ownsGate=false;RootSessionGate.release(this);}
 }
 // After reboot HueIsActive can be unset until the first native session.
 // An unknown value alone must never authorize a colour change.
 private boolean whiteAllowed(long guard,String id){
  if(!NativeObservation.current(guard)||Thread.currentThread().isInterrupted())return false;
  boolean idle=HueWhiteRestore.nativeIdle(UiStatus.nativeActiveValue(),()->{
   try{
    TvApiClient tv=new TvApiClient(app,id);
    tv.limitOperationTime(1500);
    boolean off="Off".equals(tv.getPower());
    Diagnostics.event(id,"direct.stop.white_switch","off="+off);
    return off&&!"true".equals(UiStatus.nativeActiveValue());
   }catch(Exception unavailable){
    Diagnostics.error(id,"direct.stop.white_switch_error",unavailable);
    return false;
   }
  });
  return idle&&NativeObservation.current(guard)&&!Thread.currentThread().isInterrupted();
 }
 // Observation only. A light switched on by the user must stay on.
 private void observeBlackout(String id,int seconds,long epoch,long token){
  if(seconds>0&&(!RootSessionGate.idleSince(epoch)||!NativeObservation.current(token)))return;
  String phase="after_seconds="+seconds;
  try{
   org.json.JSONObject all=api.readAfterStop();
   if(seconds>0&&(!RootSessionGate.idleSince(epoch)||!NativeObservation.current(token)))return;
   int off=0,on=0;
   for(RootSyncCore.Lamp lamp:lamps){
    org.json.JSONObject light=all.optJSONObject(Integer.toString(lamp.id));
    org.json.JSONObject state=light==null?null:light.optJSONObject("state");
    if(state==null||!Boolean.TRUE.equals(state.opt("reachable")))continue;
    if(Boolean.FALSE.equals(state.opt("on")))off++;
    else if(Boolean.TRUE.equals(state.opt("on")))on++;
   }
   Diagnostics.event(id,"direct.blackout.observed",phase+" off="+off+" on="+on+" unknown="+(lamps.size()-off-on));
  }catch(Exception e){Diagnostics.event(id,"direct.blackout.unverified",phase+" type="+e.getClass().getSimpleName());}
 }
 // Record the immediate state separately. The Bridge may still be transitioning.
 private void compareModes(String id,java.util.Map<Integer,String> before){
  try{
   org.json.JSONObject all=api.readAfterStop();
   int checked=0,ctToXy=0,xyToCt=0,hs=0,fromHs=0;
   for(RootSyncCore.Lamp lamp:lamps){
    org.json.JSONObject light=all.optJSONObject(Integer.toString(lamp.id));
    org.json.JSONObject now=light==null?null:light.optJSONObject("state");
    if(now==null||!now.optBoolean("reachable",false))continue;
    String prior=new org.json.JSONObject(before.get(lamp.id)).optString("mode");
    String mode=now.optString("colormode");
    if(!"ct".equals(mode)&&!"xy".equals(mode)&&!"hs".equals(mode))continue;
    if("hs".equals(mode))hs++;
    else if("hs".equals(prior))fromHs++;
    if("ct".equals(prior)&&"xy".equals(mode))ctToXy++;
    if("xy".equals(prior)&&"ct".equals(mode))xyToCt++;
    checked++;
   }
   Diagnostics.event(id,"direct.stop.modes","observed="+checked+" ct_to_xy="+ctToXy+" xy_to_ct="+xyToCt+" hs="+hs+" changed_from_hs="+fromHs);
  }catch(Exception e){Diagnostics.error(id,"direct.stop.modes_unavailable",e);}
 }
 void recover()throws Exception{RootSessionGate.claim(this);try{core.recover();}finally{RootSessionGate.release(this);}}
}
