package local.tv.hue;

/** Elapsed time since a verified, uninterrupted Philips release, never since the Off request. */
final class NativeQuietPeriod {
 static final long QUIET_MS=3500;
 final long since,active,service;
 NativeQuietPeriod(long now,long active,long service){
  this.since=now;this.active=active;this.service=service;
 }
 boolean valid(long now,long epoch,long process,boolean inactive,boolean free,boolean current){
  return now>=since&&active>0&&(active&3L)==2&&epoch==active&&process==service&&inactive&&free&&current;
 }
 // Legacy stops have no boot number. An unknown timestamp is never evidence.
 static boolean priorBoot(int marked,int boot,long modified,long bootTime){
  if(boot<=0)return false;
  if(marked==-2)return modified>0&&modified<bootTime-60000;
  return marked>0&&marked<boot;
 }
 boolean coldValid(long now,long epoch,long process,boolean uninitialised,boolean free,boolean current){
  return now>=since&&active==0&&service==0&&epoch==0&&process==0&&uninitialised&&free&&current;
 }
 long remaining(long now){return now<since?QUIET_MS:Math.max(0,QUIET_MS-(now-since));}
}
