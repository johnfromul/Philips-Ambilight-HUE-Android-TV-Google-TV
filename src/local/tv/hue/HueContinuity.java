package local.tv.hue;

/** Evidence for one bridge on one boot and one instance of Philips HueService. */
final class HueContinuity {
 final int boot;
 final long service,wizard;
 final String mac,bridge,host;
 HueContinuity(int boot,long service,long wizard,String mac,String bridge,String host){
  this.boot=boot;this.service=service;this.wizard=wizard;
  this.mac=mac;this.bridge=bridge;this.host=host;
 }
 boolean valid(){
  return boot>=0 && service>1 && (service&3)==1 && (wizard==0 || (wizard&3)==2)
     && mac.matches("[0-9a-f]{12}") && bridge.matches("[0-9a-f]{16}") && NativeDescription.local(host);
 }
 boolean same(HueContinuity now){
  return valid() && now!=null && boot==now.boot && service==now.service && wizard==now.wizard
      && mac.equals(now.mac) && bridge.equals(now.bridge) && host.equals(now.host);
 }
 boolean allow(HueContinuity now,boolean live,boolean identityMatches,int lease){
  return live && identityMatches && lease==NativeGuard.FREE && same(now);
 }
}
