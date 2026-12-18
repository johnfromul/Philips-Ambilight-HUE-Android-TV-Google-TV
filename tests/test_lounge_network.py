"""Run the real Lounge allowance scheduler against a harmless fake process."""
from pathlib import Path
import tempfile
import subprocess
import unittest

class LoungeNetworkTest(unittest.TestCase):
 def test_scope_and_expiry(self):
  src = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'
  files = {
   'android/content/Context.java': """package android.content;
public class Context {
 public String pkg="local.tv.hue";
 public boolean net, lounge;
 public Context getApplicationContext(){return this;}
 public String getPackageName(){return pkg;}
 public Context getSharedPreferences(String name,int mode){return this;}
 public boolean getBoolean(String key,boolean fallback){
   return key.equals("lounge_network")?net:key.equals("lounge_sync")&&lounge;
 }
 public android.os.PowerManager getSystemService(Class<?> type){return new android.os.PowerManager();}
}""",
   'android/os/Build.java':"""package android.os;
public class Build {public static class VERSION {public static String INCREMENTAL="3000669";}}""",
   'android/os/Process.java':"""package android.os;
public class Process {public static int user;public static Integer myUserHandle(){return user;}}""",
   'android/os/UserHandle.java':"""package android.os;
public class UserHandle {public static Integer getUserHandleForUid(int uid){return uid;}}""",
   'android/os/PowerManager.java':"""package android.os;
public class PowerManager {public static boolean awake;public boolean isInteractive(){return awake;}}""",
   'android/os/SystemClock.java':"""package android.os;
public class SystemClock {public static long now;public static long elapsedRealtime(){return now;}}""",
   'Probe.java':"""package local.tv.hue;
import android.content.Context;
import android.os.SystemClock;
class RootAccess {static String executable(){return "./fake";}}
class UiStatus {static String flag="true";static String lounge(){return flag;}}
class Diagnostics {static int ok;static void event(String id,String stage,String detail){if("accepted=true".equals(detail))ok++;}}
class Probe {
 static void step(LoungeNetwork net,long time)throws Exception{
  SystemClock.now=time;net.active();
  java.lang.reflect.Field field=LoungeNetwork.class.getDeclaredField("worker");
  field.setAccessible(true);Thread thread=(Thread)field.get(net);
  if(thread!=null){thread.join(5000);assert !thread.isAlive();}
 }
 public static void main(String[] args)throws Exception{
  Context c=new Context();LoungeNetwork net=new LoungeNetwork(c,"test");
  step(net,0);c.net=true;step(net,1);c.lounge=true;
  c.pkg="other";step(net,2);c.pkg="local.tv.hue";
  android.os.Process.user=10;step(net,3);android.os.Process.user=0;
  android.os.Build.VERSION.INCREMENTAL="other";step(net,4);android.os.Build.VERSION.INCREMENTAL="3000669";
  android.os.PowerManager.awake=true;step(new LoungeNetwork(c,"test"),5);
  android.os.PowerManager.awake=false;UiStatus.flag="unknown";step(new LoungeNetwork(c,"test"),6);
  UiStatus.flag="true";assert Diagnostics.ok==0;
  step(net,7);step(net,80006);assert Diagnostics.ok==1;
  step(net,80007);assert Diagnostics.ok==2;
  c.net=false;step(net,160008);net.close();c.net=true;step(net,240010);assert Diagnostics.ok==2;
 }
}"""
  }
  with tempfile.TemporaryDirectory() as d:
   fake=Path(d)/'fake'
   fake.write_text('#!/bin/sh\necho "$@" >> calls\n')
   fake.chmod(0o700)
   for name, body in files.items():
    path=Path(d)/name
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(body)
   subprocess.run(['javac','-d',d,str(src/'LoungeNetwork.java'),str(src/'AirProfiles.java'),*files],cwd=d,check=True)
   subprocess.run(['java','-ea','-cp',d,'local.tv.hue.Probe'],cwd=d,check=True)
   self.assertEqual((Path(d)/'calls').read_text().splitlines(),
                    ['-c /system/bin/cmd deviceidle tempwhitelist -u 0 -d 120000 local.tv.hue']*2)
