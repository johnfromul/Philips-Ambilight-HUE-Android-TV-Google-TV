"""Run production address-change logic offline with fake settings and Bridge callbacks."""
import subprocess
from pathlib import Path
import tempfile
import unittest

class AddressChange(unittest.TestCase):
 def test_dhcp(self):
  src=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
  files={
   'android/content/Context.java':'''package android.content;
public class Context {
 java.util.Map<String,SharedPreferences> data=new java.util.HashMap<>();
 public SharedPreferences getSharedPreferences(String name,int mode){return data.computeIfAbsent(name,k->new SharedPreferences());}
}''',
   'android/content/SharedPreferences.java':'''package android.content;
public class SharedPreferences extends java.util.HashMap<String,String>{
 public String getString(String k,String d){return getOrDefault(k,d);}
 public boolean contains(String k){return containsKey(k);}
 public SharedPreferences edit(){return this;}
 public SharedPreferences putString(String k,String v){put(k,v);return this;}
 public SharedPreferences remove(String k){super.remove(k);return this;}
 public boolean commit(){return true;}
}''',
   'org/json/JSONObject.java':'''package org.json;
public class JSONObject {
 java.util.Map<String,String> m=new java.util.TreeMap<>();
 public JSONObject(String data){for(String item:data.split(",")){String[] p=item.split("=");if(p.length==2)m.put(p[0],p[1]);}}
 public String optString(String k){return m.getOrDefault(k,"");}
 public JSONObject put(String k,String v){m.put(k,v);return this;}
 public String toString(){return m.toString().replaceAll("[{} ]","");}
}''',
   'TestMove.java':'''package local.tv.hue;
import android.content.*;
class Diagnostics {static void event(String... msg){}}
class RootRecovery {static boolean pending(Context c){return false;}}
class RootSyncService {static boolean sessionActive(){return false;}}
class HueEntertainmentApi {
 static int calls;
 HueEntertainmentApi(Context c,String host,String key){}
 void verifyMove(BridgeTransport x,String old)throws Exception{
  calls++; if(x.fail)throw new java.io.IOException();
 }
}
class BridgeTransport {boolean fail;String observedPin(String h){return "a".repeat(64);}}
class DirectBridgeProfiles {
 static class Profile {String host,mac="aabbccddeeff",token="dummy",client="sample",name="Test";}
 static Profile active;
 static Profile currentProfile(Context c){return active;}
 static Profile profile(String m,String h,String n,String k,String v){Profile x=new Profile();x.host=h;return x;}
 static Profile[] all(Context c){return new Profile[]{active};}
 static void save(Context c,Profile v){active=v;}
}
class TestMove {
 public static void main(String[] args)throws Exception{
  String old="192.0.2.1",host="192.0.2.2",pin="a".repeat(64),id="aabbccfffeddeeff",mac="aabbccddeeff";
  for(String mode:new String[]{"ok","mac","id","model","pin","occupied","failed","busy","cancel","same"}){
   Context c=new Context(); BridgeTransport b=new BridgeTransport(); HueEntertainmentApi.calls=0;
   DirectBridgeProfiles.active=DirectBridgeProfiles.profile(mac,old,"","","");
   SharedPreferences trust=c.getSharedPreferences("bridge_tls",0),data=c.getSharedPreferences("bridge_profiles",0);
   trust.put(old,mode.equals("pin")?"b".repeat(64):pin);
   if(mode.equals("occupied"))trust.put(host,"b".repeat(64));
   String before="host="+old+",bridge_id="+id+",token=dummy,clientkey=sample,model=BSB002,lamps=both";
   data.put(mac,before);
   b.fail=mode.equals("failed");
   boolean moved=false;
   try{
    moved=DirectAddressChange.update(c,b,mode.equals("same")?old:host,mode.equals("mac")?"bbccddeeff00":mac,
       mode.equals("id")?"ffffffffffffffff":id,mode.equals("model")?"BSB003":"BSB002",
       ()->mode.equals("busy")||mode.equals("cancel")&&HueEntertainmentApi.calls>0);
   }catch(java.io.IOException failure){assert b.fail;}
   assert moved==mode.equals("ok"):mode;
   assert HueEntertainmentApi.calls==(moved||b.fail||mode.equals("cancel")?1:0):mode;
   assert DirectBridgeProfiles.active.host.equals(moved?host:old):mode;
   if(moved){assert data.get(mac).contains("lamps=both")&&data.get(mac).contains("host="+host)&&pin.equals(trust.get(host));}
   else assert before.equals(data.get(mac))&&!pin.equals(trust.get(host)):mode;
  }
 }
}'''}
  with tempfile.TemporaryDirectory() as d:
   for name,text in files.items():
    f=Path(d)/name
    f.parent.mkdir(exist_ok=True,parents=True)
    f.write_text(text)
   subprocess.run(['javac','-d',d,*files,*[str(src/(s+'.java')) for s in ('DirectAddressChange','DirectProfileGuard','RootSessionGate')]],cwd=d,check=True)
   subprocess.run(['java','-ea','-cp',d,'local.tv.hue.TestMove'],cwd=d,check=True)
