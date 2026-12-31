"""Check the real probe decision and adaptive polling with simulated TV data."""
import ast
from pathlib import Path
import tempfile
import subprocess
import unittest

root=Path(__file__).resolve().parents[1]
class FastResume(unittest.TestCase):
    def test_decisions(self):
        test=ast.parse((root/'tests/test_jointspace_legacy.py').read_text())
        stubs=ast.literal_eval(next(n.value for n in ast.walk(test) if isinstance(n,ast.Assign) and getattr(n.targets[0],'id',None)=='stubs'))
        h=stubs['Harness.java']
        stubs['Harness.java']=h[:h.index('public class Harness')]+'''public class Harness {
         static java.util.List<JointSpace.Sample> states(){
          java.util.List<JointSpace.Sample> list=new java.util.ArrayList<>();
          for(int n=0;n<=4;n++)for(int l=0;l<=n;l++)for(int c=0;c<=Math.max(0,n-1);c++){
            JointSpace.Sample s=new JointSpace.Sample();s.frames=n;s.lit=l;s.changes=c;list.add(s);
          }
          return list;
         }
         public static void main(String[] args) {
          int total=0,saved=0;
          for(String mode:new String[]{"auto","measured","processed"})
           for(String fw:new String[]{"QM161E.0.26.70.1","TPM231WW_R.201.100.107.002","TPM231WW_R.201.100.228.214","other"}){
            MainMenuFooter.fw=fw; MainMenuFooter.legacy=fw.startsWith("QM161E");
            for(JointSpace.Sample m:states()) for(JointSpace.Sample p:states()){
             boolean oldSkip="auto".equals(mode)&&JointSpace.knownBlack();
             if(JointSpace.skipProcessed(mode,m,false)!=oldSkip)throw new AssertionError("manual probe");
             boolean skip=JointSpace.skipProcessed(mode,m,true);
             JointSpace.Sample a=oldSkip?new JointSpace.Sample():p, b=skip?new JointSpace.Sample():p;
             String x=JointSpace.choose(mode,m,a),y=JointSpace.choose(mode,m,b);
             if(!java.util.Objects.equals(x,y) || JointSpace.blackDuringProbe(x,m,a)!=JointSpace.blackDuringProbe(y,m,b))
              throw new AssertionError(mode+" "+fw+" "+m+" "+p);
             total++; if(skip&&!oldSkip)saved++;
            }
           }
          if(total!=20172||saved==0)throw new AssertionError("coverage");
          System.out.println("Decision and black flag mismatches: 0 / "+total+" (synthetic combinations, including read failures, static and all-black frames).");
         }
        }'''
        src=root/'src/local/tv/hue'
        names=next(ast.literal_eval(n.value) for n in ast.walk(test) if isinstance(n,ast.Assign) and getattr(n.targets[0],'id',None)=='names')
        with tempfile.TemporaryDirectory() as d:
         for k,s in stubs.items():
          p=Path(d)/k;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s)
         subprocess.run(['javac','-d',d,*[src/(n+'.java') for n in names],*Path(d).rglob('*.java')],check=True)
         subprocess.run(['java','-cp',d,'local.tv.hue.Harness'],check=True)

    def test_monitor_backoff(self):
        src=root/'src/local/tv/hue'
        java="""package local.tv.hue;
class Timing {
 static void check(long ms,long expected){if(ms!=expected)throw new AssertionError(ms+" != "+expected);}
 public static void main(String[] args) {
  JointSpaceStatus s=new JointSpaceStatus(0);
  s.begin(2000);s.delivered(2130,false);check(s.pollDelay(2140,false),2000);
  s.verified(2140);s.begin(4140);
  for(long i=2170;i<=4930;i+=40)s.delivered(i,false);
  check(s.pollDelay(4940,false),5000);
  for(long i=4970;i<=34930;i+=40)s.delivered(i,false);
  s.begin(34900);check(s.pollDelay(34939,false),5000);check(s.pollDelay(34940,false),2000);
  s.delivered(35430,true);s.begin(35430);check(s.pollDelay(35431,false),5000);
  s=new JointSpaceStatus(0);s.delivered(2000,true);s.begin(2150);
  check(s.pollDelay(2170,true),5000);
  s=new JointSpaceStatus(0);s.begin(2000);check(s.pollDelay(2010,false),5000);
 }
}"""
        with tempfile.TemporaryDirectory() as d:
            path=Path(d)/'Timing.java'
            path.write_text(java)
            subprocess.run(['javac','-d',d,src/'JointSpaceStatus.java',path],check=True)
            subprocess.run(['java','-cp',d,'local.tv.hue.Timing'],check=True)

    def test_discard_parallel_read(self):
        service=(root/'src/local/tv/hue/RootSyncService.java').read_text()
        block=service.split('if(!air&&!subset&&area.equalsIgnoreCase(configuredArea))sessionKey=selection;',1)[1]
        block=block.split('else if(!air&&(!AirCapability.available(this)',1)[0]
        java="""import java.util.concurrent.*;
class Check {
 static class SystemClock {static long elapsedRealtime(){return System.nanoTime()/1000000;}}
 static class Diagnostics {static void event(String... msg){}}
 static class RootRecovery {static boolean pending(Check c){return c.recovery;}}
 static class JointSpace {
  static class Probe {void publish(Check c){c.writes++;}}
  static Probe inspect(Check c,String mode,boolean fast){
   if(fast)throw new AssertionError();
   c.fallbacks++;return new Probe();
  }
 }
 static class DirectStatus {
  String nativePower="Off",ambilight="On";
  boolean ambilightFallback;
  static DirectStatus whileWaiting(Check c,String id,boolean retry){
   DirectStatus tv=new DirectStatus();
   switch(c.test){
    case "stop": c.stopRequested.set(true);break;
    case "native":tv.nativePower="On";break;
    case "off":tv.ambilight="Off";break;
    case "uncertain":tv.ambilightFallback=true;break;
    case "recovery":c.recovery=true;break;
    case "selection":c.changed=true;break;
    case "standby":c.sleeping=true;break;
   }
   return tv;
  }
 }
 boolean recovery,changed,sleeping;
 int writes,fallbacks;
 String test;
 java.util.concurrent.atomic.AtomicBoolean stopRequested=new java.util.concurrent.atomic.AtomicBoolean();
 boolean resumeRequested(Object o){return true;}
 boolean interactive(){return !sleeping;}
 boolean matchingSelection(String key,String mode){return !changed;}
 String run(String name)throws Exception{
  test=name;
  String sessionKey="a",selection="a",mode="auto",stage,diagnosticId="d",stopReason="requested";
  FutureTask<JointSpace.Probe> inspection=new FutureTask<>(()->{
   if(test.equals("failure"))throw new java.io.IOException();
   return new JointSpace.Probe();
  });
  if(test.equals("early-stop"))stopRequested.set(true);else inspection.run();
""" + block + """
  return "ready";
 }
 static void verify(String name,String result,int writes,int fallbacks)throws Exception{
  Check c=new Check();
  if(!c.run(name).equals(result)||c.writes!=writes||c.fallbacks!=fallbacks)throw new AssertionError(name);
 }
 public static void main(String[] args)throws Exception{
  verify("early-stop","requested",0,0);
  verify("stop","requested",0,0);
  verify("off","ambilight_off",0,0);
  verify("native","native_sync_enabled",0,0);
  verify("uncertain","ambilight_off",0,0);
  verify("recovery","requested",0,0);
  verify("selection","selection_changed",0,0);
  verify("standby","screen_not_interactive",0,0);
  verify("failure","ready",1,1);
  verify("success","ready",1,0);
 }
}"""
        with tempfile.TemporaryDirectory() as d:
            path=Path(d)/'Check.java'
            path.write_text(java)
            subprocess.run(['java',path],timeout=10,check=True)
