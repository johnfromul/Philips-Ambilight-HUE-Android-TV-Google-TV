"""Virtual-clock checks of the running JointSpace monitor and frame evidence."""
from pathlib import Path
import tempfile
import subprocess
import unittest

from test_air_external_guard import HARNESS, SRC


class JointSpaceStatusTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        tmp = tempfile.TemporaryDirectory()
        cls.addClassCleanup(tmp.cleanup)
        cls.work = Path(tmp.name)
        service = (SRC / "RootSyncService.java").read_text()
        block = service[service.index(" private final class TvStatusMonitor"):service.index(" private boolean activateAir(")]
        block = block.replace("android.os.SystemClock", "SystemClock").replace(
            "android.os.Build.VERSION.INCREMENTAL", "build").replace("Thread.sleep(delay);", "step(delay);")
        harness = HARNESS[:HARNESS.index(" /* monitor */")]
        harness = harness[:harness.index(" static void step()")] + """
 static long now;
 static class SystemClock {static long elapsedRealtime(){return now;}}
 static TvStatusMonitor monitor;
 static int[] durations;
 static String reason;
 static void step(long delay)throws InterruptedException{
   if(i==sequence.length())throw new InterruptedException();
   advance(delay);
   i++;
 }
 static void advance(long ms)throws InterruptedException{
   for(long end=now+ms;now<end;){
     now=Math.min(now+40,end);
     if(live)monitor.joint.delivered(now,true);
     String stop=monitor.stopReason(true);
     if(stop!=null){reason=stop;throw new InterruptedException();}
   }
 }
 static boolean live;
""" + harness[harness.index(" static class SessionInfo"):]
        harness = harness.replace(
            'PhilipsSession p){return new DirectStatus();}', '''PhilipsSession p)throws Exception{
     advance(durations[i-1]);
     if(sample()=='T')throw new java.net.SocketTimeoutException();
     return new DirectStatus();
   }''').replace('if(!m.equals("direct.external.menu_unavailable"))',
                  'if(!m.equals("direct.tv_status.native_sync.retry"))')
        code = harness + block + """
 static void run(String seq,boolean motion,String expected,int...times){
   now=0;i=0;reason=null;durations=times;sequence=seq;live=motion;
   RootSyncService r=new RootSyncService();r.usingAir=false;
   monitor=r.new TvStatusMonitor("m",new PhilipsSession(),null);
   monitor.run();Thread.interrupted();
   if(reason==null)reason=monitor.stopReason(true);
   if(!java.util.Objects.equals(reason,expected)||(expected==null&&i!=seq.length()))
     throw new AssertionError(seq+" "+reason+" at "+now+" ms, poll "+i);
 }
 static void check(JointSpaceStatus j,long now,boolean owner,String wanted){
   String actual=j.evaluate(now,owner).name();
   if(!actual.equals(wanted))throw new AssertionError(now+" "+actual+" != "+wanted);
 }
 public static void main(String[] args) {
   String timeout="tv_status_unverified";
   JointSpaceStatus j=new JointSpaceStatus(0);
   switch(args[0]){
    case "incident":
     // Anchor the old 15 s deadline at cleanup.begin, not the last HTTP
     // response. The effective retry durations include OS scheduling.
     // 22:37:49.337: final check already running, HTTP 200 after 86 ms.
     for(boolean motion:new boolean[]{false,true})
       run("TTTA",motion,null,2773,2766,2867,180);
     break;
    case "second":
     // 22:57:01.541: previous failures at -7370, -4083 and -795 ms.
     // The fourth read began 74 ms before the old cutoff. Assume a valid
     // On response at +74 ms. HTTP 200 alone does not establish On.
     for(boolean motion:new boolean[]{false,true}){
       run("TTTA",motion,null,2739,2794,2893,148);
       run("TTTM",motion,"ambilight_off",2739,2794,2893,148);
       run("TTTN",motion,"native_sync_enabled",2739,2794,2893,148);
     }
     break;
    case "extended":
     run("TTTTTTTA",true,null,2500,2500,2500,2500,2500,2500,2500,300);
     run("TTTTTTTA",false,timeout,2500,2500,2500,2500,2500,2500,2500,300);
     break;
    case "confirmed":
     for(boolean motion:new boolean[]{false,true}){
      run("TTTM",motion,"ambilight_off",2500,2500,2500,1100);
      run("TTTN",motion,"native_sync_enabled",2500,2500,2500,1100);
     }
     break;
    case "hard_limit":
     int[] reads=new int[20];java.util.Arrays.fill(reads,2500);
     run("T".repeat(20),true,timeout,reads);
     if(now<45000||now>50500)throw new AssertionError("unbounded "+now);
     break;
    case "flight":
     j.begin(14999);check(j,15000,true,"FINISH_READ");
     check(j,20498,true,"FINISH_READ");check(j,20499,true,"EXPIRED");
     j.finish();j.begin(20500);check(j,20501,true,"EXPIRED");
     j=new JointSpaceStatus(0);j.begin(44999);j.delivered(45000,true);
     check(j,45000,true,"FINISH_READ");j.delivered(50500,true);
     check(j,50500,true,"EXPIRED");break;
    case "evidence":
     check(j,14999,true,"OK");check(j,15000,true,"EXPIRED");
     j.delivered(15000,false);check(j,15000,true,"EXPIRED");
     j.delivered(15001,true);check(j,15002,true,"LIVE");
     check(j,15002,false,"EXPIRED");check(j,16002,true,"EXPIRED");
     j.delivered(20002,false);check(j,20002,true,"EXPIRED");
     j.delivered(44998,true);check(j,44999,true,"LIVE");
     check(j,45000,true,"EXPIRED");break;
    case "transition":
     j.delivered(17000,true);j.begin(21000);j.delivered(22000,false);
     check(j,22000,true,"LIVE");check(j,22010,true,"FINISH_READ");
     j.finish();j.begin(22510);check(j,22510,true,"EXPIRED");
     break;
    case "reset":
     j.begin(14998);j.verified(15203);j.finish();check(j,15204,true,"OK");
     check(j,30202,true,"OK");check(j,30203,true,"EXPIRED");
     break;
    default:throw new AssertionError();
   }
 }
}
"""
        java = cls.work / 'RootSyncService.java'
        java.write_text(code)
        subprocess.run(['javac', '-d', cls.work, SRC/'AirProfiles.java', SRC/'JointSpaceStatus.java', SRC/'DirectPause.java', java], check=True)

    def verify(self, name):
        subprocess.run(['java', '-cp', self.work, 'local.tv.hue.RootSyncService', name], check=True, timeout=12)

    def test_oled909_last_response(self):
        self.verify('incident')

    def test_oled909_second_stop_during_poll(self):
        self.verify('second')

    def test_changing_frames_extend_deadline(self):
        self.verify('extended')

    def test_confirmed_off_and_native_take_priority(self):
        self.verify('confirmed')

    def test_retries_do_not_postpone_stop_forever(self):
        self.verify('hard_limit')

    def test_inflight_read_has_one_bounded_grace(self):
        self.verify('flight')

    def test_recent_motion_delivery_and_ownership_required(self):
        self.verify('evidence')

    def test_motion_ends_during_a_pending_check(self):
        self.verify('transition')

    def test_success_resets_timer(self):
        self.verify('reset')
