"""Reproduce the two registrations on a V2 without using a TV or real identifiers."""
from pathlib import Path
import os
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
SDK = Path(os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT") or "/nonexistent")
HARNESS = r"""
package local.tv.hue;
import android.content.*;
import org.json.*;
class IdentityProbe{
 static String mac="a4c138abcdef",raw="001788abcdef",other="bbccddabcdef";
 static String id="a4c138fffeabcdef",host="192.168.10.3",pin="ab".repeat(32);
 static String user="paired-user",key="cd".repeat(16);
 static Context c=new Context();
 static SharedPreferences profiles=c.getSharedPreferences("bridge_profiles",0);
 static SharedPreferences pins=c.getSharedPreferences("bridge_tls",0);
 static void expect(boolean ok){
  NativeIdentity.refresh(c,"test",true);
  assert NativeIdentity.effective(c,raw).equals(ok?mac:raw);
  assert NativeIdentity.registered(c,mac)==ok:NativeIdentity.registration(c,mac);
 }
 static void editOnly(String reason)throws Exception{
  NativeIdentity.refresh(c,"status",true);
  assert NativeIdentity.effective(c,raw).equals(mac);
  assert !NativeIdentity.registered(c,mac);
  assert reason.equals(NativeIdentity.registration(c,mac)):NativeIdentity.registration(c,mac);
  try(NativeLink link=new NativeLink(c)){
   NativeIdentity.Result r=NativeIdentity.inspect(c,"edit",link,link.rows("HueBridgeInfo"),raw,mac,NativeIdentity.profile(c,mac));
   assert r.bridge&&!r.registered;
  }
 }
 static void bad(String why)throws Exception{
  try{NativeIdentity.profile(c,mac);throw new AssertionError();}
  catch(NativeIdentity.Unavailable e){assert e.reason.equals(why);}
 }
 public static void main(String[] args)throws Exception{
  bad("missing_profile");
  profiles.v.put(mac,"{");bad("invalid_profile");
  profiles.v.put(mac,"{}");bad("missing_host");
  JSONObject profile=new JSONObject().put("host",host).put("model","BSB002").put("bridge_id",id);
  profiles.v.put(mac,profile.toString());bad("missing_pairing");
  profile.put("token",user).put("clientkey",key);
  profiles.v.put(mac,profile.toString());pins.v.put(host,pin);
  expect(true);
  NativeLink.user="independent-tv";NativeLink.key="ef".repeat(16);
  editOnly("tv_not_listed");
  HueEntertainmentApi.list="list_unavailable";editOnly("list_unavailable");
  HueEntertainmentApi.noAccess=true;expect(false);HueEntertainmentApi.noAccess=false;
  HueEntertainmentApi.list="bridge_mismatch";expect(false);
  HueEntertainmentApi.list="present";HueEntertainmentApi.listed=true;expect(true);
  NativeLink.user=user;editOnly("key_conflict");
  NativeLink.user="independent-tv";NativeLink.key="";editOnly("tv_key_format");
  NativeLink.key="ef".repeat(16);NativeLink.user="";editOnly("tv_user_format");
  NativeLink.user="independent-tv";expect(true);
  pins.v.put(host,"99".repeat(32));
  assert NativeIdentity.effective(c,raw).equals(raw);expect(false);
  pins.v.put(host,pin);expect(true);
  profiles.v.put(other,"{}");expect(false);
  profiles.v.remove(other);expect(true);
  profiles.v.put(raw,"{}");expect(false);
  profiles.v.remove(raw);expect(true);
  NativeLink.host="192.168.10.4";expect(false);
  NativeLink.host=host;expect(true);
  HueEntertainmentApi.model="BSB003";expect(false);
  HueEntertainmentApi.model="BSB002";expect(true);
  HueEntertainmentApi.bridgeId=id+"0";expect(false);
  HueEntertainmentApi.bridgeId=id;expect(true);
  NativeLink.duplicate=true;expect(false);
  NativeLink.duplicate=false;expect(true);
  NativeLink.edge=true;expect(false);
  NativeLink.edge=false;expect(true);
  UiStatus.recorded=mac;
  try(NativeLink link=new NativeLink(c)){
   assert NativeIdentity.inspect(c,"save",link,link.rows("HueBridgeInfo"),mac,mac,profile).registered;
   HueEntertainmentApi.list="tv_not_listed";
   NativeIdentity.Result independent=NativeIdentity.inspect(c,"save",link,link.rows("HueBridgeInfo"),mac,mac,profile);
   assert independent.bridge&&!independent.registered&&!NativeIdentity.registered(c,mac);
   NativeIdentity.refresh(c,"boot",true);
   assert !NativeIdentity.registered(c,mac);
   HueEntertainmentApi.list="present";
   NativeIdentity.refresh(c,"boot",true);
   assert NativeIdentity.registered(c,mac);
   NativeLink.host="192.168.10.5";
   NativeIdentity.refresh(c,"stop",true);
   assert !NativeIdentity.registered(c,mac);
  }
  NativeIdentity.describe(c,"test",raw,mac,"BSB002",host);
  for(String value:new String[]{user,key,host,mac,id,raw,pin,NativeLink.user,NativeLink.key})
    assert !Diagnostics.log.contains(value);
 }
}
class Diagnostics{
 static String log="";
 static void event(String id,String stage,String detail){log+=detail;}
}
class UiStatus{
 static String recorded=IdentityProbe.raw;
 static String recordedMac(Context c){return recorded;}
 static String bridgeModel(Context c,String m){return "BSB002";}
 static boolean pro(String m){return "BSB003".equals(m);}
}
class DirectBridgeProfiles{static String mac(String s){return s.replace(":","");}}
class NativeLink implements AutoCloseable{
 static String user=IdentityProbe.user,key=IdentityProbe.key,host=IdentityProbe.host;
 static boolean duplicate,edge;
 int n;
 NativeLink(Context c){}
 String call(int code){
  if(code==4)return user;
  if(code==7)return key;
  if(code==10)return edge&&n++>0?"":host;
  throw new AssertionError("potential write");
 }
 JSONArray rows(String table)throws Exception{
  JSONObject o=new JSONObject().put("MacAddr",UiStatus.recorded);
  JSONArray a=new JSONArray().put(o);return duplicate?a.put(o):a;
 }
 public void close(){}
}
class HueEntertainmentApi{
 static String model="BSB002",bridgeId=IdentityProbe.id;
 static String list="present";
 static boolean noAccess;
 HueEntertainmentApi(Context c,String h,String user){assert user.equals(IdentityProbe.user);}
 String observedPin(){return IdentityProbe.pin;}
 JSONObject verifyBridge(String m)throws Exception{
  return new JSONObject().put("mac",m).put("bridgeid",bridgeId).put("modelid",model);
 }
 String registrationStatus(String mac,String id,String user)throws Exception{return list.equals("present")&&"independent-tv".equals(user)&&!listed?"tv_not_listed":list;}
 static boolean listed=false;
 JSONObject legacyLights()throws Exception{if(noAccess)throw new java.io.IOException();return new JSONObject();}
}
"""

class NativeIdentityTests(unittest.TestCase):
    def test_native_selection_with_independent_pairings(self):
        sources = sorted((SDK/"sources").glob("android-*/org/json/JSONObject.java"))
        if not sources:
            self.skipTest("Android SDK sources required")
        with tempfile.TemporaryDirectory() as tmp:
            out=Path(tmp)
            for source in sources[-1].parent.glob("*.java"):
                lines = [line for line in source.read_text().splitlines()
                         if not line.startswith(("import android.", "import libcore.", "import static android."))
                         and not line.strip().startswith(("@UnsupportedAppUsage", "@SystemApi"))]
                (out/source.name).write_text("\n".join(lines).replace("@NonNull ", "").replace("@Nullable ", ""))
            (out/"IdentityProbe.java").write_text(HARNESS)
            (out/"SystemClock.java").write_text("""package android.os;
public class SystemClock{public static long elapsedRealtime(){return 100;}}""")
            (out/"Context.java").write_text("""package android.content;
import java.util.*;
public class Context {
 Map<String,SharedPreferences> data=new HashMap<>();
 public SharedPreferences getSharedPreferences(String k,int mode){return data.computeIfAbsent(k,x->new SharedPreferences());}
}""")
            (out/"SharedPreferences.java").write_text("""package android.content;
import java.util.*;
public class SharedPreferences {
 public Map<String,String> v=new HashMap<>();
 public Map<String,String> getAll(){return v;}
 public boolean contains(String s){return v.containsKey(s);}
 public String getString(String s,String def){return v.getOrDefault(s,def);}
}""")
            code=ROOT/"src/local/tv/hue"
            names=("NativeIdentity", "NativeV2Alias", "NativeDescription", "BridgeTlsPolicy")
            subprocess.run(["javac","-d",tmp,*out.glob("*.java"),*(code/(n+".java") for n in names)],check=True)
            subprocess.run(["java","-ea","-cp",tmp,"local.tv.hue.IdentityProbe"],check=True)
