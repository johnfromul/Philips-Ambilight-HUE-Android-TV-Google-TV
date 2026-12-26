package local.tv.hue;

import java.util.HashMap;
import java.util.Map;

/** Display only. The streaming lease always checks ownership independently. */
final class AreaUsage {
 enum Status {
  AVAILABLE("area_inactive"), BUSY("area_active"), OURS("area_ours"), UNKNOWN("area_unknown");
  final String key;
  Status(String key){this.key=key;}
 }
 private final Map<String,Status> byId=new HashMap<>();
 void put(String id,String status,String ownerType,String owner,String app){
  if(id==null||id.isEmpty())return;
  Status value=Status.UNKNOWN;
  if("inactive".equals(status))value=Status.AVAILABLE;
  else if("active".equals(status)){
   boolean ours="auth_v1".equals(ownerType)&&app!=null&&!app.isEmpty()&&app.equalsIgnoreCase(owner);
   value=ours?Status.OURS:Status.BUSY;
  }
  if(byId.put(id,value)!=null)byId.put(id,Status.UNKNOWN);
 }
 Status get(String id){return byId.getOrDefault(id,Status.UNKNOWN);}
}
