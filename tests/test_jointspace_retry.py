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
 static class ResultReceiver {}
 static class Diagnostics {static void event(String... s){} static void error(String a,String b,Exception e){}}
 static class RootRecovery {RootRecovery(Object o){} void run(){} static boolean pending(Object o){return false;}}
 static class UiStatus {static boolean paired(Object o){return true;}}
 static class JointSpace {static boolean useAir(Object o){return false;}}
 static class SystemClock {static long elapsedRealtime(){return 100;}}
 boolean interactive(){return true;}
 boolean resumeRequested(Object o){return true;}
 void rememberResume(boolean b){}
 Object worker;
 String state,failureKey;
 int calls,ms,downUntil;
 String result;
 java.util.concurrent.atomic.AtomicBoolean stopRequested=new java.util.concurrent.atomic.AtomicBoolean();
 void waitForRetry(int delay)throws InterruptedException{
   ms+=delay;
   if("manual".equals(result))stopRequested.set(true);
 }
 """ + part(service,'private static final String AIR_FRAME_LOST','private Thread worker') + part(service,'private void runRequestedSession','new android.os.Handler(getMainLooper()).post(()->{worker=null;stopSelf();});') + """
   }
 }
 String runSession(ResultReceiver activation,boolean reconnecting){
   calls++;
   if(calls>26 || reconnecting!=(calls>1))throw new AssertionError();
   String stage=calls==1?"frame_stream":"native_sync";
   Exception e=new java.net.ConnectException("ECONNREFUSED");
   if(calls==1){
     runningSince=0;
     if(!"bridge".equals(result))e=new DirectTvApiSource.Disconnected((IOException)e);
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
 public static void main(String[] args)throws Exception{
   Power power=new Power();
   if(!"Off".equals(power.getAmbilightPower()))throw new AssertionError();
   try{power.getAmbilightPower(true);throw new AssertionError();}catch(SocketTimeoutException expected){}
   check("success",41000,10);
   check("timeout",130000,25);
   check("manual",41000,1);
   check("native_sync_enabled",10000,3);
   check("ambilight_off",10000,3);
   check("error_at_bridge_identity",10000,3);
   check("bridge",0,1);
 }
}
"""
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'Retry.java'
            path.write_text(java)
            subprocess.run(['java', str(path)], timeout=25, check=True)
