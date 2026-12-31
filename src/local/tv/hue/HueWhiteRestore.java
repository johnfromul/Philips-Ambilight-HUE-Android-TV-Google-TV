package local.tv.hue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** Narrow correction of Bridge CT-to-XY rounding after releasing the stream.
 * The stored power must still match in both APIs, even for an off light.
 * Never repeat a write or restore power, brightness or a scene here. */
final class HueWhiteRestore {
 private HueWhiteRestore(){}
 interface Delay {void waitMs(long ms)throws InterruptedException;}
 private static final double XY_TOLERANCE=0.0005;
 private static final long BUDGET_NS=11500000000L;
 private static final class White {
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
   if(!sameLight(v)||!"xy".equals(v.optString("colormode"))||!(Math.abs(v.optDouble("ct",-10)-ct)<=1))return false;
   JSONArray xy=v.optJSONArray("xy");
   return xy!=null&&xy.length()==2&&close(xy.optDouble(0),xy.optDouble(1));
  }
  boolean stable(JSONObject a,JSONObject b){
   if(!equivalent(a)||!equivalent(b))return false;
   JSONArray u=a.optJSONArray("xy"),v=b.optJSONArray("xy");
   return a.optDouble("ct")==b.optDouble("ct")&&u.optDouble(0)==v.optDouble(0)&&u.optDouble(1)==v.optDouble(1);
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
   if(!uuid.equalsIgnoreCase(light.optString("id"))||!("/lights/"+id).equals(light.optString("id_v1"))
      ||!"normal".equals(light.optString("mode"))||light.has("gradient"))return false;
   JSONObject power=light.optJSONObject("on"),dim=light.optJSONObject("dimming");
   JSONObject effects=light.optJSONObject("effects"),dynamics=light.optJSONObject("dynamics");
   JSONObject color=light.optJSONObject("color"),xy=color==null?null:color.optJSONObject("xy");
   JSONObject temp=light.optJSONObject("color_temperature");
   return power!=null&&Boolean.valueOf(on).equals(power.opt("on"))&&dim!=null
       &&Math.abs(dim.optDouble("brightness")-brightness)<=.15
       &&(!light.has("effects")||effects!=null&&"no_effect".equals(effects.optString("status")))
       &&dynamics!=null&&"none".equals(dynamics.optString("status"))
       &&temp!=null&&consistentWhite(temp,last)
       &&xy!=null&&close(xy.optDouble("x"),xy.optDouble("y"));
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
   if(!w.stable(w.state(first),w.state(second)))continue;
   if(!allowed.getAsBoolean()||System.nanoTime()-began>=budget)break;
   if(sent==0)api.verifyBridge(bridge);
   if(api.owner(area)!=EntertainmentLease.Owner.FREE)break;
   JSONObject current=api.lightResource(w.uuid);
   if(!w.current(current,w.state(second))){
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
   api.updateLight(w.uuid,new JSONObject().put("color_temperature",new JSONObject().put("mirek",w.ct)));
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
