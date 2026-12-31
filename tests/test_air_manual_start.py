"""Run the production receiver retry block and focus callbacks without a TV."""
import subprocess
import tempfile
import unittest
from pathlib import Path

class ManualAirStart(unittest.TestCase):
 def test_limit_and_focus(self):
  j=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
  service=(j/'RootSyncService.java').read_text()
  ui=(j/'RootAreasActivity.java').read_text()
  def extract(t,a,b):
   i=t.index(a)
   return t[i:t.index(b,i)]
  self.assertIn('runSession(resume?null:activation,reconnecting,!resume)',service)
  self.assertIn('"engine_start".equals(stage)&&!manual&&resumeRequested(this)',service)
  self.assertIn('start.post(()->focusDirectStart(issue))',ui)
  self.assertIn('focusDirectStart(issue);',extract(ui,'private void tryMeasured','private void probeZones'))
  body=extract(service,'    for(int attempt=1;;attempt++){','    rememberResume(true);')
  focus=extract(ui,' private void focusDirectStart',' private String loadedLightArea')
  java="""
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
class Trial {
 static class AmbilightAirSource {
  static class Unavailable extends Exception {boolean received=true,pairedBursts;}
  AmbilightAirSource(Trial c,BooleanSupplier wizard,BooleanSupplier stop,String id,int n,boolean... test){
   if(wizard.getAsBoolean()||n!=c.calls+1)throw new AssertionError();
  }
 }
 static class Diagnostics {static void event(String... s){}}
 static class RootRecovery {static boolean pending(Trial c){return false;}}
 static class DirectStatus {
  String nativePower="Off",ambilight="On"; boolean ambilightFallback;
  static DirectStatus read(Trial c,String id,boolean fresh,String reader){return new DirectStatus();}
 }
 static class EntertainmentLease {enum Owner {FREE}}
 EntertainmentLease.Owner owner(String s){return EntertainmentLease.Owner.FREE;}
 int calls, success, burst;
 boolean air=true,firstAirReceived,testSlowAir=false;
 String diagnosticId="",stage="",stopReason="",reader="",area="",host="",key="",client="",bridge="",lamps="",mapping="";
 Trial api=this; Object pausedWhite;
 AtomicBoolean stopRequested=new AtomicBoolean();
 void waitForRetry(int delay){}
 class RootSyncEngine {
  RootSyncEngine(Object... o){}
  void start()throws Exception{
   if(++calls!=manualAirAttempt||calls>3)throw new AssertionError("unbounded");
   if(calls==success)return;
   AmbilightAirSource.Unavailable e=new AmbilightAirSource.Unavailable();
   e.pairedBursts=calls==burst;throw e;
  }
 }
 """+extract(service,' private static final int AIR_START_LIMIT',' private static volatile String retryKey')+"""
 String run(boolean manual)throws Exception{
  manualAirAttempt=1;
  RootSyncEngine engine=new RootSyncEngine();
  AmbilightAirSource source;
 """+body+"""
  return "ready";
 }
 static class SyncIssue{}
 static class RootSyncService {
  static SyncIssue issue=new SyncIssue();
  static SyncIssue issue(){return issue;}
  static String state(){return "error";}
 }
 boolean foreground=true,probing,focusable,focused;
 Trial mainPanel=this,start=this,screen=this,advancedMenu;
 Trial getParent(){return this;}
 boolean isFinishing(){return false;} boolean isDestroyed(){return false;}
 void updateDirectStart(){} void syncFocus(){focusable=true;}
 boolean isEnabled(){return true;} void requestFocus(){focused=focusable;}
 """+focus+"""
 public static void main(String[] args)throws Exception{
  for(int[] s:new int[][]{{0,1,1},{0,2,2},{0,0,3},{1,0,1},{2,0,2},{3,0,3},{0,0,1}}){
   Trial t=new Trial();t.success=s[0];t.burst=s[1];
   try{t.run(s[0]+s[1]!=0||s[2]!=1);if(t.success==0)throw new AssertionError();}
   catch(AmbilightAirSource.Unavailable expected){if(t.success>0)throw expected;}
   if(t.calls!=s[2])throw new AssertionError();
  }
  Trial t=new Trial();t.probing=true;t.focusDirectStart(RootSyncService.issue);
  t.probing=false;t.focusDirectStart(new SyncIssue());
  if(t.focused)throw new AssertionError();
  t.focusDirectStart(RootSyncService.issue);
  if(!t.focused)throw new AssertionError();
 }
}
"""
  with tempfile.TemporaryDirectory() as d:
   f=Path(d)/'Trial.java'
   f.write_text(java)
   subprocess.run(['java',str(f)],check=True,timeout=20)
