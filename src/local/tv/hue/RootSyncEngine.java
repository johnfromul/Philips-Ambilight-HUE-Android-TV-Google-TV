package local.tv.hue;

import android.content.Context;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Explicit assembly of the root source, Bridge session and durable recovery record. */
final class RootSyncEngine {
 private final HueEntertainmentSession session;
 private final HueEntertainmentApi api;
 private final EntertainmentMapping.Entry[] channels;
 void loungeWake(long now){session.loungeWake(now);}
 long delivered(){return session.delivered();}
 private final RootSyncCore core;private final List<RootSyncCore.Lamp> lamps;
 RootSyncEngine(Context activity,String host,String appKey,String clientKey,String bridgeId,String areaId,
                List<RootSyncCore.Lamp> selection,EntertainmentMapping.Entry[] mapping,RootSyncCore.Source source,String diagnosticId){
  if(activity==null||selection==null)throw new IllegalArgumentException("Missing session configuration");
  lamps=Collections.unmodifiableList(new ArrayList<>(selection));
  RootSyncPreferences store=new RootSyncPreferences(activity,bridgeId);
  api=new HueEntertainmentApi(activity,host,appKey);
  channels=mapping.clone();
  HueLightRestorer restorer=new HueLightRestorer(api);
  session=new HueEntertainmentSession(activity,host,appKey,clientKey,bridgeId,areaId);
  core=new RootSyncCore(store,new RootSyncLights(restorer,session,mapping,new LampCalibration(activity,bridgeId,diagnosticId)),source);
 }
 // All operations belong on one background worker. A failed recovery must be retried.
 void start()throws Exception{RootSessionGate.claim(this);try{core.start(lamps);}catch(Exception e){RootSessionGate.release(this);throw e;}}
 void tick()throws Exception{try{core.tick();}catch(Exception e){RootSessionGate.release(this);throw e;}}
 void stop(boolean normal,boolean dark,String id)throws Exception{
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
   core.stopNormally();
   if(dark){
    // Verification is read-only and optional when standby shuts down the LAN.
    try{
     org.json.JSONObject all=api.readAfterStop();
     int off=0,on=0;
     for(RootSyncCore.Lamp lamp:lamps){
      org.json.JSONObject light=all.optJSONObject(Integer.toString(lamp.id));
      org.json.JSONObject state=light==null?null:light.optJSONObject("state");
      if(state==null||!Boolean.TRUE.equals(state.opt("reachable")))continue;
      if(Boolean.FALSE.equals(state.opt("on")))off++;
      else if(Boolean.TRUE.equals(state.opt("on")))on++;
     }
     Diagnostics.event(id,"direct.blackout.observed","off="+off+" on="+on+" unknown="+(lamps.size()-off-on));
    }catch(Exception e){Diagnostics.error(id,"direct.blackout.unverified",e);}
   }
  }finally{RootSessionGate.release(this);}
 }
 void recover()throws Exception{RootSessionGate.claim(this);try{core.recover();}finally{RootSessionGate.release(this);}}
}
