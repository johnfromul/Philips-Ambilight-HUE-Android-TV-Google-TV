"""Run the real request and selection logic against a simulated Philips receiver."""
from pathlib import Path
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src/local/tv/hue"


class NativeBridgeTests(unittest.TestCase):
    def test_sender_permission(self):
        manifest = ET.parse(ROOT / "AndroidManifest.xml")
        prefix = "{http://schemas.android.com/apk/res/android}"
        name = "local.tv.hue.permission.NATIVE_BRIDGE_SELECTION"
        for tag in ("permission", "uses-permission"):
            match = [node for node in manifest.findall(tag) if node.get(prefix+"name") == name]
            self.assertEqual(len(match), 1)
            if tag == "permission":
                self.assertEqual(match[0].get(prefix+"protectionLevel"), "signature")

    def test_pairing_and_live_confirmation(self):
        stubs = {
            "android/app/Activity.java": "package android.app; public class Activity {public static final int RESULT_OK=-1, RESULT_CANCELED=0;}",
            "android/database/Cursor.java": "package android.database; public interface Cursor extends AutoCloseable {boolean moveToFirst(); void close();}",
            "android/net/Uri.java": "package android.net; public class Uri {public static Uri withAppendedPath(Uri base,String name){return base;}}",
            "android/content/BroadcastReceiver.java": """package android.content;
public abstract class BroadcastReceiver {
 int result;
 public int getResultCode(){return result;}
 public abstract void onReceive(Context c,Intent intent);
}""",
            "android/content/Intent.java": """package android.content;
public class Intent {
 public String pkg,action;
 public java.util.Map<String,String> data=new java.util.HashMap<>();
 public Intent(String a){action=a;}
 public Intent setPackage(String p){pkg=p;return this;}
 public Intent putExtra(String k,String v){data.put(k,v);return this;}
}""",
            "android/content/Context.java": """package android.content;
public class Context {
 public String pin="ab".repeat(32);
 public int calls=0,reply=0;
 public boolean lamps=true;
 public Intent last;
 public Context getApplicationContext(){return this;}
 public Context getContentResolver(){return this;}
 public android.database.Cursor query(Object uri,String[] keys,String filter,String[] args,String order){
  assert filter.equals("ConfigureStatus=?") && args[0].equals("1");
  return new android.database.Cursor(){public boolean moveToFirst(){return lamps;}public void close(){}};
 }
 public interface Store {String getString(String key,String fallback);}
 public Store getSharedPreferences(String name,int mode){
  if(name.equals("bridge_tls"))return (k,d)->k.equals("192.168.1.9")?pin:d;
  return (k,d)->name;
 }
 public void sendOrderedBroadcast(Intent i,String perm,BroadcastReceiver r,Object scheduler,int initial,String data,Object extras){
  calls++; last=i;
  assert initial==0 && i.pkg.equals("org.droidtv.alhuewizard");
  assert i.action.equals("local.tv.hue.PREPARE_NATIVE_BRIDGE");
  assert i.data.keySet().equals(java.util.Set.of("host","mac","bridgeId","model","pin"));
  if(reply==2)return;
  if(reply==3)throw new SecurityException();
  r.result=reply;r.onReceive(this,i);
 }
}""",
            "org/json/JSONException.java": "package org.json; public class JSONException extends Exception {}",
            "org/json/JSONObject.java": """package org.json;
public class JSONObject {
 public static String saved="BSB003",seen="",seenId="";
 boolean profile;
 public JSONObject(String s)throws JSONException{profile=s.equals("bridge_profiles");}
 public String optString(String k){return optString(k,"");}
 public String optString(String k,String fallback){
  if(k.equals("model"))return profile?saved:seen;
  if(k.equals("bridge_id"))return profile?"001122fffe334455":seenId;
  if(k.equals("host"))return "192.168.1.9";
  return fallback;
 }
}""",
            "Harness.java": """package local.tv.hue;
import android.content.Context;
import org.json.JSONObject;
class NativeLink {static android.net.Uri BASE;}
class Diagnostics {
 static String result,operation;
 static void event(String id,String name,String detail){
  assert name.equals("native.bridge.selection")&&detail.matches("result=[a-z_]+");
  result=detail;operation=id;
 }
 static void error(String scope,String name,Throwable e){}
}
class JointSpace {static boolean legacy; static boolean privateOnly(Context c){return legacy;}}
class NativeIdentity {
 static boolean valid=true;
 static boolean registered(Context c,String m){return valid;}
}
class UiStatus {
 static String mac="001122334455";
 static String nativeMac(Context c){return mac;}
 static boolean pro(String m){return NativeSelectionPolicy.pro(m);}
}
class Harness {
 public static void main(String[] args){
  Context c=new Context();String mac=UiStatus.mac;
  assert NativeBridgeSelection.hasLamps(c);
  c.lamps=false;assert !NativeBridgeSelection.hasLamps(c);
  assert NativeBridgeSelection.confirmed(c,mac,"BSB002");
  NativeIdentity.valid=false;assert !NativeBridgeSelection.confirmed(c,mac,"BSB002");
  NativeIdentity.valid=true;
  assert !NativeBridgeSelection.confirmed(c,"112233445566","BSB002");
  assert !NativeBridgeSelection.confirmed(c,mac,"");
  assert !NativeBridgeSelection.confirmed(c,"","BSB003");
  assert c.calls==0;
  for(String model:new String[]{"BSB003","BSB004"}){
   JSONObject.saved=model;
   c.reply=-1;
   assert NativeBridgeSelection.confirmed(c,mac,model);
   assert c.last.data.get("model").equals(model);
   assert c.last.data.get("pin").equals(c.pin);
   c.reply=0; assert !NativeBridgeSelection.confirmed(c,mac,model);
   c.reply=3; assert !NativeBridgeSelection.confirmed(c,mac,model);
   c.reply=-1; UiStatus.mac="112233445566";
   assert !NativeBridgeSelection.confirmed(c,mac,model);
   UiStatus.mac=mac;
   int before=c.calls;
   JSONObject.seen="BSB002";assert !NativeBridgeSelection.confirmed(c,mac,model);
   JSONObject.seen="";JSONObject.seenId="112233fffe445566";
   assert !NativeBridgeSelection.confirmed(c,mac,model);
   JSONObject.seenId="";
   JointSpace.legacy=true;assert !NativeBridgeSelection.confirmed(c,mac,model);
   JointSpace.legacy=false;
   assert !NativeBridgeSelection.prepareSave(c,"192.168.1.10",mac,model);
   String pin=c.pin;c.pin="";assert !NativeBridgeSelection.confirmed(c,mac,model);c.pin=pin;
   assert c.calls==before;
  }
  c.reply=2;assert !NativeBridgeSelection.confirmed(c,mac,"BSB004");
  int[] cleared={0};
  Runnable invalidate=()->cleared[0]++;
  JSONObject.saved="BSB003";
  c.reply=0;
  assert !NativeBridgeSelection.prepareSelection(c,"192.168.1.9",mac,"BSB003",true,invalidate);
  assert cleared[0]==0;
  c.reply=-1;
  assert NativeBridgeSelection.prepareSelection(c,"192.168.1.9",mac,"BSB003",false,invalidate);
  assert cleared[0]==0;
  assert NativeBridgeSelection.prepareSelection(c,"192.168.1.9",mac,"BSB003",true,invalidate);
  assert cleared[0]==1;
  JSONObject.saved="BSB002";
  c.reply=0;
  assert !NativeBridgeSelection.prepareSelection(c,"192.168.1.9",mac,"BSB002",true,invalidate);
  assert cleared[0]==2;
  c.reply=0;assert !NativeBridgeSelection.prepareSave(c,"192.168.1.9",mac,"BSB002");
  c.reply=-1;assert NativeBridgeSelection.prepareSave(c,"192.168.1.9",mac,"BSB002");
  assert Diagnostics.result.equals("result=accepted");
  assert !NativeBridgeSelection.prepareSave(c,"192.168.1.10",mac,"BSB002");
  assert Diagnostics.result.equals("result=address_mismatch");
  JSONObject.seenId="different";
  assert !NativeBridgeSelection.prepareSave(c,"192.168.1.9",mac,"BSB002");
  assert Diagnostics.result.equals("result=observed_id_mismatch");
  JSONObject.seenId="";
  int calls=c.calls;
  c.pin="";
  assert !NativeBridgeSelection.prepareSave(c,"192.168.1.9",mac,"BSB002");
  assert Diagnostics.result.equals("result=invalid_certificate_pin")&&c.calls==calls;
  c.pin="ab".repeat(32);
  for(int result:new int[]{0,2,3}){
   c.reply=result;
   assert !NativeBridgeSelection.prepareSelection(c,"192.168.1.9",mac,"BSB002",true,invalidate,"save1");
   assert Diagnostics.operation.equals("save1");
   assert Diagnostics.result.equals("result="+(result==0?"no_confirmation":result==2?"timeout":"permission_denied"));
  }
  assert NativeSelectionPolicy.emptySwitch(true,false,true,"BSB002");
  assert !NativeSelectionPolicy.emptySwitch(true,false,true,"BSB003");
  assert !NativeSelectionPolicy.emptySwitch(false,false,true,"BSB002");
  assert !NativeSelectionPolicy.emptySwitch(true,false,false,"BSB002");
  assert !NativeSelectionPolicy.emptySwitch(true,true,true,"BSB002");
 }
}"""
        }
        with tempfile.TemporaryDirectory() as work:
            folder = Path(work)
            for filename, code in stubs.items():
                target = folder / filename
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(code)
            subprocess.run(["javac", "-d", work, SRC / "NativeSelectionPolicy.java",
                            SRC / "NativeBridgeSelection.java", *folder.rglob("*.java")], check=True)
            subprocess.run(["java", "-ea", "-cp", work, "local.tv.hue.Harness"], check=True)
