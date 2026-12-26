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
            'android/os/Build.java': 'package android.os; public class Build {public static String MODEL="";}',
            'android/content/Intent.java':  '''package android.content;
public class Intent {
 public final String action;
 public String pkg; public ComponentName component;
 public Intent(String action){this.action=action;}
 public Intent setPackage(String name){pkg=name;return this;}
 public Intent setComponent(ComponentName c){component=c;pkg=c.getPackageName();return this;}
 public ComponentName getComponent(){return component;}
 public String getAction(){return action;}
}''',
            'android/content/ComponentName.java': """package android.content;
public class ComponentName {
 final String pkg,name;
 public ComponentName(String pkg,String name){this.pkg=pkg;this.name=name;
 if(!name.equals("org.droidtv.ambiair.ambiairwizard.AmbiAirWizardActivity"))throw new AssertionError();}
 public String getPackageName(){return pkg;} public String getClassName(){return name;}
}""",
            'android/content/ActivityNotFoundException.java' : '''package android.content;
public class ActivityNotFoundException extends RuntimeException {}''',
            'android/content/pm/ApplicationInfo.java': '''package android.content.pm;
public class ApplicationInfo { public boolean enabled=true; }''',
            'android/content/pm/ActivityInfo.java': '''package android.content.pm;
public class ActivityInfo {
 public String packageName="com.android.tv.settings",permission,name;
 public boolean exported=true,enabled=true;
 public ApplicationInfo applicationInfo=new ApplicationInfo();
}''',
            'android/content/pm/ResolveInfo.java': '''package android.content.pm;
public class ResolveInfo { public ActivityInfo activityInfo=new ActivityInfo(); }''',
            'android/content/pm/PackageManager.java': '''package android.content.pm;
import android.content.Intent;
public class PackageManager {
 public static final int MATCH_DEFAULT_ONLY=65536,PERMISSION_GRANTED=0;
 public ResolveInfo handler,air;
 public ActivityInfo wizard;
 public static class NameNotFoundException extends Exception {}
 public ActivityInfo getActivityInfo(android.content.ComponentName name,int flags)throws NameNotFoundException{
  if(wizard==null)throw new NameNotFoundException();
  return wizard;
 }
 public boolean denied;
 public ResolveInfo resolveActivity(Intent intent,int flags) {
  if("org.droidtv.ambiair".equals(intent.pkg)){
   if(!"org.droidtv.intent.action.ambiAir.LAUNCHWIZARD".equals(intent.action))throw new AssertionError();
   return air;
  }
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
            'android/content/Context.java': """package android.content;
public abstract class Context {
 public abstract android.content.pm.PackageManager getPackageManager();
 public abstract int checkSelfPermission(String name);
}""",
            'android/app/Activity.java':  '''package android.app;
import android.content.Intent;
import android.content.pm.PackageManager;
public class Activity extends android.content.Context {
 public final PackageManager pm=new PackageManager();
 public int allowed=-1,attempts,direct,actions;public boolean failWizard,failAction;
 public RuntimeException failure;
 public PackageManager getPackageManager(){return pm;}
 public int checkSelfPermission(String name){return allowed;}
 public void startActivity(Intent intent) {
  if("org.droidtv.ambiair".equals(intent.pkg)){
   if(!"org.droidtv.intent.action.ambiAir.LAUNCHWIZARD".equals(intent.action))throw new AssertionError();
   if(intent.component==null){actions++;if(failAction)throw new SecurityException();return;}
   direct++;if(failWizard)throw new android.content.ActivityNotFoundException();return;
  }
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

class MainMenuFooter {
 static String fw="TPM231WW_R.201.100.228.214";
 static String firmware(){return fw;}
}
class Diagnostics {
 static void event(String id,String stage,String details){}
 static void error(String id,String stage,Throwable error){}
}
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
  host.failure=null;
  pm.wizard=new ActivityInfo();
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.SETTINGS&&host.direct==0);
  host.failure=new ActivityNotFoundException();
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.direct==1);
  pm.handler=null;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE&&host.direct==1);
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.direct==2);
  pm.wizard.exported=false;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.MANUAL&&host.direct==2);
  pm.wizard.exported=true;host.failWizard=true;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.MANUAL&&host.direct==3);
  pm.wizard=null;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.MANUAL&&host.direct==3);
  host=new Activity();pm=host.pm;
  pm.wizard=new ActivityInfo();pm.wizard.packageName="org.droidtv.ambiair";
  pm.wizard.name="org.droidtv.ambiair.ambiairwizard.AmbiAirWizardActivity";
  pm.air=new ResolveInfo();pm.air.activityInfo=pm.wizard;
  // Actual TPM191E structure: exported vendor action and no TV settings handler.
  MainMenuFooter.fw="TPM191E_R.211.000.103.000";
  check(SpeakerSettings.check(host,false)==READY&&host.actions==0);
  check(SpeakerSettings.open(host,true)==BUSY&&host.actions==0);
  check(SpeakerSettings.open(host,false)==OPENED&&host.actions==1);
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.actions==2);
  check(host.attempts==0&&host.direct==0);
  // Even when advertised, the generic shortcut must not take precedence here.
  pm.handler=new ResolveInfo();
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.actions==3);
  check(host.attempts==0&&host.direct==0);
  // Never send an action to any other handler. Only the known explicit component remains.
  pm.air=new ResolveInfo();
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.direct==1&&host.actions==3);
  pm.air.activityInfo.packageName="org.droidtv.ambiair";
  pm.air.activityInfo.name="other.Activity";
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.direct==2&&host.actions==3);
  pm.air.activityInfo=pm.wizard;host.failAction=true;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.WIZARD&&host.direct==3&&host.actions==4);
  host.failWizard=true;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.SETTINGS&&host.attempts==1);
  pm.handler=null;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.MANUAL);
  int launches=host.direct+host.actions;
  pm.wizard.exported=false;
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.MANUAL);
  pm.wizard.exported=true;pm.wizard.permission="vendor.PRIVATE";
  check(SpeakerSettings.open(host,false)==UNAVAILABLE);
  pm.wizard.permission=null;pm.wizard.applicationInfo.enabled=false;
  check(SpeakerSettings.open(host,false)==UNAVAILABLE&&host.direct+host.actions==launches);
  pm.wizard.applicationInfo.enabled=true;
  host.failWizard=false;host.failAction=false;
  MainMenuFooter.fw="";android.os.Build.MODEL="TPM191E";
  check(AirSetupLauncher.directFirst());
  MainMenuFooter.fw="TPM191EX";check(!AirSetupLauncher.directFirst());
  MainMenuFooter.fw="TPM231WW_R.201.100.228.214";
  check(SpeakerSettings.check(host,false)==UNAVAILABLE);
  pm.handler=new ResolveInfo();
  check(AirSetupLauncher.open(host,"test")==AirSetupLauncher.Route.SETTINGS);
  check(host.direct+host.actions==launches);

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
            capability = (source.parent/'AirCapability.java').read_text().split(' static void updateHelper')[0]
            (folder/'AirCapability.java').write_text(capability+'}')
            subprocess.run(['javac', '-d', work, str(source),str(source.parent/'AirSetupLauncher.java'), *map(str, folder.rglob('*.java'))], check=True)
            subprocess.run(['java', '-cp', work, 'local.tv.hue.SpeakerHarness'], check=True)
