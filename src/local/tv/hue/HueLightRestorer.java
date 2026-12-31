package local.tv.hue;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Own-Bridge light snapshots and checked restoration. Run on a worker thread. */
final class HueLightRestorer {
 interface Api {
  JSONArray lights() throws Exception;
  default void prepare()throws Exception{}
  default JSONArray forLamp(int id)throws Exception{return lights();}
  JSONObject light(String uuid) throws Exception;
  JSONObject legacy(int id) throws Exception;
  void update(String uuid,JSONObject command) throws Exception;
  default void updateHs(int id,JSONObject command)throws Exception{throw new IOException("HS update unavailable");}
 }
 private final Api api;
 interface CaptureObserver { void captured(int id,JSONObject legacy,JSONObject resource); }
 interface Settling {boolean retry(int id,JSONObject legacy,JSONObject resource,int attempt);}
 private Settling settling;
 void onSettling(Settling listener){settling=listener;}
 private CaptureObserver observer;
 void observeCaptures(CaptureObserver observer){this.observer=observer;}
 HueLightRestorer(HueEntertainmentApi bridge){this(new Api(){
  private Map<Integer,String> resources;
  public JSONArray lights()throws Exception{return bridge.lightResources();}
  // Publish only a complete index. No network calls for individual lights hold this lock.
  private synchronized JSONArray initialize()throws Exception{
   if(resources!=null)return null;
   Map<Integer,String> ids=new java.util.HashMap<>();
   JSONArray all=lights();
   for(int i=0;i<all.length();i++){
    JSONObject light=all.optJSONObject(i);
    if(light==null)continue;
    String path=light.optString("id_v1");
    if(!path.matches("/lights/[1-9][0-9]*"))continue;
    int lamp;
    try{lamp=Integer.parseInt(path.substring(8));}catch(NumberFormatException ignored){continue;}
    ids.put(lamp,ids.containsKey(lamp)?null:light.optString("id"));
   }
   resources=java.util.Collections.unmodifiableMap(ids);
   return all;
  }
  public void prepare()throws Exception{initialize();}
  public JSONArray forLamp(int id)throws Exception{
   JSONArray first=initialize();
   if(first!=null)return first;
   // Only the IDs are cached. Every retry reads the current state from the Bridge.
   String uuid=resources.get(id);
   if(uuid==null||uuid.isEmpty())throw new MappingFailure(resources.containsKey(id));
   return new JSONArray().put(bridge.lightResource(uuid));
  }
  public JSONObject light(String id)throws Exception{return bridge.lightResource(id);}
  public JSONObject legacy(int id)throws Exception{return bridge.legacyLight(id);}
  public void updateHs(int id,JSONObject c)throws Exception{bridge.updateHs(id,c);}
  public void update(String id,JSONObject c)throws Exception{bridge.updateLight(id,c);}
 });}
 HueLightRestorer(Api api){if(api==null)throw new IllegalArgumentException("Missing API");this.api=api;}

 void prepareBatch()throws Exception{api.prepare();}
 static final class MappingFailure extends IOException {
  MappingFailure(boolean ambiguous){super(ambiguous?"Ambiguous light mapping":"Light mapping missing");}
 }
 static final class OffColourPending extends IOException{
  final int id;
  OffColourPending(int id){super("HS colour cannot be written while off");this.id=id;}
 }
 static class UnsupportedState extends IOException {
  final int id;
  UnsupportedState(int id){super("Unsupported light snapshot");this.id=id;}
 }
 static final class ActiveEffect extends UnsupportedState {
  ActiveEffect(int id){super(id);}
 }
 static final class Offline extends IOException {
  final int id;
  Offline(int id){super("Light is unreachable");this.id=id;}
 }
 String capture(int id)throws Exception {
  if(id<=0)throw new IllegalArgumentException("Invalid light ID");
  return BrightnessCheck.retry(attempt->captureOnce(id,attempt),Thread::sleep);
 }
 private String captureOnce(int id,int attempt)throws Exception{
  JSONArray resources=api.forLamp(id);JSONObject found=null;
  for(int i=0;i<resources.length();i++){
   JSONObject v=resources.optJSONObject(i);if(v==null)continue;
   if(("/lights/"+id).equals(v.optString("id_v1"))){if(found!=null)throw new MappingFailure(true);found=v;}
  }
  if(found==null)throw new MappingFailure(false);
  // A palette can change xy or brightness between the two API reads.
  // Identify it before comparing fields that are expected to be moving.
  JSONObject dynamics=found.optJSONObject("dynamics");
  String dynamic=dynamics==null?"none":dynamics.optString("status","");
  if("dynamic_palette".equals(dynamic))throw new HueV2RestorePlan.DynamicScene();
  JSONObject legacy=api.legacy(id).getJSONObject("state");
  if(!(legacy.opt("reachable") instanceof Boolean))throw new IOException("Light state unavailable");
  if(!legacy.getBoolean("reachable"))throw new Offline(id);
  if(!"none".equals(legacy.optString("effect","")))throw new ActiveEffect(id);
  boolean on=legacy.getBoolean("on");
  if(on!=found.getJSONObject("on").getBoolean("on"))throw new BrightnessCheck.Changed("Light state changed while capturing");
  String mode=legacy.optString("colormode");
  JSONObject effects=found.optJSONObject("effects");
  String effect=effects==null?"no_effect":effects.optString("status","");
  if(!"no_effect".equals(effect))throw new ActiveEffect(id);
  JSONObject xy=found.optJSONObject("color");xy=xy==null?null:xy.optJSONObject("xy");
  double x=xy==null?0:xy.getDouble("x"), y=xy==null?0:xy.getDouble("y");
  JSONObject temperature=found.optJSONObject("color_temperature");
  int mirek=temperature==null?0:temperature.optInt("mirek",0);
  if("xy".equals(mode)&&xy==null || "ct".equals(mode)&&(temperature==null||!temperature.optBoolean("mirek_valid",false)))throw new IOException("Active color state unavailable");
  double brightness=found.getJSONObject("dimming").getDouble("brightness");
  BrightnessCheck.verify(id,attempt,legacy.optInt("bri",-1),brightness);
  if("xy".equals(mode)){
   JSONArray old=legacy.getJSONArray("xy");
   if(old.length()!=2||Math.abs(old.getDouble(0)-x)>.003||Math.abs(old.getDouble(1)-y)>.003)throw new BrightnessCheck.Changed("Light color changed while capturing");
  } else if("ct".equals(mode)&&legacy.getInt("ct")!=mirek)throw new BrightnessCheck.Changed("Light temperature changed while capturing");
  Diagnostics.event("direct","direct.light.snapshot.checked","light="+id+" on="+on+" brightness="+brightness
      +" mode="+safeState(mode)+" effect="+safeState(effect)+" dynamics="+safeState(dynamic)+" gradient="+found.has("gradient"));
  HueV2RestorePlan.Snapshot checked;
  try{
   checked=new HueV2RestorePlan.Snapshot(true,on,brightness,mode,x,y,mirek,effect,dynamic,found.has("gradient"),
       component(legacy,"hue"),component(legacy,"sat"),component(legacy,"bri"));
  }catch(HueV2RestorePlan.DynamicScene dynamicScene){throw dynamicScene;}
  catch(IllegalArgumentException invalid){
   Diagnostics.event("direct","direct.snapshot.unsupported","light="+id+" mode="+safeState(mode));
   throw new UnsupportedState(id);
  }
  String uuid=uuid(found.getString("id"));
  JSONObject saved=new JSONObject().put("version","hs".equals(mode)?2:1).put("id",id).put("uuid",uuid).put("on",checked.on)
   .put("brightness",checked.brightness).put("mode",checked.mode).put("x",checked.x).put("y",checked.y).put("mirek",checked.mirek);
  // CT is authoritative. Record the Bridge's own rounded xy projection too,
  // solely to recognize the same white when Entertainment returns it in XY.
  if("ct".equals(mode)&&legacy.optJSONArray("xy")!=null)
   saved.put("ctXY",legacy.getJSONArray("xy")).put("ctBri",component(legacy,"bri"));
  if("hs".equals(mode))saved.put("hue",checked.hue).put("sat",checked.sat).put("bri",checked.bri);
  if(settling!=null&&settling.retry(id,legacy,found,attempt)){
   Diagnostics.event("direct","direct.resume.light_recheck","light="+id+" attempt="+attempt+" bri="+legacy.optInt("bri"));
   throw new BrightnessCheck.Changed("Light still settling after pause");
  }
  if(observer!=null)observer.captured(id,legacy,found);
  return saved.toString();
 }
 private static int component(JSONObject o,String key){
  Object raw=o.opt(key);
  if(!(raw instanceof Number))return -1;
  double value=((Number)raw).doubleValue();
  return value>=0&&value<=65535&&value==(int)value?(int)value:-1;
 }
 private static boolean validVersion(JSONObject saved)throws Exception{
  return saved.getInt("version")==("hs".equals(saved.getString("mode"))?2:1);
 }
 private static String safeState(String value){return value!=null&&value.matches("[A-Za-z0-9_-]{1,48}")?value:"other";}
 boolean matchesSnapshot(int id,String raw)throws Exception{
  JSONObject saved=new JSONObject(raw);
  if(!validVersion(saved)||saved.getInt("id")!=id)throw new IOException("Wrong snapshot");
  JSONObject light=api.light(uuid(saved.getString("uuid")));
  if(!("/lights/"+id).equals(light.optString("id_v1")))throw new IOException("Light changed");
  if("streaming".equals(light.optString("mode")))throw new IOException("Light still streaming");
  return matches(light,api.legacy(id).getJSONObject("state"),decode(saved));
 }
 private static HueV2RestorePlan.Snapshot decode(JSONObject saved)throws Exception{
  return new HueV2RestorePlan.Snapshot(true,saved.getBoolean("on"),saved.getDouble("brightness"),saved.getString("mode"),saved.getDouble("x"),saved.getDouble("y"),saved.getInt("mirek"),"no_effect","none",false,
       component(saved,"hue"),component(saved,"sat"),component(saved,"bri"));
 }
 void restore(int id,String raw)throws Exception {
  JSONObject saved=new JSONObject(raw);
  if(!validVersion(saved)||saved.getInt("id")!=id)throw new IOException("Snapshot does not match light");
  String uuid=uuid(saved.getString("uuid"));
  HueV2RestorePlan.Snapshot state=decode(saved);
  JSONObject before=api.light(uuid);
  if(!("/lights/"+id).equals(before.optString("id_v1")))throw new IOException("Light identity changed");
  if("hs".equals(state.mode)){
   if("streaming".equals(before.optString("mode")))throw new IOException("Light still streaming");
   JSONObject live=api.legacy(id).getJSONObject("state");
   if(!live.optBoolean("reachable",false))throw new Offline(id);
   if(matches(before,live,state))return;
   if(state.on){
    api.updateHs(id,new JSONObject(HueV2RestorePlan.hsCommand(state)));
   }else{
    // During a preview the light is already on. Set HS first, then switch
    // it off, even if the Bridge partially rejects the colour command.
    if(!Boolean.TRUE.equals(live.opt("on"))||!Boolean.TRUE.equals(before.getJSONObject("on").opt("on")))
     throw new OffColourPending(id);
    try{api.updateHs(id,new JSONObject(HueV2RestorePlan.hsCommand(state)));}
    finally{api.updateHs(id,new JSONObject().put("on",false).put("transitiontime",0));}
   }
  }else for(Map<String,Object> command:HueV2RestorePlan.commands(state))api.update(uuid,new JSONObject(command));
  long until=System.nanoTime()+6000000000L;
  while(true){
   JSONObject light=api.light(uuid),legacy=api.legacy(id).getJSONObject("state");
   if(matches(light,legacy,state))return;
   if(System.nanoTime()>=until)throw new IOException("Light restoration not verified");
   Thread.sleep(250);
  }
 }
 private static boolean matches(JSONObject v,JSONObject legacy,HueV2RestorePlan.Snapshot s)throws Exception {
  if(!legacy.optBoolean("reachable",false)||legacy.getBoolean("on")!=s.on||v.getJSONObject("on").getBoolean("on")!=s.on||!s.mode.equals(legacy.optString("colormode"))||!"none".equals(legacy.optString("effect")))return false;
  double actual=v.getJSONObject("dimming").getDouble("brightness");
  if(!Double.isFinite(actual)||actual<0||actual>100||Math.abs(actual-s.brightness)>.15)return false;
  if("hs".equals(s.mode))return component(legacy,"hue")==s.hue&&component(legacy,"sat")==s.sat&&component(legacy,"bri")==s.bri;
  if("xy".equals(s.mode)){
   JSONObject color=v.getJSONObject("color").getJSONObject("xy");
   return Math.abs(color.getDouble("x")-s.x)<.002&&Math.abs(color.getDouble("y")-s.y)<.002;
  }
  return v.getJSONObject("color_temperature").optInt("mirek",0)==s.mirek;
 }
 private static String uuid(String id){
  if(id==null||!id.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new IllegalArgumentException("Invalid light identifier");
  return id.toLowerCase(Locale.ROOT);
 }
}
