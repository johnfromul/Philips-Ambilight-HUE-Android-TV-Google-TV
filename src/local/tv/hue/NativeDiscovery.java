package local.tv.hue;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.SystemClock;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.concurrent.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Preflight for the particular Philips APK whose name reader loops at EOF.
 * Run on workers before asking Philips to discover bridges. Never poll from the UI. */
final class NativeDiscovery {
 private NativeDiscovery(){}
 private static final String STOCK="0e865164982b371e24496a543c3c79670a51e96f2d1cbc41c0e8011b2ff197f4";
 private static volatile Boolean affected;
 private static volatile boolean exact,older;
 // .107 shares the stream status defect but has no verified warm start.
 static boolean monitorOnly(Context c){affected(c);return older;}
 static boolean guarded(Context c){return NativeGuard.affected()||monitorOnly(c);}
 static void report(Context c,String id){
  boolean supported=!JointSpace.privateOnly(c);
  boolean discovery=supported&&affected(c),watch=supported&&guarded(c);
  Diagnostics.event(id,"native.compatibility","profile="+(older?"107":exact?"214":"other")+
      " discovery="+discovery+" snapshot_watch="+watch+" retry_allowed="+(watch&&!older)+
      " warm_start="+(supported&&exact&&NativeGuard.affected())+" processed_black="+JointSpace.knownBlack());
 }
 static boolean stock(Context c){return affected(c)&&exact;}
 private static synchronized boolean affected(Context c){
  if(affected!=null)return affected;
  try{
   String apk=c.getPackageManager().getApplicationInfo("org.droidtv.alhuewizard",0).sourceDir;
   try(FileInputStream in=new FileInputStream(apk)){
    java.security.MessageDigest hash=java.security.MessageDigest.getInstance("SHA-256");
    byte[] buf=new byte[16384];
    for(int n;(n=in.read(buf))!=-1;)hash.update(buf,0,n);
    String digest=String.format(java.util.Locale.ROOT,"%064x",new java.math.BigInteger(1,hash.digest()));
    exact=STOCK.equals(digest);
    older=NativeGuard.pair107(MainMenuFooter.firmware(),NativeGuard.library(),digest);
    return affected=exact||older;
   }
  }catch(Exception inaccessible){return affected=NativeGuard.affected();}
 }
 static boolean blocked(Context c,String id,String model)throws InterruptedException{
  if(!"BSB002".equalsIgnoreCase(model)||JointSpace.privateOnly(c)||!affected(c))return false;
  Scan scan=new Scan(c.getApplicationContext());
  try{
   scan.start();
   // Only the module's read-only Pro confirmation can exempt that exact host.
   for(java.util.Map.Entry<String,?> entry:c.getSharedPreferences("bridge_profiles",0).getAll().entrySet()){
    String mac=entry.getKey();
    if(!(entry.getValue() instanceof String)||!mac.matches("[0-9a-f]{12}"))continue;
    try{
     JSONObject row=new JSONObject((String)entry.getValue());
     String host=row.optString("host"),kind=row.optString("model");
     if(!NativeDescription.local(host))continue;
     if(UiStatus.pro(kind)&&NativeBridgeSelection.moduleHandles(c,mac,kind)){
      scan.handled.add(host);
     }else scan.add(host);
    }catch(org.json.JSONException ignored){}
   }
   try{
    JSONArray list=new JSONArray(c.getSharedPreferences("hue_bridge",0).getString("discovery_results","[]"));
    for(int i=0;i<list.length();i++){
     JSONObject row=list.optJSONObject(i);
     if(row!=null)scan.add(row.optString("host"));
    }
   }catch(org.json.JSONException ignored){}
   return scan.test(id);
  }finally{scan.close();}
 }
 static boolean blocked(Context c,String id)throws InterruptedException{
  return blocked(c,id,UiStatus.bridgeModel(c,UiStatus.nativeMac(c)));
 }

 private static final class Scan implements NsdManager.DiscoveryListener {
  final NsdManager nsd;
  final ArrayDeque<NsdServiceInfo> pending=new ArrayDeque<>();
  final BlockingQueue<String> hosts=new LinkedBlockingQueue<>(12);
  final HashSet<String> handled=new HashSet<>();
  final ExecutorService pool=Executors.newFixedThreadPool(3);
  final BlockingQueue<Integer> risks=new LinkedBlockingQueue<>();
  private boolean closed,started,resolving;
  Scan(Context ctx){nsd=ctx.getSystemService(NsdManager.class);}
  void start(){
   try{nsd.discoverServices("_hue._tcp.",NsdManager.PROTOCOL_DNS_SD,this);started=true;}
   catch(RuntimeException e){Diagnostics.error("native","native.discovery.unavailable",e);}
  }
  void add(String host){if(NativeDescription.local(host))hosts.offer(host);}
  boolean test(String id)throws InterruptedException{
   HashSet<String> sent=new HashSet<>();
   long start=SystemClock.elapsedRealtime();
   java.util.concurrent.atomic.AtomicInteger done=new java.util.concurrent.atomic.AtomicInteger();
   while(true){
    Integer risk=risks.poll();
    if(risk!=null){
     Diagnostics.event(id,"native.discovery.risk","http="+risk+" reason=unsafe_description");
     return true;
    }
    long elapsed=SystemClock.elapsedRealtime()-start;
    if(elapsed>=3000||(elapsed>=1600&&done.get()==sent.size()&&hosts.isEmpty()))break;
    String host=hosts.poll(60,TimeUnit.MILLISECONDS);
    if(host==null||handled.contains(host)||sent.size()>=12||!sent.add(host))continue;
    pool.execute(()->{
     try{
      int status=NativeDescription.probe(host);
      if(status!=0)risks.offer(status);
     }catch(IOException|RuntimeException unavailable){
      // A stale saved IP or an offline bridge is not a confirmed parser hazard.
     }finally{done.incrementAndGet();}
    });
   }
   Diagnostics.event(id,"native.discovery.checked","hosts="+sent.size()+" completed="+done.get()+" module="+handled.size());
   return false;
  }
  public synchronized void onServiceFound(NsdServiceInfo service){
   if(!closed&&pending.size()<12){pending.offer(service);resolveNext();}
  }
  synchronized void resolveNext(){
   while(!closed&&!resolving&&!pending.isEmpty()){
    resolving=true;
    try{
     nsd.resolveService(pending.remove(),new NsdManager.ResolveListener(){
      public void onServiceResolved(NsdServiceInfo s){
       if(s.getHost()!=null)add(s.getHost().getHostAddress());
       resolved();
      }
      public void onResolveFailed(NsdServiceInfo s,int e){resolved();}
     });
    }catch(RuntimeException unavailable){resolving=false;}
   }
  }
  synchronized void resolved(){resolving=false;resolveNext();}
  public void onServiceLost(NsdServiceInfo s){}
  public void onDiscoveryStarted(String type){}
  public void onDiscoveryStopped(String type){}
  public void onStartDiscoveryFailed(String type,int code){}
  public void onStopDiscoveryFailed(String type,int code){}
  void close(){
   synchronized(this){closed=true;pending.clear();}
   if(started)try{nsd.stopServiceDiscovery(this);}catch(RuntimeException ignored){}
   pool.shutdownNow();
  }
 }
}
