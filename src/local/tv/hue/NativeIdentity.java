package local.tv.hue;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

/** Resolve a Philips mDNS address without ever editing the TV's bridge or pairing.
 * Only workers may call refresh/inspect. A UI read never binds or contacts a Bridge. */
final class NativeIdentity {
 private NativeIdentity(){}
 private static volatile Proof current;
 private static final class Proof {
  final String raw,mac,host,pin,id,registration;
  final long at=SystemClock.elapsedRealtime();
  Proof(String raw,String mac,String host,String pin,String id,String registration){
   this.id=id;this.registration=registration;
   this.raw=raw;this.mac=mac;this.host=host;this.pin=pin;
  }
 }
 static final class Unavailable extends IOException{
  final String reason;
  Unavailable(String reason){super("Native profile unavailable");this.reason=reason;}
 }
 static JSONObject profile(Context c,String mac)throws Unavailable{
  String saved=c.getSharedPreferences("bridge_profiles",0).getString(mac,"");
  if(saved.isEmpty())throw new Unavailable("missing_profile");
  JSONObject p;
  try{p=new JSONObject(saved);}catch(org.json.JSONException e){throw new Unavailable("invalid_profile");}
  if(!NativeDescription.local(p.optString("host","")))throw new Unavailable("missing_host");
  if(!p.optString("token","").matches("[A-Za-z0-9_-]{8,128}"))throw new Unavailable("missing_pairing");
  return p;
 }
 private static String pin(Context c,String host){
  return c.getSharedPreferences("bridge_tls",0).getString(host,"");
 }
 // Resolving a physical Bridge alone never authorises starting Philips sync.
 private static boolean matches(Context c,Proof proof,String raw){
  if(proof==null||!proof.raw.equals(raw)||!proof.pin.equals(pin(c,proof.host)))return false;
  try{
   JSONObject p=profile(c,proof.mac);
   return proof.host.equals(p.optString("host"))&&proof.id.equals(p.optString("bridge_id"))
       &&"BSB002".equals(p.optString("model"))&&"BSB002".equals(UiStatus.bridgeModel(c,proof.mac))
       &&(proof.mac.equals(raw)||proof.mac.equals(unique(c,raw)));
  }catch(Unavailable ignored){return false;}
 }
 static String effective(Context c,String raw){
  Proof proof=current;
  return matches(c,proof,raw)?proof.mac:raw;
 }
 static String registration(Context c,String mac){
  Proof proof=current;
  return proof!=null&&proof.mac.equals(mac)&&matches(c,proof,UiStatus.recordedMac(c))
      ?proof.registration:"identity_unverified";
 }
 static boolean registered(Context c,String mac){
  String status=registration(c,mac);
  return allowed(status);
 }
 private static boolean allowed(String status){
  return "same_registration".equals(status)||"separate_registrations".equals(status);
 }
 static String hint(Context c,String mac){
  switch(registration(c,mac)){
   case "tv_user_format":case "tv_key_format":case "key_conflict":case "tv_not_listed":
    return "native_tv_pairing";
   case "app_not_listed":case "list_unavailable":case "registration_unavailable":
    return "native_registration_unknown";
   default:return "native_verify";
  }
 }
 // Reject any second possible owner of this generated address, even an
 // incomplete profile. Never use discovery order to select a Bridge.
 private static String unique(Context c,String raw){
  if(!raw.matches("001788[0-9a-f]{6}"))return "";
  String result="";
  for(String mac:c.getSharedPreferences("bridge_profiles",0).getAll().keySet()){
   if(!mac.matches("[0-9a-f]{12}")||!mac.endsWith(raw.substring(6)))continue;
   if(mac.equals(raw)||!result.isEmpty())return "";
   result=mac;
  }
  return result;
 }
 private static String last="";
 static synchronized void refresh(Context c,String op,boolean force){
  String raw=UiStatus.recordedMac(c);
  Proof old=current;
  if(!force&&old!=null&&SystemClock.elapsedRealtime()-old.at<30000
     &&matches(c,old,raw))return;
  SharedPreferences profiles=c.getSharedPreferences("bridge_profiles",0);
  boolean exact=profiles.contains(raw);
  String mac=exact?raw:unique(c,raw);
  if(mac.isEmpty()||!"BSB002".equals(UiStatus.bridgeModel(c,mac))){
   current=null;
   String detail="profile="+exact+" reason="+(raw.isEmpty()?"no_selection":
       mac.isEmpty()?"no_unique_profile":"not_v2");
   if(force||!last.equals(detail))Diagnostics.event(op,"native.identity",detail);
   last=detail;
   return;
  }
  try{
   JSONObject p=profile(c,mac);
   try(NativeLink link=new NativeLink(c)){
    inspect(c,op,link,link.rows("HueBridgeInfo"),raw,mac,p);
   }
  }catch(Exception e){
   current=null;
   Diagnostics.event(op,"native.identity","verified=false reason="+reason(e));
  }
 }
 static String reason(Exception e){
  return e instanceof Unavailable?((Unavailable)e).reason:
      e instanceof org.json.JSONException?"invalid_response":"verification_unavailable";
 }
 static void describe(Context c,String op,String raw,String mac,String model,String host){
  boolean valid=raw.matches("[0-9a-f]{12}")&&mac.matches("[0-9a-f]{12}");
  SharedPreferences profiles=c.getSharedPreferences("bridge_profiles",0);
  String known=UiStatus.bridgeModel(c,raw);
  Diagnostics.event(op,"native.identity.compare","model="+label(model)+" tv_model="+label(known)
      +" mac_equal="+(valid&&raw.equals(mac))+" prefix_equal="+(valid&&raw.regionMatches(0,mac,0,6))
      +" suffix_equal="+(valid&&raw.regionMatches(6,mac,6,6))+" tv_profile="+profiles.contains(raw)
      +" profile="+profiles.contains(mac)+" host_local="+NativeDescription.local(host));
 }
 private static String label(String model){
  return "BSB002".equals(model)?"v2":UiStatus.pro(model)?"pro":"unknown";
 }
 static final class Result {
  final boolean bridge,registered;
  final String reason;
  Result(boolean bridge,String reason){
   this.bridge=bridge;this.reason=reason;
   registered=bridge&&allowed(reason);
  }
 }
 private static Result failed(String op,String reason){
  current=null;
  Diagnostics.event(op,"native.identity","verified=false registration=false reason="+reason);
  return new Result(false,reason);
 }
 // Workers only. No Boolean from the editor is reused on a subsequent Start.
 static synchronized Result inspect(Context c,String op,NativeLink link,JSONArray rows,
      String raw,String mac,JSONObject p)throws Exception{
  try{return check(c,op,link,rows,raw,mac,p);}
  catch(Exception e){current=null;throw e;}
 }
 private static Result check(Context c,String op,NativeLink link,JSONArray rows,
      String raw,String mac,JSONObject p)throws Exception{
  String host=p.optString("host"),id=p.optString("bridge_id"),model=p.optString("model");
  String user=p.optString("token"),key=p.optString("clientkey"),trusted=pin(c,host);
  boolean exact=mac.equals(raw);
  boolean candidate=NativeV2Alias.candidate(raw,mac,id,model);
  if(rows.length()!=1||!raw.equals(DirectBridgeProfiles.mac(rows.getJSONObject(0).optString("MacAddr"))))
   return failed(op,"selection_invalid");
  if(!exact&&(!candidate||!mac.equals(unique(c,raw))))return failed(op,"alias_ambiguous");
  if(!"BSB002".equals(model)||!"BSB002".equals(UiStatus.bridgeModel(c,mac))
      ||!mac.matches("[0-9a-f]{12}")||!id.equals(mac.substring(0,6)+"fffe"+mac.substring(6)))
   return failed(op,"model_or_id_mismatch");
  if(!NativeDescription.local(host)||!trusted.matches("[0-9a-f]{64}"))return failed(op,"endpoint_untrusted");
  if(!user.matches("[A-Za-z0-9_-]{8,128}")||!key.matches("(?i)[0-9a-f]{32}"))
   return failed(op,"app_pairing_invalid");
  String linkedHost=link.call(10),linkedUser=link.call(4),linkedKey=link.call(7);
  if(!host.equals(linkedHost))return failed(op,"host_mismatch");
  HueEntertainmentApi api=new HueEntertainmentApi(c,host,user);
  JSONObject config=api.verifyBridge(mac);
  if(!trusted.equals(api.observedPin())||!same(config,mac,id))return failed(op,"bridge_mismatch");
  String listed;
  try{listed=api.registrationStatus(mac,id,linkedUser);}
  catch(InterruptedException e){throw e;}
  catch(Exception e){
   // A missing list is not proof of registration. Check app access independently.
   if(e instanceof javax.net.ssl.SSLException)throw e;
   listed="registration_unavailable";
  }
  if("bridge_mismatch".equals(listed))return failed(op,"authenticated_identity_mismatch");
  if(!"present".equals(listed)&&!"tv_not_listed".equals(listed)){
   try{
    if(api.legacyLights()==null)return failed(op,"app_access_denied");
   }catch(InterruptedException e){throw e;}
   catch(Exception failure){return failed(op,"app_access_unconfirmed");}
  }
  boolean userValid=linkedUser!=null&&linkedUser.matches("[A-Za-z0-9_-]{8,128}");
  boolean keyValid=linkedKey!=null&&linkedKey.matches("(?i)[0-9a-f]{32}");
  boolean sameUser=user.equals(linkedUser);
  String status=!userValid?"tv_user_format":!keyValid?"tv_key_format":
      !"present".equals(listed)?listed:
      !NativeV2Alias.pairing(user,linkedUser,key,linkedKey,true)?"key_conflict":
      sameUser?"same_registration":"separate_registrations";
  JSONObject saved=profile(c,mac);
  JSONArray fresh=link.rows("HueBridgeInfo");
  boolean stable=user.equals(saved.optString("token"))&&key.equals(saved.optString("clientkey"))
      &&host.equals(saved.optString("host"))&&id.equals(saved.optString("bridge_id"))
      &&model.equals(saved.optString("model"))&&model.equals(UiStatus.bridgeModel(c,mac))
      &&trusted.equals(pin(c,host))&&trusted.equals(api.observedPin())
      &&fresh.length()==1&&raw.equals(DirectBridgeProfiles.mac(fresh.getJSONObject(0).optString("MacAddr")))
      &&raw.equals(UiStatus.recordedMac(c))&&host.equals(link.call(10))
      &&java.util.Objects.equals(linkedUser,link.call(4))&&java.util.Objects.equals(linkedKey,link.call(7))
      &&(exact||mac.equals(unique(c,raw)));
  if(!stable)return failed(op,"selection_changed");
  Result result=new Result(true,status);
  current=new Proof(raw,mac,host,trusted,id,status);
  Diagnostics.event(op,"native.identity","verified=true registration="+result.registered+" reason="+status
      +" alias="+!exact+" list="+listed+" tv_user_format="+userValid+" tv_key_format="+keyValid
      +" user_equal="+sameUser+" key_equal="+key.equalsIgnoreCase(linkedKey)+" stable=true");
  return result;
 }
 static boolean same(JSONObject o,String mac,String id){
  return id.matches("[0-9a-f]{16}")&&BridgeTlsPolicy.sameBridge(mac,id,"BSB002",
      DirectBridgeProfiles.mac(o.optString("mac")),DirectBridgeProfiles.mac(o.optString("bridgeid")),o.optString("modelid"));
 }
}
