package local.tv.hue;

import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.SystemClock;
import java.io.IOException;
import java.net.*;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** Receives Philips ExtPixels from the local TV before the Hue stream is opened. */
final class AmbilightAirSource implements RootSyncCore.Source {
 static final String MARKER="ambilight_air_v1";
 private static final long MAX_FRAME_AGE_MS=1500;
 static final class Unavailable extends IOException {
  final boolean received;
  boolean pairedBursts;
  Unavailable(boolean received){this.received=received;}
  String messageKey(boolean previousAttemptReceived){
   if(pairedBursts)return "air_bursts";
   return received||previousAttemptReceived?"air_intermittent":"air_unavailable";
  }
 }
 private final Context context;
 private final BooleanSupplier activateAir;
 private final BooleanSupplier cancelled;
 private final CountDownLatch firstFrame=new CountDownLatch(1);
 private final String diagnosticId;
 private final int attempt;
 private AirFrameStats startup;
 private MulticastSocket socket;
 private WifiManager.MulticastLock lock;
 private List<RootSyncCore.Lamp> lamps;
 private volatile Frame latest;
 private volatile IOException receiveError;
 final RgbTrace rgbTrace=new RgbTrace();
 private DirectColorSmoother smoother;
 private int airCorrection;
 private SyncProfile airProfile;
 private volatile HybridMeasured hybrid;
 private static final class Frame {
  final int[][] zones;
  final long time=SystemClock.elapsedRealtime();
  Frame(int[][] zones){this.zones=zones;}
 }
 AmbilightAirSource(Context context){this(context,()->false,()->false);}
 AmbilightAirSource(Context context,BooleanSupplier activateAir,BooleanSupplier cancelled){
  this(context,activateAir,cancelled,Diagnostics.id(),1);
 }
 AmbilightAirSource(Context context,BooleanSupplier activateAir,BooleanSupplier cancelled,String id,int attempt){
  this.diagnosticId=id;
  this.attempt=attempt;
  this.context=context.getApplicationContext();
  this.activateAir=activateAir;
  this.cancelled=cancelled;
 }
 public String capture(){return MARKER;}
 public boolean listenFirst(){return true;}
 public void verifyInput()throws Exception{
  if(cancelled.getAsBoolean())throw new InterruptedException("Direct start cancelled");
  if(!fresh(latest))throw new Unavailable(latest!=null);
 }
 public void start(List<RootSyncCore.Lamp> selection)throws Exception{
  startup=new AirFrameStats(SystemClock.elapsedRealtime());
  String outcome="error";
  try{
   startReceiver(selection);
   outcome="ready";
  }catch(Unavailable e){
   e.pairedBursts=startup.pairedBursts();
   outcome=e.received?"interrupted":"no_frames";
   throw e;
  }catch(InterruptedException e){
   outcome="cancelled";
   throw e;
  }finally{
   Diagnostics.event(diagnosticId,"direct.air.startup","attempt="+attempt+" outcome="+outcome+" "+
       startup.finish(SystemClock.elapsedRealtime()));
  }
 }
 private void startReceiver(List<RootSyncCore.Lamp> selection)throws Exception{
  lamps=selection;
  SyncProfile profile=DirectSmoothing.settings(context,"air");
  airProfile=profile;
  if(HybridMeasured.enabled(context))hybrid=new HybridMeasured(context,selection,diagnosticId);
  airCorrection=profile.airCorrection;
  rgbTrace.start(profile);
  smoother=DirectSmoothing.create(context,profile,hybrid);
  WifiManager wifi=context.getSystemService(WifiManager.class);
  if(wifi!=null){lock=wifi.createMulticastLock("AmbilightHueAir");lock.acquire();}
  socket=new MulticastSocket(null);
  socket.setReuseAddress(true);
  socket.bind(new InetSocketAddress(2920));
  InetSocketAddress group=new InetSocketAddress("224.8.0.8",2920);
  Set<InetAddress> local=new HashSet<>();
  int joined=0;
  for(NetworkInterface network:Collections.list(NetworkInterface.getNetworkInterfaces())){
   if(!network.isUp()||network.isLoopback()||!network.supportsMulticast())continue;
   try{
    socket.joinGroup(group,network);
    local.addAll(Collections.list(network.getInetAddresses()));
    joined++;
   }catch(IOException error){Diagnostics.error(diagnosticId,"direct.air.join.error",error);}
  }
  if(joined==0)throw new Unavailable(false);
  MulticastSocket receiver=socket;
  Thread reader=new Thread(()->receive(receiver,local),"ambilight-air-receiver");
  reader.setDaemon(true);
  reader.start();
  boolean ready=awaitFrame(750);
  if(ready){
   try{awaitContinuousFrames(650);}catch(Unavailable gap){ready=false;}
  }
  if(!ready){
   boolean repairing=activateAir.getAsBoolean();
   // Wait on the same socket during a delayed wake, even without a foreground wizard.
   int budget=repairing?6000:4500;
   Diagnostics.event(diagnosticId,"direct.air.wait","wizard="+repairing+" timeout_ms="+budget);
   if(!awaitFrame(budget))throw new Unavailable(latest!=null);
   awaitContinuousFrames(budget);
  }
  read();
  Diagnostics.event(diagnosticId,"direct.air.first_frame","zones=10");
  for(RootSyncCore.Lamp lamp:selection)if(lamp.angle==9){
   Diagnostics.event(diagnosticId,"direct.bottom","source=air zone_id=10");
   break;
  }
 }
 private boolean awaitFrame(long timeoutMs)throws InterruptedException,Unavailable{
  long deadline=SystemClock.elapsedRealtime()+timeoutMs;
  while(true){
   if(cancelled.getAsBoolean())throw new InterruptedException("Direct start cancelled");
   long remaining=deadline-SystemClock.elapsedRealtime();
   if(remaining<=0)return false;
   if(firstFrame.await(Math.min(remaining,200),TimeUnit.MILLISECONDS)){
    if(receiveError!=null||latest==null)throw new Unavailable(latest!=null);
    if(cancelled.getAsBoolean())throw new InterruptedException("Direct start cancelled");
    return true;
   }
  }
 }
 private void awaitContinuousFrames(long timeout) throws InterruptedException,Unavailable{
  Frame first=latest;
  long deadline=SystemClock.elapsedRealtime()+timeout;
  while(SystemClock.elapsedRealtime()<deadline){
   if(cancelled.getAsBoolean())throw new InterruptedException("Direct start cancelled");
   Frame current=latest;
   if(receiveError!=null)break;
   long now=SystemClock.elapsedRealtime();
   if(current==null||now-current.time>=250)first=null;
   else if(first==null)first=current;
   else if(current.time-first.time>=350)return;
   Thread.sleep(40);
  }
  throw new Unavailable(latest!=null);
 }
 private void receive(MulticastSocket receiver,Set<InetAddress> local){
  byte[] data=new byte[512];
  DatagramPacket packet=new DatagramPacket(data,data.length);
  long window=SystemClock.elapsedRealtime();
  int frames=0;
  try{
   while(!receiver.isClosed()){
    packet.setLength(data.length);
    receiver.receive(packet);
    if(!local.contains(packet.getAddress()))continue;
    int[][] zones=AirFrame.decode(data,packet.getLength());
    if(zones==null){if(startup!=null)startup.rejected();continue;}
    Frame frame=new Frame(zones);
    HybridMeasured h=hybrid;
    if(h!=null)h.onAir(zones,frame.time);
    latest=frame;
    firstFrame.countDown();
    if(startup!=null)startup.sample(frame.time,zones);
    frames++;
    long now=SystemClock.elapsedRealtime();
    if(now-window>=5000){
     Diagnostics.event(diagnosticId,"direct.air.window","frames="+frames+" window_ms="+(now-window)+" zones=10");
     frames=0;window=now;
    }
   }
  }catch(IOException error){
   if(!receiver.isClosed()){
    receiveError=error;
    Diagnostics.error(diagnosticId,"direct.air.receive.error",error);
   }
  }finally{firstFrame.countDown();}
 }
 boolean dimNeutral(){
  Frame f=latest;
  return fresh(f)&&AirProfiles.dimNeutral(f.zones);
 }
 boolean receivingFrames(){return fresh(latest);}
 boolean receivingColors(){
  Frame frame=latest;
  if(!fresh(frame))return false;
  for(int[] zone:frame.zones)
   if(zone[0]!=0||zone[1]!=0||zone[2]!=0)return true;
  return false;
 }
 private boolean fresh(Frame frame){
  return receiveError==null&&frame!=null&&SystemClock.elapsedRealtime()-frame.time<=MAX_FRAME_AGE_MS;
 }
 public int[][] read()throws Exception{
  Frame frame=latest;
  if(!fresh(frame))
   throw new Unavailable(frame!=null);
  int[][] rgb=new int[lamps.size()][];
  for(int i=0;i<rgb.length;i++)rgb[i]=frame.zones[lamps.get(i).angle];
  long now=System.nanoTime();
  HybridMeasured current=hybrid;
  if(current!=null)current.prepareAir(rgb,now,airProfile,smoother,SystemClock.elapsedRealtime()-frame.time);
  int[][] filtered=smoother.apply(rgb,now);
  int[][] corrected=AirColorCorrection.apply(filtered,airCorrection);
  corrected=AirColorCorrection.highlights(smoother.beforeGain(),filtered,corrected,airProfile);
  if(current!=null){
   HybridMeasured.Sample sample=current.select(frame.zones,frame.time,corrected);
   if(sample!=null)return current.finish(current.render(sample,now,airProfile.adjust(corrected),rgbTrace,frame.zones),now,true);
   rgbTrace.profile(airProfile);
  }
  int[][] result=rgbTrace.process(now,null,frame.zones,rgb,smoother.beforeGain(),filtered,corrected,false,false,airCorrection);
  return current==null?result:current.finish(result,now,false,smoother.beforeGain());
 }
 public void restore(String marker)throws IOException{
  if(!MARKER.equals(marker))throw new IOException("Unknown Air recovery record");
  if(socket!=null)socket.close();
  if(hybrid!=null){hybrid.close();hybrid=null;}
  if(lock!=null&&lock.isHeld())lock.release();
 }
}
