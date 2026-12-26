package local.tv.hue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Conservative Hue CLIP v2 restoration commands, without network side effects. */
final class HueV2RestorePlan {
 static final class DynamicScene extends IllegalArgumentException {
  DynamicScene(){super("A selected light is playing a dynamic Hue scene");}
 }
 static final class Snapshot {
  final boolean on; final double brightness, x, y; final int mirek,hue,sat,bri; final String mode;
  Snapshot(boolean reachable, boolean on, double brightness, String mode, double x, double y, int mirek,
           String effect, String dynamics, boolean gradient) {
   this(reachable,on,brightness,mode,x,y,mirek,effect,dynamics,gradient,-1,-1,-1);
  }
  Snapshot(boolean reachable, boolean on, double brightness, String mode, double x, double y, int mirek,
           String effect,String dynamics,boolean gradient,int hue,int sat,int bri) {
   this.hue=hue;this.sat=sat;this.bri=bri;
   if("dynamic_palette".equals(dynamics))throw new DynamicScene();
   if(!reachable || gradient || !"no_effect".equals(effect) || !"none".equals(dynamics))
    throw new IllegalArgumentException("Unsupported or unreachable light state");
   // BSB002 and Bridge Pro (BSB003) can report legacy bri=1 as 0.0%.
   // Preserve the reported value. Power is independent of brightness.
   if(!Double.isFinite(brightness) || brightness<0 || brightness>100)throw new IllegalArgumentException("Unrestorable brightness");
   if("xy".equals(mode)) {
    if(!Double.isFinite(x)||!Double.isFinite(y)||x<0||y<0||x>1||y>1||x+y>1.000001)throw new IllegalArgumentException("Invalid xy");
   } else if("ct".equals(mode)) {
    if(mirek<1||mirek>1000)throw new IllegalArgumentException("Invalid temperature");
   } else if("hs".equals(mode)){
    if(hue<0||hue>65535||sat<0||sat>254||bri<0||bri>254||Math.abs(bri*100.0/254-brightness)>.8)
     throw new IllegalArgumentException("Invalid HS state");
   } else throw new IllegalArgumentException("Unknown active color mode");
   this.on=on;this.brightness=brightness;this.mode=mode;this.x=x;this.y=y;this.mirek=mirek;
  }
 }
 private static Map<String,Object> obj(String key,Object value){
  Map<String,Object> m=new LinkedHashMap<>();m.put(key,value);return Collections.unmodifiableMap(m);
 }
 // CLIP v2 has no native HS command. Preserve the original V1 values,
 // including bri=1 at 0%. V1 rejects colour together with on=false (201).
 // Never wake an off lamp to change its saved colour.
 static Map<String,Object> hsCommand(Snapshot s){
  if(!"hs".equals(s.mode))throw new IllegalArgumentException("Expected HS");
  Map<String,Object> body=new LinkedHashMap<>();
  if(s.on)body.put("on",true);
  body.put("bri",s.bri);body.put("hue",s.hue);body.put("sat",s.sat);
  body.put("transitiontime",0);
  return Collections.unmodifiableMap(body);
 }
 static List<Map<String,Object>> commands(Snapshot s) {
  if(s!=null&&"hs".equals(s.mode))throw new IllegalArgumentException("HS requires legacy transport");
  if(s==null)throw new IllegalArgumentException("Missing snapshot");
  List<Map<String,Object>> result=new ArrayList<>();
  if(!s.on)result.add(obj("on",obj("on",false)));
  Map<String,Object> values=new LinkedHashMap<>();
  values.put("dimming",obj("brightness",s.brightness));
  if("xy".equals(s.mode)){
   Map<String,Object> xy=new LinkedHashMap<>();xy.put("x",s.x);xy.put("y",s.y);
   values.put("color",obj("xy",Collections.unmodifiableMap(xy)));
  } else values.put("color_temperature",obj("mirek",s.mirek));
  if(s.on||s.brightness==0)values.put("on",obj("on",s.on));
  result.add(Collections.unmodifiableMap(values));
  return Collections.unmodifiableList(result);
 }
}
