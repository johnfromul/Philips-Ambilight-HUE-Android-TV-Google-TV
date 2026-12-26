package local.tv.hue;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

/** Authenticated CLIP v2 calls. No credentials are sent over HTTP or written to diagnostics. */
final class HueEntertainmentApi implements EntertainmentLease.Bridge {
 private static final String BASE="/clip/v2/resource/entertainment_configuration";
 private final String host,applicationKey;private final BridgeTransport transport;
 private String applicationId;
 private final boolean brief;
 // A best-effort colour check after release must not delay Stop on a lost link.
 private HueEntertainmentApi(HueEntertainmentApi source){
  host=source.host;applicationKey=source.applicationKey;transport=source.transport;applicationId=source.applicationId;brief=true;
 }
 HueEntertainmentApi forStop(){return new HueEntertainmentApi(this);}
 HueEntertainmentApi(Context activity,String host,String applicationKey){
  if(host==null||!host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")||applicationKey==null||!applicationKey.matches("[A-Za-z0-9_-]{8,128}"))throw new IllegalArgumentException("Invalid Bridge credentials");
  this.host=host;this.applicationKey=applicationKey;transport=new BridgeTransport(activity,true);brief=false;
 }
 String applicationId() throws Exception {
  if(applicationId!=null)return applicationId;
  return readApplicationId(open("/auth/v1"));
 }
 void verifyMove(BridgeTransport discovery,String oldHost)throws Exception{
  HttpsURLConnection c=discovery.verifyMove(oldHost,host);
  c.setRequestProperty("hue-application-key",applicationKey);
  readApplicationId(c);
 }
 private String readApplicationId(HttpURLConnection c)throws Exception{
  try {
   c.setRequestMethod("GET");int code=c.getResponseCode();if(code!=200)throw new IOException("Bridge authentication failed (HTTP "+code+")");
   String value=c.getHeaderField("hue-application-id");readLimited(c.getInputStream());
   if(value==null||!value.matches("(?i)[0-9a-f]{32}|[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new IOException("Bridge did not provide a valid application identity");
   applicationId=value.toLowerCase(Locale.ROOT);return applicationId;
  } finally {c.disconnect();}
 }
 JSONArray areas() throws Exception {return request("GET",BASE,null).getJSONArray("data");}
 AreaUsage usage(JSONArray data)throws Exception {
  AreaUsage usage=new AreaUsage();
  String identity=null;
  for(int i=0;i<data.length();i++){
   JSONObject area=data.getJSONObject(i),owner=area.optJSONObject("active_streamer");
   String status=area.optString("status"),type=owner==null?"":owner.optString("rtype");
   String rid=owner==null?"":owner.optString("rid");
   if(identity==null&&"active".equals(status)&&"auth_v1".equals(type)&&!rid.isEmpty()){
    try{identity=applicationId();}catch(Exception unavailable){identity="";}
   }
   usage.put(area.getString("id"),status,type,rid,identity);
  }
  return usage;
 }
 String observedPin(){return transport.observedPin(host);}
 // The app authenticates as itself. Return only non-sensitive status codes.
 String registrationStatus(String mac,String id,String other)throws Exception{
  JSONObject config=request("GET","/api/"+applicationKey+"/config",null);
  if(!mac.equals(config.optString("mac").replace(":","").toLowerCase(Locale.ROOT))
      ||!id.equals(config.optString("bridgeid").replace(":","").toLowerCase(Locale.ROOT))
      ||!"BSB002".equals(config.optString("modelid")))return "bridge_mismatch";
  JSONObject registrations=config.optJSONObject("whitelist");
  if(registrations==null)return "list_unavailable";
  if(registrations.optJSONObject(applicationKey)==null)return "app_not_listed";
  if(other==null||registrations.optJSONObject(other)==null)return "tv_not_listed";
  return "present";
 }
 boolean hasRegistration(String mac,String id,String other)throws Exception{
  return "present".equals(registrationStatus(mac,id,other));
 }
 JSONObject verifyBridge(String bridgeId)throws Exception{
  String expected=bridgeId==null?"":bridgeId.replace(":","").toLowerCase(Locale.ROOT);
  if(!expected.matches("[0-9a-f]{12}|[0-9a-f]{16}"))throw new IOException("Invalid stored Bridge identity");
  JSONObject config=request("GET","/api/config",null);
  String mac=config.optString("mac").replace(":","").toLowerCase(Locale.ROOT);
  String id=config.optString("bridgeid").replace(":","").toLowerCase(Locale.ROOT);
  if(!expected.equals(mac)&&!expected.equals(id))throw new IOException("Recovery belongs to a different Bridge");
  return config;
 }
 EntertainmentAreaSelection verifyMapping(String areaId,List<RootSyncCore.Lamp> lamps,EntertainmentMapping.Entry[] mapping)throws Exception {
  JSONObject area=areaDetails(areaId);
  JSONArray lights=lightResources(),channels=area.getJSONArray("channels");
  verifyResources(channels,lights,request("GET","/clip/v2/resource/entertainment",null).getJSONArray("data"),lamps,mapping);
  EntertainmentAreaSelection selection=new EntertainmentAreaSelection(area,lights,mapping,lamps);
  if(!selection.matches(area))throw new SelectionUnavailable();
  return selection;
 }
 static void verifyResources(JSONArray channels,JSONArray lights,JSONArray services,List<RootSyncCore.Lamp> lamps,EntertainmentMapping.Entry[] mapping)throws Exception {
  if(mapping.length==0||mapping.length!=lamps.size()||mapping.length>channels.length())throw new IOException("Incomplete selected light mapping");
  Map<Integer,Integer> channelToLamp=channelLights(channels,lights,services);
  HashSet<Integer> matched=new HashSet<>();
  boolean changed=false;
  for(EntertainmentMapping.Entry entry:mapping){
   if(entry==null||entry.pixelIndex<1||entry.pixelIndex>lamps.size())throw new IOException("Invalid pixel mapping");
   int lamp=lamps.get(entry.pixelIndex-1).id;Integer actual=channelToLamp.get(entry.channelId);
   if(!matched.add(lamp))throw new IOException("Repeated light in Entertainment mapping");
   if(actual==null||actual!=lamp)changed=true;
  }
  if(changed){
   // The area can be renumbered between selection and the preflight read.
   // Only retry when we can still identify the exact same set of lights.
   if(matched.equals(new HashSet<>(channelToLamp.values())))throw new EntertainmentAreaSelection.ChannelsChanged();
   throw new IOException("Entertainment channels do not match selected lights");
  }
 }
 private static Map<Integer,Integer> channelLights(JSONArray channels,JSONArray lights,JSONArray services)throws Exception {
  // Unrelated resources on a large Bridge can share an owner. Only reject
  // ambiguity in the services referenced by the requested configuration.
  HashSet<String> wanted=new HashSet<>();
  for(int i=0;i<channels.length();i++){
   JSONArray members=channels.getJSONObject(i).getJSONArray("members");
   if(members.length()!=1||members.getJSONObject(0).getInt("index")!=0)
    throw new IOException("Multi-segment Entertainment lights are unsupported");
   String rid=members.getJSONObject(0).getJSONObject("service").getString("rid");
   if(rid.isEmpty()||!wanted.add(rid))throw new IOException("Ambiguous Entertainment service");
  }
  Map<String,String> owners=new HashMap<>();
  HashSet<String> devices=new HashSet<>();
  for(int i=0;i<services.length();i++){
   JSONObject service=services.optJSONObject(i);
   if(service==null||!wanted.contains(service.optString("id")))continue;
   String owner=service.getJSONObject("owner").getString("rid");
   if(owner.isEmpty()||owners.put(service.getString("id"),owner)!=null)
    throw new IOException("Ambiguous Entertainment service");
   devices.add(owner);
  }
  // Report counts only. No names, addresses, resource IDs or Bridge keys.
  HashSet<String> seen=new HashSet<>(),duplicate=new HashSet<>();
  int relevant=0;
  for(int i=0;i<lights.length();i++){
   JSONObject light=lights.optJSONObject(i);
   JSONObject ref=light==null?null:light.optJSONObject("owner");
   String rid=ref==null?"":ref.optString("rid");
   if(!rid.isEmpty()&&!seen.add(rid)&&duplicate.add(rid)&&devices.contains(rid))relevant++;
  }
  Diagnostics.event("direct","direct.mapping.owners","total_lights="+lights.length()+
     " channels="+channels.length()+" selected_devices="+devices.size()+
     " shared_inside="+relevant+" shared_outside="+(duplicate.size()-relevant));
  Map<String,Integer> ownerToLamp=new HashMap<>();
  for(int i=0;i<lights.length();i++){
   JSONObject light=lights.optJSONObject(i);
   JSONObject owner=light==null?null:light.optJSONObject("owner");
   if(owner==null||!devices.contains(owner.optString("rid")))continue;
   String v1=light.optString("id_v1");
   if(!v1.matches("/lights/[1-9][0-9]*")||
       ownerToLamp.put(owner.getString("rid"),Integer.parseInt(v1.substring(8)))!=null)
    throw new IOException("Ambiguous device-to-light mapping");
  }
  Map<String,Integer> serviceToLamp=new HashMap<>();
  for(String rid:wanted)serviceToLamp.put(rid,ownerToLamp.get(owners.get(rid)));
  HashSet<Integer> assigned=new HashSet<>();
  Map<Integer,Integer> channelToLamp=new HashMap<>();
  for(int i=0;i<channels.length();i++){
   JSONObject channel=channels.getJSONObject(i);int channelId=channel.getInt("channel_id");JSONArray members=channel.getJSONArray("members");
   if(members.length()!=1||members.getJSONObject(0).getInt("index")!=0)throw new IOException("Multi-segment Entertainment lights are unsupported");
   JSONObject service=members.getJSONObject(0).getJSONObject("service");
   if(!"entertainment".equals(service.optString("rtype")))throw new IOException("Unexpected Entertainment member");
   Integer lamp=serviceToLamp.get(service.optString("rid"));if(lamp==null||!assigned.add(lamp)||channelToLamp.put(channelId,lamp)!=null)throw new IOException("Entertainment channel identity unavailable");
  }
  return channelToLamp;
 }
 JSONObject areaDetails(String id)throws Exception {
  JSONArray data=request("GET",BASE+"/"+areaId(id),null).getJSONArray("data");
  if(data.length()!=1)throw new IOException("Entertainment area unavailable");
  return data.getJSONObject(0);
 }
 HashSet<Integer> areaLightIds(String id)throws Exception {
  Map<Integer,Integer> channels=channelLights(areaDetails(id).getJSONArray("channels"),lightResources(),
      request("GET","/clip/v2/resource/entertainment",null).getJSONArray("data"));
  HashSet<Integer> ids=new HashSet<>(channels.values());
  if(ids.isEmpty())throw new IOException("Empty Entertainment area");
  if(ids.size()>10||ids.size()!=channels.size())throw new IOException("Unsupported Entertainment area");
  return ids;
 }
 JSONArray lightResources() throws Exception {return request("GET","/clip/v2/resource/light",null).getJSONArray("data");}
 JSONObject legacyLights()throws Exception {
  try{return request("GET","/api/"+applicationKey+"/lights",null);}
  catch(Exception e){throw safeFailure(e,"Light list unavailable");}
 }
 static final class Availability {
  final List<RootSyncCore.Lamp> online=new java.util.ArrayList<>();
  final List<Integer> offline=new java.util.ArrayList<>();
  final List<String> names=new java.util.ArrayList<>();
  Availability(JSONObject inventory,List<RootSyncCore.Lamp> selection)throws Exception{
   for(RootSyncCore.Lamp lamp:selection){
    JSONObject light=inventory.optJSONObject(Integer.toString(lamp.id));
    JSONObject state=light==null?null:light.optJSONObject("state");
    if(state==null||!(state.opt("reachable") instanceof Boolean))throw new IOException("Light state unavailable");
    if(state.getBoolean("reachable"))online.add(lamp);
    else{
     offline.add(lamp.id);
     names.add(light.optString("name","Hue")+" (ID "+lamp.id+")");
    }
   }
  }
 }
 Availability available(List<RootSyncCore.Lamp> selection)throws Exception{
  Availability first=new Availability(legacyLights(),selection);
  if(first.offline.isEmpty())return first;
  Thread.sleep(700);
  return new Availability(legacyLights(),selection);
 }
 static final class SelectionUnavailable extends IOException {
  SelectionUnavailable(){super("A separate Entertainment area is required for these lights");}
  SelectionUnavailable(Exception cause){super("Could not prepare an Entertainment area for these lights",cause);}
 }
 static final class SessionArea {
  final JSONObject area;
  final EntertainmentMapping.Entry[] mapping;
  SessionArea(JSONObject area,EntertainmentMapping.Entry[] mapping){this.area=area;this.mapping=mapping;}
 }
 SessionArea sessionArea(String configuredArea,List<RootSyncCore.Lamp> lamps)throws Exception {
  return sessionArea(configuredArea,lamps,true);
 }
 SessionArea sessionArea(String configuredArea,List<RootSyncCore.Lamp> lamps,boolean allowCreate)throws Exception {
  JSONObject source=areaDetails(configuredArea);
  JSONArray lights=lightResources();
  JSONArray services=request("GET","/clip/v2/resource/entertainment",null).getJSONArray("data");
  EntertainmentMapping.Entry[] mapping=resolveMapping(source.getJSONArray("channels"),lights,services,lamps);
  EntertainmentAreaSelection selection=new EntertainmentAreaSelection(source,lights,mapping,lamps);
  if(selection.matches(source))return new SessionArea(source,mapping);
  try {
   JSONArray available=areas();
   JSONObject area=selection.find(available);
   if(area==null){
    if(!allowCreate)throw new SelectionUnavailable();
    JSONObject payload=selection.createRequest(source,available);
    JSONArray created=request("POST",BASE,payload.toString()).getJSONArray("data");
    if(created.length()!=1||!"entertainment_configuration".equals(created.getJSONObject(0).optString("rtype")))
     throw new IOException("Bridge did not acknowledge the new area");
    area=areaDetails(created.getJSONObject(0).getString("rid"));
    if(!selection.matches(area))throw new IOException("Created area does not match the selected lights");
   }
   return new SessionArea(area,resolveMapping(area.getJSONArray("channels"),lights,services,lamps));
  }catch(SelectionUnavailable e){throw e;}
  catch(Exception e){throw new SelectionUnavailable(e);}
 }
 static EntertainmentMapping.Entry[] resolveMapping(JSONArray channels,JSONArray lights,JSONArray services,List<RootSyncCore.Lamp> lamps)throws Exception {
  Map<Integer,Integer> channelToLamp=channelLights(channels,lights,services);
  int[] ids=new int[lamps.size()],levels=new int[lamps.size()];
  for(int i=0;i<ids.length;i++){ids[i]=lamps.get(i).id;levels[i]=lamps.get(i).brightness;}
  EntertainmentMapping.Entry[] result=EntertainmentMapping.selected(channelToLamp,ids,levels);
  verifyResources(channels,lights,services,lamps,result);
  Diagnostics.event("direct","direct.mapping","selected="+result.length+" total="+channels.length());
  return result;
 }
 JSONObject lightResource(String id) throws Exception {
  JSONArray data=request("GET","/clip/v2/resource/light/"+areaId(id),null).getJSONArray("data");
  if(data.length()!=1)throw new IOException("Light resource unavailable");return data.getJSONObject(0);
 }
 void updateLight(String id,JSONObject payload)throws Exception {
  JSONArray data=request("PUT","/clip/v2/resource/light/"+areaId(id),payload.toString()).getJSONArray("data");
  if(data.length()==0)throw new IOException("Light update not acknowledged");
 }
 private static IOException safeFailure(Exception e,String fallback){
  String detail=e.getMessage();
  if("Bridge response too large".equals(detail)||"Bridge request failed (HTTP 403)".equals(detail)||
      "Bridge request failed (HTTP 401)".equals(detail))return new IOException(detail);
  if(e instanceof java.net.SocketTimeoutException)return new java.net.SocketTimeoutException(fallback);
  if(e instanceof java.net.SocketException)return new java.net.SocketException(fallback);
  return new IOException(fallback);
 }
 void updateHs(int id,JSONObject state)throws Exception{
  if(id<=0)throw new IllegalArgumentException("Invalid lamp");
  // Use the same pinned HTTPS connection as the v2 endpoints. Do not expose
  // a V1 URL or bridge error body in diagnostics.
  try{
   HttpURLConnection c=open("/api/"+applicationKey+"/lights/"+id+"/state");
   try{
    c.setRequestMethod("PUT");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");
    byte[] data=state.toString().getBytes(StandardCharsets.UTF_8);
    c.setFixedLengthStreamingMode(data.length);
    try(OutputStream out=c.getOutputStream()){out.write(data);}
    if(c.getResponseCode()!=200)throw new IOException("HS update rejected");
    JSONArray replies=new JSONArray(new String(readLimited(c.getInputStream()),StandardCharsets.UTF_8));
    if(replies.length()==0)throw new IOException("HS update unconfirmed");
    for(int i=0;i<replies.length();i++){
     JSONObject item=replies.getJSONObject(i);
     if(item.has("error")||!item.has("success"))throw new IOException("HS update incomplete");
    }
   }finally{c.disconnect();}
  }catch(Exception e){throw safeFailure(e,"HS update failed");}
 }
 JSONObject legacyLight(int id)throws Exception {
  if(id<=0)throw new IllegalArgumentException("Invalid light ID");
  // The key is part of the V1 URL; never propagate an exception containing that URL.
  try {return request("GET","/api/"+applicationKey+"/lights/"+id,null);}
  catch(Exception e){throw safeFailure(e,"Legacy light state unavailable");}
 }
 @Override public EntertainmentLease.Owner owner(String areaId) throws Exception {
  return owner(areaId,null);
 }
 EntertainmentLease.Owner owner(String areaId,EntertainmentAreaSelection.ChannelWatch watch) throws Exception {
  String id=areaId(areaId);JSONArray data=request("GET",BASE+"/"+id,null).getJSONArray("data");
  if(data.length()!=1)return EntertainmentLease.Owner.UNKNOWN;
  JSONObject area=data.getJSONObject(0);if(!id.equalsIgnoreCase(area.optString("id")))return EntertainmentLease.Owner.UNKNOWN;
  String state=area.optString("status");if("inactive".equals(state))return EntertainmentLease.Owner.FREE;
  if(!"active".equals(state))return EntertainmentLease.Owner.UNKNOWN;
  JSONObject owner=area.optJSONObject("active_streamer");if(owner==null||!"auth_v1".equals(owner.optString("rtype")))return EntertainmentLease.Owner.UNKNOWN;
  String ownerId=owner.optString("rid");if(ownerId.isEmpty())return EntertainmentLease.Owner.UNKNOWN;
  if(!ownerId.equalsIgnoreCase(applicationId()))return EntertainmentLease.Owner.OTHER;
  // Reuse the existing ownership read. Lease cleanup never depends on mapping.
  if(watch!=null)watch.observe(area);
  return EntertainmentLease.Owner.OURS;
 }
 @Override public void start(String areaId)throws Exception {action(areaId,"start");}
 @Override public void stop(String areaId)throws Exception {action(areaId,"stop");}
 private void action(String areaId,String action)throws Exception {
  JSONObject response=request("PUT",BASE+"/"+areaId(areaId),new JSONObject().put("action",action).toString());
  if(response.optJSONArray("data")==null||response.getJSONArray("data").length()==0)throw new IOException("Bridge did not acknowledge Entertainment action");
 }
 private HttpURLConnection open(String path)throws Exception {
  HttpURLConnection c=transport.open(host,path);
  if(!(c instanceof HttpsURLConnection)){c.disconnect();throw new IOException("Entertainment requires HTTPS and trusted Bridge certificate");}
  c.setConnectTimeout(brief?650:6000);c.setReadTimeout(brief?900:8000);c.setInstanceFollowRedirects(false);
  if(!"/api/config".equals(path))c.setRequestProperty("hue-application-key",applicationKey);
  c.setRequestProperty("Accept","application/json");return c;
 }
 JSONObject readAfterStop()throws Exception{
  try{return request("GET","/api/"+applicationKey+"/lights",null,true);}
  catch(Exception e){throw safeFailure(e,"Post-stop state unavailable");}
 }
 private JSONObject request(String method,String path,String body)throws Exception {
  return request(method,path,body,brief);
 }
 private JSONObject request(String method,String path,String body,boolean brief)throws Exception {
  HttpURLConnection c=open(path);
  try {
   if(brief){c.setConnectTimeout(650);c.setReadTimeout(900);}
   c.setRequestMethod(method);
   if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");byte[] bytes=body.getBytes(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=c.getOutputStream()){out.write(bytes);}}
   int status=c.getResponseCode();if(status!=200&&!("POST".equals(method)&&status==201))throw new IOException("Bridge request failed (HTTP "+status+")");
   // Never log a request path. Legacy URLs include the application key.
   String kind=path.equals(BASE)?"areas":path.equals("/clip/v2/resource/light")?"lights":
     path.equals("/clip/v2/resource/entertainment")?"services":path.endsWith("/lights")?"legacy":"single";
   JSONObject response=new JSONObject(new String(readLimited(c.getInputStream(),kind,
     "single".equals(kind)?262144:2097152),StandardCharsets.UTF_8));
   if(!"single".equals(kind))Diagnostics.event("direct","bridge.resources","type="+kind+
      " count="+(response.optJSONArray("data")==null?response.length():response.optJSONArray("data").length()));

   JSONArray errors=response.optJSONArray("errors");if(path.startsWith("/clip/")&&(errors==null||errors.length()!=0))throw new IOException("Bridge request rejected");return response;
  } finally {c.disconnect();}
 }
 private static String areaId(String id){if(id==null||!id.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new IllegalArgumentException("Invalid area ID");return id.toLowerCase(Locale.ROOT);}
 private static byte[] readLimited(InputStream in)throws IOException{return readLimited(in,"auth",262144);}
 static byte[] readLimited(InputStream in,String kind,int limit)throws IOException{
  try(InputStream stream=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buffer=new byte[8192];
   for(int n;(n=stream.read(buffer))!=-1;){
    if(n>limit-out.size()){
     Diagnostics.event("direct","bridge.limit","type="+kind+" bytes_at_least="+(out.size()+n)+" limit="+limit);
     throw new IOException("Bridge response too large");
    }
    out.write(buffer,0,n);
   }
   if(!"single".equals(kind)&&!"auth".equals(kind))
    Diagnostics.event("direct","bridge.response","type="+kind+" bytes="+out.size());
   return out.toByteArray();
  }
 }
}
