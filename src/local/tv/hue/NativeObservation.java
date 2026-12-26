package local.tv.hue;

/** Correlated read-only checks shared by the Native menu and the lamp editor. */
final class NativeObservation {
 private NativeObservation(){}
 private static final java.util.concurrent.ScheduledExecutorService observer=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
 private static final java.util.concurrent.atomic.AtomicLong generation=new java.util.concurrent.atomic.AtomicLong();
 // The menu and the worker arbitrate a retry under the same lock.
 // Stop and a new setup can always invalidate a recovery.
 private static long recovering=-1;
 private static Runnable listener;
 static synchronized void listen(Runnable callback){listener=callback;}
 static synchronized void remove(Runnable callback){if(listener==callback)listener=null;}
 static synchronized boolean recovering(){return recovering>=0&&current(recovering);}
 static synchronized long begin(){
  long token=generation.incrementAndGet();
  if(recovering>=0)finishRecovery(recovering);
  return token;
 }
 static synchronized long beginRetry(){return recovering()?-1:begin();}
 static synchronized boolean startRecovery(long token){
  if(!current(token)||recovering())return false;
  recovering=token;
  if(listener!=null)listener.run();
  return true;
 }
 static synchronized void finishRecovery(long token){
  if(recovering!=token)return;
  recovering=-1;
  if(listener!=null)listener.run();
 }
 static long token(){return generation.get();}
 static boolean current(long token){return generation.get()==token;}

 static void afterStop(long token,java.util.function.IntConsumer check){
  for(int seconds:new int[]{2,10,30}){
   observer.schedule(()->{
    if(current(token))new Thread(()->check.accept(seconds),"HueStopCheck").start();
   },seconds,java.util.concurrent.TimeUnit.SECONDS);
  }
 }

 static void observe(android.content.Context context,String id,boolean desired,long token) {
  final android.content.Context app=context.getApplicationContext();
  for(int seconds:new int[]{2,10,30,60})
   observer.schedule(()->sample(app,id,desired,token,seconds),seconds,java.util.concurrent.TimeUnit.SECONDS);
 }

 static void sample(android.content.Context app,String id,boolean desired,long token,int seconds){
   if(generation.get()!=token){Diagnostics.event(id,"observation.skipped","newer_request=true");return;}
   Diagnostics.event(id,"observation.begin","after_seconds="+seconds);
   Diagnostics.network(app,id);
   String saved="unknown",ambilight="unknown";
   String active=UiStatus.nativeActiveValue();
   try{
    TvApiClient tv=new TvApiClient(app,id);
    tv.limitOperationTime(4000);
    saved=tv.getPower();
   }catch(Exception e){Diagnostics.error(id,"observation.power.error",e);}
   if(!current(token))return;
   if(desired&&"On".equals(saved)&&(seconds==10||seconds==30)&&"false".equals(active))
    new Thread(()->checkV2(app,id,seconds,token),"HueV2Check").start();
   // An Ambilight menu timeout must not erase the native state or skip the Bridge check.
   try{
    TvApiClient tv=new TvApiClient(app,id);
    tv.limitOperationTime(3500);
    ambilight=tv.getAmbilightPower();
   }catch(Exception e){Diagnostics.error(id,"observation.ambilight.error",e);}
   if(current(token))Diagnostics.event(id,"observation.result","after_seconds="+seconds+" saved="+saved+
       " matches_request="+((desired?"On":"Off").equals(saved))+" native_active="+active+
       " ambilight="+ambilight);
 }
 private static void checkV2(android.content.Context app,String id,int seconds,long token){
  if(generation.get()!=token)return;
  String mac=UiStatus.nativeMac(app);
  if(!"BSB002".equals(UiStatus.bridgeModel(app,mac))||JointSpace.privateOnly(app))return;
  String result="no_profile";
  try{
   String host;
   try(NativeLink link=new NativeLink(app)){host=link.call(10);}
   for(DirectBridgeProfiles.Profile profile:DirectBridgeProfiles.all(app)){
    if(generation.get()!=token)return;
    if(!mac.equals(profile.mac))continue;
    if(!profile.host.equals(host)){result="address_mismatch";break;}
    result="identity_unverified";
    HueEntertainmentApi api=new HueEntertainmentApi(app,host,profile.token);
    api.verifyBridge(mac);
    if(generation.get()!=token)return;
    result="authorization_unverified";
    api.applicationId();
    result="verified";break;
   }
  }catch(Exception e){if("no_profile".equals(result))result="unavailable";}
  if(generation.get()!=token)return;
  Diagnostics.event(id,"native.v2.check","after_seconds="+seconds+" result="+result+
      " registration="+NativeIdentity.registration(app,mac)+" configured="+NativeBridgeSelection.hasLamps(app)+" native_active="+UiStatus.nativeActiveValue());
 }
}
