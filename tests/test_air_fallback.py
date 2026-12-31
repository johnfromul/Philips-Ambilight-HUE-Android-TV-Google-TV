"""Replay failures through the actual power reader, DirectStatus and Air monitor."""
from pathlib import Path
import subprocess
import tempfile
import unittest

from test_air_external_guard import HARNESS, SRC


def section(text, first, after):
    start = text.index(first)
    return text[start:text.index(after, start)]


def compile_fallback(src, dest):
    service = (src / 'RootSyncService.java').read_text()
    status = (src / 'DirectStatus.java').read_text()
    api = (src / 'TvApiClient.java').read_text()
    monitor = section(service, ' private final class TvStatusMonitor', ' private boolean activateAir(')
    monitor = monitor.replace('android.os.SystemClock', 'SystemClock').replace(
        'android.os.Build.VERSION.INCREMENTAL', 'build').replace('Thread.sleep(delay);', 'step(delay);')
    # Substitute the surrounding Android services, leaving the decision code intact.
    java = HARNESS.split(' static class DirectStatus {')[0]
    java = java.replace('package local.tv.hue;', 'package local.tv.hue; import java.io.*; import java.net.*;')
    java = java.replace('void step()', 'void step(long delay)').replace('   i++;', '   now+=delay;i++;')
    java = java.replace('return i*5000L;', 'return now;')
    java = java.replace('long airLimit(boolean a,boolean b){return 150000;}',
                        section(service, 'private static long airLimit(', 'private long runningSince;'))
    java += section(HARNESS, ' static class UiStatus {', ' static class Diagnostics {')
    java += ' static ' + status[status.index('final class DirectStatus'):].replace('Context c', 'Object c')
    java += PROBE.replace('/* reader */', section(api, ' private boolean legacyPower;', ' private String endpointPower()'))
    java += monitor + section(HARNESS, ' static String run(', ' static void check(') + CASES
    (dest / 'RootSyncService.java').write_text(java)
    subprocess.run(['javac', '-d', dest, src/'AirProfiles.java', src/'JointSpaceStatus.java', src/'DirectPause.java', dest/'RootSyncService.java'], check=True)


PROBE = """
 static long now;
 static int retries,recovered,ignoredOff;
 static boolean legacy;
 static class PhilipsStatus {
   boolean light,hue,configured,air; int music,style;
   static PhilipsStatus read(Object c,boolean b,PhilipsSession p){return null;}
 }
 static class JointSpace {static boolean useAir(Object o){return true;}}
 static class Diagnostics {
   static void event(String id,String stage,String detail){
     if(stage.equals("direct.tv_status.recovered"))recovered++;
     if(stage.equals("direct.ambilight.fallback_ignored"))ignoredOff++;
   }
   static void error(String id,String stage,Exception error){
     if(!stage.equals("direct.tv_status.ambilight.retry")&&!stage.equals("direct.tv_status.native_sync.retry"))throw new AssertionError(error);
     retries++;
   }
 }
 static class TvApiClient {
   /* reader */
   TvApiClient(Object c,String id){legacyPower=legacy;}
   void trace(String s){}
   void limitOperationTime(int ms){}
   String getPower(){return sample()=='N'?"On":"Off";}
   String endpointPower(){return sample()=='P'?"On":"Off";}
   String externalAmbilightPower()throws Exception{return "Off";}
   String menuPower()throws Exception{
     switch(sample()){
       case 'I':case 'P':throw new IOException();
       case 'T':throw new SocketTimeoutException();
       case 'E':throw new EOFException();
       case 'B':throw new IllegalArgumentException();
       case 'U':return "unknown";
       case 'M':return "Off";
       default:return "On";
     }
   }
 }
"""

CASES = """
 static void check(String seq,String firmware,boolean air,boolean pin,String expected,
                   int retry,int recover,int ignored,long elapsed){
   legacy=pin;now=retries=recovered=ignoredOff=0;
   String result=run(seq,"On",firmware,air);
   System.out.println(seq+" build="+firmware+" air="+air+" pin="+pin+" reason="+result+
     " retries="+retries+" recovered="+recovered+" fallback_ignored="+ignoredOff+" ms="+now);
   if(!java.util.Objects.equals(result,expected)||retry!=retries||recover!=recovered||
       ignored!=ignoredOff||elapsed!=now)throw new AssertionError(seq);
 }
 public static void main(String[] args)throws Exception{
   String fw="3000669";
   for(String seq:new String[]{"CIC","CBC","DID"})check(seq,fw,true,false,null,1,1,1,12000);
   for(String seq:new String[]{"CTC","CEC","CUC"})check(seq,fw,true,false,null,1,1,0,12000);
   check("CIBIC",fw,true,false,null,1,1,1,16000);
   check("CPC",fw,true,false,null,0,0,0,15000);
   check("CIM",fw,true,false,"ambilight_off",1,0,1,12000);
   check("CIN",fw,true,false,"native_sync_enabled",1,0,1,12000);
   check("CM",fw,true,false,"ambilight_off",0,0,0,10000);
   // JointSpace starts at 2 s. With no frames in this harness it backs off to 5 s.
   check("CIC",fw,false,false,"ambilight_off",0,0,0,7000);
   check("CIC","other",true,false,"ambilight_off",0,0,0,10000);
   check("C",fw,true,true,"ambilight_off",0,0,0,5000);
   check("I".repeat(76),fw,true,false,"tv_status_unverified",1,0,1,155000);
 }
}
"""


class FallbackTest(unittest.TestCase):
    def test_running_air_off_fallback(self):
        with tempfile.TemporaryDirectory() as d:
            compile_fallback(SRC, Path(d))
            subprocess.run(['java', '-cp', d, 'local.tv.hue.RootSyncService'], check=True)
