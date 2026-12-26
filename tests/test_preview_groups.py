"""Run the preview and recovery code against a simulated multi-light Bridge."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
SDK = Path(os.getenv('ANDROID_HOME') or os.getenv('ANDROID_SDK_ROOT') or '/nonexistent')

HARNESS = r'''
package local.tv.hue;

import android.content.Context;
import android.view.View;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.*;

class Diagnostics {
 static void event(String id,String stage,String detail){}
 static void error(String id,String stage,Throwable error){}
}
class MenuStyle {static void apply(View view){}}
class InfoBadge {static void attach(View view,int size){}}
class DirectText {static String get(Context c,String key){return key;}}
class RootSyncService {static boolean sessionActive(){return false;}}
class RootSessionGate {
 static boolean busy(){return false;}
 static void claim(Object owner){}
 static void release(Object owner){}
}
class RootRecovery {static boolean pending(Context c){return false;}}
class UiStatus {
 static boolean paired(Context c){return true;}
 static String nativeActiveValue(){return "false";}
}
class JointSpace {static boolean privateOnly(Context c){return false;}}
class TvApiClient {
 TvApiClient(Context c){}
 String getPower(){return "native".equals(HueEntertainmentApi.scenario)?"On":"Off";}
}
class RootSyncPreferences {
 static Map<Integer,String> saved;
 RootSyncPreferences(Context c,String mac){}
 void save(Map<Integer,String> snapshots,String marker){saved=new HashMap<>(snapshots);}
 Map<Integer,String> load(){return saved;}
 void clear(){saved=null;}
}

class HueEntertainmentApi {
 static String scenario;
 static final AtomicInteger lists=new AtomicInteger(),writes=new AtomicInteger();
 static final Map<Integer,JSONObject> state=new ConcurrentHashMap<>();
 static final Set<Integer> white=ConcurrentHashMap.newKeySet();
 static String uuid(int i){return new UUID(0,i).toString();}
 static int lamp(String uuid){return (int)UUID.fromString(uuid).getLeastSignificantBits();}
 static void reset(String mode)throws Exception{
  scenario=mode;lists.set(0);writes.set(0);state.clear();white.clear();
  for(int id=1;id<=43;id++){
   state.put(id,new JSONObject().put("id",uuid(id)).put("id_v1","/lights/"+id)
       .put("on",new JSONObject().put("on",id%2==0))
       .put("dimming",new JSONObject().put("brightness",100))
       .put("color_temperature",new JSONObject().put("mirek",300+id).put("mirek_valid",true)));
  }
 }
 HueEntertainmentApi(Context c,String host,String key){}
 void verifyBridge(String mac)throws IOException{if(scenario.equals("bridge"))throw new IOException();}
 JSONArray areas()throws Exception{
  return new JSONArray().put(new JSONObject().put("status",scenario.equals("area")?"active":"inactive"));
 }
 JSONArray lightResources()throws Exception{
  lists.incrementAndGet();
  JSONArray all=new JSONArray();
  for(int i=1;i<=43;i++)if(i!=19||!scenario.equals("missing"))all.put(state.get(i));
  if(scenario.equals("duplicate"))all.put(state.get(19));
  return all;
 }
 JSONObject lightResource(String uuid){return state.get(lamp(uuid));}
 JSONObject legacyLight(int id)throws Exception{
  return new JSONObject().put("state",new JSONObject().put("reachable",id!=19||!scenario.equals("offline"))
      .put("effect",id==19&&scenario.equals("effect")?"colorloop":"none")
      .put("on",state.get(id).getJSONObject("on").getBoolean("on"))
      .put("bri",254).put("colormode","ct").put("ct",300+id));
 }
 void updateHs(int id,JSONObject command){throw new AssertionError();}
 void updateLight(String uuid,JSONObject command)throws Exception{
  int id=lamp(uuid);
  if(!RootSyncPreferences.saved.containsKey(id))throw new AssertionError("write before snapshot");
  writes.incrementAndGet();
  JSONObject light=state.get(id);
  if(command.has("color")){
   if(light.getJSONObject("on").getBoolean("on")||
       command.getJSONObject("dimming").getDouble("brightness")!=id+10)throw new AssertionError("pulse");
   white.add(id);
  }
  for(String key:List.of("on","dimming","color_temperature"))
   if(command.has(key))light.put(key,command.getJSONObject(key));
 }
}

class GroupPreview extends HueEntertainmentApi {
 GroupPreview(){super(null,null,null);}
 static void check(boolean ok){if(!ok)throw new AssertionError(scenario);}
 static void exercise(int count,String mode,String expected)throws Exception{
  reset(mode);
  Map<Integer,Double> levels=new LinkedHashMap<>();
  for(int id:new int[]{1,6,10,19,23,27,30,31,42,43}){
   levels.put(id,id+10.0);
   if(levels.size()==count)break;
  }
  var pulse=HueLightPreview.class.getDeclaredMethod("pulse",Context.class,String.class,
      String.class,String.class,Map.class,boolean.class);
  pulse.setAccessible(true);
  try{
   pulse.invoke(null,null,"host","key","mac",levels,count==1);
   check(expected==null&&lists.get()==1&&white.equals(levels.keySet()));
   for(int id:levels.keySet()){
    JSONObject light=state.get(id);
    check(light.getJSONObject("on").getBoolean("on")==(id%2==0));
    check(light.getJSONObject("dimming").getDouble("brightness")==100);
    check(light.getJSONObject("color_temperature").getInt("mirek")==300+id);
   }
  }catch(InvocationTargetException failure){
   if(expected==null)throw failure;
   Exception cause=(Exception)failure.getCause();
   check(expected.equals(HueLightPreview.previewMessage(cause,false))&&writes.get()==0);
   check("preview_restore_failed".equals(HueLightPreview.previewMessage(cause,true)));
  }
  check(RootSyncPreferences.saved==null);
 }
 public static void main(String[] args)throws Exception{
  for(int n:new int[]{1,5,10})exercise(n,"normal",null);
  for(String scenario:List.of("duplicate","missing"))exercise(5,scenario,"preview_mapping");
  for(String scenario:List.of("native","area","bridge","offline","effect"))
   exercise(5,scenario,"preview_"+scenario);
  var api=new GroupPreview();
  reset("offline");
  var states=new JSONObject();
  for(int id:new int[]{1,2,6,19})states.put(""+id,api.legacyLight(id));
  String report=NativeLightReport.describe(Set.of(1,2,19,99),states);
  check(report.equals("selected=4 on=1 off=1 unknown=2 ct=1 xy=0 hs=0 other=0 avg_mirek=302"));
 }
}
'''


class PreviewGroups(unittest.TestCase):
    def test_multi_light_capture_preview_and_restoration(self):
        sources = sorted((SDK / 'sources').glob('android-*/org/json/JSONObject.java'))
        platforms = sorted((SDK / 'platforms').glob('android-*/android.jar'))
        if not sources or not platforms:
            self.skipTest('Android SDK platform and Android SDK sources required')
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp)
            for source in sources[-1].parent.glob('*.java'):
                lines = [line for line in source.read_text().splitlines()
                         if not line.startswith(('import android.', 'import libcore.', 'import static android.'))
                         and not line.strip().startswith(('@UnsupportedAppUsage', '@SystemApi'))]
                (out / source.name).write_text('\n'.join(lines).replace('@NonNull ', '').replace('@Nullable ', ''))
            (out / 'GroupPreview.java').write_text(HARNESS)
            src = ROOT / 'src/local/tv/hue'
            names = ('HueLightPreview', 'PreviewBatch', 'HueLightRestorer', 'BrightnessCheck',
                     'HueV2RestorePlan', 'NativeLightReport')
            jar = str(platforms[-1])
            subprocess.run(['javac', '-cp', jar, '-d', tmp, *out.glob('*.java'),
                            *[src / (n+'.java') for n in names]], check=True, timeout=20)
            subprocess.run(['java', '-cp', os.pathsep.join((tmp, jar)), 'local.tv.hue.GroupPreview'],
                           check=True, timeout=25)
