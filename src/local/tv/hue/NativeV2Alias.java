package local.tv.hue;

/** Some Philips mDNS implementations build 001788 + the last six digits
 * of the service name. A matching suffix alone never authorises a save. */
final class NativeV2Alias {
 private NativeV2Alias(){}

 interface Status {
  boolean offAndFree()throws Exception;
  String active()throws Exception;
  void pause()throws Exception;
 }
 // Some older TVs report no HueIsActive property, even after a confirmed Off.
 // In that case require a second independent switch and lease reading.
 static boolean idle(Status state)throws Exception{
  if(!state.offAndFree())return false;
  String active=state.active();
  if("false".equals(active))return true;
  if(!"unknown".equals(active))return false;
  state.pause();
  if(!state.offAndFree())return false;
  active=state.active();
  return "unknown".equals(active)||"false".equals(active);
 }

 static boolean candidate(String tvMac,String mac,String id,String model){
  return "BSB002".equals(model)&&mac.matches("[0-9a-f]{12}")&&!mac.equals(tvMac)
      &&tvMac.equals("001788"+mac.substring(6))
      &&id.equals(mac.substring(0,6)+"fffe"+mac.substring(6));
 }

 static boolean pairing(String user,String linkedUser,String key,String linkedKey,boolean registered){
  if(linkedUser==null||linkedKey==null||!user.matches("[A-Za-z0-9_-]{8,128}")
      ||!linkedUser.matches("[A-Za-z0-9_-]{8,128}")||!key.matches("(?i)[0-9a-f]{32}")
      ||!linkedKey.matches("(?i)[0-9a-f]{32}"))return false;
  return user.equals(linkedUser)?key.equalsIgnoreCase(linkedKey):registered&&!key.equalsIgnoreCase(linkedKey);
 }
 // Same registration on both sides.
 static boolean verified(String tvMac,String mac,String id,String model,
                         String host,String linkedHost,String pin,String observed,
                         String user,String linkedUser,String key,String linkedKey,
                         boolean competingProfile,int bridgeCount){
  return candidate(tvMac,mac,id,model)&&bridgeCount==1&&!competingProfile
      &&NativeDescription.local(host)&&host.equals(linkedHost)
      &&pin.matches("[0-9a-f]{64}")&&pin.equals(observed)
      &&pairing(user,linkedUser,key,linkedKey,false);
 }
}
