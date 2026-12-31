package local.tv.hue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** Narrow correction of Bridge CT-to-XY rounding after releasing the stream.
 * The stored power must still match in both APIs, even for an off light.
 * Only a confirmed short-pause XY drift may also restore brightness. Never write power. */
final class HueWhiteRestore {
 private HueWhiteRestore(){}
 interface Delay {void waitMs(long ms)throws InterruptedException;}
 private static final double XY_TOLERANCE=0.0005;
 private static final long BUDGET_NS=11500000000L;
 static final class White {
  final int id,ct,bri;
  final boolean on;
  final String uuid;
  final double x,y,brightness;
  White(int id,JSONObject saved)throws Exception{
   this.id=id;on=saved.getBoolean("on");uuid=saved.getString("uuid");ct=saved.getInt("mirek");
   bri=saved.getInt("ctBri");brightness=saved.getDouble("brightness");
   JSONArray xy=saved.getJSONArray("ctXY");
   x=xy.getDouble(0);y=xy.getDouble(1);
   if(saved.getInt("version")!=1||saved.getInt("id")!=id||ct<1||ct>1000||bri<1||bri>254
     ||!Double.isFinite(brightness)||brightness<0||brightness>100||xy.length()!=2
     ||!(x>0&&y>0&&x+y<=1.000001)
     ||!uuid.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
    throw new IllegalArgumentException("Invalid white reference");
  }
  boolean close(double a,double b){
   return Math.abs(a-x)<=XY_TOLERANCE&&Math.abs(b-y)<=XY_TOLERANCE;
  }
  JSONObject state(JSONObject all){
   JSONObject lamp=all.optJSONObject(Integer.toString(id));
   return lamp==null?null:lamp.optJSONObject("state");
  }
  boolean sameLight(JSONObject v){
   return v!=null&&Boolean.TRUE.equals(v.opt("reachable"))&&Boolean.valueOf(on).equals(v.opt("on"))
       &&"homeautomation".equals(v.optString("mode"))&&"none".equals(v.optString("effect"))
       &&v.optDouble("bri",-1)==bri;
  }
  boolean transitioning(JSONObject v){
   return v!=null&&Boolean.TRUE.equals(v.opt("reachable"))&&Boolean.valueOf(on).equals(v.opt("on"))
       &&"homeautomation".equals(v.optString("mode"))&&"none".equals(v.optString("effect"))
       &&"xy".equals(v.optString("colormode"))&&!equivalent(v);
  }
  boolean equivalent(JSONObject v){
   return sameXY(v)&&Math.abs(v.optDouble("ct",-10)-ct)<=1;
  }
  // With XY active the Bridge may retain the previous colour's inferred CT.
  // Never use that estimate to identify an observed, non-white XY colour.
  boolean sameXY(JSONObject v){
   if(!sameLight(v)||!"xy".equals(v.optString("colormode")))return false;
   JSONArray xy=v.optJSONArray("xy");
   return xy!=null&&xy.length()==2&&close(xy.optDouble(0),xy.optDouble(1));
  }
  boolean stable(JSONObject a,JSONObject b){
   return stableXY(a,b)&&equivalent(a)&&equivalent(b)&&a.optDouble("ct")==b.optDouble("ct");
  }
  boolean stableXY(JSONObject a,JSONObject b){
   if(!sameXY(a)||!sameXY(b))return false;
   JSONArray u=a.optJSONArray("xy"),v=b.optJSONArray("xy");
   return u.optDouble(0)==v.optDouble(0)&&u.optDouble(1)==v.optDouble(1);
  }
  // Both BSB002 and BSB003 can report a valid inferred mirek even in
  // legacy XY mode. Accept only the same temperature as the stable XY reads.
  boolean consistentWhite(JSONObject temp,JSONObject last){
   Object valid=temp.opt("mirek_valid");
   if(Boolean.FALSE.equals(valid))return true;
   return Boolean.TRUE.equals(valid)&&temp.opt("mirek") instanceof Number
       &&temp.optDouble("mirek")==last.optDouble("ct");
  }
  boolean delayedRounding(JSONObject light,JSONObject last){
   JSONObject temp=light.optJSONObject("color_temperature");
   return temp!=null&&Boolean.TRUE.equals(temp.opt("mirek_valid"))
       &&last.optDouble("ct")==ct&&Math.abs(temp.optDouble("mirek")-ct)==1;
  }
  boolean current(JSONObject light,JSONObject last){
   JSONObject temp=light.optJSONObject("color_temperature");
   return temp!=null&&consistentWhite(temp,last)&&currentXY(light);
  }
  boolean currentXY(JSONObject light){
   if(!uuid.equalsIgnoreCase(light.optString("id"))||!("/lights/"+id).equals(light.optString("id_v1"))
      ||!"normal".equals(light.optString("mode"))||light.has("gradient"))return false;
   JSONObject power=light.optJSONObject("on"),dim=light.optJSONObject("dimming");
   JSONObject effects=light.optJSONObject("effects"),dynamics=light.optJSONObject("dynamics");
   JSONObject color=light.optJSONObject("color"),xy=color==null?null:color.optJSONObject("xy");
   return power!=null&&Boolean.valueOf(on).equals(power.opt("on"))&&dim!=null
       &&Math.abs(dim.optDouble("brightness")-brightness)<=.15
       &&(!light.has("effects")||effects!=null&&"no_effect".equals(effects.optString("status")))
       &&dynamics!=null&&"none".equals(dynamics.optString("status"))
       &&xy!=null&&close(xy.optDouble("x"),xy.optDouble("y"));
  }
 }
 // One Direct Sync request can span several Entertainment leases. Keep the
 // original white only as a hint for the final Stop, never in the journal.
 static final class Pause {
  private final Map<Integer,String> saved=new LinkedHashMap<>();
  private String bridge,area;
  private long guard,epoch,released;
  private long recheckUntil;
  private boolean sameWhiteOnly;
  // A JointSpace disconnect is not a user Ambilight pause. Accept only
  // equivalent white on reconnect, never restore an unrelated XY edit.
  void reconnect(String bridge,String area,long guard,Map<Integer,String> snapshots){
   remember(bridge,area,guard,snapshots);
   sameWhiteOnly=true;
  }
  private static final long EARLY_NS=15000000000L;
  void clear(){saved.clear();bridge=area=null;recheckUntil=0;sameWhiteOnly=false;}
  void arm(long generation){epoch=generation;}
  long epoch(){return epoch;}
  long guard(){return guard;}
  String area(){return area;}
  String bridge(){return bridge;}
  Map<Integer,String> remaining(){return new LinkedHashMap<>(saved);}
  // An early read after release can be a transient Entertainment value,
  // even when both APIs agree. Retry reads only. A persistent change wins.
  boolean recheck(String bridge,String area,long guard,int id,JSONObject legacy,JSONObject resource,int attempt){
   if(sameWhiteOnly||attempt>2||!saved.containsKey(id)||this.guard!=guard||!this.bridge.equals(bridge)
      ||!this.area.equals(area)||!"xy".equals(legacy.optString("colormode")))return false;
   long now=System.nanoTime();
   if(now-released>EARLY_NS)return false;
   try{
    White w=new White(id,new JSONObject(saved.get(id)));
    if(!w.uuid.equalsIgnoreCase(resource.optString("id"))||!Boolean.TRUE.equals(legacy.opt("reachable"))
       ||!"homeautomation".equals(legacy.optString("mode"))||!"none".equals(legacy.optString("effect")))return false;
    if(w.equivalent(legacy)&&w.current(resource,legacy))return false;
    if(recheckUntil==0)recheckUntil=now+1800000000L;
    return now<recheckUntil;
   }catch(Exception invalid){return false;}
  }
  void remember(String bridge,String area,long guard,Map<Integer,String> snapshots){
   clear();
   this.bridge=bridge;this.area=area;this.guard=guard;released=System.nanoTime();
   for(Map.Entry<Integer,String> entry:snapshots.entrySet()){
    try{
     JSONObject s=new JSONObject(entry.getValue());
     if(eligible(s)&&Boolean.TRUE.equals(s.opt("on")))saved.put(entry.getKey(),entry.getValue());
    }catch(Exception invalid){ /* No usable white reference. */ }
   }
  }
  // Private to this worker. Nothing here changes the durable recovery journal.
  // An off lamp, a CT/HS edit or a different device always breaks inheritance.
  boolean early(){return !sameWhiteOnly&&System.nanoTime()-released<=EARLY_NS;}
  String drift(String bridge,String area,long guard,int id,JSONObject legacy,JSONObject resource,
               Map<Integer,White> observed){
   observed.remove(id);
   String raw=saved.get(id);
   if(raw==null||this.guard!=guard||!this.bridge.equals(bridge)||!this.area.equals(area)||!early())return null;
   try{
    White w=new White(id,new JSONObject(raw));
    if(!w.on||!w.transitioning(legacy))return null;
    JSONArray xy=legacy.getJSONArray("xy");
    if(w.close(xy.getDouble(0),xy.getDouble(1)))return null; // brightness-only edit
    JSONObject sample=new JSONObject(raw).put("ctXY",xy).put("ctBri",legacy.getInt("bri"))
        .put("brightness",resource.getJSONObject("dimming").getDouble("brightness"));
    White was=new White(id,sample);
    if(!was.sameXY(legacy)||!was.currentXY(resource)
        ||Math.abs(was.bri*100.0/254-was.brightness)>.8)return null;
    observed.put(id,was);
    return raw;
   }catch(Exception invalid){return null;}
  }
  void observeStop(HueEntertainmentApi api,Map<Integer,White> observed)throws Exception{
   if(!early()||saved.isEmpty())return;
   JSONObject all=api.readAfterStop();
   for(Map.Entry<Integer,String> e:saved.entrySet()){
    White w=new White(e.getKey(),new JSONObject(e.getValue()));
    JSONObject v=w.state(all);
    if(w.transitioning(v))drift(bridge,area,guard,w.id,v,api.lightResource(w.uuid),observed);
   }
  }
  String match(String bridge,String area,long guard,int id,JSONObject legacy,JSONObject resource){
   String raw=saved.get(id);
   if(raw==null||this.guard!=guard||!this.bridge.equals(bridge)||!this.area.equals(area))return null;
   try{
    White w=new White(id,new JSONObject(raw));
    // Capture already checked reachability and agreement of the two APIs.
    // Accept only the same white, including the Bridge's one-mirek rounding.
    if(w.equivalent(legacy)&&w.current(resource,legacy))return raw;
   }catch(Exception invalid){ /* Treat ambiguous data as a new user choice. */ }
   return null;
  }
 }
 private static boolean eligible(JSONObject s){
  return "ct".equals(s.optString("mode"))&&s.opt("on") instanceof Boolean
      &&s.has("ctXY")&&s.optInt("ctBri",-1)>0;
 }
 static boolean nativeIdle(String active,BooleanSupplier switchOff){
  return "false".equals(active)||("unknown".equals(active)&&switchOff.getAsBoolean());
 }
 static boolean hasWhite(Map<Integer,String> snapshots)throws Exception{
  for(String raw:snapshots.values())if(eligible(new JSONObject(raw)))return true;
  return false;
 }
 static void check(String op,HueEntertainmentApi api,String bridge,String area,Map<Integer,String> snapshots,
                   BooleanSupplier allowed,Delay delay)throws Exception{
  check(op,api,bridge,area,snapshots,allowed,delay,java.util.Collections.emptyMap());
 }
 static void check(String op,HueEntertainmentApi api,String bridge,String area,Map<Integer,String> snapshots,
                   BooleanSupplier allowed,Delay delay,Map<Integer,White> observed)throws Exception{
  Map<Integer,White> candidates=new LinkedHashMap<>();
  for(Map.Entry<Integer,String> e:snapshots.entrySet()){
   JSONObject s=new JSONObject(e.getValue());
   if(eligible(s))
    candidates.put(e.getKey(),new White(e.getKey(),s));
  }
  if(candidates.isEmpty()||!allowed.getAsBoolean())return;
  long began=System.nanoTime();
  // The immediate read can still report CT even when the Bridge will switch to XY.
  // The Pro can keep the original coordinates and later round them at 4–5 s.
  delay.waitMs(4700);
  JSONObject first=api.readAfterStop();
  delay.waitMs(650);
  JSONObject second=api.readAfterStop();
  // A lamp can still show the last stream colour at 9 s. Wait once
  // before making any writes, then require two fresh matching samples.
  long budget=BUDGET_NS;
  for(White w:candidates.values()){
   JSONObject a=w.state(first),b=w.state(second);
   // A one-mirek rounding can also land between the two reads.
   boolean rounded=w.equivalent(a)&&w.equivalent(b)&&a.optInt("ct")!=b.optInt("ct");
   if(!rounded&&!(w.transitioning(a)&&w.transitioning(b)))continue;
   if(!allowed.getAsBoolean()||System.nanoTime()-began>=budget)return;
   Diagnostics.event(op,"direct.stop.white_wait","late_xy=true");
   budget+=6000000000L;
   delay.waitMs(5300);
   if(!allowed.getAsBoolean()||System.nanoTime()-began>=budget)return;
   first=api.readAfterStop();
   delay.waitMs(650);
   second=api.readAfterStop();
   break;
  }
  int sent=0,verified=0;
  Map<Integer,White> written=new LinkedHashMap<>();
  for(White w:candidates.values()){
   White drift=observed.get(w.id);
   boolean shifted=!w.stable(w.state(first),w.state(second));
   if(shifted&&(!w.on||drift==null||!w.uuid.equals(drift.uuid)||!drift.stableXY(w.state(first),w.state(second))))continue;
   if(!allowed.getAsBoolean()||System.nanoTime()-began>=budget)break;
   if(sent==0)api.verifyBridge(bridge);
   if(api.owner(area)!=EntertainmentLease.Owner.FREE)break;
   JSONObject current=api.lightResource(w.uuid);
   if(shifted){
    // Even after the settling interval, restore only the precise drift seen
    // during the pause. Revalidate both APIs immediately before the single PUT.
    if(!drift.currentXY(current)||!allowed.getAsBoolean())continue;
    JSONObject last=w.state(api.readAfterStop());
    if(!drift.stableXY(w.state(second),last)||api.owner(area)!=EntertainmentLease.Owner.FREE
        ||!drift.currentXY(api.lightResource(w.uuid)))continue;
   }else if(!w.current(current,w.state(second))){
    // Another lamp may have settled while we handled the first one.
    // Recheck only a one-mirek transition, never retry a write.
    if(!w.delayedRounding(current,w.state(second))||!allowed.getAsBoolean())continue;
    Diagnostics.event(op,"direct.stop.white_recheck","rounding=true");
    JSONObject a=w.state(api.readAfterStop());
    delay.waitMs(650);
    JSONObject b=w.state(api.readAfterStop());
    if(!w.stable(a,b)||b.optDouble("ct")==w.ct||!allowed.getAsBoolean()
       ||api.owner(area)!=EntertainmentLease.Owner.FREE||!w.current(api.lightResource(w.uuid),b))continue;
   }
   if(!allowed.getAsBoolean()||Thread.currentThread().isInterrupted()||System.nanoTime()-began>=budget)break;
   JSONObject command=new JSONObject().put("color_temperature",new JSONObject().put("mirek",w.ct));
   if(shifted)command.put("dimming",new JSONObject().put("brightness",w.brightness));
   api.updateLight(w.uuid,command);
   if(shifted)Diagnostics.event(op,"direct.stop.xy_drift","light="+w.id+" from="+drift.bri+" to="+w.bri);
   written.put(w.id,w);sent++;
  }
  if(sent>0){
   delay.waitMs(550);
   JSONObject result=api.readAfterStop();
   for(White w:written.values()){
    JSONObject state=w.state(result);
    if(w.sameLight(state)&&"ct".equals(state.optString("colormode"))&&state.optDouble("ct")==w.ct)verified++;
   }
  }
  Diagnostics.event(op,"direct.stop.white","eligible="+candidates.size()+" sent="+sent+" verified="+verified);
 }
}
