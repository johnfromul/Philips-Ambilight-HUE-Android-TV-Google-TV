"""Ownership of the optional accessibility session, independent of the TV wizard UI."""
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[1]


@unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'JDK required')
class SpeakerAssistance(unittest.TestCase):
    def test_isolation_and_cleanup(self):
        sources = {
            'android/accessibilityservice/AccessibilityServiceInfo.java': '''package android.accessibilityservice;
public class AccessibilityServiceInfo {
 public static final int FLAG_RETRIEVE_INTERACTIVE_WINDOWS=1, FLAG_REPORT_VIEW_IDS=2;
 public int eventTypes,flags;
 public String[] packageNames;
}''',
            'android/view/accessibility/AccessibilityEvent.java': '''package android.view.accessibility;
public class AccessibilityEvent {
 public static final int TYPE_WINDOW_STATE_CHANGED=1, TYPE_WINDOWS_CHANGED=2;
}''',
            'android/accessibilityservice/AccessibilityService.java': '''package android.accessibilityservice;
public class AccessibilityService {
 public int disables;
 public AccessibilityServiceInfo info=new AccessibilityServiceInfo();
 public AccessibilityServiceInfo getServiceInfo(){return info;}
 public void setServiceInfo(AccessibilityServiceInfo value){info=value;}
 public void disableSelf(){disables++;}
 protected void onServiceConnected(){}
 public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event){}
 public void onInterrupt(){}
 public void onDestroy(){}
}''',
            'local/tv/hue/AssistanceHarness.java': '''package local.tv.hue;
class Diagnostics {
 static void event(String id,String event,String detail){}
 static void error(String id,String event,RuntimeException error){throw new AssertionError(error);}
}
class AirWizardRemote {
 final boolean speakers;
 final Runnable cleanup;
 boolean closed;
 AirWizardRemote(PairingAccessibility service,Runnable onClosed,boolean speakerSession){
  cleanup=onClosed;speakers=speakerSession;
 }
 void start(){}
 void windowChanged(){}
 boolean isClosed(){return closed;}
 void close(){if(!closed){closed=true;cleanup.run();}}
}
class AssistanceHarness {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args) {
  check(PairingAccessibility.startSpeakerRemote(true)==null);
  PairingAccessibility service=new PairingAccessibility();
  service.onServiceConnected();
  check(service.info.eventTypes==0&&service.info.flags==0);

  // The speaker path cannot take over an existing Hue setup session.
  PairingAccessibility.setAirRemote(true);
  check(service.info.flags!=0&&PairingAccessibility.startSpeakerRemote(true)==null);
  PairingAccessibility.setAirRemote(false);
  check(service.disables==0&&service.info.eventTypes==0);

  // A service enabled before the visit must return to idle, still enabled.
  AirWizardRemote existing=PairingAccessibility.startSpeakerRemote(false);
  check(existing.speakers&&service.info.eventTypes!=0);
  check(PairingAccessibility.startSpeakerRemote(true)==null);
  existing.close();
  check(service.disables==0&&service.info.eventTypes==0&&service.info.flags==0);

  // A temporary helper must disable itself exactly once, even if the wizard
  // ends before the activity resumes and then the system interrupts the service.
  AirWizardRemote temporary=PairingAccessibility.startSpeakerRemote(true);
  check(temporary.speakers&&!temporary.isClosed());
  temporary.close();temporary.close();service.onInterrupt();
  check(service.disables==1&&service.info.eventTypes==0&&service.info.flags==0);
  service.onDestroy();
  check(!PairingAccessibility.ready());
 }
}'''
        }
        with tempfile.TemporaryDirectory() as work:
            folder = Path(work)
            for name, content in sources.items():
                target = folder / name
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(content)
            source = ROOT / 'src/local/tv/hue/PairingAccessibility.java'
            subprocess.run(['javac', '-d', work, str(source), *map(str, folder.rglob('*.java'))], check=True)
            subprocess.run(['java', '-cp', work, 'local.tv.hue.AssistanceHarness'], check=True)
