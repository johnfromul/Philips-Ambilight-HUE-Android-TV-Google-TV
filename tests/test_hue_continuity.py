import subprocess
import tempfile
import unittest
from pathlib import Path


class HueContinuityTest(unittest.TestCase):
 def test_continuity_requires_evidence(self):
  with tempfile.TemporaryDirectory() as work:
   check=Path(work)/'Check.java'
   check.write_text("""package local.tv.hue;
class Check {
 static final String mac="001788123456", id="001788fffe123456", addr="192.168.0.2";
 static final long svc=(67108924L<<2)|1;
 static HueContinuity sample(int boot,long serial,long wizard,String m,String i,String h){
  return new HueContinuity(boot,serial,wizard,m,i,h);
 }
 public static void main(String[] args) {
  HueContinuity first=sample(198,svc,0,mac,id,addr);
  HueContinuity reopened=sample(198,svc,0,mac,id,addr);
  assert first.allow(reopened,true,true,2);
  assert !first.allow(reopened,false,true,2);
  assert !first.allow(reopened,true,false,2);
  assert !first.allow(reopened,true,true,0);
  assert !first.allow(reopened,true,true,-1);
  assert !first.allow(null,true,true,2);
  assert !first.same(sample(199,svc,0,mac,id,addr));
  assert !first.same(sample(198,svc+8,0,mac,id,addr));
  assert !first.same(sample(198,svc,6,mac,id,addr));
  assert !first.same(sample(198,svc,0,"001788123457",id,addr));
  assert !first.same(sample(198,svc,0,mac,"001788fffe123457",addr));
  assert !first.same(sample(198,svc,0,mac,id,"192.168.0.3"));
  assert !sample(198,svc+1,0,mac,id,addr).valid();
  assert !sample(198,0,0,mac,id,addr).valid();
  assert !sample(198,svc,5,mac,id,addr).valid();
  assert !sample(-1,svc,0,mac,id,addr).valid();
  assert !sample(198,svc,0,mac,"",addr).valid();
  assert !sample(198,svc,0,mac,id,"127.0.0.1").valid();
 }
}""")
   src=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
   files=['HueContinuity','NativeDescription','NativeGuard','PowerController']
   subprocess.run(['javac','-d',work,*[src/(n+'.java') for n in files],check],check=True)
   subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Check'],check=True)
