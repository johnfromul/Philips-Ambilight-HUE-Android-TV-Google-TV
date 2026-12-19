"""Run the production handoff against an in-memory Android installer and Hue state."""
from pathlib import Path
import tempfile
import subprocess
import unittest

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"

class UpdateSyncTest(unittest.TestCase):
    def test_update_handoff(self):
        files = {
            'android/content/SharedPreferences.java': """
package android.content;
public class SharedPreferences {
 final java.util.Map<String,Object> m=new java.util.HashMap<>();
 public boolean contains(String k){return m.containsKey(k);}
 public int getInt(String k,int d){return (Integer)m.getOrDefault(k,d);}
 public long getLong(String k,long d){return (Long)m.getOrDefault(k,d);}
 public boolean getBoolean(String k,boolean d){return (Boolean)m.getOrDefault(k,d);}
 public String getString(String k,String d){return (String)m.getOrDefault(k,d);}
 public Editor edit(){return new Editor();}
 public class Editor{
  public Editor remove(String k){m.remove(k);return this;}
  public Editor putInt(String k,int v){m.put(k,v);return this;}
  public Editor putLong(String k,long v){m.put(k,v);return this;}
  public Editor putString(String k,String v){m.put(k,v);return this;}
  public Editor putBoolean(String k,boolean v){m.put(k,v);return this;}
  public boolean commit(){return true;}
  public void apply(){}
 }
}""",
            'android/content/Context.java': """
package android.content;
public class Context {
 public boolean installing,blocked;
 public int starts;
 public Intent command;
 java.util.Map<String,SharedPreferences> data=new java.util.HashMap<>();
 public SharedPreferences getSharedPreferences(String k,int n){return data.computeIfAbsent(k,x->new SharedPreferences());}
 public Object startService(Intent i){throw new AssertionError();}
 public Object startForegroundService(Intent i){
  if(blocked)throw new IllegalStateException();
  command=i;starts++;return this;
 }
 public Context getPackageManager(){return this;}
 public Context getPackageInstaller(){return this;}
 public Object getSessionInfo(int id){return installing?this:null;}
}""",
            'android/content/Intent.java': """
package android.content;
public class Intent{
 public int id;public long code;public android.os.ResultReceiver reply;
 public Intent(Context c,Class<?> k){}
 public Intent setAction(String s){return this;}
 public Intent putExtra(String k,int v){id=v;return this;}
 public Intent putExtra(String k,long v){code=v;return this;}
 public Intent putExtra(String k,android.os.ResultReceiver v){reply=v;return this;}
 public long getLongExtra(String k,long d){return code;}
}""",
            'android/content/pm/PackageInfo.java': """package android.content.pm;
public class PackageInfo{public int versionCode=119;public long lastUpdateTime=2,firstInstallTime=1;
public long getLongVersionCode(){return versionCode;}}""",
            'android/os/Build.java': 'package android.os; public class Build{public static class VERSION{public static int SDK_INT=34;}}',
            'android/os/Bundle.java': 'package android.os; public class Bundle{}',
            'android/os/ResultReceiver.java': """package android.os;
public class ResultReceiver{public ResultReceiver(Object h){}protected void onReceiveResult(int n,Bundle b){}
public void send(int n,Bundle b){onReceiveResult(n,b);}}""",
            'Harness.java': """
package local.tv.hue;
import android.content.*;
import android.content.pm.PackageInfo;
class RootSyncService {
 static String RESUME_PREFS="direct_resume",PAUSE_UPDATE="pause",RESUME_UPDATE="resume";
 static boolean active;
 static boolean resumeRequested(Context c){return c.getSharedPreferences(RESUME_PREFS,0).getBoolean("requested",false);}
 static boolean sessionActive(){return active;}
 static class SessionInfo{String bridge="a";}
 static SessionInfo calibrationSession(){return active?new SessionInfo():null;}
 static String state(){return active?"running":"off";}
}
class RootRecovery {static boolean dirty;static boolean pending(Context c){return dirty;}}
class DirectBridgeProfiles {static SharedPreferences current(Context c){return c.getSharedPreferences("bridge",0);}}
class EntertainmentJournal {static boolean confirmed=true;EntertainmentJournal(Context c){}boolean pending(){return true;}
 boolean confirmed(){return confirmed;}String bridge(){return "a";}}
class RootSyncPreferences {
 static String source="js";RootSyncPreferences(Context c,String b){}
 static boolean hasRecovery(Context c){return RootRecovery.dirty;}
 static String recoveryBridge(Context c){return "a";}String loadSource(){return source;}
}
class DirectTvApiSource {static String MARKER="js";}
class AmbilightAirSource {static String MARKER="air";}
class UiStatus {static boolean nativeOn;static String nativeActiveValue(){return ""+nativeOn;}}
class SettingsBackup {static boolean hasInterruptedRestore(Context c){return false;}}
class AirSetupActivity {static boolean isRunning(){return false;}}
class Diagnostics {static void error(String x,String y,Exception e){}static void event(String x,String y,String z){}}
public class Harness extends Context {
 PackageInfo app=new PackageInfo();
 Harness(){
  DirectBridgeProfiles.current(this).edit().putString("mac","a").commit();
  RootSyncService.active=false;RootRecovery.dirty=false;UiStatus.nativeOn=false;
  EntertainmentJournal.confirmed=true;RootSyncPreferences.source="js";
 }
 void request(){getSharedPreferences("direct_resume",0).edit().putBoolean("requested",true).commit();}
 public Object startService(Intent i){
  assert UpdateSync.arm(this,i.id,UpdateSync.target(i));
  RootSyncService.active=false;i.reply.send(1,null);return this;
 }
 void pause()throws Exception{
  request();RootSyncService.active=true;UpdateSync.prepare(this,7,120);
  assert !RootSyncService.resumeRequested(this)&&UpdateSync.pending(this);
 }
 boolean open(){return UpdateSync.onOpen(this,app);}
 public static void main(String[] args)throws Exception{
  Harness h=new Harness();UpdateSync.prepare(h,7,120);h.app.versionCode++;
  assert !h.open()&&h.starts==0;
  h=new Harness();h.pause();h.installing=true;assert !h.open();h.app.versionCode++;
  assert h.open()&&h.command.id==7;assert UpdateSync.consume(h,7)&&!UpdateSync.consume(h,7);
  assert RootSyncService.resumeRequested(h)&&!h.open()&&h.starts==1;
  h=new Harness();h.pause();UpdateSync.cancelled(h,9);assert h.starts==0;
  UpdateSync.cancelled(h,7);assert h.starts==1&&UpdateSync.consume(h,7);
  UpdateSync.cancelled(h,7);assert h.starts==1;
  h=new Harness();h.pause();h.blocked=true;UpdateSync.cancelled(h,7);
  h.blocked=false;assert h.open()&&h.starts==1;
  h=new Harness();h.pause();UpdateSync.clear(h.getSharedPreferences("direct_resume",0).edit()).commit();
  h.app.versionCode++;assert !h.open()&&!UpdateSync.consume(h,7);
  h=new Harness();h.pause();UiStatus.nativeOn=true;h.app.versionCode++;assert !h.open()&&!UpdateSync.pending(h);
  h=new Harness();h.pause();DirectBridgeProfiles.current(h).edit().putString("mac","b").commit();
  h.app.versionCode++;assert !h.open()&&!UpdateSync.pending(h);
  h=new Harness();h.pause();assert h.open(); // session lost while away
  h=new Harness();RootRecovery.dirty=true;
  try{UpdateSync.prepare(h,7,120);throw new AssertionError();}catch(java.io.IOException expected){}
  for(String source:new String[]{"js","air"}){
   h=new Harness();h.request();RootRecovery.dirty=true;RootSyncPreferences.source=source;
   assert h.open()&&h.command.id==-1&&UpdateSync.consume(h,-1)&&!h.open();
  }
  h=new Harness();h.request();RootRecovery.dirty=true;RootSyncPreferences.source="preview";assert !h.open();
  h=new Harness();h.request();RootRecovery.dirty=true;EntertainmentJournal.confirmed=false;assert !h.open();
  h=new Harness();RootRecovery.dirty=true;assert !h.open();
  h=new Harness();h.request();RootRecovery.dirty=true;h.app.firstInstallTime=2;assert !h.open();
  h=new Harness();assert !h.open();h.request();RootRecovery.dirty=true;assert !h.open();
  h=new Harness();h.request();RootRecovery.dirty=true;UiStatus.nativeOn=true;assert !h.open();
 }
}"""
        }
        with tempfile.TemporaryDirectory() as work:
            for name, content in files.items():
                target=Path(work)/name
                target.parent.mkdir(parents=True,exist_ok=True)
                target.write_text(content)
            subprocess.run(['javac','-d',work,SRC/'UpdateSync.java',SRC/'RootSessionGate.java',
                            *Path(work).rglob('*.java')],check=True)
            subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Harness'],check=True,timeout=8)
