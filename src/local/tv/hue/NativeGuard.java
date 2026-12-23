package local.tv.hue;

/** Philips LinkService lease states. Configuring a bridge is not a running stream. */
final class NativeGuard {
 static final int ACQUIRED=0, FREE=2;
 // Measure a continuous hold, including after a transport retry. A slow
 // start may report activity well after the first ten-second diagnostic.
 static final class Window {
  static final long WATCH_MS=45000,HOLD_MS=5200;
  private final long start;
  private long held=-1;
  Window(long now){start=now;}
  boolean open(long now){return now>=start&&now-start<WATCH_MS;}
  boolean stable(long now,int lease,boolean active){
   if(!open(now)||lease!=ACQUIRED||!active){held=-1;return false;}
   if(held<0)held=now;
   return now-held>=HOLD_MS;
  }
 }
 private boolean acquired, retried;
 private int freeSamples;
 boolean sample(int lease,boolean active){
  if(lease==ACQUIRED && active)acquired=true;
  if(lease!=FREE || !active)freeSamples=0;
  else if(acquired)freeSamples++;
  if(retried||freeSamples<2)return false;
  retried=true;
  return true;
 }
 static boolean safe(boolean desired,String saved,String active,int lease,boolean sameSession){
  return sameSession && (desired?"On":"Off").equals(saved)
      && "true".equals(active) && lease==FREE;
 }
 static boolean matches(String mac,String lights,String actualMac,String actualLights){
  return !mac.isEmpty()&&!lights.isEmpty()&&mac.equals(actualMac)&&lights.equals(actualLights);
 }
 interface Read { boolean valid()throws Exception; }
 static boolean verify(Read read, Runnable onRetry)throws Exception{
  // A transient menu timeout is not equivalent to Ambilight being off.
  for(int n=0;;n++){
   try{return read.valid();}
   catch(java.io.IOException e){
    if(n>=2||!PowerController.transientFailure(e))throw e;
    onRetry.run();
    Thread.sleep(200);
   }
  }
 }
 // Compare the entire package and library for the newly supported revision.
 static final String JNI107="65f63c1bee93e925a1fd3cfe985f0c52d571d78122ae1d8622a019e9ea610480";
 static final String APK107="1270d6a725569342c63e93ff2376a03e1f8d11ddd4c27cf65a3f46bed381786a";
 static boolean pair107(String fw,String library,String apk){
  return "TPM231WW_R.201.100.107.002".equals(fw)&&JNI107.equals(library)&&APK107.equals(apk);
 }
 private static volatile String binary="";
 static String library(){affected();return binary;}
 private static volatile Boolean broken;
 // The JNI getHueStreamStatus in this build always returns zero. Match the binary,
 // not just a chassis name. A firmware change must opt out of this workaround.
 static synchronized boolean affected(){
  if(broken!=null)return broken;
  try(java.io.InputStream in=new java.io.FileInputStream("/system_ext/lib/libtvnativehwjni.so")){
   java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
   byte[] b=new byte[8192];
   for(int n;(n=in.read(b))!=-1;)digest.update(b,0,n);
   String hex=String.format(java.util.Locale.ROOT,"%064x",new java.math.BigInteger(1,digest.digest()));
   binary=hex;
   return broken="932d912ac7c4e2e7851f9d788663c8ef3dbbcf394e8c374fbc1672c4571584ba".equals(hex);
  }catch(Exception unsupported){return broken=false;}
 }
}
