"""Simulate a blocked boot and subsequent native status reads without a TV."""
import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'


class NativeBootNoticeTest(unittest.TestCase):
    def test_notice_follows_boot_bridge_and_activity(self):
        sources = {
            'android/content/Context.java': """package android.content;
public class Context {
 final SharedPreferences store=new SharedPreferences();
 public SharedPreferences getSharedPreferences(String name,int flags){return store;}
 public Object getContentResolver(){return this;}
}""",
            'android/content/SharedPreferences.java': """package android.content;
public class SharedPreferences extends java.util.HashMap<String,Object>{
 public boolean contains(String k){return containsKey(k);}
 public int getInt(String k,int d){return (Integer)getOrDefault(k,d);}
 public String getString(String k,String d){return (String)getOrDefault(k,d);}
 public SharedPreferences edit(){return this;}
 public SharedPreferences putInt(String k,int i){put(k,i);return this;}
 public SharedPreferences putString(String k,String s){put(k,s);return this;}
 public SharedPreferences remove(String k){super.remove(k);return this;}
 public void apply(){}
}""",
            'android/provider/Settings.java': """package android.provider;
public class Settings {
 public static class Global {
  public static int boot=8;
  public static int getInt(Object c,String key,int fallback){return boot;}
 }
}""",
            'Test.java': """package local.tv.hue;
class NativeWarmStart {static final String STORE="test";}
class Test extends android.content.Context {
 public static void main(String[] args) {
  Test c=new Test();
  var p=c.getSharedPreferences("test",0);
  p.putInt("service",42);
  assert !NativeBootNotice.visible(c,"On","unknown","v2");
  NativeBootNotice.record(c,"v2");
  assert NativeBootNotice.visible(c,"On","unknown","v2");
  assert !NativeBootNotice.visible(c,"unknown","unknown","");
  assert NativeBootNotice.visible(c,"On","false","v2");
  assert !NativeBootNotice.visible(c,"On","true","v2");
  assert !NativeBootNotice.visible(c,"On","unknown","v2");
  NativeBootNotice.record(c,"v2");
  assert !NativeBootNotice.visible(c,"Off","false","v2");
  assert !NativeBootNotice.visible(c,"On","false","v2");
  NativeBootNotice.record(c,"v2");
  assert !NativeBootNotice.visible(c,"On","false","pro");
  NativeBootNotice.record(c,"v2");
  android.provider.Settings.Global.boot++;
  assert !NativeBootNotice.visible(c,"On","unknown","v2");
  assert p.getInt("service",0)==42;
 }
}"""
        }
        with tempfile.TemporaryDirectory() as tmp:
            d = Path(tmp)
            for name, source in sources.items():
                target = d / name
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(source)
            subprocess.run(['javac', '-d', tmp, SRC/'NativeBootNotice.java', *d.rglob('*.java')], check=True)
            subprocess.run(['java', '-ea', '-cp', tmp, 'local.tv.hue.Test'], check=True)
