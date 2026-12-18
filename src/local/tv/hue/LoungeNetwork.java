package local.tv.hue;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import java.util.concurrent.TimeUnit;

/** Explicit opt-in on the tested TV only. Never change global power policy. */
final class LoungeNetwork implements AutoCloseable {
 static final String OPTION="lounge_network";
 private static final String REQUEST="/system/bin/cmd deviceidle tempwhitelist -u 0 -d 120000 local.tv.hue";
 private final Context app;
 private final String id;
 private volatile boolean closed;
 private Thread worker;
 private long next;
 private volatile boolean failed;
 LoungeNetwork(Context c,String id){this.app=c.getApplicationContext();this.id=id;}
 static boolean supported(Context c){
  return "3000669".equals(Build.VERSION.INCREMENTAL)&&"local.tv.hue".equals(c.getPackageName())
      &&android.os.Process.myUserHandle().equals(android.os.UserHandle.getUserHandleForUid(0));
 }
 private boolean enabled(){
  return !closed&&supported(app)&&app.getSharedPreferences("root_features",0).getBoolean(OPTION,false)
      &&app.getSharedPreferences("direct_tuning",0).getBoolean(AirProfiles.LOUNGE,false);
 }
 // Called only for confirmed Lounge, on the two-second status interval, never per frame.
 void active(){
  long now=SystemClock.elapsedRealtime();
  if(closed||failed||now<next||worker!=null&&worker.isAlive()||!enabled())return;
  next=now+80000;
  worker=new Thread(()->{
   boolean ok=false;
   Process child=null;
   try{
    String su=RootAccess.executable();
    if(su==null||!enabled()||!"true".equals(UiStatus.lounge()))return;
    if(app.getSystemService(android.os.PowerManager.class).isInteractive()||closed)return;
    child=new ProcessBuilder(su,"-c",REQUEST).redirectErrorStream(true).start();
    child.getOutputStream().close();
    ok=child.waitFor(4,TimeUnit.SECONDS)&&child.exitValue()==0&&child.getInputStream().read()==-1;
   }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
   catch(Exception ignored){}
   finally{
    if(child!=null&&child.isAlive())child.destroyForcibly();
    if(!closed){
     failed=!ok;
     Diagnostics.event(id,"direct.lounge.allowance","accepted="+ok);
    }
   }
  },"HueLoungeNetwork");
  worker.start();
 }
 void reset(){
  if(worker!=null&&worker.isAlive())worker.interrupt();
  next=0;
  // Android expires the temporary entry. Never remove another caller's allowance.
 }
 @Override public void close(){closed=true;reset();}
}
