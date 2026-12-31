from pathlib import Path
import tempfile,unittest,subprocess
ROOT=Path(__file__).resolve().parents[1]
class LampObservations(unittest.TestCase):
 def test_observe_per_lamp(self):
  code=(ROOT/'src/local/tv/hue/RootSyncEngine.java').read_text()
  method=code[code.index(' private void observeBlackout('):code.index(' // Record the immediate state separately.')]
  with tempfile.TemporaryDirectory() as d:
   j=Path(d)/'Checks.java'
   j.write_text('''package org.json;
import java.util.*;
class JSONObject extends HashMap<String,Object>{
 Object opt(String k){return get(k);}
 JSONObject optJSONObject(String k){return (JSONObject)get(k);}
}
class RootSessionGate { static boolean idleSince(long e){return e==1;} }
class NativeObservation {static boolean current(long t){return t==1;}}
class RootSyncCore { static class Lamp{int id;Lamp(int n){id=n;}} }
class Diagnostics{
 static String result;
 static void event(String id,String stage,String data){result=stage+" "+data;}
}
class Checks{
 Checks api=this;
 JSONObject all=new JSONObject();
 JSONObject readAfterStop(){return all;}
 List<RootSyncCore.Lamp> lamps=new ArrayList<>();
 void add(int i,Boolean reachable,Boolean power){
  lamps.add(new RootSyncCore.Lamp(i));
  JSONObject bulb=new JSONObject(),state=new JSONObject();
  state.put("on",power); state.put("reachable",reachable);bulb.put("state",state);
  all.put(Integer.toString(i),bulb);
 }
 '''+method+'''
 public static void main(String[] args){
  Checks c=new Checks(); c.add(4,true,true);c.add(17,true,false);c.add(2,false,true);c.add(101,true,null);c.lamps.add(new RootSyncCore.Lamp(3));
  c.observeBlackout("x",10,1,1);
  assert Diagnostics.result.equals("direct.blackout.observed after_seconds=10 off=1 on=1 unknown=3 by_id=4:on,17:off,2:unknown,101:unknown,3:unknown"):Diagnostics.result;
  Diagnostics.result=null;
  c.observeBlackout("x",30,0,1);assert Diagnostics.result==null;
  c.observeBlackout("x",30,1,0);assert Diagnostics.result==null;
 }
}''')
   subprocess.run(['javac','-d',d,str(j)],check=True)
   subprocess.run(['java','-ea','-cp',d,'org.json.Checks'],check=True)
