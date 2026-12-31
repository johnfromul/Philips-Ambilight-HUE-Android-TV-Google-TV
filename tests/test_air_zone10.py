from pathlib import Path
import tempfile,subprocess,unittest

ROOT=Path(__file__).resolve().parents[1]
class Air10(unittest.TestCase):
 def test_air10_received_by_id_including_black(self):
  stubs={
    'android/content/Context.java': 'package android.content; public class Context {public Context getApplicationContext(){return this;} public <T> T getSystemService(Class<T> c){return null;}}',
    'android/os/SystemClock.java': 'package android.os; public class SystemClock {public static long now=400; public static long elapsedRealtime(){return now;}}',
    'android/net/wifi/WifiManager.java': 'package android.net.wifi; public class WifiManager{public static class MulticastLock{void dummy(){} public void acquire(){} public boolean isHeld(){return false;} public void release(){}} public MulticastLock createMulticastLock(String s){return null;}}',
    'Harness.java':r'''package local.tv.hue;
import java.io.*;import java.net.*;import java.util.*;import java.nio.*;
class HybridMeasured {
 boolean fromMeasured;int finished;
 void prepareAir(int[][] r,long t,SyncProfile a,DirectColorSmoother f,long age){}
 void onAir(int[][] z,long t){} int[][] finish(int[][] r,long t,boolean m,int[][]... input){finished++;r[0][0]=m?12600:25100;return r;}
 static boolean enabled(android.content.Context c){return false;}
 static class Sample{int[][] mapped;int[][][] edges;}
 HybridMeasured(android.content.Context c,List<RootSyncCore.Lamp> l,String s){}
 SyncProfile profile; boolean blend,borders;int correction;
 int[][] render(Sample s,long now,int[][] a,RgbTrace tr,int[][] z){return a;}
 Sample select(int[][] a,long t,int[][] corrected){return fromMeasured?new Sample():null;}
 void close(){}
}
class DirectColorCorrection{static int[][] apply(int[][] x,double d){throw new AssertionError();}}
class Diagnostics {static void error(String i,String s,Throwable t){throw new AssertionError(t);} static void event(String i,String s,String d){} static String id(){return "sample";}}
class DirectSmoothing {static SyncProfile settings(android.content.Context c,String name){return new SyncProfile(name,(k,d)->d);} static DirectColorSmoother create(android.content.Context c,SyncProfile config,HybridMeasured hybrid){return new DirectColorSmoother(0);}}
class AirProfiles {static boolean dimNeutral(int[][] z){return false;}}
public class Harness{
 static void set(String n,Object v)throws Exception{var f=AmbilightAirSource.class.getDeclaredField(n);f.setAccessible(true);f.set(source,v);}
 static AmbilightAirSource source=new AmbilightAirSource(new android.content.Context());
 static void check(boolean b){if(!b)throw new AssertionError();}
 static byte[] frame(int b){
  ByteBuffer p=ByteBuffer.allocate(120);p.put("AmbilightAir".getBytes()).put((byte)1);p.position(30);
  for(int id=10;id>=1;id--){
   p.put((byte)0).put((byte)0).put((byte)id);
   int[] rgb=id==10?new int[]{0,b,0}:id==1?new int[]{65535,0,0}:id==9?new int[]{0,0,65535}:new int[]{id,15,32768};
   for(int c:rgb)p.putShort((short)c);
  }
  return p.array();
 }
 static class Fake extends MulticastSocket{
  int step;
  Fake()throws IOException{super((SocketAddress)null);}
  public void receive(DatagramPacket p)throws IOException{
   byte[] f=frame(step==3?0:60000);
   if(step==1)f[32]=9; // duplicate id
   System.arraycopy(f,0,p.getData(),0,f.length);p.setLength(f.length);p.setAddress(InetAddress.getByName(step==0?"192.0.2.1":"127.0.0.1"));
   if(++step==4)close();
  }
 }
 public static void main(String[] args)throws Exception{
  var receive=AmbilightAirSource.class.getDeclaredMethod("receive",MulticastSocket.class,Set.class);receive.setAccessible(true);
  var local=Collections.singleton(InetAddress.getByName("127.0.0.1"));
  set("lamps",Arrays.asList(new RootSyncCore.Lamp(1,9,1,6),new RootSyncCore.Lamp(2,0,1,6),new RootSyncCore.Lamp(3,8,1,6),new RootSyncCore.Lamp(4,4,1,6)));
  set("smoother",new DirectColorSmoother(0));
  set("airProfile",new SyncProfile("air",(k,d)->d));
  byte[] duplicate=frame(5);duplicate[32]=9;
  check(AirFrame.decode(duplicate,120)==null&&AirFrame.decode(frame(5),119)==null);
  Fake green=new Fake(){public void receive(DatagramPacket p)throws IOException{
   super.receive(p);if(step==3)close();
  }};
  receive.invoke(source,green,local);
  check(Arrays.deepEquals(source.read(),new int[][]{{0,60000,0},{65535,0,0},{0,0,65535},{5,15,32768}}));
  receive.invoke(source,new Fake(),local);
  check(source.listenFirst());
  source.verifyInput();
  android.os.SystemClock.now=1901;
  try{source.verifyInput();throw new AssertionError("stale multicast");}
  catch(AmbilightAirSource.Unavailable expected){check(expected.messageKey(false).equals("air_intermittent"));}
  AmbilightAirSource.Unavailable clusters=new AmbilightAirSource.Unavailable(true);
  clusters.pairedBursts=true;
  check(clusters.messageKey(false).equals("air_bursts"));
  AmbilightAirSource empty=new AmbilightAirSource(new android.content.Context());
  try{empty.verifyInput();throw new AssertionError("never received data");}
  catch(AmbilightAirSource.Unavailable expected){
   check(expected.messageKey(false).equals("air_unavailable"));
   check(expected.messageKey(true).equals("air_intermittent"));
  }
  android.os.SystemClock.now=400;
  AmbilightAirSource cancelled=new AmbilightAirSource(new android.content.Context(),()->false,()->true);
  try{cancelled.verifyInput();throw new AssertionError("cancelled startup");}
  catch(InterruptedException expected){}
  source.rgbTrace.start(new SyncProfile("air",(k,d)->d));
  int[][] result=source.read();
  source.rgbTrace.outputs(true,false,0);
  source.rgbTrace.lamp(0,1,9,0,6,result[0],result[0],false,result[0]);
  String sample=source.rgbTrace.finish(System.nanoTime());
  check(sample.contains("FFFF000000000002000F8000"));
  check(RgbTrace.snapshot(key->key).contains("B   0,0,0"));
  check(Arrays.deepEquals(result,new int[][]{{0,0,0},{65535,0,0},{0,0,65535},{5,15,32768}}));
  source.enableGuard(()->true,true);
  for(int gap:new int[]{850,863}){
   long t=gap*100L;
   int[][] lit=at(t,30000);
   for(int j=1;j<=5;j++)check(at(t+37*j,0)==lit&&source.holding());
   android.os.SystemClock.now=t+185+gap-1;
   check(source.read()==lit&&source.holding());
   check(at(t+185+gap,256)[0][0]==256&&!source.holding());
  }
  int[][] lit=at(100000,30000);
  android.os.SystemClock.now=100120;
  check(source.read()==lit&&source.holding());
  check(at(101199,0)==lit&&source.holding());
  check(at(101200,0)[0][0]==0&&!source.holding());
  at(102000,30000);at(102040,0);check(source.holding());
  source.enableGuard(()->false,true);
  check(source.read()[0][0]==0&&!source.holding());
  source.enableGuard(()->true,false);
  at(103000,30000);check(at(103040,0)[0][0]==0&&!source.holding());
  // Both Hybrid output paths must retain the final colour on a gap,
  // not the raw Air zone or an older Measured sample.
  HybridMeasured hybrid=new HybridMeasured(null,null,"test");
  set("hybrid",hybrid);
  source.enableGuard(()->true,true);
  int[][] air=at(103100,31000);
  check(air[0][0]==25100&&at(103200,0)==air&&hybrid.finished==1);
  hybrid.fromMeasured=true;
  int[][] dark=at(103300,900);
  check(dark[0][0]==12600&&at(103350,0)==dark&&hybrid.finished==2);
  android.os.SystemClock.now=103900;
  check(source.read()==dark&&hybrid.finished==2&&source.holding());
  hybrid.fromMeasured=false;
  check(at(104000,45500)[0][0]==25100&&!source.holding()&&hybrid.finished==3);
  set("hybrid",null);
  android.os.SystemClock.now=105501;
  try{source.read();throw new AssertionError("stale frame reused");}
  catch(AmbilightAirSource.Unavailable expected){}
 }
 static int[][] at(long now,int value)throws Exception{
  android.os.SystemClock.now=now;
  var ctor=Class.forName("local.tv.hue.AmbilightAirSource$Frame").getDeclaredConstructor(int[][].class);
  ctor.setAccessible(true);int[][] zones=new int[10][3];
  for(int[] z:zones)Arrays.fill(z,value);
  set("latest",ctor.newInstance((Object)zones));return source.read();
 }
}'''
  }
  with tempfile.TemporaryDirectory() as td:
   d=Path(td)
   for file,data in stubs.items():
    path=d/file;path.parent.mkdir(parents=True,exist_ok=True);path.write_text(data)
   src=ROOT/'src/local/tv/hue'
   subprocess.run(['javac','-d',td,*stubs,*[src/(n+'.java') for n in ('SyncProfile','AirColorCorrection','RgbTrace','AirFrame','AirFrameStats','AmbilightAirSource','DirectColorSmoother','RootSyncCore')]],cwd=d,check=True)
   subprocess.run(['java','-cp',td,'local.tv.hue.Harness'],cwd=d,check=True)

 def test_startup_windows(self):
  with tempfile.TemporaryDirectory() as td:
   harness=Path(td)/'Windows.java'
   harness.write_text('''package local.tv.hue;
class Windows{
 static void contains(String result,String... values){
  for(String value:values)if(!result.contains(value))throw new AssertionError(result+" lacks "+value);
 }
 public static void main(String[] args){
  AirFrameStats silent=new AirFrameStats(0);
  silent.rejected();
  contains(silent.finish(4550),"frames=0 rejected=1","first_ms=-1","min_gap_ms=-1","first_gaps_ms=[]");
  AirFrameStats black=new AirFrameStats(500);
  for(int n=0;n<20;n++)black.sample(510+n*30,new int[10][3]);
  String stats=black.finish(1200);
  contains(stats,"frames=20","first_ms=10","last_age_ms=120","longest_run_ms=570",
     "min_gap_ms=30 max_gap_ms=30 mean_gap_ms=30","nonblack=0 chromatic=0 changed=0");
  if(stats.substring(stats.indexOf('[')).split(",").length!=16)throw new AssertionError("unbounded samples");
  AirFrameStats slow=new AirFrameStats(100);
  for(int n=0;n<9;n++){
   int[][] zones=new int[10][3];
   zones[9][2]=n*500;
   slow.sample(200+600*n,zones);
  }
  String detail=slow.finish(5248);
  contains(detail,"frames=9","duration_ms=5148","first_ms=100","last_age_ms=248",
    "min_gap_ms=600 max_gap_ms=600 mean_gap_ms=600","longest_run_ms=0","nonblack=8 chromatic=8 changed=8",
    "peak=4000 max_delta=500","first_gaps_ms=[600, 600, 600, 600, 600, 600, 600, 600]");
  slow.sample(5250,new int[10][3]);
  if(!detail.equals(slow.finish(5248)))throw new AssertionError("late sample");
  // Recorded intervals only. Neither ordering nor RGB values are recoverable from the old ZIP.
  int[][] windows={{0,1006,0,998,0,1003,1,1003,1,1001,0},{2,999,0,1009,2,994,0,1007,1,997,2},{2,1007,1,1036,2,988,0,997,0,1011,1},{1,990,2,1001,1,1005,1,997,0},{1,1023,0,985,2,1005,1,995,1,1010,2},{1,993,1,1006,1,1000,1,1006,0,1001,5}};
  for(int[] gaps:windows)for(int order=0;order<2;order++){
   AirFrameStats burst=new AirFrameStats(0); int time=0;
   for(int i=0;i<=gaps.length;i++){
    if(i>0)time+=gaps[i-1];
    int[][] zones=new int[10][3];
    if(i%2==order)zones[0][1]=32000;
    burst.sample(time,zones);
   }
   if(!burst.pairedBursts())throw new AssertionError("missed paired frames");
   int pairs=(gaps.length+1)/2;
   contains(burst.finish(time),"paired_bursts=true","black_first="+(order==0?0:pairs),
       "black_second="+(order==1?0:pairs),"lit_changes=0","lit_comparisons="+(pairs-1));
  }
  for(int[] bad:new int[][]{{0,1,1000,1001},{0,10,20,30,40,50,60,70},{0,500,1000,1500,2000,2500,3000,3500},
      {0,1,1000,1001,2000,2001,3000,3001,3036},{0,1,1000,1001,2100,2101,2201,2203}}){
   AirFrameStats f=new AirFrameStats(0);
   for(int t:bad)f.sample(t,new int[10][3]);
   if(f.pairedBursts())throw new AssertionError("misclassified timing");
  }
  AirFrameStats boundary=new AirFrameStats(0);
  for(int n:new int[]{0,160,360,610,859})boundary.sample(n,new int[10][3]);
  contains(boundary.finish(880),"longest_run_ms=360","first_gaps_ms=[160, 200, 250, 249]");
 }
}''')
   subprocess.run(['javac','-d',td,ROOT/'src/local/tv/hue/AirFrameStats.java',harness],check=True)
   subprocess.run(['java','-cp',td,'local.tv.hue.Windows'],check=True)
