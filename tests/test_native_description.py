import subprocess
import tempfile
import unittest
from pathlib import Path


class NativeDescriptionTest(unittest.TestCase):
 def test_philips_inputs(self):
  with tempfile.TemporaryDirectory() as work:
   check=Path(work)/'Check.java'
   check.write_text("""package local.tv.hue;
class Check {
 public static void main(String[] args) {
  String ok="<root><friendlyName>V2</friendlyName></root>";
  assert !NativeDescription.unsafe(200,ok);
  assert NativeDescription.unsafe(200,"<root/>");
  assert NativeDescription.unsafe(200,"<friendlyName>unfinished");
  assert NativeDescription.unsafe(301,"<html>Moved</html>");
  assert NativeDescription.unsafe(307,ok);
  assert !NativeDescription.unsafe(404,"");
  assert !NativeDescription.unsafe(503,"");
  for(String host:new String[]{"192.168.0.10","10.4.0.5","172.31.0.1"})
    assert NativeDescription.local(host);
  for(String host:new String[]{"127.0.0.1","172.32.0.5","224.0.0.1","192.168.1.1:8080",
      "192.168.1.1/example","192.168.1.999","localhost","0.0.0.0","10.0.0.255","169.254.1.2"})
    assert !NativeDescription.local(host);
 }
}""")
   src=Path(__file__).resolve().parents[1]/'src/local/tv/hue/NativeDescription.java'
   subprocess.run(['javac','-d',work,src,check],check=True)
   subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Check'],check=True)
