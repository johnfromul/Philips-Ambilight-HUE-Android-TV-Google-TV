from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[1]


@unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'JDK required')
class AreaStatusTests(unittest.TestCase):
    def test_usage_by_id_and_verified_owner(self):
        source = """package local.tv.hue;
public class UsageCheck {
 static void expect(AreaUsage a, String id, AreaUsage.Status status){
  if(a.get(id)!=status)throw new AssertionError(id+" "+a.get(id));
 }
 public static void main(String[] args){
  AreaUsage a=new AreaUsage();
  a.put("live","active","auth_v1","AbC","abc");
  a.put("source","inactive","auth_v1","abc","abc");
  a.put("other","active","auth_v1","def","abc");
  a.put("no-id","active","auth_v1","","");
  a.put("no-owner","active","","",null);
  a.put("unverified","active","auth_v1","abc","");
  a.put("wrong-type","active","device","abc","abc");
  a.put("bad","transition","auth_v1","abc","abc");
  expect(a,"source",AreaUsage.Status.AVAILABLE);
  expect(a,"live",AreaUsage.Status.OURS);
  for(String id:new String[]{"other","no-owner","unverified","wrong-type","no-id"})
   expect(a,id,AreaUsage.Status.BUSY);
  expect(a,"bad",AreaUsage.Status.UNKNOWN);
  expect(a,"absent",AreaUsage.Status.UNKNOWN);
  a.put("live","inactive","","",null);
  expect(a,"live",AreaUsage.Status.UNKNOWN);
  AreaUsage next=new AreaUsage();
  next.put("source","active","auth_v1","def","abc");
  expect(next,"source",AreaUsage.Status.BUSY);
  expect(next,"live",AreaUsage.Status.UNKNOWN);
  expect(new AreaUsage(),"source",AreaUsage.Status.UNKNOWN);
 }
}"""
        with tempfile.TemporaryDirectory() as temp:
            harness = Path(temp) / 'UsageCheck.java'
            harness.write_text(source)
            subprocess.run(['javac', '-d', temp, ROOT / 'src/local/tv/hue/AreaUsage.java', harness], check=True)
            subprocess.run(['java', '-cp', temp, 'local.tv.hue.UsageCheck'], check=True)
