package local.tv.hue;

import java.util.Set;
import org.json.JSONObject;

/** Aggregate only selected lamps. Do not retain their names, identifiers or raw states. */
final class NativeLightReport {
 static String describe(Set<Integer> selected,JSONObject inventory){
  int unknown=0,off=0,ct=0,xy=0,hs=0,other=0,mirek=0,valid=0;
  for(int lamp:selected){
   JSONObject light=inventory.optJSONObject(String.valueOf(lamp));
   JSONObject state=light==null?null:light.optJSONObject("state");
   if(state==null||!Boolean.TRUE.equals(state.opt("reachable"))||!(state.opt("on") instanceof Boolean)){
    unknown++;continue;
   }
   if(!Boolean.TRUE.equals(state.opt("on"))){off++;continue;}
   switch(state.optString("colormode")){
    case "ct":
     ct++;
     int value=state.optInt("ct",0);
     if(value>0&&value<=1000){mirek+=value;valid++;}
     break;
    case "xy":xy++;break;
    case "hs":hs++;break;
    default:other++;
   }
  }
  return "selected="+selected.size()+" on="+(ct+xy+hs+other)+" off="+off+" unknown="+unknown+
      " ct="+ct+" xy="+xy+" hs="+hs+" other="+other+(valid>0?" avg_mirek="+(mirek/valid):"");
 }
 private NativeLightReport(){}
}
