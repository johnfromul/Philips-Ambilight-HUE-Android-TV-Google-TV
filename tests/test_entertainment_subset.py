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
 String observedPin(String host){return "";}
 static boolean hsError;
 static JSONObject hsBody;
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
     if(path.equals("/api/example-key/config"))return 200;
     if(path.equals("/api/example-key/lights/1/state")){
      check("PUT".equals(method));hsBody=new JSONObject(body.toString("UTF-8"));
      return 200;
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
     else if(path.equals("/auth/v1"))return reject?403:200;
     else if(path.endsWith("/resource/light"))response=lights;
     else if(path.endsWith("/resource/entertainment"))response=services;
     else throw new AssertionError(path);
     return 200;
    } catch(Exception e){throw new IOException(e);}
   }
   public InputStream getInputStream() throws IOException{
    if(path.equals("/api/example-key/config"))return new ByteArrayInputStream(
      "{'modelid':'BSB002','mac':'aa:bb:cc:12:34:56','bridgeid':'aabbccfffe123456','whitelist':{'example-key':{},'tv-paired':{}}}".getBytes("UTF-8"));
    if(path.equals("/api/example-key/lights/1/state"))return new ByteArrayInputStream(
      (hsError?"[{'success':{}},{'error':{'type':7}}]":"[{'success':{'/lights/1/state/on':false}}]").getBytes("UTF-8"));
    try{return new ByteArrayInputStream(new JSONObject().put("data",response).put("errors",new JSONArray()).toString().getBytes("UTF-8"));}
    catch(JSONException e){throw new IOException(e);}
   }
   public String getHeaderField(String name){return "hue-application-id".equals(name)?PARENT:null;}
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
  check(api.registrationStatus("aabbcc123456","aabbccfffe123456","tv-paired").equals("present"));
  check(api.registrationStatus("aabbcc123456","aabbccfffe123456","missing").equals("tv_not_listed"));
  check(api.registrationStatus("aabbcc123457","aabbccfffe123456","tv-paired").equals("bridge_mismatch"));
  check(api.hasRegistration("aabbcc123456","aabbccfffe123456","tv-paired"));
  check(!api.hasRegistration("aabbcc123456","aabbccfffe123456","missing"));
  check(!api.hasRegistration("aabbcc123457","aabbccfffe123456","tv-paired"));
  check(!api.hasRegistration("aabbcc123456","aabbccfffe123458","tv-paired"));
  JSONObject change=new JSONObject(HueV2RestorePlan.hsCommand(new HueV2RestorePlan.Snapshot(
      true,false,0,"hs",0,0,0,"no_effect","none",false,65535,254,1)));
  api.updateHs(1,change);
  check(!hsBody.has("on")&&hsBody.getInt("bri")==1&&hsBody.getInt("hue")==65535&&hsBody.getInt("sat")==254);
  hsError=true;
  try{api.updateHs(1,change);throw new AssertionError();}catch(IOException expected){check(!expected.toString().contains("example-key"));}
  HsReplay.main(args);
  JSONArray streams=new JSONArray().put(new JSONObject().put("id",SUB).put("status","active")
      .put("active_streamer",ref(PARENT,"auth_v1")))
      .put(new JSONObject().put("id",PARENT).put("status","inactive"));
  AreaUsage snapshot=api.usage(streams);
  check(snapshot.get(PARENT)==AreaUsage.Status.AVAILABLE&&snapshot.get(SUB)==AreaUsage.Status.OURS);
  reject=true;
  check(new HueEntertainmentApi(null,"127.0.0.1","example-key").usage(streams).get(SUB)==AreaUsage.Status.BUSY);
  reject=false;
  streams.getJSONObject(0).put("active_streamer",ref(SUB,"auth_v1"));
  check(api.usage(streams).get(SUB)==AreaUsage.Status.BUSY);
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
  channelChanges(api);
 }
 static void channelChanges(HueEntertainmentApi api)throws Exception{
  // Recorded five-light layout, in L3, R2, L1, R3 and B order.
  int[] ids={1,6,10,19,23}, angles={2,7,0,6,9};
  List<RootSyncCore.Lamp> lamps=new ArrayList<>();
  lights=new JSONArray();services=new JSONArray();reject=false;
  for(int i=0;i<ids.length;i++){
   int id=ids[i];
   lamps.add(new RootSyncCore.Lamp(id,angles[i],1,10));
   lights.put(new JSONObject().put("id","l"+id).put("id_v1","/lights/"+id).put("owner",ref("d"+id,"device")));
   services.put(new JSONObject().put("id","s"+id).put("owner",ref("d"+id,"device")));
  }
  original=area(PARENT,ids).put("status","active").put("active_streamer",ref(PARENT,"auth_v1"));
  EntertainmentMapping.Entry[] map=api.sessionArea(PARENT,lamps,false).mapping;
  EntertainmentAreaSelection checked=api.verifyMapping(PARENT,lamps,map);
  EntertainmentAreaSelection.ChannelWatch watch=checked.new ChannelWatch();
  // Reordered JSON is harmless when the IDs stay with their services.
  JSONArray rows=original.getJSONArray("channels"),reversed=new JSONArray();
  for(int i=4;i>=0;i--)reversed.put(rows.getJSONObject(i));
  original.put("channels",reversed);
  checked.verifyBeforeStart(original);
  for(int i=0;i<2;i++)check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  // Hypothetical L3/L1/B reassignment, with the same five area members.
  rows.getJSONObject(0).put("channel_id",2);
  rows.getJSONObject(2).put("channel_id",4);
  rows.getJSONObject(4).put("channel_id",0);
  check(checked.matches(original));
  try{api.verifyMapping(PARENT,lamps,map);throw new AssertionError();}
  catch(EntertainmentAreaSelection.ChannelsChanged expected){}
  try{checked.verifyBeforeStart(original);throw new AssertionError();}
  catch(EntertainmentAreaSelection.ChannelsChanged expected){}
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  // Neither an incomplete poll nor a duplicate ID should confirm a remap.
  original.put("channels",new JSONArray().put(rows.getJSONObject(0)));
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  original.put("channels",rows);
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  rows.getJSONObject(4).put("channel_id",2);
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  rows.getJSONObject(4).put("channel_id",0);
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  original.put("channels",area(PARENT,ids).getJSONArray("channels"));
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  original.put("channels",rows);
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OURS);
  // The unmonitored ownership path for lease cleanup must still work.
  check(api.owner(PARENT)==EntertainmentLease.Owner.OURS);
  original.put("channels",reversed);
  try{api.owner(PARENT,watch);throw new AssertionError();}
  catch(EntertainmentAreaSelection.ChannelsChanged expected){}
  original.put("active_streamer",ref(SUB,"auth_v1"));
  check(api.owner(PARENT,watch)==EntertainmentLease.Owner.OTHER);
  // Resolve the new binding from scratch and check each zone reaches its lamp.
  EntertainmentMapping.Entry[] rebound=api.sessionArea(PARENT,lamps,false).mapping;
  api.verifyMapping(PARENT,lamps,rebound).verifyBeforeStart(original);
  int[][] pixels=new int[10][3];
  for(int i=0;i<5;i++)pixels[i][0]=lamps.get(i).angle+1;
  int[] zoneByChannel={10,8,3,7,1};
  for(HueStreamV2Frame.Channel ch:EntertainmentMapping.channels(rebound,pixels))
   check(ch.red==zoneByChannel[ch.id]);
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
class HsReplay {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static final String UUID="12345678-1234-1234-1234-123456789012";
 public static void main(String[] args)throws Exception{
  JSONObject lamp=new JSONObject().put("reachable",true).put("effect","none");
  JSONObject resource=new JSONObject().put("id",UUID).put("id_v1","/lights/1");
  int[] writes={0},off={0};boolean[] fail={false};
  HueLightRestorer r=new HueLightRestorer(new HueLightRestorer.Api(){
   public JSONArray lights(){return new JSONArray().put(resource);}
   public JSONObject legacy(int id)throws Exception{check(id==1);return new JSONObject().put("state",lamp);}
   public JSONObject light(String uuid){check(UUID.equals(uuid));return resource;}
   public void update(String uuid,JSONObject change){throw new AssertionError("Unexpected XY/CT");}
   public void updateHs(int id,JSONObject c)throws Exception{
    check(id==1&&c.getInt("transitiontime")==0);
    if(c.has("on")&&!c.getBoolean("on")){
     check(c.length()==2);
     lamp.put("on",false);resource.getJSONObject("on").put("on",false);off[0]++;return;
    }
    check(c.length()==(c.has("on")?5:4));
    check(lamp.getBoolean("on")||c.optBoolean("on"));
    if(fail[0])throw new IOException("Bridge rejected colour");
    for(String key:Arrays.asList("on","hue","sat","bri"))if(c.has(key))lamp.put(key,c.get(key));
    lamp.put("colormode","hs");
    resource.getJSONObject("on").put("on",lamp.getBoolean("on"));
    resource.getJSONObject("dimming").put("brightness",c.getInt("bri")==1?0.0:c.getInt("bri")*100.0/254);
    writes[0]++;
   }
  });
  for(int n=0;n<20;n++){
   boolean on=n>=16;int hue=n==0?0:n==1?65535:925*n,sat=n==0?0:n==1?254:10*n;
   int bri=!on?1:n==19?254:100;
   lamp.put("colormode","hs").put("on",on).put("bri",bri).put("hue",hue).put("sat",sat);
   resource.put("on",new JSONObject().put("on",on)).put("dimming",
      new JSONObject().put("brightness",on?bri*100.0/254:0));
   String saved=r.capture(1);
   check(r.matchesSnapshot(1,saved)&&writes[0]==n);
   lamp.put("hue",hue^1);
   check(!r.matchesSnapshot(1,saved));
   if(!on){
    try{r.restore(1,saved);throw new AssertionError();}
    catch(HueLightRestorer.OffColourPending expected){check(expected.id==1&&writes[0]==n);}
   }
   lamp.put("on",!on).put("colormode","xy").put("bri",80);
   resource.getJSONObject("on").put("on",!on);
   resource.getJSONObject("dimming").put("brightness",31.5);
   r.restore(1,saved);
   check(r.matchesSnapshot(1,saved)&&writes[0]==n+1);
   r.restore(1,saved);
   check(writes[0]==n+1&&off[0]==Math.min(n+1,16));
   check(lamp.getInt("hue")==hue&&lamp.getInt("sat")==sat&&lamp.getInt("bri")==bri&&lamp.getBoolean("on")==on);
   for(String key:Arrays.asList("sat","hue","bri","version","id")){
    String bad=new JSONObject(saved).put(key,-1).toString();
    try{r.restore(1,bad);throw new AssertionError(key);}catch(IllegalArgumentException|IOException expected){}
   }
   resource.put("mode","streaming");
   try{r.restore(1,saved);throw new AssertionError();}catch(IOException expected){}
   resource.remove("mode");
   check(writes[0]==n+1);
  }
  for(Object bad:new Object[]{-1,65536,1.5,"50",JSONObject.NULL}){
   lamp.put("hue",bad);
   try{r.capture(1);throw new AssertionError("bad hue");}
   catch(HueLightRestorer.UnsupportedState e){check(e.id==1);}
  }
  lamp.put("hue",0).put("sat",255);
  try{r.capture(1);throw new AssertionError();}catch(HueLightRestorer.UnsupportedState e){check(e.id==1);}
  lamp.put("sat",60).put("effect","colorloop");
  try{r.capture(1);throw new AssertionError();}catch(HueLightRestorer.ActiveEffect expected){check(expected.id==1);}
  lamp.put("effect","none");
  resource.put("gradient",new JSONObject());
  try{r.capture(1);throw new AssertionError();}catch(HueLightRestorer.UnsupportedState expected){}
  check(writes[0]==20);
  resource.remove("gradient");
  lamp.put("on",false);resource.getJSONObject("on").put("on",false);
  String failed=r.capture(1);
  lamp.put("hue",1234).put("on",true);resource.getJSONObject("on").put("on",true);
  fail[0]=true;
  try{r.restore(1,failed);throw new AssertionError();}catch(IOException expected){}
  check(off[0]==17&&!lamp.getBoolean("on")&&writes[0]==20);
  System.out.println("PASS HS off at bri=1 and 0% x16, on x4, exact restoration, tampering, streaming, effects, gradient, bad data");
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
            names = ('EntertainmentAreaSelection', 'HueEntertainmentApi', 'EntertainmentLease', 'AreaUsage',
                     'EntertainmentMapping', 'RootSyncCore', 'HueStreamV2Frame',
                     'HueLightRestorer', 'HueV2RestorePlan', 'BrightnessCheck')
            jar = str(platforms[-1])
            subprocess.run(['javac', '-cp', jar, '-d', tmp, *json_files, *[code / (n+'.java') for n in names], harness], check=True)
            subprocess.run(['java', '-cp', os.pathsep.join((tmp, jar)), 'local.tv.hue.BridgeTransport'], check=True)
