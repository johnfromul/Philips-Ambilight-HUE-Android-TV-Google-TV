"""Exercise the service retry loop with a virtual clock and scripted TV responses."""
from pathlib import Path
import tempfile
import subprocess
import unittest


class RetryTest(unittest.TestCase):
    def test_disconnect(self):
        src = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'
        service = (src / 'RootSyncService.java').read_text()
        source = (src / 'DirectTvApiSource.java').read_text()
        def part(data, start, end):
            i = data.index(start)
            return data[i:data.index(end, i)]
        java = """
import java.io.*;
import java.net.*;
class Retry {
 static """ + (src / 'DirectPause.java').read_text().split('package local.tv.hue;')[1] + """
 static class Power {
 void trace(String x){}
 String menuPower()throws Exception{throw new SocketTimeoutException();}
 String endpointPower(){return "Off";}
 """ + part((src/'TvApiClient.java').read_text(),'private boolean legacyPower;','private String endpointPower()') + """
}

 static class DirectTvApiSource {
 """ + part(source, 'static final class Disconnected', 'static final String MARKER') + """
 }
 static class AmbilightAirSource {static class Unavailable extends Exception {}}
 static class HueEntertainmentSession {static class Disconnected extends IOException {}}
 static class ResultReceiver {}
 boolean manualStop; Object updateReply,pausedWhite;
 static class RootSyncEngine {static void finishPause(Object c,Object p){}}
 static class SyncIssue {String operation; SyncIssue(String id,String reason){operation=id;}}
 SyncIssue lastIssue;
 static class Diagnostics {static String id(){return "retry";} static void event(String... s){} static void error(String a,String b,Exception e){}}
 static class RootRecovery {
  static boolean saved;
  RootRecovery(Object o){}
  void run(){saved=false;}
  static boolean pending(Object o){return saved;}
 }
 static class TvApiClient {
  Retry r; TvApiClient(Retry r){this.r=r;}
  void limitOperationTime(int ms){}
  String getPower(){return "native".equals(r.result)?"On":"Off";}
  String getAmbilightPower(boolean retry)throws InterruptedException{return r.ms>=("longWait".equals(r.result)?31000:9000)?"On":"Off";}
 }
 static class UiStatus {static boolean panelOff(){return false;} static String nativeActiveValue(){return "false";}static boolean paired(Object o){return true;}}
 static class PhilipsStatus {static boolean candidate(Object o){return false;}}
 static class DirectStatus {
  String nativePower,ambilight; boolean ambilightFallback;
  static DirectStatus whileWaiting(Retry r,String id,boolean retry)throws Exception{
    r.reads++;
    if(r.reads<=r.failures)throw new SocketTimeoutException();
    DirectStatus d=new DirectStatus(); TvApiClient t=new TvApiClient(r);
    d.nativePower=t.getPower();d.ambilight=r.failures>0?"On":t.getAmbilightPower(retry);return d;
  }
 }
 static class JointSpace {static boolean useAir(Object o){return ((Retry)o).air;}}
 static class SystemClock {static long now=100; static long elapsedRealtime(){return now;}}
 boolean interactive(){return true;}
 boolean loungeResume(){return false;}
 boolean standbyBlocked(){return result.startsWith("standby")&&ms<600000;}
 boolean resumeRequested(Object o){return true;}
 void rememberResume(boolean b){}
 Object worker;
 String state,failureKey;
 int calls,ms,downUntil,failures,reads;
 boolean air;
 String result;
 java.util.concurrent.atomic.AtomicBoolean stopRequested=new java.util.concurrent.atomic.AtomicBoolean();
 void waitForRetry(int delay)throws InterruptedException{
   ms+=delay;SystemClock.now+=delay;
   if("manual".equals(result)||"standbyStop".equals(result)||"remoteStop".equals(result))stopRequested.set(true);
 }
 """ + part(service,'private static final String BRIDGE_LOST','private Thread worker') + part(service,'private boolean awaitAmbilight','new android.os.Handler(getMainLooper()).post(()->{') + """
   }
 }
 String runSession(ResultReceiver activation,boolean reconnecting,boolean manual){
   calls++;
   if(result.startsWith("mixed")){
     if(calls==1){runningSince=0;return BRIDGE_LOST;}
     if(calls==2)return JOINTSPACE_LOST;
     if(calls==3){
       if(!reconnecting)throw new AssertionError("TV recovery expected");
       RootRecovery.saved=result.equals("mixedPending");
       return "error";
     }
     if(RootRecovery.saved||reconnecting)throw new AssertionError("unresolved Bridge recovery");
     stopRequested.set(true);return "done";
   }
   if(calls>32)throw new AssertionError("unbounded retry");
   if("permanent".equals(result)||"offline".equals(result)||"selection_changed".equals(result)||"requested".equals(result))return result;
   if("lostArea".equals(result)||"otherOwner".equals(result)||"lostDtls".equals(result)){
     if(reconnecting)throw new AssertionError("Wrong retry budget");
     if(calls>1){stopRequested.set(true);return "done";}
     runningSince=0;
     if(!"lostDtls".equals(result))return "lostArea".equals(result)?BRIDGE_LOST:BRIDGE_BUSY;
   }
   if(result.startsWith("remote")){
     if(calls==1){state="off";return "ambilight_off";}
     if("remoteApi".equals(result)){
       if(calls==2&&ms==9000&&!reconnecting)return JOINTSPACE_LOST;
       if(calls==3&&ms==9500&&reconnecting)return JOINTSPACE_LOST;
       if(calls!=4||ms!=11500||!reconnecting)throw new AssertionError("post-pause retry "+calls+" "+ms);
       stopRequested.set(true);return "done";
     }
     if(ms!=9000||reconnecting)throw new AssertionError("incorrect remote resume");
     stopRequested.set(true);return "done";
   }
   if("standby".equals(result)){
     if(ms<600000)throw new AssertionError("Blocked network retried");
     stopRequested.set(true);return "done";
   }
   if(result.startsWith("loungeWake")){
     if(calls==1){
       runningSince=0;
       loungeWake=250000;
       SystemClock.now=loungeWake+(result.endsWith("Late")?20000:13122);
       return result.endsWith("Bridge")?BRIDGE_LOST:AIR_FRAME_LOST;
     }
     if(ms!=(result.endsWith("Late")?5000:1000))throw new AssertionError("wake delay "+ms);
     stopRequested.set(true);return "done";
   }
   if("resumeAir".equals(result)){
     if(calls==2&&ms!=1000)throw new AssertionError("slow first Air rejoin");
     if(calls==3){if(ms!=6000)throw new AssertionError("backoff missing");stopRequested.set(true);}
     return AIR_FRAME_LOST;
   }
   if("stable".equals(result)||"flapping".equals(result)){
     if(reconnecting)throw new AssertionError("Air budget");
     runningSince=100;
     SystemClock.now=runningSince+("stable".equals(result)?11000:9000);
     if(calls==10)stopRequested.set(true);
     return AIR_FRAME_LOST;
   }
   if(reconnecting!=(calls>1))throw new AssertionError();
   String stage=calls==1?"frame_stream":"native_sync";
   Exception e=new java.net.ConnectException("ECONNREFUSED");
   if(calls==1){
     runningSince=0;
     if(air)return "tv_status_unverified";
     if("lostDtls".equals(result))e=new HueEntertainmentSession.Disconnected();
     else if(!"bridge".equals(result))e=new DirectTvApiSource.Disconnected((IOException)e);
   }else if(ms>=downUntil){
     if("success".equals(result)){runningSince=100;stopRequested.set(true);}
     return result;
   }
   String stopReason;
 """ + part(service,'stopReason=e instanceof AmbilightAirSource.Unavailable','android.util.Log.w("RootSync","Failed at ') + """
   return stopReason;
 }
 static void check(String reason,int down,int expected){
   Retry r=new Retry();r.result=reason;r.downUntil=down;r.runRequestedSession(false,null);
   if(r.calls!=expected||("success".equals(reason)&&r.runningSince!=100)
     ||("timeout".equals(reason)&&!"error".equals(r.state)))throw new AssertionError(reason+" "+r.calls);
 }
 static void assertLimits(){
   if(bridgeDelay(0)!=1500||bridgeDelay(1)!=3000||bridgeDelay(2)!=6000||bridgeDelay(3)!=12000||bridgeDelay(20)!=12000)throw new AssertionError("bounded bridge backoff");
   if(airLimit(true,true)!=150000||airLimit(false,true)!=45000||airLimit(true,false)!=45000||airLimit(false,false)!=45000)throw new AssertionError("Air guard");
   if(retryDelay(true,0)!=1000||retryDelay(true,1)!=2000||retryDelay(true,10)!=5000||retryDelay(false,0)!=5000)throw new AssertionError("retry interval");
 }
 public static void main(String[] args)throws Exception{
   assertLimits();
   check("mixedPending",0,4);
   check("mixedNoJournal",0,3);
   check("remoteOffOn",0,2);
   check("remoteApi",0,4);
   check("remoteStop",0,1);
   check("loungeWakeAir",0,2);
   check("loungeWakeBridge",0,2);
   check("loungeWakeLate",0,2);
   SystemClock.now=100;
   Retry standby=new Retry();standby.result="standby";standby.runRequestedSession(true,null);
   if(standby.calls!=1||standby.ms!=600000)throw new AssertionError();
   Retry cancel=new Retry();cancel.result="standbyStop";cancel.runRequestedSession(true,null);
   if(cancel.calls!=0||cancel.ms!=2000)throw new AssertionError();
   for(String reason:new String[]{"offline","permanent","selection_changed","requested"}){
    Retry blocked=new Retry();blocked.result=reason;blocked.runRequestedSession(true,null);
    if(blocked.calls!=1||blocked.ms!=0)throw new AssertionError(reason);
   }
   Retry wake=new Retry();wake.result="resumeAir";wake.runRequestedSession(true,null);
   if(wake.calls!=3)throw new AssertionError();
   int[] expectedDelays={0,500,2000,5000,10000,15000};
   for(int f=1;f<expectedDelays.length;f++){
    Retry paused=new Retry();paused.failures=f;
    if(!paused.awaitAmbilight()||paused.ms!=expectedDelays[f]||paused.reads!=f+1)throw new AssertionError("retries "+f);
   }
   Retry interrupted=new Retry();interrupted.result="manual";interrupted.failures=2;
   if(interrupted.awaitAmbilight()||interrupted.ms!=500||interrupted.reads!=1)throw new AssertionError("stop during retry");
   Retry a=new Retry();
   if(!a.awaitAmbilight()||a.ms!=9000)throw new AssertionError();
   Retry longer=new Retry();longer.result="longWait";
   if(!longer.awaitAmbilight()||longer.ms!=33000)throw new AssertionError("slow down after 30s");
   for(String reason:new String[]{"manual","native"}){
    Retry blocked=new Retry();blocked.result=reason;
    if(blocked.awaitAmbilight()||blocked.ms!=("native".equals(reason)?0:1000))throw new AssertionError(reason);
   }
   Power power=new Power();
   try{power.getAmbilightPower();throw new AssertionError();}catch(SocketTimeoutException expected){}
   try{power.getAmbilightPower(true);throw new AssertionError();}catch(SocketTimeoutException expected){}
   Retry air=new Retry();air.result="success";air.air=true;air.downUntil=14000;
   air.runRequestedSession(false,null);
   if(air.calls!=9||air.runningSince!=100)throw new AssertionError("Air recovery failed");
   check("success",41000,16);
   check("timeout",130000,31);
   check("manual",41000,1);
   check("native_sync_enabled",10000,7);
   check("ambilight_off",10000,7);
   check("error_at_bridge_identity",10000,7);
   check("bridge",0,1);
   check("lostArea",0,2);
   check("lostDtls",0,2);
   check("otherOwner",0,1);
   check("stable",0,10);
   check("flapping",0,7);
 }
}
"""
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'Retry.java'
            path.write_text(java)
            subprocess.run(['java', str(path)], timeout=25, check=True)
