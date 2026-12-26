"""A Philips-generated V2 address must never authorise a Bridge change."""
from pathlib import Path
import subprocess
import tempfile
import unittest

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class NativeV2AliasTests(unittest.TestCase):
    def test_requires_matching_live_pairing(self):
        with tempfile.TemporaryDirectory() as out:
            p = Path(out) / "Probe.java"
            p.write_text("""
package local.tv.hue;
class Probe {
 static String tv="001788abcdef", mac="a4c138abcdef", id="a4c138fffeabcdef";
 static String host="192.168.10.2", pin="12".repeat(32), user="paired-user", key="ab".repeat(16);
 static boolean check(String[] x, boolean competitor,int count) {
  return NativeV2Alias.verified(x[0],x[1],x[2],x[3],x[4],x[5],x[6],x[7],x[8],x[9],x[10],x[11],
                               competitor,count);
 }
 static class Status implements NativeV2Alias.Status {
  int reads,waits;
  String current="unknown",later="unknown";
  boolean off=true,stable=true;
  public boolean offAndFree(){return ++reads==1?off:stable;}
  public String active(){return waits==0?current:later;}
  public void pause(){waits++;}
 }
 public static void main(String[] args)throws Exception {
  Status s=new Status();
  assert NativeV2Alias.idle(s)&&s.reads==2&&s.waits==1;
  s=new Status();s.off=false;
  assert !NativeV2Alias.idle(s);
  s=new Status();s.stable=false;
  assert !NativeV2Alias.idle(s);
  s=new Status();s.current="true";
  assert !NativeV2Alias.idle(s);
  s=new Status();s.later="true";
  assert !NativeV2Alias.idle(s);
  s=new Status();s.current="false";
  assert NativeV2Alias.idle(s)&&s.reads==1&&s.waits==0;
  String[] good={tv,mac,id,"BSB002",host,host,pin,pin,user,user,key,key};
  assert check(good,false,1);
  String other="ba".repeat(16);
  assert NativeV2Alias.pairing(user,user,key,key,false);
  assert NativeV2Alias.pairing(user,"tv-paired",key,other,true);
  assert !NativeV2Alias.pairing(user,"tv-paired",key,other,false);
  assert !NativeV2Alias.pairing(user,user,key,other,true);
  assert !NativeV2Alias.pairing(user,"tv-paired",key,key,true);
  assert !NativeV2Alias.pairing(user,null,key,other,true);
  assert !NativeV2Alias.pairing(user,"tv-paired",key,null,true);
  assert !check(good,true,1);
  assert !check(good,false,0);
  assert !check(good,false,2);
  assert !NativeV2Alias.candidate(mac,mac,id,"BSB002");
  assert !NativeV2Alias.candidate(tv,mac,id,"BSB003");
  assert !NativeV2Alias.candidate(tv,mac,id,"BSB004");
  assert !NativeV2Alias.candidate("001788abcdef","a4c138000000","a4c138fffe000000","BSB002");
  assert !NativeV2Alias.candidate("001799abcdef",mac,id,"BSB002");
  assert !NativeV2Alias.candidate(tv,mac,"a4c1380000abcdef","BSB002");
  for(int i=0;i<good.length;i++){
   for(String invalid:new String[]{"", "0", "0"+good[i].substring(1),"1"+good[i].substring(1)}){
    if(invalid.equals(good[i]))continue;
    String[] changed=good.clone();
    changed[i]=invalid;
    assert !check(changed,false,1):i;
   }
  }
  for(int i:new int[]{4,6,8,10}){
   String[] changed=good.clone();
   changed[i]=changed[i+1]=i==4?"203.0.113.1":"";
   assert !check(changed,false,1);
  }
 }
}
""")
            subprocess.run(["javac", "-d", out, SRC / "NativeV2Alias.java",
                            SRC / "NativeDescription.java", p], check=True)
            subprocess.run(["java", "-ea", "-cp", out, "local.tv.hue.Probe"], check=True)

    def test_lamp_edit_and_recovery_never_write_pairing(self):
        src = (SRC / "LightsActivity.java").read_text()
        self.assertIn('verificationBlocked||!aliasPinAtLoad.isEmpty()?Strings.get(this,"save")', src)
        self.assertIn('if(!UiStatus.paired(this)){\n   if(!aliasPinAtLoad.isEmpty()){', src)
        edit = src[src.index("private void saveAliasLamps"):src.index("private void returnToNativeMenu")]
        self.assertIn('snapshot("Off").put("lamp_edit",true)', edit)
        self.assertLess(edit.index('link.verifySameLink('), edit.index('link.clear('))
        self.assertLess(edit.index('link.clear('), edit.rindex('link.verifySameLink('))
        self.assertIn("restoreSnapshot(link,api,snapshot)", edit)
        link = (SRC / "NativeLink.java").read_text()
        rollback = link[link.index("void restoreLampEdit"):link.index("private static boolean sameRows")]
        self.assertLess(rollback.index("verifySameLink("), rollback.index('clear("HueLampsInfo")'))
        for forbidden in ('"HueBridgeInfo"', '"HueGroupInfo"', 'credentials(', '.setPower(', 'call(5,', 'call(8,', 'call(11,'):
            self.assertNotIn(forbidden, edit + rollback)
        self.assertIn('if(snapshot.optBoolean("lamp_edit"))', src)
        self.assertIn('link.restoreLampEdit(snapshot);', src)

    def test_retry_uses_warm_permit_before_both_switch_writes(self):
        main = (SRC / "MainActivity.java").read_text()
        self.assertIn('NativeV2Target.restart(this,restartMac,id,token,permit)', main)
        self.assertIn('&&(permit=NativeWarmStart.verify(this,id,mac))==null', main)
        retry = (SRC / "NativeV2Target.java").read_text()
        guarded = retry[retry.index("if(permit!=null)"):retry.index("}else tv.setPower(on")]
        self.assertIn("if(on)permit.setPower(tv,token)", guarded)
        self.assertLess(guarded.index("permit.recheck()"), guarded.index("tv.setPower(false"))

    def test_rollback_checks_live_identity_before_mutating(self):
        # Exercise the actual rollback methods with a small in-memory provider.
        src = (SRC / "NativeLink.java").read_text()
        methods = src[src.index("void verifySameLink("):src.index("public void close()")]
        with tempfile.TemporaryDirectory() as out:
            p = Path(out) / "Probe.java"
            p.write_text("""
package local.tv.hue;
import java.util.*;
import java.io.IOException;
class JSONException extends Exception {}
class NativeGuard { static final int FREE=2; }
class JSONArray extends ArrayList<JSONObject> {
 int length(){return size();}
 JSONObject getJSONObject(int n){return get(n);}
 JSONArray(String... names){for(String name:names)add(new JSONObject(name));}
}
class JSONObject extends HashMap<String,Object>{
 JSONObject(String label){put("name",label);}
 boolean isNull(String n){return get(n)==null;}
 String getString(String n){return (String)get(n);}
 JSONArray getJSONArray(String n){return (JSONArray)get(n);}
}
class Probe {
 int lease=2,writes;
 boolean switchAfterClear;
 Map<String,JSONArray> data=new HashMap<>();
 Map<Integer,String> fields=new HashMap<>();
 JSONObject snap=new JSONObject("backup");
 Probe(){
  data.put("HueBridgeInfo",new JSONArray("original"));
  data.put("HueGroupInfo",new JSONArray("group"));
  data.put("HueLampsInfo",new JSONArray("pending"));
  snap.put("bridge",new JSONArray("original"));
  snap.put("groups",new JSONArray("group"));
  snap.put("lamps",new JSONArray("one","two"));
  fields.put(10,"address");fields.put(4,"user");fields.put(7,"key");
  snap.put("ip","address");snap.put("user","user");snap.put("key","key");
 }
 int bridgeStatus(){return lease;}
 String call(int n){return fields.get(n);}
 JSONArray rows(String table){return data.get(table);}
 void clear(String table){
  assert table.equals("HueLampsInfo");
  writes++;data.get(table).clear();
  if(switchAfterClear)fields.put(4,"new");
 }
 void insert(String table,JSONObject row){
  assert table.equals("HueLampsInfo");
  writes++;data.get(table).add(row);
 }
""" + methods + """
 void denied(int expected)throws Exception{
  try{restoreLampEdit(snap);throw new AssertionError();}
  catch(IOException expectedFailure){assert writes==expected;}
 }
 public static void main(String[] args)throws Exception{
  Probe p=new Probe();
  p.restoreLampEdit(p.snap);
  assert p.writes==3&&p.rows("HueLampsInfo").equals(p.snap.get("lamps"));
  p.restoreLampEdit(p.snap);
  assert p.writes==3;
  p=new Probe();p.snap.remove("key");p.fields.remove(7);
  p.restoreLampEdit(p.snap);assert p.writes==3;
  p=new Probe();p.snap.remove("key");p.denied(0);
  for(int field:new int[]{4,7,10}){p=new Probe();p.fields.put(field,"new");p.denied(0);}
  for(String table:new String[]{"HueBridgeInfo","HueGroupInfo"}){
   p=new Probe();p.data.put(table,new JSONArray("changed"));p.denied(0);
  }
  p=new Probe();p.lease=0;p.denied(0);
  p=new Probe();p.switchAfterClear=true;p.denied(1);
 }
}
""")
            subprocess.run(["javac", "-d", out, p], check=True)
            subprocess.run(["java", "-ea", "-cp", out, "local.tv.hue.Probe"], check=True)
