"""Exercise the real CLIP client against an in-memory Bridge that turns area members off on Stop."""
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
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

class Diagnostics { static void event(String id, String stage, String detail) {} }
class BridgeTransport {
 static final String PARENT = "11111111-1111-1111-1111-111111111111", SUB = "22222222-2222-2222-2222-222222222222";
 static final String BASE = "/clip/v2/resource/entertainment_configuration";
 static JSONObject original, subset;
 static JSONArray lights = new JSONArray(), services = new JSONArray();
 static boolean reject;
 static int creates;
 static Map<Integer,Boolean> on = new HashMap<>();

 BridgeTransport(Context c, boolean https) {}
 HttpsURLConnection verifyMove(String oldHost,String host)throws Exception{return (HttpsURLConnection)open(host,"/auth/v1");}
 static JSONObject ref(String id,String type) throws Exception {return new JSONObject().put("rid",id).put("rtype",type);}
 static JSONObject area(String id,int... ids) throws Exception {
  JSONArray channels=new JSONArray(), locations=new JSONArray(), members=new JSONArray();
  for(int lamp:ids){
   JSONObject ref=ref("s"+lamp,"entertainment");
   channels.put(new JSONObject().put("channel_id",channels.length()).put("members",new JSONArray().put(new JSONObject().put("index",0).put("service",ref))));
   locations.put(new JSONObject().put("service",ref).put("positions",new JSONArray().put(new JSONObject().put("x",0).put("y",1).put("z",0))));
   members.put(ref("l"+lamp,"light"));
  }
  return new JSONObject().put("id",id).put("metadata",new JSONObject().put("name","Test area")).put("configuration_type","screen")
      .put("locations",new JSONObject().put("service_locations",locations)).put("channels",channels).put("light_services",members);
 }
 HttpURLConnection open(String host,String path) throws Exception {
  return new HttpsURLConnection(new URL("https://127.0.0.1")){
   final ByteArrayOutputStream body=new ByteArrayOutputStream(); JSONArray response;
   public int getResponseCode() throws IOException {
    try {
     response=new JSONArray();
     if("POST".equals(method)){
      if(!path.equals(BASE))throw new AssertionError(path);
      creates++;
      if(reject)return 403;
      JSONObject create=new JSONObject(body.toString("UTF-8"));
      JSONArray loc=create.getJSONObject("locations").getJSONArray("service_locations");
      Set<String> requested=new HashSet<>();
      for(int i=0;i<loc.length();i++)requested.add(loc.getJSONObject(i).getJSONObject("service").getString("rid"));
      check(requested.equals(new HashSet<>(Arrays.asList("s6","s20")))&&loc.length()==2);
      subset=area(SUB,20,6).put("metadata",create.getJSONObject("metadata"));
      response.put(ref(SUB,"entertainment_configuration"));return 201;
     }
     if("PUT".equals(method)){
      check(path.equals(BASE+"/"+SUB));
      String action=new JSONObject(body.toString("UTF-8")).getString("action");
      if("stop".equals(action)){
       JSONArray members=subset.getJSONArray("light_services");
       for(int i=0;i<members.length();i++)on.put(Integer.parseInt(members.getJSONObject(i).getString("rid").substring(1)),false);
      }else check("start".equals(action));
      response.put(ref(SUB,"entertainment_configuration"));
     }else if(path.equals(BASE)){response.put(original);if(subset!=null)response.put(subset);}
     else if(path.equals(BASE+"/"+PARENT))response.put(original);
     else if(path.equals(BASE+"/"+SUB))response.put(subset);
     else if(path.endsWith("/resource/light"))response=lights;
     else if(path.endsWith("/resource/entertainment"))response=services;
     else throw new AssertionError(path);
     return 200;
    } catch(Exception e){throw new IOException(e);}
   }
   public InputStream getInputStream() throws IOException{
    try{return new ByteArrayInputStream(new JSONObject().put("data",response).put("errors",new JSONArray()).toString().getBytes("UTF-8"));}
    catch(JSONException e){throw new IOException(e);}
   }
   public OutputStream getOutputStream(){return body;}
   public void connect(){} public void disconnect(){} public boolean usingProxy(){return false;}
   public String getCipherSuite(){return "";}
   public java.security.cert.Certificate[] getLocalCertificates(){return null;}
   public java.security.cert.Certificate[] getServerCertificates(){return null;}
  };
 }
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static List<RootSyncCore.Lamp> selected(int... ids){List<RootSyncCore.Lamp> result=new ArrayList<>();for(int id:ids)result.add(new RootSyncCore.Lamp(id,0,0,10));return result;}
 public static void main(String[] args) throws Exception{
  original=area(PARENT,4,5,6,20);
  String unchanged=original.toString();
  for(int id:new int[]{4,5,6,20}){
   lights.put(new JSONObject().put("id","l"+id).put("id_v1","/lights/"+id).put("owner",ref("d"+id,"device")));
   services.put(new JSONObject().put("id","s"+id).put("owner",ref("d"+id,"device")));
  }
  HueEntertainmentApi api=new HueEntertainmentApi(null,"127.0.0.1","example-key");
  check(api.sessionArea(PARENT,selected(4,5,6,20)).area.getString("id").equals(PARENT)&&creates==0);
  List<RootSyncCore.Lamp> two=selected(6,20);
  // Temporary exclusions never create an area in unattended mode.
  try{api.sessionArea(PARENT,two,false);throw new AssertionError();}catch(HueEntertainmentApi.SelectionUnavailable expected){}
  check(creates==0);
  HueEntertainmentApi.SessionArea first=api.sessionArea(PARENT,two);
  String area=first.area.getString("id");
  check(area.equals(SUB)&&creates==1&&first.mapping[0].channelId==1&&first.mapping[1].channelId==0);
  check("Ambilight+Hue TV-App".equals(first.area.getJSONObject("metadata").getString("name")));
  api.verifyMapping(area,two,first.mapping);
  api.start(area);
  on.put(4,true);on.put(5,false);  // Changes from the Hue Dimmer during the stream.
  api.stop(area);
  check(on.get(4)&&!on.get(5)&&!on.get(6)&&!on.get(20));
  subset.getJSONObject("metadata").put("name","My two lights");
  check(api.sessionArea(PARENT,selected(20,6)).area.getString("id").equals(SUB)&&creates==1);
  check(api.sessionArea(PARENT,two,false).area.getString("id").equals(SUB)&&creates==1);
  subset=null;
  original.getJSONObject("metadata").put("name","Ambilight+Hue TV-App");
  check("Ambilight+Hue TV-App 2".equals(api.sessionArea(PARENT,two).area.getJSONObject("metadata").getString("name")));
  original=new JSONObject(unchanged);
  // A concurrent edit can add a physical lamp even when the channel list looks unchanged.
  subset.getJSONArray("light_services").put(ref("l4","light"));
  try{api.verifyMapping(area,two,first.mapping);throw new AssertionError();}catch(HueEntertainmentApi.SelectionUnavailable expected){}
  reject=true;
  try{api.sessionArea(PARENT,two);throw new AssertionError();}catch(HueEntertainmentApi.SelectionUnavailable expected){}
  check(original.toString().equals(unchanged));
  // Synthetic 43-light Bridge, including three fixtures with a shared owner
  // outside the wanted area. This models a hypothesis, not Lucas's raw data.
  for(int id=101;id<=139;id++){
   String owner=id<107?"fixture"+((id-101)/2):"extra"+id;
   lights.put(new JSONObject().put("id","l"+id).put("id_v1","/lights/"+id).put("owner",ref(owner,"device")));
   services.put(new JSONObject().put("id","s"+id).put("owner",ref(owner,"device")));
  }
  check(lights.length()==43);
  for(int[] ids:new int[][]{{4},{4,5},{4,5,6}}){
   original=area(PARENT,ids);
   check(api.areaLightIds(PARENT).size()==ids.length);
   HueEntertainmentApi.SessionArea candidate=api.sessionArea(PARENT,selected(ids),false);
   api.verifyMapping(PARENT,selected(ids),candidate.mapping);
  }
  original=area(PARENT,101);
  try{api.areaLightIds(PARENT);throw new AssertionError();}catch(IOException expected){
   check(expected.getMessage().contains("Ambiguous"));
  }
  original=area(PARENT,4);
  original.getJSONArray("channels").getJSONObject(0).getJSONArray("members").getJSONObject(0).put("index",1);
  try{api.areaLightIds(PARENT);throw new AssertionError();}catch(IOException expected){}
  original=area(PARENT);
  try{api.areaLightIds(PARENT);throw new AssertionError();}catch(IOException expected){}
  int limit=2097152;
  for(int size:new int[]{262144,262145,limit}){
   check(HueEntertainmentApi.readLimited(new ByteArrayInputStream(new byte[size]),"lights",limit).length==size);
  }
  try{HueEntertainmentApi.readLimited(new ByteArrayInputStream(new byte[limit+1]),"lights",limit);throw new AssertionError();}
  catch(IOException expected){check(expected.getMessage().equals("Bridge response too large"));}
  JSONObject inventory=new JSONObject();
  for(int id:new int[]{4,5,6})inventory.put(""+id,new JSONObject().put("name","Lamp "+id)
    .put("state",new JSONObject().put("on",false).put("reachable",id==4)));
  List<RootSyncCore.Lamp> saved=selected(4,5,6);
  HueEntertainmentApi.Availability a=new HueEntertainmentApi.Availability(inventory,saved);
  check(a.online.size()==1&&a.online.get(0)==saved.get(0)&&a.offline.equals(Arrays.asList(5,6)));
  check(a.names.get(0).equals("Lamp 5 (ID 5)")&&saved.size()==3);
  inventory.getJSONObject("4").getJSONObject("state").put("reachable",false);
  check(new HueEntertainmentApi.Availability(inventory,saved).online.isEmpty());
  inventory.getJSONObject("4").getJSONObject("state").remove("reachable");
  try{new HueEntertainmentApi.Availability(inventory,saved);throw new AssertionError();}catch(IOException expected){}
  for(int id:new int[]{4,5,6})inventory.getJSONObject(""+id).getJSONObject("state").put("reachable",true);
  check(new HueEntertainmentApi.Availability(inventory,saved).online.size()==3);
  // Four of five reachable on a Bridge Pro. Keep the saved list intact for the next start.
  for(int id:new int[]{7,8})inventory.put(""+id,new JSONObject().put("name","Lamp "+id)
    .put("state",new JSONObject().put("on",false).put("reachable",id==8)));
  saved=selected(4,5,6,7,8);
  a=new HueEntertainmentApi.Availability(inventory,saved);
  check(a.online.equals(Arrays.asList(saved.get(0),saved.get(1),saved.get(2),saved.get(4))));
  check(a.offline.equals(Collections.singletonList(7))&&saved.size()==5);
  inventory.getJSONObject("7").getJSONObject("state").put("reachable",true);
  check(new HueEntertainmentApi.Availability(inventory,saved).online.equals(saved));
  previewAtZero();
 }
 static void previewAtZero()throws Exception{
  // A BSB003 reported bri=1 and 0.0% for the same off lamp in three failed previews.
  JSONObject legacy=new JSONObject().put("reachable",true).put("on",false).put("bri",1)
       .put("effect","none").put("colormode","xy").put("xy",new JSONArray().put(.32).put(.34));
  JSONObject resource=new JSONObject().put("id",PARENT).put("id_v1","/lights/26")
       .put("on",new JSONObject().put("on",false)).put("dimming",new JSONObject().put("brightness",0.0))
       .put("color",new JSONObject().put("xy",new JSONObject().put("x",.32).put("y",.34)));
  HueLightRestorer restorer=new HueLightRestorer(new HueLightRestorer.Api(){
   public JSONArray lights(){return new JSONArray().put(resource);}
   public JSONObject legacy(int id)throws Exception{check(id==26);return new JSONObject().put("state",legacy);}
   public JSONObject light(String uuid){check(uuid.equals(PARENT));return resource;}
   public void update(String uuid,JSONObject change)throws Exception{
    check(uuid.equals(PARENT)&&!change.getJSONObject("on").getBoolean("on"));
    legacy.put("on",false);
    for(String key:Arrays.asList("on","dimming","color"))if(change.has(key))resource.put(key,change.get(key));
   }
  });
  for(int i=0;i<3;i++){
   String snapshot=restorer.capture(26);
   check(new JSONObject(snapshot).getDouble("brightness")==0.0);
   legacy.put("on",true);resource.getJSONObject("on").put("on",true);
   resource.getJSONObject("dimming").put("brightness",70);
   resource.getJSONObject("color").getJSONObject("xy").put("x",.3127).put("y",.3290);
   check(!restorer.matchesSnapshot(26,snapshot));
   restorer.restore(26,snapshot);
   check(!legacy.getBoolean("on")&&resource.getJSONObject("dimming").getDouble("brightness")==0.0);
   check(restorer.matchesSnapshot(26,snapshot));
  }
 }
}
'''


class EntertainmentSubsetTests(unittest.TestCase):
    def test_area_ownership_and_stop(self):
        sources = sorted((SDK / 'sources').glob('android-*/org/json/JSONObject.java'))
        platforms = sorted((SDK / 'platforms').glob('android-*/android.jar'))
        if not sources or not platforms:
            self.skipTest('Android SDK platform and Android SDK sources required')
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp)
            # Compile the actual Android JSON implementation for the JVM. SDK annotations
            # such as libcore.util.NonNull describe the framework build only.
            json_files = []
            for source in sources[-1].parent.glob('*.java'):
                lines = [line for line in source.read_text().splitlines()
                         if not line.startswith(('import android.', 'import libcore.', 'import static android.'))
                         and not line.strip().startswith(('@UnsupportedAppUsage', '@SystemApi'))]
                copy = out / source.name
                copy.write_text('\n'.join(lines).replace('@NonNull ', '').replace('@Nullable ', ''))
                json_files.append(copy)
            harness = out / 'BridgeTransport.java'
            harness.write_text(HARNESS)
            code = ROOT / 'src/local/tv/hue'
            names = ('EntertainmentAreaSelection', 'HueEntertainmentApi', 'EntertainmentLease',
                     'EntertainmentMapping', 'RootSyncCore', 'HueStreamV2Frame',
                     'HueLightRestorer', 'HueV2RestorePlan', 'BrightnessCheck')
            jar = str(platforms[-1])
            subprocess.run(['javac', '-cp', jar, '-d', tmp, *json_files, *[code / (n+'.java') for n in names], harness], check=True)
            subprocess.run(['java', '-cp', os.pathsep.join((tmp, jar)), 'local.tv.hue.BridgeTransport'], check=True)
