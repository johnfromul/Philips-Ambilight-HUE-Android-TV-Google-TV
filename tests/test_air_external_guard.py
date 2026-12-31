"""Run the production TV monitor against a virtual clock and scripted Philips responses."""
import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'


def compile_monitor(src, dest):
    service = (src / 'RootSyncService.java').read_text()
    block = service[service.index(' private final class TvStatusMonitor'):service.index(' private boolean activateAir(')]
    block = block.replace('android.os.SystemClock', 'SystemClock').replace(
        'android.os.Build.VERSION.INCREMENTAL', 'build').replace('Thread.sleep(delay);', 'step();')
    (dest / 'RootSyncService.java').write_text(HARNESS.replace('/* monitor */', block))
    subprocess.run(['javac', '-d', dest, src/'AirProfiles.java', src/'JointSpaceStatus.java', src/'DirectPause.java', dest/'RootSyncService.java'], check=True)


HARNESS = """
package local.tv.hue;
final class RootSyncService {
 String build="3000669";
 static int i,checks,ignored;
 static String sequence,menu;
 static char sample(){return sequence.charAt(i-1);}
 static void step() throws InterruptedException {
   if(i==sequence.length())throw new InterruptedException();
   i++;
 }
 static class SystemClock {static long elapsedRealtime(){return i*5000L;}}
 static class SessionInfo {String id="m";}
 SessionInfo activeSession=new SessionInfo();
 java.util.concurrent.atomic.AtomicBoolean stopRequested=new java.util.concurrent.atomic.AtomicBoolean();
 boolean usingAir=true;
 long airLimit(boolean a,boolean b){return 150000;}
 boolean airEnabledInferred(){return true;}
 String retryKey; int retryNumber;
 boolean interactive(){return true;}
 boolean profileEnabled(String k,boolean b){return b;}
 static class PhilipsSession{}
 static class AmbilightAirSource{
   static class Unavailable extends java.io.IOException{boolean received=true;}
   boolean receiving=true;
   boolean receivingFrames(){return receiving;}
   boolean dimNeutral(){
     int[][] z=new int[10][3];
     if(sample()!='Z')for(int[] rgb:z)java.util.Arrays.fill(rgb,256);
     if(sample()=='C')z[0]=new int[]{818,675,134};
     return AirProfiles.dimNeutral(z);
   }
 }
 static class DirectStatus {
   boolean ambilightFallback;
   String nativePower=sample()=='N'?"On":"Off",ambilight=sample()=='M'?"Off":"On";
   static DirectStatus read(Object x,String id,boolean retry,PhilipsSession p){return new DirectStatus();}
 }
 static class UiStatus {
   static String ambisleep(){return "false";}
   static String lounge(){return "false";}
   static boolean paired(Object a){return true;}
   static boolean eco;
   static boolean panelOff(){return eco;}
   static String nativeActiveValue(){return "false";}
 }
 static class Diagnostics {
   static void event(String id,String stage,String detail){if(stage.equals("direct.external.ignored"))ignored++;}
   static void error(String i,String m,Exception e){
     if(m.equals("direct.air.gap_check_failed")&&e instanceof java.net.SocketTimeoutException)return;
     if(!m.equals("direct.external.menu_unavailable"))throw new AssertionError(e);
   }
 }
 static class TvApiClient {
   TvApiClient(Object a,String s){}
   String getPower(){return "Off";}
   void limitOperationTime(int ms){}
   String externalAmbilightPower()throws Exception{
     if(sample()=='E')throw new java.io.IOException();
     return sample()=='A'?"On":"Off";
   }
   String menuPower()throws Exception{
     checks++;
     if(menu.equals("timeout"))throw new java.net.SocketTimeoutException();
     return menu;
   }
 }
 /* monitor */
 static String run(String samples,String style,String firmware,boolean air){
   sequence=samples;menu=style;i=checks=ignored=0;
   RootSyncService r=new RootSyncService();r.usingAir=air;r.build=firmware;
   TvStatusMonitor m=r.new TvStatusMonitor("m",new PhilipsSession(),air?new AmbilightAirSource():null);
   m.run();Thread.interrupted();
   return m.stopReason(true);
 }
 static void check(String seq,String style,String reason,int polls,int reads,int skips){
   String actual=run(seq,style,"3000669",true);
   if(!java.util.Objects.equals(actual,reason)||i!=polls||checks!=reads||ignored!=skips)
     throw new AssertionError(seq+" "+style+" reason="+actual+" polls="+i+" reads="+checks+" ignored="+ignored);
 }
 public static void main(String[] args) {
   if(args.length>0){
     for(String s:args)System.out.println(run(s,"On","3000669",true)+" "+checks+" "+ignored);
     return;
   }
   // A = external On, D = Off with grey frames, Z = black, C = colour.
   RootSyncService service=new RootSyncService();
   AmbilightAirSource source=new AmbilightAirSource();
   TvStatusMonitor monitor=service.new TvStatusMonitor("m",new PhilipsSession(),source);
   AmbilightAirSource.Unavailable gap=new AmbilightAirSource.Unavailable();
   menu="Off";
   if(monitor.pauseOnAirGap(gap))throw new AssertionError("fresh frames");
   source.receiving=false;
   if(!monitor.pauseOnAirGap(gap))throw new AssertionError("confirmed Off");
   if(monitor.pauseOnAirGap(new java.io.IOException()))throw new AssertionError("other failure");
   for(String m:new String[]{"On","timeout","unknown"}){
    menu=m;
    if(monitor.pauseOnAirGap(gap))throw new AssertionError(m);
   }
   menu="Off";service.stopRequested.set(true);
   if(monitor.pauseOnAirGap(gap))throw new AssertionError("cancelled");
   for(String style:new String[]{"On","unknown","timeout"}){
     check("ADDAC",style,null,5,1,1);
     check("AZZ"+"D".repeat(120)+"C",style,null,124,1,1);
   }
   UiStatus.eco=true;
   check("AM","Off","ambilight_off",2,0,0);
   check("AZZ","On",null,3,0,0);
   check("AN","On","native_sync_enabled",2,0,0);
   UiStatus.eco=false;
   check("DD","On",null,2,0,0);
   check("DCDD","On",null,4,0,0);
   check("ADEDD","On",null,5,0,0);
   check("ADDADD","On",null,6,2,2);
   check("ACDD","Off","ambilight_off",4,1,0);
   check("ADDM","On","ambilight_off",4,1,1);
   check("ADDN","On","native_sync_enabled",4,1,1);
   check("AM","On","ambilight_off",2,0,0);
   for(boolean air:new boolean[]{false,true}){
     if(run("ADD","Off",air?"other":"3000669",air)!=null||checks!=0)throw new AssertionError();
   }
 }
}
"""


class ExternalGuardTest(unittest.TestCase):
    def test_external_shutdown_requires_independent_confirmation(self):
        with tempfile.TemporaryDirectory() as d:
            compile_monitor(SRC, Path(d))
            subprocess.run(['java', '-cp', d, 'local.tv.hue.RootSyncService'], check=True)
