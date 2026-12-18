package local.tv.hue;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

/** Explicit Direct discovery only. Never change the Philips service or switch Bridges. */
final class DirectAddressChange {
 private static boolean blocked(Context c,DirectProfileGuard.Gate cancelled)throws Exception{
  return cancelled.busy()||RootSyncService.sessionActive()||RootRecovery.pending(c)||RootSessionGate.busy();
 }
 static boolean update(Context c,BridgeTransport discovery,String host,String mac,String id,String model,
                        DirectProfileGuard.Gate cancelled)throws Exception{
  DirectBridgeProfiles.Profile old=DirectBridgeProfiles.currentProfile(c);
  if(old==null||old.host.equals(host)||!old.mac.equals(mac)||blocked(c,cancelled))return false;
  SharedPreferences profiles=c.getSharedPreferences("bridge_profiles",0);
  String previous=profiles.getString(mac,"{}");
  JSONObject stored=new JSONObject(previous);
  SharedPreferences trust=c.getSharedPreferences("bridge_tls",0);
  String pin=trust.getString(old.host,"");
  if(!old.host.equals(stored.optString("host"))||!old.token.equals(stored.optString("token"))
     ||!old.client.equals(stored.optString("clientkey"))||!id.matches("[0-9a-f]{16}")||model.isEmpty()
     ||!id.equals(stored.optString("bridge_id"))||!model.equals(stored.optString("model"))
     ||!pin.matches("[a-f0-9]{64}")||!pin.equals(discovery.observedPin(host))
     ||!pin.equals(trust.getString(host,pin)))return false;
  DirectBridgeProfiles.Profile target=DirectBridgeProfiles.profile(mac,host,old.name,old.token,old.client);
  if(target==null)return false;
  for(DirectBridgeProfiles.Profile other:DirectBridgeProfiles.all(c))if(host.equals(other.host))return false;
  new HueEntertainmentApi(c,host,old.token).verifyMove(discovery,old.host);
  synchronized(RootSessionGate.class){
   DirectBridgeProfiles.Profile current=DirectBridgeProfiles.currentProfile(c);
   if(blocked(c,cancelled)||current==null||!old.host.equals(current.host)||!mac.equals(current.mac)
      ||!old.token.equals(current.token)||!old.client.equals(current.client)
      ||!previous.equals(profiles.getString(mac,""))||!pin.equals(trust.getString(old.host,""))
      ||!pin.equals(trust.getString(host,pin)))return false;
   boolean known=trust.contains(host);
   try{
    if(!known&&!trust.edit().putString(host,pin).commit())throw new java.io.IOException("Pin save failed");
    if(!profiles.edit().putString(mac,stored.put("host",host).toString()).commit())
     throw new java.io.IOException("Address save failed");
    DirectBridgeProfiles.save(c,target);
   }catch(Exception failure){
    profiles.edit().putString(mac,previous).commit();
    if(!known)trust.edit().remove(host).commit();
    DirectBridgeProfiles.save(c,old);
    throw failure;
   }
  }
  Diagnostics.event("bridge","bridge.discovery.address_updated","verified=true");
  return true;
 }
}
