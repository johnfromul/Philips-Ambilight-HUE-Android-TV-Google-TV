"""Offline regression checks for the native V2 retry and native menu."""
from pathlib import Path
import subprocess
import tempfile
import unittest

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class NativeRestartTest(unittest.TestCase):
    def run_java(self, body):
        with tempfile.TemporaryDirectory() as out:
            source = Path(out) / "Probe.java"
            source.write_text("""
package local.tv.hue;
import java.io.IOException;
import java.util.*;

class Probe implements NativeV2Restart.Port {
 final List<String> events=new ArrayList<>();
 String saved="On", activity="false";
 int checks, failAt, delayed;
 boolean busy, reactivated, changed, stopFailed;
 public void stage(String name){}
 public void verifyTarget()throws Exception{
  events.add("verify");
  if(++checks==failAt)throw new IOException();
 }
 public String power(){return saved;}
 public String active(){return checks>0&&saved.equals("Off")&&delayed-->0?"true":activity;}
 public void set(boolean on)throws IOException{
  events.add(on?"on":"off");
  if(!on&&stopFailed)throw new IOException();
  saved=on?"On":"Off";
 }
 public void awaitFree()throws IOException{
  events.add("free");
  if(busy)throw new IOException();
  if(reactivated)activity="true";
  if(changed)saved="On";
 }
 public void pause(long ms){events.add("wait"+ms);}
 void rejected(String... expected)throws Exception{
  try{NativeV2Restart.run(this);throw new AssertionError("Unexpected restart");}
  catch(IOException expectedFailure){}
  assert events.equals(Arrays.asList(expected)):events;
 }
 public static void main(String[] args)throws Exception{
""" + body + """
 }
}""")
            subprocess.run(["javac", "-d", out, SRC/"NativeV2Restart.java",
                            SRC/"NativeStopState.java",source],check=True)
            subprocess.run(["java","-ea","-cp",out,"local.tv.hue.Probe"],check=True,timeout=10)

    def test_explicit_restart(self):
        self.run_java("""
  Probe p=new Probe();
  NativeV2Restart.run(p);
  assert p.events.equals(Arrays.asList("verify","off","wait5000","verify","free","on"));
  p=new Probe();p.delayed=2;NativeV2Restart.run(p);
  assert p.events.equals(Arrays.asList("verify","off","wait5000","wait250","wait250","verify","free","on"));
""")

    def test_refuse_unsafe_restart(self):
        self.run_java("""
  Probe p=new Probe();p.failAt=1;p.rejected("verify");
  p=new Probe();p.saved="Off";p.rejected("verify");
  p=new Probe();p.activity="unknown";p.rejected("verify");
  p=new Probe();p.activity="true";p.rejected("verify");
  p=new Probe();p.stopFailed=true;p.rejected("verify","off");
  p=new Probe();p.failAt=2;p.rejected("verify","off","wait5000","verify");
  p=new Probe();p.busy=true;p.rejected("verify","off","wait5000","verify","free");
  p=new Probe();p.reactivated=true;p.rejected("verify","off","wait5000","verify","free");
  p=new Probe();p.changed=true;p.rejected("verify","off","wait5000","verify","free");
  p=new Probe();p.delayed=100;
  try{NativeV2Restart.run(p);throw new AssertionError();}catch(IOException ok){}
  assert !p.events.contains("on")&&Collections.frequency(p.events,"wait250")==10;
""")

    def test_initial_and_restored_focus(self):
        self.run_java("""
  assert NativeStopState.focus(-1,true,false,true)==0;
  assert NativeStopState.focus(-1,false,true,false)==1;
  assert NativeStopState.focus(-1,true,true,false)==1;
  assert NativeStopState.focus(-1,false,false,true)==2;
  assert NativeStopState.focus(-1,false,false,false)==3;
  assert NativeStopState.focus(2,true,false,true)==2;
  assert NativeStopState.focus(2,true,false,false)==0;
  assert NativeStopState.focus(3,true,false,true)==3;
""")

    def test_menu_states(self):
        self.run_java("""
  NativeStopState s=new NativeStopState();
  assert s.state(false,"unknown","false",0)==NativeStopState.State.UNPAIRED;
  assert s.state(true,"Off","false",0)==NativeStopState.State.OFF;
  assert s.state(true,"Off","true",0)==NativeStopState.State.STOPPING;
  assert s.state(true,"On","false",0)==NativeStopState.State.INACTIVE;
  s.started(500);
  assert s.state(true,"On","false",15499)==NativeStopState.State.STARTING;
  assert s.state(true,"On","false",15500)==NativeStopState.State.STARTING;
  assert s.state(true,"On","false",30499)==NativeStopState.State.STARTING;
  assert s.state(true,"On","false",30500)==NativeStopState.State.INACTIVE;
  assert s.state(true,"unknown","true",15501)==NativeStopState.State.ERROR;
  assert s.state(true,"On","unknown",15502)==NativeStopState.State.UNKNOWN;
  s.started(16000);
  assert s.state(true,"On","true",16001)==NativeStopState.State.ACTIVE;
  assert s.state(true,"On","false",16002)==NativeStopState.State.INACTIVE;
  assert !NativeStopState.allowSetup(false,false,true,"On","false");
  assert !NativeStopState.allowSetup(false,false,true,"Off","true");
  assert !NativeStopState.allowSetup(false,false,true,"unknown","false");
  assert NativeStopState.allowSetup(false,false,true,"Off","false");
  assert NativeStopState.allowSetup(false,true,true,"On","false");
  assert !NativeStopState.allowSetup(true,true,true,"On","false");
  assert NativeStopState.allowSetup(false,false,false,"unknown","false");
""")

    def test_delayed_start_menu_and_recovery(self):
        self.run_java("""
  NativeStopState s=new NativeStopState();
  s.started(0);
  for(long now:new long[]{0,15000,23000}){
   assert !s.retryStart("On","false",true,now);
   assert s.display(s.state(true,"On","false",now),false,true,false,now)==NativeStopState.State.STARTING;
  }
  assert !s.retryStart("On","true",true,23318);
  NativeStopState.State active=s.state(true,"On","true",23318);
  assert s.display(active,false,true,false,23318)==NativeStopState.State.REACTING;
  assert s.display(active,false,true,false,33318)==NativeStopState.State.ACTIVE;
  assert s.display(active,true,false,false,33400)==NativeStopState.State.RECOVERING;
  assert s.display(active,false,true,false,40000)==NativeStopState.State.REACTING;
  assert s.display(NativeStopState.State.INACTIVE,false,true,true,75000)==NativeStopState.State.RETRY;
  assert s.display(NativeStopState.State.UNKNOWN,false,true,false,75000)==NativeStopState.State.UNKNOWN;
  assert s.display(NativeStopState.State.INACTIVE,false,false,false,75000)==NativeStopState.State.INACTIVE;
""")

    def test_native_observation_survives_ambilight_timeout(self):
        with tempfile.TemporaryDirectory() as out:
            context = Path(out) / "Context.java"
            source = Path(out) / "Sample.java"
            source.write_text("""
package local.tv.hue;
import android.content.Context;
import java.util.concurrent.*;
class Diagnostics {
 static final ConcurrentMap<String,String> events=new ConcurrentHashMap<>();
 static final CountDownLatch checked=new CountDownLatch(1);
 static void network(Context c,String id){}
 static void event(String id,String stage,String detail){
  events.put(stage,detail);
  if(stage.equals("native.v2.check"))checked.countDown();
 }
 static void error(String id,String stage,Throwable e){event(id,stage,"error");}
}
class NativeLink implements AutoCloseable{
 NativeLink(Context c){}
 public void close(){}
 String call(int code){return "bridge";}
}
class UiStatus {
 static String nativeActiveValue(){return "false";}
 static String nativeMac(Context c){return "identity";}
 static String bridgeModel(Context c,String mac){return "BSB002";}
}
class JointSpace {static boolean privateOnly(Context c){return false;}}
class NativeIdentity {static String registration(Context c,String mac){return "same_registration";}}
class NativeBridgeSelection {static boolean hasLamps(Context c){return true;}}
class DirectBridgeProfiles {
 static class Profile {String host="bridge",mac="identity",token="dummy";}
 static Profile[] all(Context c){return new Profile[]{new Profile()};}
}
class HueEntertainmentApi {
 HueEntertainmentApi(Context c,String host,String key){}
 void verifyBridge(String mac){}
 String applicationId(){return "authorised";}
}
class TvApiClient {
 TvApiClient(Context c,String id){}
 void limitOperationTime(int ms){}
 String getPower(){return "On";}
 String getAmbilightPower()throws Exception{throw new java.net.SocketTimeoutException();}
}
class Sample extends Context {
 public static void main(String[] args)throws Exception{
  long token=NativeObservation.begin();
  int[] changes={0};
  Runnable listener=()->changes[0]++;
  NativeObservation.listen(listener);
  assert NativeObservation.startRecovery(token);
  assert NativeObservation.beginRetry()==-1&&NativeObservation.current(token);
  assert !NativeObservation.startRecovery(token);
  long next=NativeObservation.begin();
  assert changes[0]==2&&!NativeObservation.recovering();
  assert !NativeObservation.startRecovery(token);
  assert NativeObservation.startRecovery(next);
  NativeObservation.finishRecovery(token);
  assert NativeObservation.recovering();
  NativeObservation.finishRecovery(next);
  assert changes[0]==4;
  NativeObservation.remove(listener);
  token=NativeObservation.beginRetry();
  assert token>next&&!NativeObservation.startRecovery(next);
  NativeObservation.sample(new Sample(),"run",true,token,30);
  assert Diagnostics.checked.await(2,TimeUnit.SECONDS);
  assert Diagnostics.events.get("native.v2.check").contains("result=verified");
  assert Diagnostics.events.containsKey("observation.ambilight.error");
  String result=Diagnostics.events.get("observation.result");
  assert result.contains("saved=On")&&result.contains("native_active=false")&&result.contains("ambilight=unknown");
  Diagnostics.events.clear();
  NativeObservation.begin();
  NativeObservation.sample(new Sample(),"run",true,token,60);
  assert Diagnostics.events.size()==1&&Diagnostics.events.containsKey("observation.skipped");
 }
}
""")
            context.write_text("package android.content; public class Context {public Context getApplicationContext(){return this;}}")
            subprocess.run(["javac","-d",out,SRC/"NativeObservation.java",source,context],check=True)
            subprocess.run(["java","-ea","-cp",out,"local.tv.hue.Sample"],check=True,timeout=10)
