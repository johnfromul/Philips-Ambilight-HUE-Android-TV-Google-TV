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
class Retry { static class Power {
 boolean legacyPower;
 void trace(String x){}
 String menuPower()throws Exception{throw new SocketTimeoutException();}
 String endpointPower(){return "Off";}
 """ + part((src/'TvApiClient.java').read_text(),'String getAmbilightPower()','private String endpointPower()') + """
}

 static class DirectTvApiSource {
 """ + part(source, 'static final class Disconnected', 'static final String MARKER') + """
 }
 static class AmbilightAirSource {static class Unavailable extends Exception {}}
 static class HueEntertainmentSession {static class Disconnected extends IOException {}}
 static class ResultReceiver {}
 static class Diagnostics {static void event(String... s){} static void error(String a,String b,Exception e){}}
 static class RootRecovery {RootRecovery(Object o){} void run(){} static boolean pending(Object o){return false;}}
 static class TvApiClient {
  Retry r; TvApiClient(Retry r){this.r=r;}
  static boolean legacyTv(){return false;}
  void limitOperationTime(int ms){}
  String getPower(){return "native".equals(r.result)?"On":"Off";}
  String getAmbilightPower(boolean retry)throws InterruptedException{return r.ms>=9000?"On":"Off";}
 }
 static class UiStatus {static boolean panelOff(){return false;} static String nativeActiveValue(){return "false";}static boolean paired(Object o){return true;}}
 static class PhilipsStatus {static boolean candidate(Object o){return false;}}
 static class DirectStatus {
  String nativePower,ambilight;
  boolean nativeClear(){return "Off".equals(nativePower);}
  boolean ambilightActive(){return "On".equals(ambilight);}
  static DirectStatus whileWaiting(Retry r,String id,boolean retry)throws Exception{
    DirectStatus d=new DirectStatus(); TvApiClient t=new TvApiClient(r);
    d.nativePower=t.getPower();d.ambilight=t.getAmbilightPower(retry);return d;
  }
 }
 static class JointSpace {
  static boolean useAir(Object o){return ((Retry)o).air;}
  static boolean ready(Object o){return true;}
 }
 static class SystemClock {static long now=100; static long elapsedRealtime(){return now;}}
 boolean interactive(){return true;}
 boolean loungeResume(){return false;}
 boolean standbyBlocked(){return result.startsWith("standby")&&ms<600000;}
 boolean resumeRequested(Object o){return true;}
 void rememberResume(boolean b){}
 Object worker;
 String state,failureKey;
 int calls,ms,downUntil;
 boolean air;
 String result;
 java.util.concurrent.atomic.AtomicBoolean stopRequested=new java.util.concurrent.atomic.AtomicBoolean();
 void waitForRetry(int delay)throws InterruptedException{
   ms+=delay;
   if("manual".equals(result)||"standbyStop".equals(result))stopRequested.set(true);
 }
 """ + part(service,'private static final String BRIDGE_LOST','private Thread worker') + part(service,'private boolean awaitAmbilight','new android.os.Handler(getMainLooper()).post(()->{') + """
   }
 }
 String runSession(ResultReceiver activation,boolean reconnecting){
   calls++;
   if(calls>32)throw new AssertionError("unbounded retry");
   if("lostArea".equals(result)||"otherOwner".equals(result)||"lostDtls".equals(result)){
     if(reconnecting)throw new AssertionError("Wrong retry budget");
     if(calls>1){stopRequested.set(true);return "done";}
     runningSince=0;
     if(!"lostDtls".equals(result))return "lostArea".equals(result)?BRIDGE_LOST:BRIDGE_BUSY;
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
   if("bridgeWake".equals(result)){
     if(calls==1)return JOINTSPACE_LOST;
     if(calls==2){
       if(!reconnecting)throw new AssertionError("JointSpace retry expected");
       String stage="bridge_identity";
       Exception e=new java.net.ConnectException("network unavailable");
       String stopReason;
 """ + part(service,'stopReason=e instanceof AmbilightAirSource.Unavailable','android.util.Log.w("RootSync","Failed at ') + """
       return stopReason;
     }
     if(reconnecting)throw new AssertionError("Bridge failure must use bridge retry");
     stopRequested.set(true);return "done";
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
   if(airLimit(true,true)!=150000||airLimit(false,true)!=45000||airLimit(true,false)!=45000||airLimit(false,false)!=45000)throw new AssertionError("Air guard");
   if(retryDelay(true,0)!=1000||retryDelay(true,1)!=2000||retryDelay(true,10)!=5000||retryDelay(false,0)!=5000)throw new AssertionError("retry interval");
 }
 public static void main(String[] args)throws Exception{
   assertLimits();
   check("loungeWakeAir",0,2);
   check("loungeWakeBridge",0,2);
   check("loungeWakeLate",0,2);
   SystemClock.now=100;
   Retry standby=new Retry();standby.result="standby";standby.runRequestedSession(true,null);
   if(standby.calls!=1||standby.ms!=600000)throw new AssertionError();
   Retry cancel=new Retry();cancel.result="standbyStop";cancel.runRequestedSession(true,null);
   if(cancel.calls!=0||cancel.ms!=2000)throw new AssertionError();
   Retry wake=new Retry();wake.result="resumeAir";wake.runRequestedSession(true,null);
   if(wake.calls!=3)throw new AssertionError();
   Retry a=new Retry();
   if(!a.awaitAmbilight()||a.ms!=9000)throw new AssertionError();
   for(String reason:new String[]{"manual","native"}){
    Retry blocked=new Retry();blocked.result=reason;
    if(blocked.awaitAmbilight()||blocked.ms!=3000)throw new AssertionError(reason);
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
   check("bridgeWake",0,3);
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
