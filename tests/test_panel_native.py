"""Test panel and native-stop rules using the production classes."""
import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class PanelNativeTest(unittest.TestCase):
    def test_panel_and_native(self):
        with tempfile.TemporaryDirectory() as out:
            p = Path(out)
            (p / "Context.java").write_text("package android.content; public class Context {}")
            (p / "Probe.java").write_text("""
package local.tv.hue;
import android.content.Context;
class UiStatus {
 static boolean paired=true, dark=true, nativeOn;
 static String nativeActiveValue(){return nativeOn?"true":"false";}
 static boolean paired(Context c){return paired;}
 static boolean panelOff(){return dark;}
}
class PhilipsSession {}
class PhilipsStatus {
 boolean light=true, configured=true, hue;
 int style,music;boolean air;
 static final PhilipsStatus status=new PhilipsStatus();
 static PhilipsStatus read(Context c,boolean b,PhilipsSession p){return status;}
}
class JointSpace {static boolean useAir(Context c){return true;}}
class Diagnostics {
 static void event(String id,String stage,String detail){}
 static void error(String id,String stage,Throwable e){}
}
class LegacySyncGuard {static boolean allowed(Context c){return false;}}
class Frame {Object getJSONObject(String key){return new Object();}}
class TvApiClient {
 static String style="Off"; static int calls;
 static boolean legacyTv(){return false;}
 TvApiClient(Context c,String id){}
 void limitOperationTime(int limit){}
 void openMeasuredStream(){}
 Frame readFrame(boolean processed){return new Frame();}
 void closeMeasuredStream(){}
 String getPower(){return "Off";}
 String getAmbilightPower(boolean retry)throws Exception{
  calls++;
  if(style==null)throw new java.net.SocketTimeoutException();
  return style;
 }
}
class Probe {
 static DirectStatus read()throws Exception{return DirectStatus.read(null,"session",false,null);}
 static String waitPower()throws Exception{return DirectStatus.whileWaiting(null,"direct",true).ambilight;}
 public static void main(String[] args)throws Exception{
  assert "Off".equals(read().ambilight);
  TvApiClient.style=null;
  assert "On".equals(read().ambilight);
  assert "unknown".equals(waitPower());
  UiStatus.dark=false;
  assert "unknown".equals(waitPower());
  TvApiClient.style="On";
  assert "On".equals(waitPower());
  int calls=TvApiClient.calls;
  assert "On".equals(read().ambilight)&&TvApiClient.calls==calls;
  UiStatus.dark=true;UiStatus.paired=false;
  assert "On".equals(read().ambilight)&&TvApiClient.calls==calls;
  UiStatus.nativeOn=true;
  assert "On".equals(read().nativePower);
  NativeStopState s=new NativeStopState();
  assert !s.retryStart("On","false",true,0);
  assert !s.retryStart("On","false",true,14999);
  assert !s.retryStart("On","false",true,15000);
  assert !s.retryStart("On","false",true,29999);
  assert s.retryStart("On","false",true,30000);
  assert !s.retryStart("On","true",true,30001);
  assert !s.retryStart("On","false",true,30002);
  assert !s.retryStart("On","false",false,60002);
  assert !s.retryStart("On","unknown",true,80000);
  assert !s.retry("Off","true",0);
  assert !s.retry("Off","true",14999);
  assert s.retry("Off","true",15000);
  assert !s.retry("On","true",16000);
  assert !s.retry("Off","true",17000);
  assert !s.retry("unknown","true",33000);
  assert !s.retry("Off","false",40000);
  assert !s.retry("Off","true",50000);
  s.reset();
  assert !s.retry("Off","true",80000);
 }
}
""")
            subprocess.run(["javac", "-d", out, str(p / "Context.java"), str(p / "Probe.java"),
                            str(SRC / "DirectStatus.java"), str(SRC / "NativeStopState.java")], check=True)
            subprocess.run(["java", "-ea", "-cp", out, "local.tv.hue.Probe"], check=True)
