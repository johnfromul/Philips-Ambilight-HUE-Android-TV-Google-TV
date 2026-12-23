from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
NAME = '{http://schemas.android.com/apk/res/android}name'


class SpeakerMenu(unittest.TestCase):
    def test_scoped_settings_query_without_reading_wifi(self):
        manifest = ET.parse(ROOT / 'AndroidManifest.xml')
        packages = {p.get(NAME) for p in manifest.findall('queries/package')}
        self.assertIn('com.android.tv.settings', packages)
        permissions = {p.get(NAME) for p in manifest.findall('uses-permission')}
        for permission in ('QUERY_ALL_PACKAGES', 'ACCESS_WIFI_STATE', 'NEARBY_WIFI_DEVICES',
                           'ACCESS_FINE_LOCATION', 'ACCESS_COARSE_LOCATION'):
            self.assertNotIn('android.permission.' + permission, permissions)

    @unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'JDK required')
    def test_only_the_tv_can_handle_physical_speaker_setup(self):
        sources = {
            'android/content/Intent.java': '''package android.content;
public class Intent {
 public final String action;
 public String pkg;
 public Intent(String action){this.action=action;}
 public Intent setPackage(String name){pkg=name;return this;}
}''',
            'android/content/ActivityNotFoundException.java': '''package android.content;
public class ActivityNotFoundException extends RuntimeException {}''',
            'android/content/pm/ApplicationInfo.java': '''package android.content.pm;
public class ApplicationInfo { public boolean enabled=true; }''',
            'android/content/pm/ActivityInfo.java': '''package android.content.pm;
public class ActivityInfo {
 public String packageName="com.android.tv.settings",permission;
 public boolean exported=true,enabled=true;
 public ApplicationInfo applicationInfo=new ApplicationInfo();
}''',
            'android/content/pm/ResolveInfo.java': '''package android.content.pm;
public class ResolveInfo { public ActivityInfo activityInfo=new ActivityInfo(); }''',
            'android/content/pm/PackageManager.java': '''package android.content.pm;
import android.content.Intent;
public class PackageManager {
 public static final int MATCH_DEFAULT_ONLY=65536,PERMISSION_GRANTED=0;
 public ResolveInfo handler;
 public boolean denied;
 public ResolveInfo resolveActivity(Intent intent,int flags) {
  checkTarget(intent);
  if(flags!=MATCH_DEFAULT_ONLY)throw new AssertionError("not a launchable activity");
  if(denied)throw new SecurityException();
  return handler;
 }
 public static void checkTarget(Intent intent) {
  if(!"com.android.tv.settings".equals(intent.pkg)||!"android.settings.AMBILIGHT_AIR".equals(intent.action))
   throw new AssertionError("wrong settings target");
 }
}''',
            'android/app/Activity.java': '''package android.app;
import android.content.Intent;
import android.content.pm.PackageManager;
public class Activity {
 public final PackageManager pm=new PackageManager();
 public int allowed=-1,attempts;
 public RuntimeException failure;
 public PackageManager getPackageManager(){return pm;}
 public int checkSelfPermission(String name){return allowed;}
 public void startActivity(Intent intent) {
  PackageManager.checkTarget(intent);
  attempts++;
  if(failure!=null)throw failure;
 }
}''',
            'local/tv/hue/SpeakerHarness.java': '''package local.tv.hue;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.pm.*;
import static local.tv.hue.SpeakerSettings.Result.*;

class SpeakerHarness {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args) {
  Activity host=new Activity();
  PackageManager pm=host.pm;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  pm.denied=true;
  check(SpeakerSettings.check(host,false)==UNAVAILABLE);
  pm.denied=false;
  ResolveInfo menu=new ResolveInfo();
  pm.handler=menu;
  ActivityInfo info=menu.activityInfo;
  check(SpeakerSettings.check(host,false)==READY);
  check(SpeakerSettings.open(host,true)==BUSY);
  pm.handler=null;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  pm.handler=menu;
  info.packageName="org.droidtv.ambiair";
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  info.packageName="com.android.tv.settings";
  info.exported=false;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  info.exported=true;
  info.enabled=false;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  info.enabled=true;
  info.applicationInfo.enabled=false;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  info.applicationInfo.enabled=true;
  info.permission="vendor.PRIVATE";
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  host.allowed=PackageManager.PERMISSION_GRANTED;
  check(SpeakerSettings.check(host,false)==READY);
  check(host.attempts==0);
  check(SpeakerSettings.open(host,false)==OPENED&&host.attempts==1);
  host.failure=new ActivityNotFoundException();
  check(SpeakerSettings.open(host,false)==UNAVAILABLE&&host.attempts==2);
  host.failure=new SecurityException();
  check(SpeakerSettings.open(host,false)==UNAVAILABLE&&host.attempts==3);
 }
}'''
        }
        with tempfile.TemporaryDirectory() as work:
            folder = Path(work)
            for name, contents in sources.items():
                target = folder / name
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(contents)
            source = ROOT / 'src/local/tv/hue/SpeakerSettings.java'
            subprocess.run(['javac', '-d', work, str(source), *map(str, folder.rglob('*.java'))], check=True)
            subprocess.run(['java', '-cp', work, 'local.tv.hue.SpeakerHarness'], check=True)
