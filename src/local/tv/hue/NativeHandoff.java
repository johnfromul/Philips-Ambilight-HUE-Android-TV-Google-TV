package local.tv.hue;

/** Process-local evidence of a successful Off request by our native menu. */
final class NativeHandoff {
 private static volatile NativeHandoff latest;
 private final String bridge;
 private final long token,start;
 private static final long LIMIT_MS=9500;
 NativeHandoff(String bridge,long token,long now){this.bridge=bridge;this.token=token;start=now;}
 static void stopped(String bridge,long token,long now){latest=new NativeHandoff(bridge,token,now);}
 static long age(String bridge,long now){
  NativeHandoff value=latest;
  return value==null?-1:value.elapsed(bridge,now,NativeObservation.current(value.token));
 }
 long elapsed(String mac,long now,boolean current){
  if(!current||bridge.isEmpty()||!bridge.equalsIgnoreCase(mac)||now<start||now-start>=LIMIT_MS)return -1;
  return now-start;
 }
 static int delay(EntertainmentLease.Owner owner,int checks,long age){
  if(owner==EntertainmentLease.Owner.FREE||owner==EntertainmentLease.Owner.OTHER)return 0;
  // Preserve one confirmation for an ambiguous Bridge reply. Never take ownership.
  if(checks==1)return 600;
  if(owner!=EntertainmentLease.Owner.OURS||checks>=6||age<0||age+600>=LIMIT_MS)return 0;
  return 600;
 }
}
