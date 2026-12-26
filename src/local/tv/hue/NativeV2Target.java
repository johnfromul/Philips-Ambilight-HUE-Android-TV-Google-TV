package local.tv.hue;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import java.util.TreeMap;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Validate the native selection independently of the current Direct Sync profile. */
final class NativeV2Target implements NativeV2Restart.Port {
 private final Context app;
 private final String mac,host,id;
 private final TreeMap<Integer,String> lamps;
 private final NativeLink link;
 private final long token;
 private final TvApiClient tv;
 private final NativeWarmStart.Permit permit;
 private String step="initial";

 static void restart(Context context,String mac,String id,long token,NativeWarmStart.Permit permit)throws Exception{
  Context app=context.getApplicationContext();
  Object owner=new Object();
  RootSessionGate.claim(owner);
  try(NativeLink link=new NativeLink(app)){
   NativeV2Target target=new NativeV2Target(app,mac,id,token,link,permit);
   try{NativeV2Restart.run(target);}
   catch(Exception failure){
    Diagnostics.event(id,"native.v2.restart.failed","step="+target.step+" lights="+target.lamps.size());
    throw failure;
   }
  }finally{RootSessionGate.release(owner);}
 }

 private NativeV2Target(Context app,String mac,String id,long token,NativeLink link,NativeWarmStart.Permit permit)throws Exception{
  this.app=app;this.mac=mac;this.id=id;this.token=token;this.link=link;
  this.permit=permit;
  host=link.call(10);
  lamps=selectedLamps();
  tv=new TvApiClient(app,id);
 }

 // Compare configured IDs, positions and brightness only. Provider row order and
 // transient runtime fields may change while Philips releases the Bridge.
 private TreeMap<Integer,String> selectedLamps()throws IOException{
  TreeMap<Integer,String> result=new TreeMap<>();
  try(Cursor c=app.getContentResolver().query(Uri.withAppendedPath(NativeLink.BASE,"HueLampsInfo"),
      new String[]{"LampID","Angle","Brightness","Placement"},"ConfigureStatus=?",new String[]{"1"},null)){
   if(c==null)throw new IOException("Native lights unavailable");
   while(c.moveToNext()){
    if(result.put(c.getInt(0),c.getInt(1)+"/"+c.getInt(2)+"/"+c.getInt(3))!=null)
     throw new IOException("Duplicate native light");
   }
  }
  if(result.isEmpty())throw new IOException("No native lights");
  return result;
 }

 private void checkSelection()throws Exception{
  if(!NativeObservation.current(token)||!UiStatus.paired(app)||RootSyncService.sessionActive()
      ||RootRecovery.pending(app)||AirSetupActivity.isRunning()||SettingsBackup.hasInterruptedRestore(app)
      ||app.getSharedPreferences("native_setup_recovery",0).contains("snapshot")
      ||!NativeIdentity.registered(app,mac)||!mac.equals(UiStatus.nativeMac(app))||!"BSB002".equalsIgnoreCase(UiStatus.bridgeModel(app,mac))
      ||!lamps.equals(selectedLamps())
      ||host==null||!host.equals(link.call(10)))
   throw new IOException("Native V2 configuration changed or unavailable");
 }

 @Override public void verifyTarget()throws Exception{
  checkSelection();
  // Public identity only. Respect the existing certificate pin and legacy V2 transport.
  BridgeTransport transport=new BridgeTransport(app);
  HttpURLConnection c=transport.open(host,"/api/config");
  try{
   if(c.getResponseCode()!=200)throw new IOException("Bridge configuration unavailable");
   try(InputStream in=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
    byte[] buffer=new byte[4096];
    for(int count;(count=in.read(buffer))!=-1;){
     if(bytes.size()+count>65536)throw new IOException("Bridge configuration too large");
     bytes.write(buffer,0,count);
    }
    JSONObject info=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
    transport.publicConfig(host,info);
    JSONObject profile=new JSONObject(app.getSharedPreferences("bridge_profiles",0).getString(mac,"{}"));
    if(!BridgeTlsPolicy.sameBridge(mac,DirectBridgeProfiles.mac(profile.optString("bridge_id")),"BSB002",
        DirectBridgeProfiles.mac(info.optString("mac")),DirectBridgeProfiles.mac(info.optString("bridgeid")),
        info.optString("modelid")))throw new IOException("Native Bridge identity mismatch");
   }
  }finally{c.disconnect();}
  Diagnostics.event(id,"native.v2.identity","step="+step+" verified=true lights="+lamps.size());
 }

 @Override public String power()throws Exception{
  tv.limitOperationTime(6000);
  return tv.getPower();
 }
 @Override public String active(){return UiStatus.nativeActiveValue();}
 @Override public void set(boolean on)throws Exception{
  checkSelection();
  if(on){
   tv.guardRelease(NativeSession.settle(app,id,token,true));
   checkSelection();
  }
  if(permit!=null){
   // Never fall back to a fresh Philips search if this service disappears
   // during the stop or the settling delay.
   if(on)permit.setPower(tv,token);
   else{
    tv.guardRelease(()->{
     checkSelection();
     permit.recheck();
    });
    tv.setPower(false,()->NativeLink.notifyService(app,false,id));
   }
  }else tv.setPower(on,()->NativeLink.notifyService(app,on,id));
  if(on)NativeSession.started(app,token);
 }
 @Override public void awaitFree()throws Exception{link.awaitFree();}
 @Override public void pause(long millis)throws InterruptedException{Thread.sleep(millis);}
 @Override public void stage(String name){step=name;Diagnostics.event(id,"native.v2.restart","step="+name);}
}
