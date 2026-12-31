package local.tv.hue;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.IBinder;
import android.os.ResultReceiver;
import android.os.SystemClock;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Owns a single synchronization session independently of the setup screen. */
public final class RootSyncService extends Service {
 static final String START="local.tv.hue.root.START", STOP="local.tv.hue.root.STOP";
 static final String RESUME="local.tv.hue.root.RESUME";
 static final String PAUSE_UPDATE="local.tv.hue.root.PAUSE_UPDATE", RESUME_UPDATE="local.tv.hue.root.RESUME_UPDATE";
 private volatile ResultReceiver updateReply;
 private int updateSession=-1;
 static final String RESUME_PREFS="direct_resume";
 static final String AIR_ACTIVATION="local.tv.hue.root.AIR_ACTIVATION";
 private static volatile String state="off";
 static final class SessionInfo{
  final String id,bridge,area,areaName;
  final java.util.List<RootSyncCore.Lamp> lamps;
  SessionInfo(String id,String bridge,String area,String areaName,java.util.List<RootSyncCore.Lamp> lamps){
   this.id=id;this.bridge=DirectBridgeProfiles.mac(bridge);this.area=area;this.areaName=areaName;
   this.lamps=java.util.Collections.unmodifiableList(new java.util.ArrayList<>(lamps));
  }
 }
 private static volatile SessionInfo activeSession;
 static SessionInfo calibrationSession(){return "running".equals(state)?activeSession:null;}
 private static volatile boolean usingAir;

 private static volatile BridgeMonitor bridgeStatus;
 private static volatile SyncIssue lastIssue;
 static SyncIssue issue(){return lastIssue;}
 private String sessionConsent="";
 private static volatile String failureKey="sync_failed";
 private volatile boolean manualStop;
 private final AtomicBoolean stopRequested=new AtomicBoolean();
 private final Object retrySignal=new Object();
 private static final String BRIDGE_LOST="bridge_stream_lost", BRIDGE_BUSY="bridge_owner_changed";
 private static final String AIR_FRAME_LOST="air_frames_lost";
 private static final int MAX_RESUME_ATTEMPTS=6;
 private static final String JOINTSPACE_LOST="jointspace_lost";
 // Philips may stagger service restarts by tens of seconds under memory pressure.
 private static final int MAX_JOINTSPACE_ATTEMPTS=30;
 private static final int AIR_START_LIMIT=3;
 private static volatile int manualAirAttempt;
 private static volatile String retryKey="";
 private static volatile int retryNumber;
 private static final long STABLE_SESSION_MS=10000;
 private static int retryDelay(boolean reconnecting,int failed){
  if(reconnecting)return failed==0?1000:failed<10?2000:5000;
  return 5000;
 }
 private static int bridgeDelay(int failures){
  return Math.min(12000,1500<<Math.min(3,failures));
 }
 private static long airLimit(boolean nativeInactive,boolean verified){
  return nativeInactive&&verified?150000:45000;
 }
 private long runningSince;
 private long loungeWake=-1;
 private Thread worker;
 private final StandbyNetwork network=new StandbyNetwork(()->{
  synchronized(retrySignal){retrySignal.notifyAll();}
 });
 @Override public void onCreate(){super.onCreate();network.start(this);}
 private boolean standbyBlocked(){
  return !interactive()&&(network.blocked()||RootRecovery.pending(this)&&StandbyNetwork.restricted(this));
 }

 static String retryLabel(android.content.Context c){
  int attempt=manualAirAttempt;
  if(attempt>0&&"starting".equals(state))
   return "Ambilight Air · "+String.format(SetupStrings.get(c,"air_start_attempt"),attempt,AIR_START_LIMIT);
  String key=retryKey;
  if(key.isEmpty())return "";
  String label=DirectText.get(c,key);
  return retryNumber>0?label+" · "+DirectText.get(c,"retry_attempt")+" "+retryNumber:label;
 }
 static String state(){return state;}
 static void recoveryCompleted(){
  if("recovery".equals(state))state="off";
 }
 static boolean sessionActive(){return "starting".equals(state)||"running".equals(state)||"waiting".equals(state);}
 static boolean resumeRequested(android.content.Context context){
  return context.getSharedPreferences(RESUME_PREFS,0).getBoolean("requested",false);
 }
 private synchronized void rememberResume(boolean requested){
  if(requested&&stopRequested.get())return;
  if(!getSharedPreferences(RESUME_PREFS,0).edit().putBoolean("requested",requested).commit())
   Diagnostics.event("direct","direct.resume.preference_failed","requested="+requested);
 }
 static boolean airEnabledInferred(){
  BridgeMonitor monitor=bridgeStatus;
  return "running".equals(state)&&monitor!=null&&monitor.confirmed();
 }
 static boolean wizardVerified(){
  BridgeMonitor monitor=bridgeStatus;
  if(!"running".equals(state)||monitor==null)return false;
  long sent=monitor.lastFrame;
  return SetupFlow.verified(monitor.ownedRecently(),sent>=0&&SystemClock.elapsedRealtime()-sent<3000,
      monitor.source!=null,monitor.source!=null&&monitor.source.receivingColors());
 }
 static String activeAreaName(){SessionInfo session=activeSession;return session==null?"":session.areaName;}
 static String failureKey(){return failureKey;}
 @Override public IBinder onBind(Intent intent){return null;}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  String action=intent==null?"":intent.getAction();
  if(PAUSE_UPDATE.equals(action)){
   ResultReceiver reply=intent.getParcelableExtra("reply");
   int session=intent.getIntExtra(UpdateSync.EXTRA,-1);
   if(reply==null||worker==null||stopRequested.get()||!UpdateSync.arm(this,session,UpdateSync.target(intent))){
    if(reply!=null)reply.send(0,null);
    if(worker==null)stopSelf();
    return START_NOT_STICKY;
   }
   updateSession=session;
   updateReply=reply;
   stopRequested.set(true);
   synchronized(retrySignal){retrySignal.notifyAll();}
   Diagnostics.event("update","update.sync.pausing","session="+session);
   return START_NOT_STICKY;
  }
  if(STOP.equals(action)){
   manualStop=true;stopRequested.set(true);
   synchronized(retrySignal){retrySignal.notifyAll();}
   UpdateSync.clear(getSharedPreferences(RESUME_PREFS,0).edit()).putBoolean("requested",false).commit();
   if(worker==null)stopSelf();
   return START_NOT_STICKY;
  }
  boolean manual=START.equals(action);
  boolean update=RESUME_UPDATE.equals(action)&&worker==null
      &&UpdateSync.consume(this,intent.getIntExtra(UpdateSync.EXTRA,-1));
  boolean resume=update||((intent==null||RESUME.equals(action))&&resumeRequested(this));
  if(!manual&&!resume){if(worker==null)stopSelf();return START_NOT_STICKY;}
  if(worker!=null)return START_STICKY;
  if(manual&&UpdateSync.pending(this))UpdateSync.clear(getSharedPreferences(RESUME_PREFS,0).edit()).commit();
  NotificationManager notifications=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  String channel="root_sync";
  android.content.Context localized=AppLanguage.wrap(this);
  notifications.createNotificationChannel(new NotificationChannel(channel,DirectText.get(localized,"notification_channel"),NotificationManager.IMPORTANCE_LOW));
  Intent open=new Intent(this,RootAreasActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  PendingIntent pending=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification notification=new Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_media_play)
   .setContentTitle("Ambilight + Hue").setContentText(DirectText.get(localized,"option")).setContentIntent(pending).setOngoing(true).build();
  startForeground(4201,notification);
  Diagnostics.init(this);
  if(resume)Diagnostics.event("direct","direct.resume.trigger",update?"update":intent==null?"service_restart":"boot");
  lastIssue=null;
  sessionConsent=manual?intent.getStringExtra("consent"):null;
  retryKey="";retryNumber=0;stopRequested.set(false);failureKey="sync_failed";state="starting";
  ResultReceiver activation=manual?intent.getParcelableExtra(AIR_ACTIVATION):null;
  manualStop=false;pausedWhite=new HueWhiteRestore.Pause();pausedKey=null;
  worker=new Thread(()->{
   if(update&&RootRecovery.pending(this)){
    // A previous build may have been replaced mid-stream. Do not write
    // old light states over native Philips sync or an unknown TV state.
    try{
     if(!"Off".equals(DirectStatus.whileWaiting(this,"update",false).nativePower))
      throw new IllegalStateException("Native synchronization is active");
    }catch(Exception unavailable){
     Diagnostics.error("update","update.sync.recovery_blocked",unavailable);
     rememberResume(false);state="recovery";failureKey="recovery";
     new android.os.Handler(getMainLooper()).post(()->{worker=null;stopSelf();});
     return;
    }
   }
   runRequestedSession(resume,activation);
  },"root-sync");
  worker.start();
  return START_STICKY;
 }
 private final class BridgeMonitor implements Runnable {
  private final HueEntertainmentApi api;
  private final EntertainmentAreaSelection.ChannelWatch channels;
  private final String area;
  private final AmbilightAirSource source;
  private volatile long confirmedAt=-1, lastFrame=-1;
  private volatile long lastOwned=SystemClock.elapsedRealtime(); // already checked at lease.start()
  private volatile String ended;
  String stopReason(){
   if(ended!=null)return ended;
   long age=SystemClock.elapsedRealtime()-lastOwned;
   if(age<15000)return null;
   Diagnostics.event(operation,"direct.bridge.monitor","ownership_unverified_ms="+age);
   return BRIDGE_LOST;
  }

  private final String operation;
  BridgeMonitor(String operation,HueEntertainmentApi api,String area,EntertainmentAreaSelection.ChannelWatch channels,AmbilightAirSource source){
   this.operation=operation;this.api=api;this.area=area;this.source=source;
   this.channels=channels;
  }

  boolean ownedRecently(){
   long time=confirmedAt;
   return !stopRequested.get()&&ended==null&&time>=0&&SystemClock.elapsedRealtime()-time<=10000;
  }
  boolean confirmed(){
   return ownedRecently()&&source!=null&&source.receivingColors();
  }

  @Override public void run(){
   try{
    while(!stopRequested.get()&&!Thread.currentThread().isInterrupted()){
     try{
      EntertainmentLease.Owner owner=api.owner(area,channels);
      if(owner==EntertainmentLease.Owner.OURS){
       lastOwned=confirmedAt=SystemClock.elapsedRealtime();
      }else{
       channels.reset();
       confirmedAt=-1;
       Diagnostics.event(operation,"direct.bridge.monitor","owner="+owner);
       if(owner==EntertainmentLease.Owner.FREE||owner==EntertainmentLease.Owner.OTHER){
        ended=owner==EntertainmentLease.Owner.FREE?BRIDGE_LOST:BRIDGE_BUSY;
        return;
       }
      }
     }catch(EntertainmentAreaSelection.ChannelsChanged changed){
      confirmedAt=-1;
      ended=BRIDGE_LOST;
      Diagnostics.event("direct","direct.mapping.changed","phase=stream consistent_reads=2");
      return;
     }catch(Exception error){
      channels.reset();
      confirmedAt=-1;
      if(!Thread.currentThread().isInterrupted()&&!stopRequested.get()){
       Diagnostics.error(operation,"direct.bridge.monitor.error",error);
       Diagnostics.network(RootSyncService.this,operation);
      }
     }
     Thread.sleep(5000);
    }
   }catch(InterruptedException error){
    Thread.currentThread().interrupt();
   }
  }
 }

 private boolean profileEnabled(String key,boolean fallback){
  return getSharedPreferences("direct_tuning",0).getBoolean(key,fallback);
 }
 private boolean allowLounge(){
  return profileEnabled(AirProfiles.LOUNGE,AirProfiles.DEFAULT_LOUNGE);
 }
 private boolean loungeResume(){
  return allowLounge()&&JointSpace.useAir(this)&&"true".equals(UiStatus.lounge());
 }
 private final class TvStatusMonitor implements Runnable {
  private final JointSpaceStatus joint;
  private JointSpaceStatus.Decision previous=JointSpaceStatus.Decision.OK;
  private final String id;
  private volatile long unavailableSince=-1;
  private volatile boolean verifiedAir,guardOn;
  private volatile String confirmedStop;
  private final PhilipsSession reader;
  private final AmbilightAirSource air;
  private final AirProfiles profiles=new AirProfiles();
  private final boolean allowSleep=profileEnabled(AirProfiles.SLEEP,AirProfiles.DEFAULT_SLEEP);
  private boolean transition;
  TvStatusMonitor(String id,PhilipsSession reader,AmbilightAirSource air){
   this.id=id;this.reader=reader;this.air=air;
   joint=air==null?new JointSpaceStatus(SystemClock.elapsedRealtime()):null;
  }
  private boolean current(){
   SessionInfo info=activeSession;
   return info!=null&&info.id.equals(id)&&!stopRequested.get()&&!Thread.currentThread().isInterrupted();
  }
  boolean pauseOnAirGap(Exception failure){
   if(!(failure instanceof AmbilightAirSource.Unavailable)||air==null||!current()
       ||!((AmbilightAirSource.Unavailable)failure).received||air.receivingFrames()
       ||!interactive()||!UiStatus.paired(RootSyncService.this))return false;
   // The next regular status check can be several seconds away. Read the
   // actual style, never the legacy endpoint that reports Off on HDMI gaps.
   long start=SystemClock.elapsedRealtime();
   try{
    TvApiClient tv=new TvApiClient(RootSyncService.this,id);
    tv.limitOperationTime(1200);
    String power=tv.getPower();
    String style="Off".equals(power)?tv.menuPower():"unknown";
    boolean special="true".equals(UiStatus.lounge())||"true".equals(UiStatus.ambisleep());
    boolean cancel=!current()||!interactive()||"true".equals(UiStatus.nativeActiveValue())
        ||confirmedStop!=null&&!"ambilight_off".equals(confirmedStop);
    boolean off=DirectPause.airOff(power,style,air.receivingFrames(),special,cancel);
    Diagnostics.event(id,"direct.air.gap_check","style="+style+" native="+power+" pause="+off
        +" elapsed_ms="+(SystemClock.elapsedRealtime()-start));
    return off;
   }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
   catch(Exception unavailable){Diagnostics.error(id,"direct.air.gap_check_failed",unavailable);}
   return false;
  }
  String stopReason(boolean owned){
   String stop=confirmedStop;
   if(stop!=null)return stop;
   if(joint==null){
    long since=unavailableSince;
    return since>=0&&SystemClock.elapsedRealtime()-since>=airLimit(verifiedAir,airEnabledInferred())
        ?"tv_status_unverified":null;
   }
   JointSpaceStatus.Decision decision=joint.evaluate(SystemClock.elapsedRealtime(),owned);
   if(decision!=previous){
    previous=decision;
    Diagnostics.event(id,"direct.tv_status.guard","decision="+decision+" owned="+owned);
   }
   stop=confirmedStop;
   if(stop!=null)return stop;
   return decision==JointSpaceStatus.Decision.EXPIRED?"tv_status_unverified":null;
  }
  @Override public void run(){
   long delay=joint==null?5000:2000;
   boolean retry=false;
   while(current()){
    String check="native_sync";
    try{
     Thread.sleep(delay);
     if(!current())return;
     if(joint!=null)joint.begin(SystemClock.elapsedRealtime());
     DirectStatus tv=DirectStatus.read(RootSyncService.this,id,retry,reader);
     if(!current())return;
     String nativePower=tv.nativePower;
     if("On".equals(nativePower)){confirmedStop="native_sync_enabled";return;}
     check="ambilight";
     String ambilight=tv.ambilight;
     guardOn=air!=null&&"On".equals(ambilight)&&"Off".equals(nativePower)&&!tv.ambilightFallback;
     if(UiStatus.panelOff()&&"Off".equals(ambilight)&&!tv.ambilightFallback
         &&"Off".equals(nativePower)&&!"true".equals(UiStatus.lounge())&&!"true".equals(UiStatus.ambisleep())){
      // Eco leaves Android interactive. A confirmed menu Off outranks stale Air frames.
      Diagnostics.event(id,"direct.eco.off","confirmed=true");
      confirmedStop="ambilight_off";return;
     }
     if(air!=null){
      String sleep=UiStatus.ambisleep();
      if("true".equals(sleep))guardOn=false;
      if(!current())return;
      if(profiles.update(sleep))
       Diagnostics.event(id,"direct.ambisleep","active="+profiles.sleeping()+" enabled="+allowSleep);
      if(profiles.sleeping()&&!allowSleep){confirmedStop="ambisleep_disabled";return;}
      if("3000669".equals(android.os.Build.VERSION.INCREMENTAL)){
       // A failed menu read can fall back to a stale Off even during live video.
       // Reuse the bounded status retry without changing startup or legacy PIN reads.
       if(tv.ambilightFallback&&"Off".equals(ambilight)){
        if(!retry)Diagnostics.event(id,"direct.ambilight.fallback_ignored","power=Off");
        ambilight="unknown";
       }
       boolean eligible="On".equals(ambilight)&&"Off".equals(nativePower)&&"false".equals(sleep)
           &&interactive()&&!retry&&!UiStatus.panelOff()&&"false".equals(UiStatus.lounge())
           &&UiStatus.paired(RootSyncService.this);
       if(eligible){
        String power="unknown";
        TvApiClient tvApi=null;
        try{
         tvApi=new TvApiClient(RootSyncService.this,id);
         tvApi.limitOperationTime(2000);
         power=tvApi.externalAmbilightPower();
        }catch(InterruptedException interrupted){throw interrupted;}
        catch(Exception unavailable){Diagnostics.event(id,"direct.external.unavailable","");}
        if(!current())return;
        if(profiles.needsOffCheck(power,air.dimNeutral(),SystemClock.elapsedRealtime())){
         // Live grey frames and legacy Off can coincide with a lost HDMI signal.
         // Keep streaming unless the selected TV style independently confirms Off.
         String menu="unknown";
         try{
          if(tvApi!=null)menu=tvApi.menuPower();
         }catch(InterruptedException interrupted){throw interrupted;}
         catch(Exception unavailable){Diagnostics.error(id,"direct.external.menu_unavailable",unavailable);}
         if(!current())return;
         if("Off".equals(menu)&&interactive()&&"false".equals(UiStatus.ambisleep())
             &&!UiStatus.panelOff()&&"false".equals(UiStatus.lounge())){
          Diagnostics.event(id,"direct.external.off","transition=on_to_off menu=Off verified=true");
          confirmedStop="ambilight_off";return;
         }
         Diagnostics.event(id,"direct.external.ignored","transition=on_to_off menu="+menu+" neutral=true");
        }
       }else profiles.resetExternal();
      }
      boolean keep=profiles.allowTransition(allowSleep,air.receivingFrames(),nativePower,ambilight,SystemClock.elapsedRealtime());
      if(keep!=transition){
       transition=keep;
       Diagnostics.event(id,"direct.ambisleep.transition","waiting="+keep);
      }
      if(keep)ambilight="On";
     }
     if("Off".equals(ambilight)){confirmedStop="ambilight_off";return;}
     if(!"Off".equals(nativePower)||!"On".equals(ambilight))
      throw new java.io.IOException("TV status unavailable");
     long lastVerified=SystemClock.elapsedRealtime();
     if(joint!=null){
      delay=joint.pollDelay(lastVerified,retry);
      joint.verified(lastVerified);
     }else delay=transition?2000:5000;
     if(retry)Diagnostics.event(id,"direct.tv_status.recovered","outage_ms="+(lastVerified-unavailableSince));
     if(retry&&current())retryKey="";
     unavailableSince=-1;
     retry=false;
    }catch(InterruptedException e){
     Thread.currentThread().interrupt();return;
    }catch(Exception e){
     if(!current())return;
     String active=UiStatus.nativeActiveValue();
     if(!current())return;
     if("true".equals(active)){confirmedStop="native_sync_enabled";return;}
     if(!UiStatus.paired(RootSyncService.this)){
      confirmedStop="tv_pair_required";return;
     }
     guardOn=false;
     verifiedAir="false".equals(active);
     if(!retry){
      unavailableSince=android.os.SystemClock.elapsedRealtime();
      retryNumber=0;
      retryKey="retry_status";
      Diagnostics.error(id,"direct.tv_status."+check+".retry",e);
     }
     retry=true;delay=usingAir?2000:500;
    }finally{
     if(joint!=null)joint.finish();
    }
   }
  }
 }

 private boolean activateAir(ResultReceiver activation,String diagnosticId){
  if(activation==null||stopRequested.get())return false;
  CountDownLatch reply=new CountDownLatch(1);
  AtomicBoolean accepted=new AtomicBoolean();
  Bundle data=new Bundle();
  data.putParcelable(AirWizardActivation.REPLY,new ResultReceiver(null){
   @Override protected void onReceiveResult(int code,Bundle ignored){
    accepted.set(code==1);
    reply.countDown();
   }
  });
  activation.send(0,data);
  try{
   boolean started=reply.await(800,TimeUnit.MILLISECONDS)&&accepted.get();
   Diagnostics.event(diagnosticId,"air.activation.requested","wizard_started="+started);
   return started;
  }catch(InterruptedException e){
   Thread.currentThread().interrupt();
   return false;
  }
 }

 private boolean interactive(){
  return getSystemService(android.os.PowerManager.class).isInteractive();
 }
 private void waitForRetry(long millis)throws InterruptedException{
  synchronized(retrySignal){
   if(!stopRequested.get())retrySignal.wait(millis);
  }
 }
 private HueWhiteRestore.Pause pausedWhite;
 private boolean awaitAmbilight() throws InterruptedException {
  retryNumber=0;retryKey="retry_ambilight";
  state="waiting";
  Diagnostics.event("direct","direct.ambilight.wait","panel_off="+UiStatus.panelOff());
  long since=SystemClock.elapsedRealtime();
  int delay=0,failures=0;
  while(!stopRequested.get() && resumeRequested(this)){
   if(delay>0)waitForRetry(delay);
   delay=3000;
   if(stopRequested.get()||!resumeRequested(this)||RootRecovery.pending(this))return false;
   if(!interactive()){delay=10000;continue;}
   if("true".equals(UiStatus.nativeActiveValue()))return false;
   try{
    long readStart=SystemClock.elapsedRealtime();
    DirectStatus tv=DirectStatus.whileWaiting(this,"direct",true);
    long now=SystemClock.elapsedRealtime();
    if(!tv.ambilightFallback&&"Off".equals(tv.nativePower)&&
       ("Off".equals(tv.ambilight)||"On".equals(tv.ambilight))){
     if(failures>0)Diagnostics.event("direct","direct.ambilight.read_recovered","failures="+failures);
     failures=0;
    }
    if(now-since<30000&&now-readStart<800&&!tv.ambilightFallback&&
       "Off".equals(tv.nativePower)&&"Off".equals(tv.ambilight)&&!UiStatus.panelOff())delay=1000;
    DirectPause.Decision decision=DirectPause.decide(resumeRequested(this),stopRequested.get(),
       RootRecovery.pending(this),"true".equals(UiStatus.nativeActiveValue()),tv.nativePower,tv.ambilight,tv.ambilightFallback);
    if(decision!=DirectPause.Decision.WAIT){
     Diagnostics.event("direct","direct.ambilight.wait_end","decision="+decision);
     return decision==DirectPause.Decision.RESUME;
    }
   }catch(InterruptedException e){throw e;}
   catch(Exception unavailable){
    // One interruptible wait per failure. Never infer On from a timeout.
    failures=Math.min(4,failures+1);
    delay=UiStatus.panelOff()?5000:failures==1?500:failures==2?1500:failures==3?3000:5000;
    Diagnostics.event("direct","direct.ambilight.read_retry","attempt="+failures+" delay_ms="+delay+
                      " error="+unavailable.getClass().getSimpleName());
   }
  }
  return false;
 }
 private void runRequestedSession(boolean resume,ResultReceiver activation){
  int attempts=0;
  boolean reconnecting=false,blockedWait=false,afterPause=false;
  try {
   while(!stopRequested.get()){
    if(resume){
     // Standby can suspend the LAN even for a foreground service. Do not spend
     // recovery attempts or discard the durable journal during that interval.
     if(standbyBlocked()){
      if(!blockedWait)Diagnostics.event("direct","direct.standby.wait","active=true");
      blockedWait=true;state="waiting";attempts=0;
      waitForRetry(2000);continue;
     }
     if(blockedWait){
      Diagnostics.event("direct","direct.standby.wait","active=false");
      blockedWait=false;
     }
     if(!interactive()&&!loungeResume()){
      state="waiting";
      attempts=0;
      waitForRetry(2000);
      continue;
     }
     state="starting";
     if(RootRecovery.pending(this)){
      try{
       new RootRecovery(this).run();
       Diagnostics.event("direct","direct.resume.restored","recovery_pending="+RootRecovery.pending(this));
      }
      catch(Exception e){
       Diagnostics.error("direct","direct.resume.recovery_error",e);
       if(++attempts>=MAX_RESUME_ATTEMPTS){state="recovery";failureKey="recovery";break;}
       state="waiting";waitForRetry(5000);continue;
      }
     }
     if(stopRequested.get())break;
     Diagnostics.event("direct","direct.resume.attempt","attempt="+(attempts+1));
    }
    runningSince=-1;
    lastIssue=null;
    boolean firstAfterPause=afterPause;
    afterPause=false;
    String reason=runSession(resume?null:activation,reconnecting,!resume);
    if(stopRequested.get())break;
    if("offline".equals(reason)||"permanent".equals(reason)||"selection_changed".equals(reason)||"requested".equals(reason))break;
    if(BRIDGE_BUSY.equals(reason)){
     if(!RootRecovery.pending(this)){
      lastIssue=new SyncIssue(Diagnostics.id(),"area_busy");
      Diagnostics.event(lastIssue.operation,"direct.failed","reason=area_busy");
      state="error";
     }
     break;
    }
    if("native_sync_enabled".equals(reason)||"ambisleep_disabled".equals(reason))break;
    if("tv_pair_required".equals(reason)){failureKey="tv_pair_required";state="error";break;}
    if("ambilight_off".equals(reason)){
     if(!resumeRequested(this)||RootRecovery.pending(this)||!"off".equals(state))break;
     if(!awaitAmbilight())break;
     afterPause=true;
     resume=true;reconnecting=false;attempts=0;continue;
    }
    if("screen_not_interactive".equals(reason)||!interactive()&&resumeRequested(this)&&!loungeResume()){
     resume=true;reconnecting=false;attempts=0;continue;
    }
    // A real, stable stream starts a new retry budget. Brief restarts still count.
    boolean stable=runningSince>=0&&SystemClock.elapsedRealtime()-runningSince>=STABLE_SESSION_MS;
    if(stable)attempts=0;
    if("air_not_supported".equals(reason)||(!UiStatus.paired(this)&&!PhilipsStatus.candidate(this)))break;
    if(runningSince>=0)reconnecting=false;
    if(JOINTSPACE_LOST.equals(reason)||"tv_status_unverified".equals(reason)){
     reconnecting=true;
    }else if(AIR_FRAME_LOST.equals(reason)||BRIDGE_LOST.equals(reason)){
     reconnecting=false;
    }else if(reconnecting){
     // TV status recovered but a subsequent Bridge Start may have
     // timed out. Resolve its journal under the bounded Bridge budget.
     if(!RootRecovery.pending(this))break;
     reconnecting=false;
    }else if(!resume)break;
    // After deep standby Air multicast can lag the first valid TV status.
    // Rejoin once promptly when no Hue session has started. Keep the normal
    // retry budget and backoff for a running stream or repeated failures.
    boolean firstAirResume=resume&&attempts==0&&runningSince<0&&AIR_FRAME_LOST.equals(reason);
    int limit=reconnecting?MAX_JOINTSPACE_ATTEMPTS:MAX_RESUME_ATTEMPTS;
    if(resume&&!stable&&++attempts>=limit){
     Diagnostics.event("direct","direct.resume.exhausted","reason="+reason+" attempts="+attempts);
     if(!RootRecovery.pending(this)){
      if(lastIssue==null)lastIssue=new SyncIssue(Diagnostics.id(),reconnecting?"tv_not_ready":"bridge_failed");
      Diagnostics.event(lastIssue.operation,"direct.retry.exhausted","reason="+reason);
      state="error";
     }
     break;
    }
    resume=true;
    state="waiting";
    int delay=firstAirResume?1000:retryDelay(reconnecting,attempts);
    // The TV can time out again during preflight after confirming On.
    // Retry the entire preflight once sooner. Never reuse its area or probe.
    if(firstAfterPause&&attempts==1&&runningSince<0&&JOINTSPACE_LOST.equals(reason)
       &&!UiStatus.panelOff()&&!RootRecovery.pending(this))delay=500;
    if(BRIDGE_LOST.equals(reason))delay=bridgeDelay(attempts);
    // Some TVs recreate the network interface on wake. Retry the first
    // lost transport promptly, keeping the normal retry budget.
    // Air loss was reported 13 s after wake on the OLED909, after cleanup.
    if((BRIDGE_LOST.equals(reason)||AIR_FRAME_LOST.equals(reason))&&attempts==0&&loungeWake>=0
       &&SystemClock.elapsedRealtime()-loungeWake<20000)delay=1000;
    loungeWake=-1;
    retryNumber=attempts+1;
    retryKey=BRIDGE_LOST.equals(reason)?"retry_bridge":reconnecting?"retry_jointspace":AIR_FRAME_LOST.equals(reason)?"retry_air":"retry_start";
    Diagnostics.event("direct","direct.resume.scheduled","reason="+reason+" next_attempt="+retryNumber+" delay_ms="+delay);
    waitForRetry(delay);
   }
  }catch(InterruptedException e){Thread.currentThread().interrupt();}
  finally{
   retryKey="";retryNumber=0;
   if(manualStop&&updateReply==null&&stopRequested.get()&&!RootRecovery.pending(this))
    RootSyncEngine.finishPause(this,pausedWhite);
   if(!stopRequested.get())rememberResume(false);
   if(RootRecovery.pending(this)){state="recovery";failureKey="recovery";}
   else if(!"error".equals(state)||stopRequested.get()){state="off";lastIssue=null;}
   new android.os.Handler(getMainLooper()).post(()->{
    worker=null;
    ResultReceiver reply=updateReply;
    int session=updateSession;
    updateReply=null;
    updateSession=-1;
    stopSelf();
    if(reply!=null){
     reply.send(1,null);
     UpdateSync.afterPause(this,session);
    }
   });
  }
 }
 // A fast resume is single-use, only after an ordinary Ambilight pause in
 // this worker. Never reuse Bridge data, lamp states or a previous lease.
 private String pausedKey;
 private static String selectionKey(String bridge,String area,String mode,List<RootSyncCore.Lamp> lamps){
  StringBuilder key=new StringBuilder(bridge).append('/').append(area).append('/').append(mode);
  for(RootSyncCore.Lamp lamp:lamps)key.append('/').append(lamp.id).append(':').append(lamp.angle)
      .append(':').append(lamp.distance).append(':').append(lamp.brightness);
  return key.toString();
 }
 private boolean matchingSelection(String key,String mode)throws Exception{
  if(!mode.equals(JointSpace.selected(this))||JointSpace.useAir(this))return false;
  String bridge=DirectBridgeProfiles.current(this).getString("mac","");
  RootSyncPreferences saved=new RootSyncPreferences(this,bridge);
  return key.equals(selectionKey(bridge,saved.loadArea(),mode,saved.loadConfiguration()));
 }
 private String runSession(ResultReceiver activation,boolean reconnecting,boolean manual){
  String previousKey=pausedKey,sessionKey=null;
  pausedKey=null;
  DirectTvApiSource jointSource=null;
  java.util.concurrent.FutureTask<JointSpace.Probe> inspection=null;
  RootSyncEngine engine=null;
  boolean firstAirReceived=false;
  Thread monitorThread=null;
  PhilipsSession reader=new PhilipsSession();
  Thread bridgeStatusThread=null;
  String diagnosticId=Diagnostics.id();String stopReason="requested";
  LoungeNetwork allowance=new LoungeNetwork(this,diagnosticId);
  String stage="recovery_check";
  try{

   if(SettingsBackup.hasInterruptedRestore(this))throw new IllegalStateException("Restore rollback required");
   if(AirSetupActivity.isRunning()){stage="air_setup";throw new IllegalStateException("Finish Ambilight Air setup first");}
   if(RootRecovery.pending(this))throw new IllegalStateException("Recovery required");
   DirectBridgeProfiles.migrate(this);SharedPreferences prefs=DirectBridgeProfiles.current(this);
   String host=prefs.getString("host",""),key=prefs.getString("token",""),client=prefs.getString("clientkey",""),bridge=prefs.getString("mac","");
   stage="tv_pair";if(!UiStatus.paired(this)&&!PhilipsStatus.candidate(this))throw new IllegalStateException("TV API pairing is missing");
   stage="native_sync";
   long startMs=android.os.SystemClock.elapsedRealtime();
   if(manual&&JointSpace.useAir(this))manualAirAttempt=1;
   long sinceStop=NativeHandoff.age(bridge,startMs);
   Diagnostics.event(diagnosticId,"direct.start.check","since_stop_ms="+sinceStop+" source="+
       (JointSpace.useAir(this)?"air":JointSpace.selected(this)));
   if(sinceStop>=0&&!reconnecting){
    for(int n=0;n<6&&NativeHandoff.age(bridge,android.os.SystemClock.elapsedRealtime())>=0;n++){
     if(stopRequested.get())return stopReason;
     if(!"true".equals(UiStatus.nativeActiveValue()))break;
     Thread.sleep(350);
    }
   }
   if(stopRequested.get())return stopReason;
   DirectStatus tv=DirectStatus.read(this,diagnosticId,reconnecting,reader);
   String nativePower=tv.nativePower;
   Diagnostics.event(diagnosticId,"direct.before_start","native="+nativePower+" ambilight="+tv.ambilight);
   if("On".equals(nativePower)){failureKey="native_off";lastIssue=new SyncIssue(diagnosticId,failureKey);state="error";stopReason="native_sync_enabled";return stopReason;}
   if(!"Off".equals(nativePower))throw new IllegalStateException("Native synchronization is unavailable");
   if(JointSpace.useAir(this)&&!profileEnabled(AirProfiles.SLEEP,AirProfiles.DEFAULT_SLEEP)&&"true".equals(UiStatus.ambisleep())){
    stopReason="ambisleep_disabled";return stopReason;
   }
   stage="tv_ambilight";
   String ambilightPower=tv.ambilight;
   if(UiStatus.ecoPanel()&&tv.ambilightFallback&&resumeRequested(this)){
    Diagnostics.event(diagnosticId,"direct.eco.wait","reason=unverified_style");
    stopReason="ambilight_off";return stopReason;
   }
   if("Off".equals(ambilightPower)){
    // A cold manual start must explain why it cannot start. A previously
    // running session can wait for Ambilight after a wake or service restart.
    if(!resumeRequested(this)){
     failureKey="ambilight_on";lastIssue=new SyncIssue(diagnosticId,failureKey);state="error";
    }
    stopReason="ambilight_off";return stopReason;
   }
   if(!"On".equals(ambilightPower))throw new IllegalStateException("TV Ambilight is unavailable");
   if(stopRequested.get())return stopReason;
   RootSyncPreferences saved=new RootSyncPreferences(this,bridge);
   stage="lights_configuration";
   List<RootSyncCore.Lamp> lamps=saved.loadConfiguration();
   stage="area_configuration";
   String configuredArea=saved.loadArea();
   String mode=JointSpace.selected(this);
   String selection=selectionKey(bridge,configuredArea,mode,lamps);
   boolean needProbe=!JointSpace.useAir(this)&&(!AirCapability.available(this)||!"measured".equals(mode));
   if(!manual&&!reconnecting&&selection.equals(previousKey)&&needProbe
       &&!tv.ambilightFallback&&!RootSessionGate.settlingWhite()&&!UiStatus.panelOff()
       &&interactive()&&resumeRequested(this)&&!stopRequested.get()){
    inspection=new java.util.concurrent.FutureTask<>(()->JointSpace.inspect(getApplicationContext(),mode,true));
    new Thread(inspection,"resume-tv-read").start();
    Diagnostics.event(diagnosticId,"direct.resume.probe","parallel=true");
   }
   stage="bridge_identity";
   HueEntertainmentApi api=new HueEntertainmentApi(this,host,key);
   org.json.JSONObject bridgeConfig=api.verifyBridge(bridge);
   Diagnostics.event(diagnosticId,"direct.bridge.ready","model="+bridgeConfig.optString("modelid").replaceAll("[^a-zA-Z0-9_-]","")
       +" firmware="+bridgeConfig.optString("swversion").replaceAll("[^0-9.]",""));
   stage="availability";
   HueEntertainmentApi.Availability available=api.available(lamps);
   Diagnostics.event(diagnosticId,"direct.availability","online="+available.online.size()+" offline="+available.offline.size());
   boolean subset=!available.offline.isEmpty();
   if(subset&&inspection!=null){inspection.cancel(true);inspection=null;}
   boolean manualSubset=false;
   if(subset){
    SyncIssue missing=new SyncIssue(diagnosticId,bridge,configuredArea,available);
    boolean automatic=getSharedPreferences("direct_tuning",0).getBoolean("skip_unreachable",false);
    Diagnostics.event(diagnosticId,"direct.offline","ids="+available.offline+" available="+missing.available+" auto="+automatic);
    manualSubset=missing.consent.equals(sessionConsent);
    if(missing.available==0||(!automatic&&!manualSubset)){
     lastIssue=missing;failureKey="sync_failed";state="error";return "offline";
    }
    lamps=available.online;
   }
   if(stopRequested.get())return stopReason;
   stage="area_mapping";
   HueEntertainmentApi.SessionArea target;
   try{target=api.sessionArea(configuredArea,lamps,!subset||manualSubset);}
   catch(HueEntertainmentApi.SelectionUnavailable missingArea){
    if(!subset||manualSubset||missingArea.getCause()!=null)throw missingArea;
    lastIssue=new SyncIssue(diagnosticId,bridge,configuredArea,available);
    state="error";return "offline";
   }
   // A quick Off -> On can race the Bridge's delayed return to XY. Let
   // the previous CT correction finish before taking another snapshot.
   long settlingSince=SystemClock.elapsedRealtime();
   if(RootSessionGate.awaitWhite(stopRequested::get)){
    if(inspection!=null){inspection.cancel(true);inspection=null;}
    if(stopRequested.get())return stopReason;
    Diagnostics.event(diagnosticId,"direct.resume.white_wait","elapsed_ms="+(SystemClock.elapsedRealtime()-settlingSince));
    stage="tv_ambilight";
    DirectStatus again=DirectStatus.whileWaiting(this,diagnosticId,true);
    if("On".equals(again.nativePower))return stopReason="native_sync_enabled";
    if(!"Off".equals(again.nativePower)||!"On".equals(again.ambilight)||again.ambilightFallback)
     return stopReason="ambilight_off";
   }
   // No unattended creation for temporary subsets. The area may be busy
   // while the Philips native service is still releasing its stream.
   stage="area_owner";
   String targetId=target.area.getString("id");
   EntertainmentLease.Owner owner;
   for(int checks=1;;checks++){
    if(stopRequested.get())return stopReason;
    owner=api.owner(targetId);
    long age=NativeHandoff.age(bridge,android.os.SystemClock.elapsedRealtime());
    int delay=NativeHandoff.delay(owner,checks,age);
    Diagnostics.event(diagnosticId,"direct.area.owner","state="+owner+" check="+checks+" since_stop_ms="+age+" wait_ms="+delay);
    if(delay==0)break;
    Thread.sleep(delay);
   }
   if(owner==EntertainmentLease.Owner.UNKNOWN)throw new java.io.IOException("Bridge request failed");
   if(owner!=EntertainmentLease.Owner.FREE)throw new IllegalStateException("Entertainment area is not free");
   String area=target.area.getString("id");
   EntertainmentMapping.Entry[] mapping=target.mapping;
   org.json.JSONObject metadata=target.area.optJSONObject("metadata");
   String areaName=metadata==null?"":metadata.optString("name");
   java.util.List<Integer> lightIds=new java.util.ArrayList<>();
   for(RootSyncCore.Lamp lamp:lamps)lightIds.add(lamp.id);
   Diagnostics.event(diagnosticId,"direct.area.selected","configured_area="+configuredArea+" area="+area+" name="+areaName+" light_ids="+lightIds);
   JointSpace.processedBlack=false;
   boolean air=JointSpace.useAir(this);
   if(!air&&!subset&&area.equalsIgnoreCase(configuredArea))sessionKey=selection;
   if(inspection!=null){
    stage="zones";
    JointSpace.Probe ready=null;
    long joined=SystemClock.elapsedRealtime();
    if(sessionKey!=null){
     try{
      while(!stopRequested.get()){
       try{ready=inspection.get(100,TimeUnit.MILLISECONDS);break;}
       catch(java.util.concurrent.TimeoutException pending){
        if(SystemClock.elapsedRealtime()-joined>=4000)break;
       }
      }
     }catch(java.util.concurrent.ExecutionException failed){
      Diagnostics.event(diagnosticId,"direct.resume.probe","fallback=read_failed");
     }
    }
    inspection.cancel(true);inspection=null;
    if(stopRequested.get())return stopReason;
    if(!interactive())return stopReason="screen_not_interactive";
    if(!resumeRequested(this)||RootRecovery.pending(this))return stopReason="requested";
    if(!matchingSelection(selection,mode))return stopReason="selection_changed";
    boolean parallel=ready!=null;
    if(!parallel)ready=JointSpace.inspect(this,mode,false);
    if(stopRequested.get())return stopReason;
    // Revalidate after overlapping reads. Never publish speculative data or
    // enter the lease on a stale Off/On check or an ambiguous fallback.
    stage="tv_ambilight";
    DirectStatus current=DirectStatus.whileWaiting(this,diagnosticId,true);
    if(stopRequested.get())return stopReason;
    if("On".equals(current.nativePower))return stopReason="native_sync_enabled";
    if(!"Off".equals(current.nativePower)||!"On".equals(current.ambilight)||current.ambilightFallback)
     return stopReason="ambilight_off";
    if(!matchingSelection(selection,mode))return stopReason="selection_changed";
    stage="zones";
    if(!interactive())return stopReason="screen_not_interactive";
    if(!resumeRequested(this)||RootRecovery.pending(this))return stopReason="requested";
    ready.publish(this);
    Diagnostics.event(diagnosticId,"direct.resume.probe","used="+parallel+" join_and_check_ms="+(SystemClock.elapsedRealtime()-joined));
   }else if(!air&&(!AirCapability.available(this)||!"measured".equals(JointSpace.selected(this)))){stage="zones";JointSpace.probe(this); }
   usingAir=air;
   java.util.function.BooleanSupplier activate=()->activateAir(activation,diagnosticId);
   RootSyncCore.Source source=air?new AmbilightAirSource(this,activate,stopRequested::get,diagnosticId,1):new DirectTvApiSource(this);
   Diagnostics.event(diagnosticId,"direct.source.selected","source="+(air?"ambilight_air":"tv_api_"+JointSpace.resolved(this)));
   engine=new RootSyncEngine(this,host,key,client,bridge,area,lamps,mapping,source,diagnosticId,pausedWhite);
   if(!stopRequested.get()){
    stage="engine_start";
    Diagnostics.event(diagnosticId,"direct.engine.start","elapsed_ms="+(android.os.SystemClock.elapsedRealtime()-startMs));
    // A user start has one budget, including the first receiver. A saved
    // resume preference from an older stream must not add another retry loop.
    for(int attempt=1;;attempt++){
     try{engine.start();break;}
     catch(AmbilightAirSource.Unavailable gap){
      firstAirReceived|=gap.received;
      if(!manual||!air||gap.pairedBursts||attempt>=AIR_START_LIMIT||stopRequested.get()
          ||RootRecovery.pending(this)||gap.getSuppressed().length>0)throw gap;
      Diagnostics.event(diagnosticId,"direct.air.rejoin","reason=startup_gap next_attempt="+(attempt+1));
      waitForRetry(750);
      if(stopRequested.get())return stopReason;
      DirectStatus fresh=DirectStatus.read(this,diagnosticId,true,reader);
      if(!"Off".equals(fresh.nativePower)||!"On".equals(fresh.ambilight)||fresh.ambilightFallback)throw gap;
      stage="area_owner";
      if(api.owner(area)!=EntertainmentLease.Owner.FREE)throw new IllegalStateException("Entertainment area is not free");
      if(stopRequested.get()||RootRecovery.pending(this))throw gap;
      stage="engine_start";
      manualAirAttempt=attempt+1;
      source=new AmbilightAirSource(this,()->false,stopRequested::get,diagnosticId,attempt+1);
      engine=new RootSyncEngine(this,host,key,client,bridge,area,lamps,mapping,source,diagnosticId,pausedWhite);
     }
    }
    manualAirAttempt=0;
    rememberResume(true);
    Diagnostics.event(diagnosticId,"direct.session.started","lights="+lamps.size());
    runningSince=SystemClock.elapsedRealtime();
    activeSession=new SessionInfo(diagnosticId,bridge,area,areaName.isEmpty()?area:areaName,lamps);
    retryKey="";retryNumber=0;state="running";
    BridgeMonitor ownership=new BridgeMonitor(diagnosticId,api,area,engine.watchChannels(),
        source instanceof AmbilightAirSource?(AmbilightAirSource)source:null);
    bridgeStatus=ownership;
    bridgeStatusThread=new Thread(ownership,"direct-bridge-status");
    bridgeStatusThread.start();
    stage="frame_stream";
    boolean firstDelivery=true;
    Diagnostics.event(diagnosticId,"direct.frame_stream","elapsed_ms="+(android.os.SystemClock.elapsedRealtime()-startMs));
    long window=System.nanoTime(),total=0,max=0;int frames=0;long sent=engine.delivered();
    TvStatusMonitor monitor=new TvStatusMonitor(diagnosticId,reader,ownership.source);
    if(air){
     monitor.guardOn=!tv.ambilightFallback;
     ownership.source.enableGuard(()->monitor.guardOn&&monitor.confirmedStop==null&&interactive(),
         "3000669".equals(android.os.Build.VERSION.INCREMENTAL));
    }
    java.util.function.Predicate<Exception> pause=air?monitor::pauseOnAirGap:null;
    jointSource=air?null:(DirectTvApiSource)source;
    if(jointSource!=null)jointSource.beginStreaming(diagnosticId);
    boolean loungeEnabled=air&&allowLounge(),inLounge=false;
    long nextLoungeCheck=0,standbySince=-1;
    monitorThread=new Thread(monitor,"direct-tv-status");
    monitorThread.start();
    while(!stopRequested.get()){
     if(!interactive()){
      if(!loungeEnabled){stopReason="screen_not_interactive";break;}
      long now=SystemClock.elapsedRealtime();
      if(standbySince<0)standbySince=now;
      if(now>=nextLoungeCheck){
       String flag=UiStatus.lounge();
       if(AirProfiles.standby(air,loungeEnabled,flag)){
        if(!inLounge)Diagnostics.event(diagnosticId,"direct.lounge","active=true delay_ms="+(now-standbySince));
        inLounge=true;allowance.active();nextLoungeCheck=now+2000;
       }else if(AirProfiles.handover(inLounge,ownership.source.receivingFrames(),flag,now-standbySince)){
        nextLoungeCheck=now+400;
       }else{
        stopReason="screen_not_interactive";break;
       }
      }
     }else if(standbySince>=0){
      if(inLounge){
       loungeWake=SystemClock.elapsedRealtime();
       allowance.reset();
       engine.loungeWake(loungeWake);
       Diagnostics.event(diagnosticId,"direct.lounge","active=false");
      }
      inLounge=false;nextLoungeCheck=0;standbySince=-1;
     }
     if(inLounge&&network.blocked()){stopReason=BRIDGE_LOST;break;}
     String statusStop=monitor.stopReason(!air&&ownership.ownedRecently());
     if(statusStop!=null){stopReason=statusStop;break;}
     String bridgeStop=ownership.stopReason();
     if(bridgeStop!=null){stopReason=bridgeStop;break;}
     long begin=System.nanoTime();
     long beforeSend=engine.delivered();
     if(!engine.tickUnlessPaused(pause)){stopReason="ambilight_off";break;}
     if(engine.delivered()>beforeSend)ownership.lastFrame=SystemClock.elapsedRealtime();
     if(jointSource!=null&&!jointSource.holding()&&engine.delivered()>beforeSend)
      monitor.joint.delivered(SystemClock.elapsedRealtime(),jointSource.rawChanged());
     if(firstDelivery&&engine.delivered()>0){
      firstDelivery=false;
      Diagnostics.event(diagnosticId,"direct.first_sent","elapsed_ms="+(android.os.SystemClock.elapsedRealtime()-startMs));
     }
     long elapsed=System.nanoTime()-begin;
     total+=elapsed;max=Math.max(max,elapsed);frames++;
     long now=System.nanoTime();
     if(now-window>=5000000000L){
      android.util.Log.i("RootSyncPerf","frames="+frames+" window_ms="+((now-window)/1000000L)+" avg_tick_ms="+(total/frames/1000000L)+" max_tick_ms="+(max/1000000L));
      Diagnostics.event(diagnosticId,"direct.stream.window","successful_ticks="+frames+" dtls_sent="+(engine.delivered()-sent)+" window_ms="+((now-window)/1000000L)+" avg_tick_ms="+(total/frames/1000000L)+" max_tick_ms="+(max/1000000L));
      sent=engine.delivered();window=now;total=0;max=0;frames=0;
     }
     // Start the next read close to its transmission slot. The transport alone
     // enforces the minimum spacing, even after a slow read.
     long delay=HueFrameClock.PERIOD-2_000_000L-(System.nanoTime()-begin);
     if(delay>0)java.util.concurrent.TimeUnit.NANOSECONDS.sleep(delay);
    }
   }
  }catch(InterruptedException e){
   if(!stopRequested.get()){
    Diagnostics.error(diagnosticId,"direct.interrupted",e);
    state="error";stopReason="interrupted";
   }
  }catch(Exception e){
   stopReason=e instanceof AmbilightAirSource.Unavailable&&("frame_stream".equals(stage)||"engine_start".equals(stage)&&!manual&&resumeRequested(this))
       ?AIR_FRAME_LOST:"error_at_"+stage;
   if(e instanceof HueEntertainmentSession.Disconnected&&"frame_stream".equals(stage))stopReason=BRIDGE_LOST;
   boolean checkingTv="native_sync".equals(stage)||"tv_ambilight".equals(stage)||"zones".equals(stage);
   if(e instanceof DirectTvApiSource.Disconnected&&("frame_stream".equals(stage)||"engine_start".equals(stage)||reconnecting)
       ||checkingTv&&(e instanceof java.net.SocketException
           ||e instanceof java.net.SocketTimeoutException||e instanceof java.io.EOFException)){
    stopReason=JOINTSPACE_LOST;
   }
   android.util.Log.w("RootSync","Failed at "+stage+" ("+e.getClass().getSimpleName()+")");
   Diagnostics.error("root","root."+stage+".error",e);
   if(e instanceof HueV2RestorePlan.DynamicScene)failureKey="dynamic_scene";
   else if(e instanceof BrightnessCheck.Mismatch)failureKey="brightness_mismatch";
   else if(e instanceof HueEntertainmentApi.SelectionUnavailable)failureKey="subset_unavailable";
   else if(e instanceof AmbilightAirSource.Unavailable)failureKey=((AmbilightAirSource.Unavailable)e).messageKey(firstAirReceived);
   else if("zones".equals(stage))failureKey="zones_failed";
   else if("air_setup".equals(stage))failureKey="finish_air_setup";
   else if("area_configuration".equals(stage))failureKey="area";
   else if("tv_pair".equals(stage)||checkingTv&&!UiStatus.paired(this))failureKey="tv_pair_required";
   else if("native_sync".equals(stage))failureKey="native_off";
   else if("tv_ambilight".equals(stage))failureKey="ambilight_on";
   else failureKey="sync_failed";
   String cause=SyncIssue.classify(e,stage,failureKey);
   if("capture_failed".equals(cause)||"brightness_invalid".equals(cause))failureKey=cause;
   String lampLabel="";
   if(e instanceof HueLightRestorer.UnsupportedState){
    int id=((HueLightRestorer.UnsupportedState)e).id;
    String bridge=DirectBridgeProfiles.current(this).getString("mac","");
    lampLabel=getSharedPreferences("direct_tuning",0).getString("lamp_name_"+bridge+"_"+id,"Hue")+" (ID "+id+")";
    cause="snapshot_unsupported";
    Diagnostics.event(diagnosticId,"direct.snapshot.blocked","light="+id+" reason="+
        (e instanceof HueLightRestorer.ActiveEffect?"effect":"unsupported_state"));
   }else if(e instanceof HueLightRestorer.Offline){
    int id=((HueLightRestorer.Offline)e).id;
    Diagnostics.event(diagnosticId,"direct.snapshot.offline","id="+id);
    String bridge=DirectBridgeProfiles.current(this).getString("mac","");
    lampLabel=getSharedPreferences("direct_tuning",0).getString("lamp_name_"+bridge+"_"+id,"Hue")+" (ID "+id+")";
    cause="offline";
   }
   lastIssue=new SyncIssue(diagnosticId,cause,lampLabel);
   Diagnostics.event(diagnosticId,"direct.failed","step="+stage+" reason="+cause);
   Diagnostics.error(diagnosticId,"direct."+stage+".error",e);
   if(e instanceof EntertainmentAreaSelection.ChannelsChanged){
    Diagnostics.event(diagnosticId,"direct.mapping.changed","phase=start");
    stopReason=BRIDGE_LOST;
   }
   if(("bridge_identity".equals(stage)||"availability".equals(stage)||"area_owner".equals(stage)
       ||"area_mapping".equals(stage))&&SyncIssue.network(e))stopReason=BRIDGE_LOST;
   if("tv_pair_required".equals(cause)||"bad_auth".equals(cause)||"large_reply".equals(cause)||"unsupported_area".equals(cause)||
      "empty_area".equals(cause)||"mapping_failed".equals(cause)||"area_busy".equals(cause)||"offline".equals(cause)||
      "subset_unavailable".equals(cause)||"dynamic_scene".equals(cause)||"snapshot_unsupported".equals(cause))stopReason="permanent";
   state="error";
  }
  finally{
   if(inspection!=null)inspection.cancel(true);
   manualAirAttempt=0;
   allowance.close();
   if(jointSource!=null)jointSource.stopStreaming();
   activeSession=null;LampCalibration.clearSession(diagnosticId);
   bridgeStatus=null;
   if(bridgeStatusThread!=null)bridgeStatusThread.interrupt();
   if(monitorThread!=null)monitorThread.interrupt();
   reader.close();
   if(engine!=null)try{
    boolean normal=updateReply==null&&!"error".equals(state);
    boolean dark=DirectPause.needsBlack(stopReason,"running".equals(state),stopRequested.get(),!normal);
    Diagnostics.event(diagnosticId,"direct.cleanup.begin","reason="+stopReason+" blackout="+dark+" normal="+normal);
    engine.stop(normal,dark,"requested".equals(stopReason)&&stopRequested.get()&&updateReply==null,diagnosticId);
    Diagnostics.event(diagnosticId,"direct.cleanup.completed","recovery_pending="+RootRecovery.pending(this));
   }catch(Exception e){
    Diagnostics.error(diagnosticId,"direct.cleanup.error",e);
    failureKey="recover_failed";lastIssue=new SyncIssue(diagnosticId,failureKey);state="error";
   }
   if(RootRecovery.pending(this)){state="recovery";failureKey="recovery";}
   else if(!"error".equals(state))state="off";
   if("ambilight_off".equals(stopReason)&&"off".equals(state)&&engine!=null&&engine.delivered()>0&&!stopRequested.get())
    pausedKey=sessionKey;
   usingAir=false;
   Diagnostics.event(diagnosticId,"direct.session.ended","reason="+stopReason+" state="+state+" recovery_pending="+RootRecovery.pending(this));
   android.util.Log.i("DirectSyncTest","final_state="+state+" recovery_pending="+RootRecovery.pending(this));
  }
  return stopReason;
 }
 @Override public void onDestroy(){network.close();stopRequested.set(true);if(worker!=null)worker.interrupt();super.onDestroy();}
}
