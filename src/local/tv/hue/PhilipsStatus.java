package local.tv.hue;

import android.content.Context;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only the verified OLED909 reader runs in a separate privileged process.
 * Never use a cached switch to authorize a session or change TV settings. */
final class PhilipsStatus {
 private static final Pattern FORMAT=Pattern.compile(
  "OK 577=([01]) 575=([01]) 120=([01]) 688=([01]) 689=([0-9]+) 699=[01] 695=[0-9]+ 1433=([01]) 1464=([0-9]+)(?: mode=([0-9]{1,3}))? batch_us=\\[[0-9]+, [0-9]+, [0-9]+\\]");
 final boolean configured,air,hue,light;
 final int style,music;
 private static volatile PhilipsStatus recent;
 private static volatile long nextProbe;
 static void allowProbe(){nextProbe=0;}
 private final long time=SystemClock.elapsedRealtime();
 private PhilipsStatus(Matcher m){
  configured="1".equals(m.group(1));air="1".equals(m.group(2));
  hue="1".equals(m.group(3));light="1".equals(m.group(4));
  int live=m.group(8)==null?-1:Integer.parseInt(m.group(8));
  style="1".equals(m.group(6))?(live<255?live:-1):Integer.parseInt(m.group(5));
  music=Integer.parseInt(m.group(7));
 }
 static PhilipsStatus parse(String line){
  if(line==null)return null;
  Matcher m=FORMAT.matcher(line);
  try{return m.matches()?new PhilipsStatus(m):null;}catch(NumberFormatException e){return null;}
 }
 static boolean enabled(Context c){
  return "3000669".equals(android.os.Build.VERSION.INCREMENTAL)
      &&c.getSharedPreferences("root_features",0).getBoolean("read_philips",false);
 }
 // Explicit opt-in only. Never take a Hue configuration lock for diagnostics.
 static int immersion(Context c)throws InterruptedException{
  if(!enabled(c))return -1;
  String su=RootAccess.executable(),apk=c.getApplicationContext().getPackageCodePath();
  if(su==null||!apk.matches("/[a-zA-Z0-9_./~+=-]+\\.apk"))return -1;
  Process p=null;
  try{
   p=new ProcessBuilder(su,"-c","CLASSPATH='"+apk+"' /system/bin/timeout 5 /system/bin/app_process32 /system/bin local.tv.hue.PhilipsRead immersion").start();
   p.getOutputStream().close();
   if(!p.waitFor(6500,TimeUnit.MILLISECONDS)||p.exitValue()!=0||!enabled(c))return -1;
   try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
    String line=in.readLine();
    if(line==null||in.readLine()!=null||!line.matches("OK 122=([0-9]|10) batch_us=\\[[0-9]+, [0-9]+, [0-9]+\\]"))return -1;
    return Integer.parseInt(line.substring(7,line.indexOf(' ',7)));
   }
  }catch(java.io.IOException|SecurityException unavailable){return -1;}
  finally{if(p!=null&&p.isAlive())p.destroyForcibly();}
 }
 static boolean candidate(Context c){return JointSpace.useAir(c)&&enabled(c);}
 static boolean musicActive(){
  PhilipsStatus value=recent;
  return value!=null&&value.light&&value.style==111&&SystemClock.elapsedRealtime()-value.time<12000;
 }
 static boolean ready(Context c){
  PhilipsStatus value=recent;
  return candidate(c)&&value!=null&&value.configured&&SystemClock.elapsedRealtime()-value.time<12000;
 }
 static PhilipsStatus read(Context c,boolean allowRecent)throws InterruptedException{
  return read(c,allowRecent,null);
 }
 static synchronized PhilipsStatus read(Context c,boolean allowRecent,PhilipsSession session)throws InterruptedException{
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  if(!enabled(c)){
   if(session!=null)session.reset();
   recent=null;
   return null;
  }
  PhilipsStatus value=recent;
  if(allowRecent&&value!=null&&SystemClock.elapsedRealtime()-value.time<4000)return value;
  if(value==null&&SystemClock.elapsedRealtime()<nextProbe)return null;
  nextProbe=SystemClock.elapsedRealtime()+15000;
  String su=RootAccess.executable(),apk=c.getApplicationContext().getPackageCodePath();
  boolean success=false;
  Process p=null;
  try{
   if(su==null||!apk.matches("/[a-zA-Z0-9_./~+=-]+\\.apk"))return null;
   if(session!=null){
    PhilipsStatus status=parse(session.request(su,apk));
    if(status==null||!enabled(c))return null;
    nextProbe=0;recent=status;success=true;
    return status;
   }
   p=new ProcessBuilder(su,"-c","CLASSPATH='"+apk+"' /system/bin/timeout 5 /system/bin/app_process32 /system/bin local.tv.hue.PhilipsRead status").start();
   p.getOutputStream().close();
   if(!p.waitFor(6500,TimeUnit.MILLISECONDS)||p.exitValue()!=0||!enabled(c))return null;
   try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
    PhilipsStatus status=parse(in.readLine());
    if(status==null||in.readLine()!=null)return null;
    nextProbe=0;recent=status;success=true;
    return status;
   }
  }catch(java.io.IOException|SecurityException unavailable){return null;}
  finally{
   if(!success){
    recent=null;
    if(session!=null)session.reset();
   }
   if(p!=null&&p.isAlive())p.destroyForcibly();
  }
 }
}
