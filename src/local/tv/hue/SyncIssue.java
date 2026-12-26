package local.tv.hue;

import android.content.Context;
import java.util.List;

/** Session-scoped, display-safe failure. Never show raw exception messages or API URLs. */
final class SyncIssue {
 final String operation,reason,consent,names;
 final int available,total;
 SyncIssue(String id,String reason){this(id,reason,"");}
 SyncIssue(String id,String reason,String name){
  this.operation=id;this.reason=reason;consent="";names=name;available=total=0;
 }
 SyncIssue(String id,String bridge,String area,HueEntertainmentApi.Availability lights){
  operation=id;reason="offline";names=String.join("\n",lights.names);
  available=lights.online.size();total=available+lights.offline.size();
  consent=scope(bridge,area,lights);
 }
 static String scope(String bridge,String area,HueEntertainmentApi.Availability lights){
  StringBuilder scope=new StringBuilder(bridge).append('/').append(area).append('/').append(lights.offline);
  for(RootSyncCore.Lamp lamp:lights.online)scope.append('/').append(lamp.id);
  return scope.toString();
 }
 String message(Context c){
  String text=SetupStrings.TEXT.containsKey(reason)?SetupStrings.get(c,reason):DirectText.get(c,reason);
  if(!names.isEmpty())text+="\n"+names;
  if(total>0)text+="\n"+SetupStrings.get(c,"available_count")+" "+available+" / "+total;
  if(available>0)text+="\n\n"+SetupStrings.get(c,"subset_notice");
  return text+"\nID "+operation;
 }
 static boolean network(Throwable e){
  return e instanceof java.net.SocketException||e instanceof java.net.SocketTimeoutException||
      e instanceof java.io.EOFException||e instanceof java.net.UnknownHostException;
 }
 static String classify(Throwable e,String step,String fallback){
  String message=String.valueOf(e.getMessage());
  if("Bridge response too large".equals(message))return "large_reply";
  if(message.matches("Bridge request failed .HTTP 40[13].")||message.startsWith("Bridge authentication failed"))return "bad_auth";
  if(message.startsWith("Empty Entertainment"))return "empty_area";
  if(message.startsWith("Multi-segment")||message.startsWith("Unsupported Entertainment"))return "unsupported_area";
  if(message.startsWith("Entertainment area is not free"))return "area_busy";
  if("Unrestorable brightness".equals(message))return "brightness_invalid";
  if(message.startsWith("Light state changed")||message.startsWith("Unsupported or unreachable light state")||
     message.equals("Invalid xy")||message.equals("Invalid temperature")||message.equals("Unknown active color mode")||
     message.startsWith("Light state unavailable")||message.startsWith("Light mapping")||
     message.startsWith("Light color")||message.startsWith("Active color")||message.startsWith("Light temperature")||
     message.startsWith("Unsupported legacy")||message.startsWith("Legacy light"))return "capture_failed";
  if(e instanceof HueEntertainmentApi.SelectionUnavailable)return "subset_unavailable";
  if("tv_pair_required".equals(fallback)||"air_unavailable".equals(fallback)||"air_intermittent".equals(fallback)||"air_bursts".equals(fallback)||"zones_failed".equals(fallback))return fallback;
  if("native_sync".equals(step)||"tv_ambilight".equals(step))return "tv_not_ready";
  if(network(e)||e instanceof javax.net.ssl.SSLException||"bridge_identity".equals(step)||
     message.startsWith("Bridge request")||message.startsWith("Light list"))return "bridge_failed";
  if("area_mapping".equals(step)||message.startsWith("Ambiguous"))return "mapping_failed";
  if("engine_start".equals(step)&&"sync_failed".equals(fallback))return "stream_failed";
  if("frame_stream".equals(step)&&"sync_failed".equals(fallback))return "stream_failed";
  return fallback;
 }
}
