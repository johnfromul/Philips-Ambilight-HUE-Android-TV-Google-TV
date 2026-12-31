from pathlib import Path
import subprocess
import tempfile
import unittest


class DevelopmentUpdates(unittest.TestCase):
    def test_release_order_and_channel_filter(self):
        source = Path(__file__).resolve().parents[1] / 'src/local/tv/hue/UpdateVersion.java'
        with tempfile.TemporaryDirectory() as work:
            harness = Path(work) / 'UpdateHarness.java'
            harness.write_text('''package local.tv.hue;
class UpdateHarness {
    private static void check(boolean expected) {
        if (!expected) throw new AssertionError();
    }
    public static void main(String[] args) {
        check(!UpdateVersion.eligible("hue-notifications-v1.0.0", false, false));
        check(!UpdateVersion.eligible("hue-notifications-v1.0.0", false, true));
        check(UpdateVersion.preview("1.15.1-test57r"));
        check(UpdateVersion.compare("v1.15.1-test57r", "1.15.1-test56") > 0);
        check(UpdateVersion.compare("v1.15.1-test58", "1.15.1-test57r") > 0);
        String build165 = "v1.15.1-test59";
        check(UpdateVersion.eligible(build165, true, true));
        check(!UpdateVersion.eligible(build165, true, false));
        check(UpdateVersion.compare(build165, "1.15.1-test58") > 0);
        check(UpdateVersion.compare(build165, "1.15.1-test59") == 0);
        check(UpdateVersion.compare(build165, "1.15.1") < 0);
        String build164 = "v1.15.1-test58";
        check(UpdateVersion.eligible(build164, true, true));
        check(!UpdateVersion.eligible(build164, true, false));
        check(!UpdateVersion.eligible(build164, false, true));
        check(UpdateVersion.preview("1.15.1-test58"));
        for (String from : new String[]{"1.15","1.15.1-test56","1.15.1-test57","1.15.1-test57r"})
            check(UpdateVersion.compare(build164, from) > 0);
        check(UpdateVersion.compare(build164, "1.15.1-test58") == 0);
        check(UpdateVersion.compare(build164, "1.15.1") < 0);
        String preview = "v1.15.1-test51";
        check(UpdateVersion.compare("v1.15.1-test55", "1.15.1-test54") > 0);
        check(UpdateVersion.eligible("v1.15.1-test55", true, true));
        check(!UpdateVersion.eligible("v1.15.1-test55", true, false));
        for (String previous : new String[]{"1.15.1-test54", "1.15.1-test55", "1.15.1-test55a", "1.15.1-test55b"})
            check(UpdateVersion.compare("v1.15.1-test56", previous) > 0);
        check(UpdateVersion.eligible("v1.15.1-test56", true, true));
        check(!UpdateVersion.eligible("v1.15.1-test56", true, false));
        check(UpdateVersion.compare("v1.15.1-test57", "1.15.1-test56") > 0);
        check(UpdateVersion.preview("1.15.1-test57a-40"));
        check(UpdateVersion.preview("1.15.1-test57a-tint"));
        check(UpdateVersion.compare("1.15.1-test57a-tint", "1.15.1-test57a-40")==0);
        check(UpdateVersion.compare("v1.15.1-test58", "1.15.1-test57a-tint")>0);
        check(UpdateVersion.compare("1.15.1-test57a-40", "1.15.1-test57a")==0);
        check(UpdateVersion.compare("v1.15.1-test58", "1.15.1-test57a-40")>0);
        check(UpdateVersion.eligible("v1.15.1-test57", true, true));
        check(!UpdateVersion.eligible("v1.15.1-test57", true, false));
        String next = "v1.15.1-test52";
        check(UpdateVersion.compare("v1.15.1-test53", "1.15.1-test52") > 0);
        check(UpdateVersion.eligible("v1.15.1-test53", true, true));
        check(!UpdateVersion.eligible("v1.15.1-test53", true, false));
        check(UpdateVersion.compare("v1.15.1-test54", "1.15.1-test53") > 0);
        check(UpdateVersion.eligible("v1.15.1-test54", true, true));
        check(!UpdateVersion.eligible("v1.15.1-test54", true, false));
        check(UpdateVersion.compare(next, "1.15.1-test51") > 0);
        check(UpdateVersion.compare(next, "1.15.1-test52") == 0);
        check(UpdateVersion.compare("v1.15.1", "1.15.1-test52") > 0);
        check(UpdateVersion.eligible(next, true, true));
        check(!UpdateVersion.eligible(next, true, false));
        check(UpdateVersion.compare(preview, "1.15.1-test51") == 0);
        check(UpdateVersion.compare(preview, "1.15-test50") > 0);
        check(UpdateVersion.compare(preview, "1.15") > 0);
        check(UpdateVersion.compare("v1.15.1", "1.15.1-test51") > 0);
        check(UpdateVersion.eligible(preview, true, true));
        check(!UpdateVersion.eligible(preview, true, false));
        check(!UpdateVersion.eligible(preview, false, false));
        check(UpdateVersion.compare("v1.15-test44", "1.15-test43") > 0);
        check(UpdateVersion.eligible("v1.15-test44",true,true));
        check(!UpdateVersion.eligible("v1.15-test44",true,false));
        check(UpdateVersion.compare("v1.15-test36", "1.15-test35") > 0);
        check(UpdateVersion.eligible("v1.15-test36", true, true));
        check(!UpdateVersion.eligible("v1.15-test36", true, false));
        check(UpdateVersion.preview("1.15-test26a"));
        check(UpdateVersion.compare("v1.15-test27", "1.15-test26a") > 0);
        check(UpdateVersion.compare("v1.15-test26a", "1.15-test26") > 0);
        check(UpdateVersion.compare("v1.15-test10", "1.15-test9") > 0);
        check(UpdateVersion.compare("v1.15", "1.15-test27") > 0);
        check(UpdateVersion.compare("v1.12", "1.15-test27") < 0);
        check(UpdateVersion.compare("v1.15-test27", "1.15-test27") == 0);
        check(UpdateVersion.eligible("v1.15-test27", true, true));
        check(!UpdateVersion.eligible("v1.15-test27", true, false));
        check(!UpdateVersion.eligible("v1.15-test27", false, false));
        check(!UpdateVersion.eligible("v1.15-legacy7", true, true));
        check(!UpdateVersion.eligible("v1.15-test27-v3-diagnostic", true, true));
        check(UpdateVersion.eligible("v1.15", false, true));
        check(UpdateVersion.eligible("v1.15", false, false));
    }
}''')
            subprocess.run(['javac', '-d', work, str(source), str(harness)], check=True)
            subprocess.run(['java', '-cp', work, 'local.tv.hue.UpdateHarness'], check=True)

    def test_calendar_day_and_update_notice(self):
        source = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'
        with tempfile.TemporaryDirectory() as work:
            harness = Path(work) / 'LaunchHarness.java'
            harness.write_text('''package local.tv.hue;
import java.time.LocalDate;
class LaunchHarness {
    public static void main(String[] args) {
        LocalDate today = LocalDate.of(2026,12,31);
        assert LaunchUpdates.due(true,false,"",today);
        assert !LaunchUpdates.due(true,false,today.toString(),today);
        assert LaunchUpdates.due(true,false,today.toString(),today.plusDays(1));
        assert !LaunchUpdates.due(false,false,"",today);
        assert !LaunchUpdates.due(true,true,"",today);
        String old = "1.15-test36", tag = "v1.15-test37";
        assert LaunchUpdates.newer(tag,old,true);
        assert !LaunchUpdates.newer(tag,old,false);
        assert LaunchUpdates.newer("v1.15",old,false);
        assert !LaunchUpdates.newer(tag,"1.15-test37",true);
        assert !LaunchUpdates.newer(tag,"1.15-test38",true);
        assert !LaunchUpdates.newer("hue-notifications-v1.0.0",old,true);
        assert LaunchUpdates.newer("v1.15-test40","1.15-test39",true);
        assert !LaunchUpdates.newer("v1.15-test40","1.15-test39",false);
        assert !LaunchUpdates.newer("v1.15-test40","1.15-test40",true);
        assert !LaunchUpdates.newer("v1.15-test39","1.15-test40",true);
        assert LaunchUpdates.shouldPrompt(tag,"");
        assert !LaunchUpdates.shouldPrompt(tag,tag);
        assert !LaunchUpdates.shouldPrompt("",tag);
        assert LaunchUpdates.shouldPrompt("v1.15-test38",tag);
    }
}''')
            subprocess.run(['javac','-d',work,str(source/'LaunchUpdates.java'),
                            str(source/'UpdateVersion.java'),str(harness)],check=True)
            subprocess.run(['java','-ea','-cp',work,'local.tv.hue.LaunchHarness'],check=True)
