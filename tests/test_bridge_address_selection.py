"""IP editing, late discovery, and explicit choices in the setup screen."""
from pathlib import Path
import subprocess
import tempfile
import unittest


class BridgeAddressTest(unittest.TestCase):
    def test_ip_selection_and_discovery(self):
        src = Path(__file__).resolve().parents[1] / "src/local/tv/hue"
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            harness = root / "AddressHarness.java"
            harness.write_text("""package local.tv.hue;
import java.util.*;
public class AddressHarness {
 public static void main(String[] args) {
  String pro="192.168.2.10", v2="192.168.2.11", manual="192.168.2.99";
  List<String> hosts=new ArrayList<>(Arrays.asList(pro,v2));
  BridgeAddressSelection s=new BridgeAddressSelection();
  assert s.onDiscovery(hosts,"").equals(pro);
  assert s.onDiscovery(hosts,manual).equals(manual);
  assert s.index(hosts,v2)==1;
  assert s.index(hosts,"  "+pro+" ")==0;
  assert s.index(hosts,"192.168.2.1")==-1;
  assert s.index(hosts,manual)==-1;
  assert s.onVerifiedMove(pro,pro,manual).equals(manual);
  assert s.onVerifiedMove(v2,pro,manual).equals(v2);
  s.edited();
  assert s.onDiscovery(hosts,"").isEmpty();
  assert s.onDiscovery(hosts,"192.168.2.1").equals("192.168.2.1");
  assert s.onVerifiedMove(pro,pro,manual).equals(pro);
  hosts.clear();
  assert s.index(hosts,v2)==-1;
  hosts.add(v2);
  assert s.onDiscovery(hosts,pro).equals(pro);
  assert s.index(hosts,pro)==-1;
  hosts.add(pro);
  assert s.index(hosts,pro)==1;
  assert s.index(hosts,v2)==0;
 }
}
""")
            subprocess.run(["javac", "-d", tmp, str(src / "BridgeAddressSelection.java"),
                            str(harness)], check=True)
            subprocess.run(["java", "-ea", "-cp", tmp, "local.tv.hue.AddressHarness"], check=True)
