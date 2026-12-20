package local.tv.hue;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.IBinder;
import android.provider.Settings;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.json.JSONObject;

/** A positive exception to the affected firmware's discovery warning. Worker threads only. */
final class NativeWarmStart {
 static final String STORE="native_v2_continuity";
 private static final ComponentName SERVICE=new ComponentName("org.droidtv.alhuewizard","org.droidtv.ambihue.HueService");
 private NativeWarmStart(){}
 static void forget(Context c){c.getSharedPreferences(STORE,0).edit().clear().apply();}
 static boolean supported(Context c){
  return NativeGuard.affected()&&NativeDiscovery.stock(c)&&!JointSpace.privateOnly(c);
 }
 static HueContinuity current(Context c,String mac)throws Exception{
  if(!mac.equals(UiStatus.nativeMac(c))||!"BSB002".equals(UiStatus.bridgeModel(c,mac)))return null;
  JSONObject profile=new JSONObject(c.getSharedPreferences("bridge_profiles",0).getString(mac,"{}"));
  if(!"BSB002".equals(profile.optString("model")))return null;
  return new HueContinuity(Settings.Global.getInt(c.getContentResolver(),"boot_count",-1),
      HueEpoch.service(),HueEpoch.wizard(),mac,DirectBridgeProfiles.mac(profile.optString("bridge_id")),profile.optString("host"));
 }
 private static boolean identity(Context c,HueContinuity target)throws Exception{
  JSONObject p=new JSONObject(c.getSharedPreferences("bridge_profiles",0).getString(target.mac,"{}"));
  JSONObject info=new HueEntertainmentApi(c,target.host,p.getString("token")).verifyBridge(target.mac);
  return BridgeTlsPolicy.sameBridge(target.mac,target.bridge,"BSB002",DirectBridgeProfiles.mac(info.optString("mac")),
      DirectBridgeProfiles.mac(info.optString("bridgeid")),info.optString("modelid"));
 }
 // A killed process may leave a stale true property. Bind with flags=0. Only the
 // known APK's live onBind() returning null is expected. Never auto-create it.
 private static boolean live(Context c)throws Exception{
  CompletableFuture<Boolean> result=new CompletableFuture<>();
  ServiceConnection connection=new ServiceConnection(){
   public void onNullBinding(ComponentName n){result.complete(SERVICE.equals(n));}
   public void onServiceConnected(ComponentName n,IBinder b){result.complete(false);}
   public void onServiceDisconnected(ComponentName n){result.complete(false);}
   public void onBindingDied(ComponentName n){result.complete(false);}
  };
  boolean bound=c.bindService(new Intent().setComponent(SERVICE),connection,0);
  try{return bound&&result.get(1100,TimeUnit.MILLISECONDS);}
  catch(TimeoutException absent){return false;}
  finally{try{c.unbindService(connection);}catch(IllegalArgumentException ignored){}}
 }
 static boolean remember(Context c,String id,long token,String mac,NativeLink link){
  try{
   if(!supported(c)||!NativeObservation.current(token))return false;
   HueContinuity s=current(c,mac);
   long active=HueEpoch.active();
   if(s==null||!s.valid()||(active&3)!=1||link.bridgeStatus()!=NativeGuard.ACQUIRED
       ||!s.host.equals(link.call(10))||!live(c)||!identity(c,s)
       ||!"On".equals(new TvApiClient(c,id).getPower())||!s.same(current(c,mac))
       ||link.bridgeStatus()!=NativeGuard.ACQUIRED||!s.host.equals(link.call(10))
       ||active!=HueEpoch.active()||!NativeObservation.current(token))return false;
   if(c.getSharedPreferences(STORE,0).edit().clear().putInt("boot",s.boot).putLong("service",s.service)
      .putLong("wizard",s.wizard).putString("mac",mac).putString("bridge",s.bridge)
      .putString("host",s.host).commit()){
    Diagnostics.event(id,"native.v2.warm.saved","serial="+(s.service>>>2)+" boot="+s.boot);
    return true;
   }
  }catch(InterruptedException e){Thread.currentThread().interrupt();}
  catch(Exception unavailable){Diagnostics.error(id,"native.v2.warm.unavailable",unavailable);}
  return false;
 }
 static final class Changed extends IOException { Changed(){super("Philips service or bridge changed");} }
 static final class Permit {
  private final Context app;
  private final HueContinuity proof;
  private final String id;
  Permit(Context c,HueContinuity proof,String id){this.app=c;this.proof=proof;this.id=id;}
  void recheck()throws Exception{
   if(!live(app)||!proof.same(current(app,proof.mac))){
    forget(app);Diagnostics.event(id,"native.v2.warm.cancelled","reason=service_or_selection");throw new Changed();
   }
  }
  void setPower(TvApiClient tv,long token)throws Exception{
   try(NativeLink link=new NativeLink(app)){
    if(!NativeObservation.current(token)||!proof.host.equals(link.call(10))
        ||link.bridgeStatus()!=NativeGuard.FREE||(HueEpoch.active()&3)!=2
        ||!"Off".equals(tv.getPower())||!proof.same(current(app,proof.mac)))throw new Changed();
    tv.setPower(true,()->NativeLink.notifyService(app,true,id),()->{
     if(!NativeObservation.current(token)||!proof.host.equals(link.call(10)))throw new Changed();
     recheck();
    });
   }
  }
 }
 static Permit verify(Context context,String id,String mac)throws InterruptedException{
  Context c=context.getApplicationContext();
  String reason="missing";
  try{
   SharedPreferences p=c.getSharedPreferences(STORE,0);
   if(supported(c)&&p.contains("service")){
    HueContinuity proof=new HueContinuity(p.getInt("boot",-1),p.getLong("service",0),p.getLong("wizard",-1),
        p.getString("mac",""),p.getString("bridge",""),p.getString("host",""));
    reason="epoch_or_bridge";
    if(!proof.same(current(c,mac))){forget(c);}
    else if(!live(c)){reason="service_absent";forget(c);}
    else if((HueEpoch.active()&3)==2){
     reason="identity_or_lease";
     try(NativeLink link=new NativeLink(c)){
      if(proof.host.equals(link.call(10))&&identity(c,proof)&&proof.allow(current(c,mac),true,true,link.bridgeStatus())){
       Diagnostics.event(id,"native.v2.warm.verified","serial="+(proof.service>>>2)+" boot="+proof.boot);
       return new Permit(c,proof,id);
      }
     }
    }
   }
  }catch(InterruptedException e){throw e;}
  catch(Exception unavailable){reason="unavailable";Diagnostics.error(id,"native.v2.warm.error",unavailable);}
  Diagnostics.event(id,"native.v2.warm.denied","reason="+reason);
  return null;
 }
}
