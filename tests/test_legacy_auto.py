from pathlib import Path
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[1]


class LegacyAutoTest(unittest.TestCase):
    def test_consent_status_and_boot_gates(self):
        sources = {
            "android/content/SharedPreferences.java": """
package android.content;
public interface SharedPreferences {
 boolean getBoolean(String key,boolean fallback);
 Editor edit();
 interface Editor { Editor putBoolean(String key,boolean value); boolean commit(); }
}
""",
            "android/content/Context.java": """
package android.content;
import java.util.*;
public class Context {
 private final Map<String,Map<String,Boolean>> stores=new HashMap<>();
 public Intent started; public boolean foreground; public boolean failCommit;
 public SharedPreferences getSharedPreferences(String name,int mode){
  Map<String,Boolean> values=stores.computeIfAbsent(name,k->new HashMap<>());
  return new SharedPreferences(){
   public boolean getBoolean(String key,boolean fallback){return values.getOrDefault(key,fallback);}
   public Editor edit(){return new Editor(){
    String key;boolean value;
    public Editor putBoolean(String k,boolean v){key=k;value=v;return this;}
    public boolean commit(){if(failCommit)return false;values.put(key,value);return true;}
   };}
  };
 }
 public void startService(Intent i){started=i;foreground=false;}
 public void startForegroundService(Intent i){started=i;foreground=true;}
}
""",
            "android/content/Intent.java": """
package android.content;
public class Intent {
 public static final String ACTION_BOOT_COMPLETED="boot";
 private String action;
 public Class<?> target;
 public Intent(String a){action=a;}
 public Intent(Context c,Class<?> t){target=t;}
 public String getAction(){return action;}
 public Intent setAction(String a){action=a;return this;}
}
""",
            "android/content/BroadcastReceiver.java": """
package android.content;
public abstract class BroadcastReceiver {public abstract void onReceive(Context c,Intent i);}
""",
            "android/os/Build.java": """
package android.os;
public class Build {public static class VERSION {public static int SDK_INT=22;}}
""",
            "org/json/JSONObject.java": """
package org.json;
public class JSONObject {public JSONObject getJSONObject(String key){return this;}}
""",
            "local/tv/hue/Stubs.java": """
package local.tv.hue;
import android.content.Context;
import java.io.IOException;
import org.json.JSONObject;
class TvApiClient {
 static boolean legacy=true,failFrame;
 TvApiClient(Context c,String id){}
 static boolean legacyTv(){return legacy;}
 void openMeasuredStream(){}
 JSONObject readFrame(boolean processed)throws IOException{
  if(failFrame)throw new IOException("frame unavailable");
  return new JSONObject();
 }
 void closeMeasuredStream(){}
 void limitOperationTime(int ms){}
 String getAmbilightPower(boolean retry)throws Exception{return "On";}
 String getPower(){return "Off";}
}
class RootSyncService {
 static final String RESUME="resume";
 static boolean requested;
 static boolean resumeRequested(Context c){return LegacySyncGuard.resume(TvApiClient.legacyTv(),LegacySyncGuard.allowed(c),requested);}
}
class NativeBootService {}
class UpdateSync {static boolean pending; static boolean pending(Context c){return pending;}}
class JointSpace {static boolean privateOnly(Context c){return true;} static boolean useAir(Context c){return false;}}
class UiStatus {
 static String nativeActiveValue(){return "unknown";}
 static boolean paired(Context c){return false;}
 static boolean panelOff(){return false;}
}
class Diagnostics {
 static void event(String id,String event,String detail){}
 static void error(String id,String event,Exception error){}
}
class PhilipsSession {}
class PhilipsStatus {
 static PhilipsStatus result;
 boolean hue,light,air,configured,music;
 String style="";
 static PhilipsStatus read(Context c,boolean b,PhilipsSession s){return result;}
}
""",
            "local/tv/hue/Harness.java": """
package local.tv.hue;
import android.content.*;
public class Harness {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Context c=new Context();
  check(!LegacySyncGuard.allowed(c));
  try{DirectStatus.read(c,"test",false,null);throw new AssertionError();}
  catch(java.io.IOException expected){}
  c.failCommit=true;
  check(!LegacySyncGuard.setAllowed(c,true));
  check(!LegacySyncGuard.allowed(c));
  c.failCommit=false;
  check(LegacySyncGuard.setAllowed(c,true));
  DirectStatus status=DirectStatus.read(c,"test",false,null);
  check(status.unverified&&"unknown".equals(status.nativePower)&&"unknown".equals(status.ambilight));
  check(status.nativeClear()&&status.ambilightActive());
  TvApiClient.failFrame=true;
  try{DirectStatus.read(c,"test",false,null);throw new AssertionError();}
  catch(java.io.IOException expected){}
  TvApiClient.failFrame=false;
  DirectBootReceiver receiver=new DirectBootReceiver();
  Intent boot=new Intent(Intent.ACTION_BOOT_COMPLETED);
  RootSyncService.requested=false;
  receiver.onReceive(c,boot);check(c.started==null);
  RootSyncService.requested=true;
  receiver.onReceive(c,boot);
  check(c.started!=null&&!c.foreground&&c.started.target==RootSyncService.class);
  c.started=null;
  check(LegacySyncGuard.setAllowed(c,false));
  receiver.onReceive(c,boot);check(c.started==null);
  check(LegacySyncGuard.setAllowed(c,true));
  UpdateSync.pending=true;receiver.onReceive(c,boot);check(c.started==null);UpdateSync.pending=false;
  receiver.onReceive(c,new Intent("other"));check(c.started==null);
  TvApiClient.legacy=false;
  android.os.Build.VERSION.SDK_INT=26;
  check(LegacySyncGuard.resume(false,false,true));
  receiver.onReceive(c,boot);check(c.started!=null&&c.foreground);
  PhilipsStatus.result=new PhilipsStatus();
  status=DirectStatus.read(c,"test",false,null);
  check(!status.unverified&&status.nativeClear()&&!status.ambilightActive());
  PhilipsStatus.result.light=true;
  status=DirectStatus.read(c,"test",false,null);
  check(status.nativeClear()&&status.ambilightActive());
  PhilipsStatus.result.hue=true;
  status=DirectStatus.read(c,"test",false,null);
  check(!status.nativeClear()&&!status.ambilightActive());
 }
}
""",
        }
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name, content in sources.items():
                file = root / name
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_text(content)
            real = ROOT / "src/local/tv/hue"
            files = [str(path) for path in root.rglob("*.java")]
            files += [str(real / name) for name in
                      ("LegacySyncGuard.java", "DirectStatus.java", "DirectBootReceiver.java")]
            subprocess.run(["javac", "-d", tmp, *files], check=True)
            subprocess.run(["java", "-cp", tmp, "local.tv.hue.Harness"], check=True)
