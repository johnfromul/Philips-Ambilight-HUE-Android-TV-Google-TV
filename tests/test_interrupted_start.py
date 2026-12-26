"""Replay a timed-out start across processes using the real journal, JSON and recovery."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
SDK = Path(os.getenv('ANDROID_HOME') or os.getenv('ANDROID_SDK_ROOT') or '/nonexistent')

PREFS = r"""
package android.content;
import java.util.*;
public class SharedPreferences {
 public final Map<String,String> values=new HashMap<>();
 public boolean failRemoval;
 public boolean contains(String k){return values.containsKey(k);}
 public String getString(String k,String d){return values.getOrDefault(k,d);}
 public Editor edit(){return new Editor();}
 public class Editor {
  final Map<String,String> updates=new HashMap<>();
  public Editor putString(String k,String v){updates.put(k,v);return this;}
  public Editor remove(String k){updates.put(k,null);return this;}
  public boolean commit(){
   if(failRemoval&&updates.containsValue(null))return false;
   updates.forEach((k,v)->{if(v==null)values.remove(k);else values.put(k,v);});
   return true;
  }
 }
}
"""
CONTEXT = r"""
package android.content;
import java.util.*;
public class Context {
 public static final int MODE_PRIVATE=0;
 public final Map<String,SharedPreferences> data=new HashMap<>();
 public Context getApplicationContext(){return this;}
 public SharedPreferences getSharedPreferences(String k,int mode){
  return data.computeIfAbsent(k,x->new SharedPreferences());
 }
}
"""
HARNESS = r"""
package local.tv.hue;
import android.content.*;
import java.util.*;
import java.io.*;
import java.net.SocketTimeoutException;

class Diagnostics {static void event(String id,String key,String text){}}
class DirectBridgeProfiles {
 static class Profile {String mac,host,token;}
 static List<Profile> all(Context c){return Collections.emptyList();}
 static void migrate(Context c){}
 static SharedPreferences current(Context c){return c.getSharedPreferences("profile",0);}
}
class HueLightPreview {
 static final String MARKER="preview";
 static void restore(Context c,HueEntertainmentApi api,RootSyncPreferences s){throw new AssertionError();}
}
class HueLightRestorer{
 HueLightRestorer(HueEntertainmentApi api){}
 void restore(int id,String snapshot){Replay.writes.add(id);}
}
class DirectTvApiSource implements RootSyncCore.Source {
 static final String MARKER="tv_api_measured_v1";
 DirectTvApiSource(Context c){}
 public String capture(){throw new AssertionError();}
 public void start(List<RootSyncCore.Lamp> lamps){throw new AssertionError();}
 public int[][] read(){throw new AssertionError();}
 public void restore(String marker){Replay.released++;}
}
class AmbilightAirSource extends DirectTvApiSource {
 static final String MARKER="ambilight_air_v1";
 AmbilightAirSource(Context c){super(c);}
}
class HueEntertainmentApi implements EntertainmentLease.Bridge{
 HueEntertainmentApi(Context c,String h,String t){}
 void verifyBridge(String b)throws IOException{
  if(!Replay.bridge.equals(b)||++Replay.verifications==Replay.failCheck)throw new IOException();
 }
 public EntertainmentLease.Owner owner(String a)throws Exception{
  if(!Replay.area.equals(a))throw new AssertionError("Wrong area");
  String r=Replay.responses.remove();
  if("timeout".equals(r))throw new SocketTimeoutException();
  return EntertainmentLease.Owner.valueOf(r);
 }
 public void start(String a)throws Exception{throw new SocketTimeoutException();}
 public void stop(String a){Replay.stops++;}
}
public class Replay {
 static final String bridge="112233445566",area="aabbccdd-2222-3333-4444-123456789012";
 static final List<Integer> ids=Arrays.asList(1,2,3,4,16),writes=new ArrayList<>();
 static final Queue<String> responses=new ArrayDeque<>();
 static int stops,released,verifications,failCheck;
 static SharedPreferences prefs,leases;
 static EntertainmentJournal journal;
 static Context c;
 static void setup()throws Exception{
  stops=released=verifications=failCheck=0;responses.clear();writes.clear();c=new Context();
  DirectBridgeProfiles.current(c).edit().putString("mac",bridge).putString("host","host").putString("token","test").commit();
  c.getSharedPreferences("bridge_tls",0).edit().putString("host","a".repeat(64)).commit();
  prefs=c.getSharedPreferences("root_sync_private",0);leases=c.getSharedPreferences("root_entertainment_recovery",0);
  prefs.edit().putString("config:"+bridge,"keep").commit();
  Map<Integer,String> lights=new LinkedHashMap<>();
  for(int id:ids)lights.put(id,"xy");
  new RootSyncPreferences(c,bridge).save(lights,AmbilightAirSource.MARKER);
  journal=new EntertainmentJournal(c);
  responses.addAll(Arrays.asList("FREE","FREE"));
  EntertainmentLease lease=new EntertainmentLease(bridge,area,journal,new HueEntertainmentApi(c,"",""),
   new EntertainmentLease.Stream(){public void open(){throw new AssertionError();}public void close(){}});
  try{lease.start();throw new AssertionError();}catch(SocketTimeoutException expected){}
  assert journal.pending()&&!journal.confirmed()&&responses.isEmpty();
 }
 static void run(boolean success,String... owners)throws Exception{
  responses.addAll(Arrays.asList(owners));
  try{new RootRecovery(c).run();if(!success)throw new AssertionError("unexpected recovery");}
  catch(Exception e){if(success)throw e;}
  assert !RootSessionGate.busy()&&RootRecovery.pending(c)!=success;
  assert prefs.getString("config:"+bridge,"").equals("keep");
  assert responses.isEmpty():responses;
 }
 public static void main(String[] args)throws Exception{
  setup();
  if(args.length!=0){
   for(int i=0;i<100;i++)run(false,"FREE");
   assert writes.isEmpty()&&stops==0&&journal.pending();
   System.out.println("old build blocked 100/100");return;
  }
  prefs.failRemoval=true;
  long now=System.nanoTime();
  run(false,"FREE","FREE","FREE");
  assert System.nanoTime()-now>=10000000000L&&verifications==3&&released==1;
  assert writes.isEmpty()&&stops==0&&!journal.pending();
  prefs.failRemoval=false;run(true);assert writes.isEmpty()&&stops==0;
  setup();run(true,"FREE","FREE","FREE");
  assert verifications==3&&writes.isEmpty()&&stops==0&&released==1;
  run(true);assert writes.isEmpty();
  for(String blocked:new String[]{"UNKNOWN","OTHER","timeout"}){
   setup();run(false,blocked);assert writes.isEmpty()&&stops==0&&journal.pending();
  }
  setup();run(false,"FREE","OTHER");assert stops==0&&journal.pending()&&writes.isEmpty();
  setup();failCheck=2;run(false,"FREE");assert stops==0&&journal.pending()&&writes.isEmpty();
  setup();Thread.currentThread().interrupt();run(false,"FREE");assert journal.pending()&&writes.isEmpty();
  setup();run(true,"FREE","OURS","OURS","FREE");assert stops==1&&writes.equals(ids);
  setup();run(false,"OURS","OTHER");assert stops==0&&writes.isEmpty()&&journal.pending();
  setup();journal.confirm();run(true,"FREE");assert writes.equals(ids);
  setup();leases.values.put("lease",new org.json.JSONObject(leases.values.get("lease")).put("version",1).toString());
  run(false,"FREE");assert journal.pending()&&writes.isEmpty();
  setup();leases.values.put("lease",new org.json.JSONObject(leases.values.get("lease")).put("confirmed","false").toString());
  run(false,"FREE");assert journal.pending()&&writes.isEmpty();
  setup();leases.values.put("lease",leases.values.get("lease").replace(bridge,"ffeeddccbbaa"));
  run(false);assert journal.pending()&&writes.isEmpty();
  setup();c.getSharedPreferences("bridge_tls",0).values.clear();run(false);assert journal.pending()&&writes.isEmpty();
  setup();prefs.values.remove("recovery");run(false);assert journal.pending();
  System.out.println("interrupted-start replay passed");
 }
}
"""

def replay(root,baseline=False):
    sdk = sorted((SDK/'sources').glob('android-*/org/json/JSONObject.java'))
    if not sdk:
        raise unittest.SkipTest('Android SDK JSON sources required')
    with tempfile.TemporaryDirectory() as tmp:
        out=Path(tmp)
        for source in sdk[-1].parent.glob('*.java'):
            lines=[line for line in source.read_text().splitlines()
                   if not line.startswith(('import android.', 'import libcore.', 'import static android.'))
                   and not line.strip().startswith(('@UnsupportedAppUsage', '@SystemApi'))]
            (out/source.name).write_text('\n'.join(lines).replace('@NonNull ', '').replace('@Nullable ', ''))
        for name,code in [('Context',CONTEXT),('SharedPreferences',PREFS),('Replay',HARNESS)]:
            (out/(name+'.java')).write_text(code)
        src=root/'src/local/tv/hue'
        names=['RootRecovery','RootSessionGate','RootSyncPreferences','EntertainmentJournal','EntertainmentLease','RootSyncCore']
        subprocess.run(['javac','-d',tmp,*out.glob('*.java'),*[src/(n+'.java') for n in names]],check=True)
        subprocess.run(['java','-ea','-cp',tmp,'local.tv.hue.Replay',*(['baseline'] if baseline else [])],check=True,timeout=60)

class InterruptedStartTests(unittest.TestCase):
    def test_persistent_records_and_safety(self):
        replay(ROOT)
