import unittest,subprocess,tempfile
from pathlib import Path
src=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
class Hybrid(unittest.TestCase):
 def test_demand_recovery_and_shadows(self):
  with tempfile.TemporaryDirectory() as path:
   p=Path(path)
   (p/'Context.java').write_text('package android.content; public class Context {public SharedPreferences getSharedPreferences(String k,int x){return new SharedPreferences();}}')
   (p/'SharedPreferences.java').write_text('package android.content; public class SharedPreferences{public static int response=-1; public int getInt(String k,int d){return k.equals("hybrid_response")&&response>=0?response:d;}public boolean getBoolean(String k,boolean d){return d;}}')
   (p/'SystemClock.java').write_text('package android.os; public class SystemClock{public static long elapsedRealtime(){return System.nanoTime()/1000000;}}')
   (p/'Harness.java').write_text(r"""package local.tv.hue;
import java.util.*;
import static android.os.SystemClock.elapsedRealtime;
class DirectSmoothing {
 static SyncProfile settings(android.content.Context c,String s){return new SyncProfile(s,(k,d)->k.endsWith("gamma")?80:k.endsWith("gain")?130:d);}
 static int tau;static int load(android.content.Context c,String s){assert s.equals("hybrid");return tau;}
}
class JointSpace{static int[] topology(int n){return new int[]{3,9,3,9};}}
class Diagnostics{static volatile int failures;static void event(String id,String stage,String detail){if(stage.endsWith("fallback"))failures++;}}
class TvApiClient{
 static volatile int reads,closes,level;static volatile boolean fail,blocked;
 TvApiClient(android.content.Context c,String id){}
 void cancelHybridRead(){blocked=false;}
 void closeMeasuredStream(){closes++;}
 void openMeasuredStream(){}
 void limitOperationTime(int ms){}
 int getAmbilightTopology(){return 1;}
 TvApiClient readFrame(boolean processed)throws Exception{
  reads++;
  if(fail)throw new java.io.IOException();
  while(blocked)Thread.sleep(10);
  return this;
 }
 int getJSONObject(String k){return level;}
}
class DirectTvApiSource{
 static int[][][] zones(int n,int[] sizes){
  int[][][] e=new int[4][][];
  for(int j=0;j<4;j++){e[j]=new int[sizes[j]][3];for(int[] p:e[j])Arrays.fill(p,n);}
  return e;
 }
}
public class Harness{
 static int[][] z=new int[10][3];
 static HybridMeasured.Sample read(HybridMeasured h){return h.select(z,elapsedRealtime());}
 static HybridMeasured.Sample await(HybridMeasured h,int peak)throws Exception{
  for(int i=0;i<200;i++){HybridMeasured.Sample s=read(h);if(s!=null&&HybridGate.peak(s.edges)==peak)return s;Thread.sleep(5);}
  throw new AssertionError("no sample");
 }
 public static void main(String[] args)throws Exception{

  // Hybrid 163 regression vectors. Verify monotonic shadows, no new
  // floor on black, unchanged medium levels and no cross-channel tint.
  int lastSoft=-1;
  for(int n=0;n<65536;n++){
   int c=Math.min(65535,(int)Math.round(n*1.3));
   int expanded=(int)Math.round(65535*Math.pow(c/65535.,.8));
   int[][] v={{0,expanded/2,expanded}};
   HybridMeasured.softenShadows(v,new int[][]{{0,n/2,n}});
   int q=v[0][2];
   assert q>=lastSoft&&q>=n&&q<=expanded&&v[0][0]==0&&Math.abs(v[0][1]*2-q)<=2:n;
   if(n==257)assert q==257;
   if(n>=8*257)assert q==expanded;
   lastSoft=q;
  }
  int[][] less={{23,23,23}};
  HybridMeasured.softenShadows(less,new int[][]{{257,257,257}});assert less[0][0]==23;
  int[][] floorAir=new int[10][3];
  for(int[] p:floorAir)Arrays.fill(p,256);
  HybridMeasured.BlackGuard bg=new HybridMeasured.BlackGuard();
  assert !bg.update(10,true,floorAir,false,false,0);
  assert !bg.update(20,true,floorAir,true,true,15);
  assert bg.update(910,true,floorAir,false,false,0);
  assert !bg.update(916,true,floorAir,false,false,0);
  for(int kind=0;kind<3;kind++){
   bg.update(1000,true,floorAir,true,true,990);
   floorAir[4][1]=kind==0?257:256;
   assert !bg.update(1200,kind!=1,floorAir,kind==2,false,1195);
   floorAir[4][1]=256;
   assert !bg.update(1240,true,floorAir,false,false,0);
  }
  assert HybridMeasured.retryMs(1)==300&&HybridMeasured.retryMs(2)==900&&HybridMeasured.retryMs(3)==3000;
  HybridMeasured.ColourTrace ct=new HybridMeasured.ColourTrace(1);
  for(int k=0;k<3;k++){
   int[][] v={{8000,2000,k==2?7000:2000}};
   ct.capture(v);v[0][0]=8200;
   ct.observe(1000000000L+k*40000000L,v,k<2,k<2?"shadow":"bright");
  }
  String row=ct.drain();
  assert row.contains("last_change=shadow-bright")&&row.contains("chroma_span_ms=80")&&
    row.contains("chroma_mask=6")&&row.contains("8000,2000,7000/8200,2000,7000"):row;
  assert ct.drain().contains("chroma_permille=0");
  RgbTrace alias=new RgbTrace();alias.start(new SyncProfile("air",(k,d)->d));
  int[][] vv={{800,900,1000}};
  int[][] adjusted=alias.process(1000,null,floorAir,vv,vv,vv,vv,false,false,0);
  adjusted[0][1]=3700;alias.outputs(true,false,0);
  alias.lamp(0,25,4,0,10,adjusted[0],adjusted[0],false,adjusted[0]);
  assert alias.finish(1000).contains(";800;900;1000;800;3700;1000");
  // Replay the OLED909 grey exit including the Air floor. Also exercise the
  // ratios from the warm OLED807 Strong and OLED810 Standard diagnostics.
  for(int mode=0;mode<=2;mode++)for(int tau:new int[]{0,20,55})
  for(int warm:new int[]{0,1,2}) {
   int gain=warm==1?150:130;
   SyncProfile air=new SyncProfile("air",(k,d)->k.endsWith("correction")?warm:k.endsWith("gain")?gain:d);
   DirectColorSmoother f=new DirectColorSmoother(tau/100.,gain);
   HybridMeasured.Handoff bridge=new HybridMeasured.Handoff(2);
   AirLead pred=new AirLead(2,mode==1?1.25:2);
   long tick=1000000000L;
   int step=0;
   for(int u:new int[]{256,256,1924,3496,4185,5396,6414,7269,7988,8592,9100,9323,9714,10318,10550,10745,10909,11107}){
    int g=warm==0?u:warm==1?u*83/100:u*79/100;
    int b=warm==0?u:warm==1?u*64/100:u*38/100;
    int[][] raw={{u,g,b},{256,256,256}};
    int[] original=raw[0].clone();
    bridge.prepare(raw,tick,air,f,0);
    int[][] result=AirColorCorrection.apply(f.apply(raw,tick),warm);
    boolean dark=step++<2;
    if(dark)result=new int[][]{{7010,7010,7010},{7010,7010,7010}};
    bridge.protect(result,tick,dark);
    if(mode!=0)pred.apply(tick/1000,dark,result);
    bridge.remember(result,tick,dark);
    int peak=Math.max(result[0][0],Math.max(result[0][1],result[0][2]));
    assert peak>=7010:mode+" "+tau+" "+warm+" "+u+" "+peak;
    assert Arrays.equals(raw[0],original);
    if(step>6)assert result[1][0]<500;
    if(u==11107)assert peak>7100;
    tick+=40000000L;
   }
   assert bridge.resumed==1;
  }
  // OLED909 · dark grey 36 to saturated green. Two observed first
  // Air peaks, both below the old cut criterion. Check an untouched
  // adjacent zone, a real decline and the short lifetime of the guard.
  for(int u:new int[]{6054,7786,14449})for(int tau:new int[]{0,20,55}){
   SyncProfile air=new SyncProfile("air",(k,d)->k.endsWith("gain")?130:d);
   DirectColorSmoother sm=new DirectColorSmoother(tau/100.,130);
   HybridMeasured.Handoff h=new HybridMeasured.Handoff(2);
   int[][] low={{256,256,256},{256,256,256}},rise={{0,u,0},{256,256,256}};
   long t=1000000000L;
   h.prepare(low,t,air,sm,0);sm.apply(low,t);
   h.remember(new int[][]{{10898,10898,10898},{10898,10898,10898}},t,true);
   h.prepare(rise,t+=40000000L,air,sm,0);
   int[][] out=sm.apply(rise,t);h.protect(out,t,false);
   assert out[0][1]>=10898&&out[0][0]==0&&out[1][1]<500:Arrays.deepToString(out);
   if(u!=14449){
    int[][] down={{0,3000,0},{0,0,0}};
    h.protect(down,t+40000000L,false);assert down[0][1]==3000;
   }
   h.prepare(low,t+40000000L,air,sm,0);
   h.protect(low,t+40000000L,false);assert low[0][1]==256;
  }
  for(double strength:new double[]{.28,.55}){
   DirectColorSmoother fast=new DirectColorSmoother(.20,100),base=new DirectColorSmoother(.20,100);
   for(int j=0;j<4;j++){
    int[][] colors={{j==0?55000:0,0,j==0?0:45000},{j==0?10000:30000,j==0?10000:30000,j==0?10000:30000}};
    long t=1000000000L+j*40000000L;
    fast.followColour(strength,0);
    int[][] x=fast.apply(colors,t),y=base.apply(colors,t);
    assert Arrays.equals(x[1],y[1]);
    if(j<2)assert Arrays.equals(x[0],y[0]);
    else assert x[0][0]<y[0][0]&&x[0][2]>y[0][2]&&x[0][2]<=45000&&x[0][1]==0;
   }
  }
  for(int kind=0;kind<7;kind++){
   SyncProfile air=new SyncProfile("air",(k,d)->d);
   DirectColorSmoother sm=new DirectColorSmoother(.20,100);
   HybridMeasured.Handoff bridge=new HybridMeasured.Handoff(1);
   long t=1000000000L;
   int[][] low={{256,256,256}},rise={{2100,2100,2100}};
   bridge.prepare(low,t,air,sm,0);sm.apply(low,t);
   bridge.remember(new int[][]{{7010,7010,7010}},t,true);
   t+=kind==1?150000000L:40000000L;
   bridge.prepare(kind==2?new int[][]{{3200,0,0}}:rise,t,air,sm,kind==0?250:0);
   if(kind==3)bridge.prepare(low,t+40000000L,air,sm,0);
   int x=kind==4?0:1000;
   int[][] output={{x,x,x}};
   bridge.protect(output,t+(kind==5?350000000L:40000000L),false);
   assert output[0][0]==(kind==6?7010:x):kind;
  }
  int[] white={65535,65535,65535};
  double old=0;
  for(int m=76;m<=255;m++){
   double a=HybridMeasured.lightScale(white,new int[]{257*m,257*m,257*m});
   assert a>=old && a<=1;old=a;
  }
  assert HybridMeasured.lightScale(white,new int[]{0,0,0})==1;
  assert HybridMeasured.lightScale(white,new int[]{49000,0,0})==1;
  assert HybridMeasured.lightScale(new int[]{0,65000,65000},white)==1;
  assert HybridMeasured.lightScale(new int[]{62000,61000,58000},new int[]{25700,24158,20817})<.86;
  assert HybridMeasured.lightScale(white,new int[]{257*152,257*152,257*152})>.93;
  assert HybridMeasured.lightScale(white,new int[]{257*115,257*115,257*115})<.84;
  int[] half={33500,27000,20500};
  int[] air810={50000,48500,47100};
  double last=0;
  for(int m=76;m<=255;m++){
   double a=HybridMeasured.lightScale(air810,new int[]{257*m,233*m,199*m},half);
   assert a>=last && a<=1 && a>=.75;
   last=a;
  }
  assert last==1;
  double mid=HybridMeasured.lightScale(air810,new int[]{144*257,130*257,112*257},half);
  assert mid>.75&&mid<.79;
  double light810=HybridMeasured.lightScale(air810,new int[]{210*257,190*257,163*257},half);
  assert light810>.89&&light810<.92;
  assert HybridMeasured.lightScale(new int[]{33500,32600,31800},new int[]{144*257,130*257,112*257},half)<.8;
  assert HybridMeasured.lightScale(air810,new int[]{255*257,230*257,197*257},half)==1;
  assert HybridMeasured.lightScale(new int[]{34000,21000,10000},white,half)==1;
  assert HybridMeasured.lightScale(air810,new int[]{35000,26000,13500},half)==1;
  assert HybridMeasured.lightScale(air810,new int[]{144*257,130*257,112*257},white)==1;
  // Full-range neutral Air must not switch to the low-range curve on
  // its way up. This includes the arrival of the first fresh Measured frame.
  int[] grey909={19532,19532,19532};
  for(int n=80;n<=158;n++){
   int[] raw={n*257-11,n*257,n*257-4};
   int[] out={37577,37589,37584};
   assert HybridMeasured.lightScale(out,grey909,raw)==1;
  }
  AirLead ramp=new AirLead(1,2);
  int previousPeak=0;long stamp=0;
  for(int n:new int[]{27,36,78,105,126,133,138,143,147,151,154,158,162,165,168,170,174,177,178}){
   int[][] v={{n*257-11,n*257,n*257-4}};
   ramp.apply(stamp+=40000,false,v);
   assert v[0][1]>=previousPeak;
   previousPeak=v[0][1];
  }
  int[][] reversal={{24000,24000,24000}};
  ramp.apply(stamp+=40000,false,reversal);
  assert reversal[0][1]<previousPeak;
  AirLead plateau=new AirLead(1,2);
  for(int n:new int[]{20000,32000,32000,32000,32000,32000,32000,32000}){
   int[][] v={{n,n,n}};plateau.apply(stamp+=40000,false,v);
   if(n==32000)previousPeak=v[0][1];
  }
  assert previousPeak==32000;
  // Sudden change in slope after Measured, followed by a plateau.
  AirLead handoff=new AirLead(1,2);
  int prev=0;
  for(int n:new int[]{27,59,87,125,133,145,151,154,158,162,165,168,170,174,177,178,178}){
   int[][] v={{n*257-11,n*257,n*257-4}};
   handoff.apply(stamp+=40000,n==27,v);
   assert v[0][1]>=prev && v[0][1]<=178*257;
   prev=v[0][1];
  }
  assert prev==178*257;
  int[][] band=new int[10][3];
  band[0][0]=3800;
  assert HybridGate.weight(band,false)==0&&HybridGate.weight(band,true)>0;
  band[0][0]=3500;assert HybridGate.weight(band,false)>0;
  band[0][0]=4096;assert HybridGate.weight(band,true)==0;
  HybridMeasured.Excursions monitor=new HybridMeasured.Excursions(1);
  stamp=0;
  for(int n:new int[]{10000,16000,11000})monitor.observe(stamp+=40000000L,new int[][]{{n,n,n}},n==16000);
  assert monitor.switches==2 && monitor.events==1 && monitor.worst==5000;
  assert monitor.drain().contains("peaks16=10000,16000,11000")&&monitor.events==0;
  for(double strength:new double[]{1.25,2}){
   AirLead accel=new AirLead(1,strength);
   int f=0;
   for(int n:new int[]{10000,15000,10000,15000,10000,15000}){
    int[][] v={{n,n,n}};
    accel.apply(stamp+=40000,false,v);
    if(f++>=2)assert v[0][0]==n;
   }
   assert accel.brakes==4;
   int[][] v={{19000,19000,19000}};
   accel.apply(stamp+=200000,false,v);assert v[0][0]==19000;
  }
  AirLead exit=new AirLead(1,2);
  int[][] floor={{10969,10969,10969}},partial={{2593,2596,2583}};
  exit.apply(100000,true,false,floor);
  exit.apply(140000,true,true,partial);
  assert partial[0][0]==10969;
  partial[0]=new int[]{2593,2596,2583};exit.apply(180000,true,true,partial);assert partial[0][0]==10969;
  partial[0]=new int[]{2593,2596,2583};exit.apply(220000,true,true,partial);assert partial[0][0]==2593;
  exit.apply(260000,true,false,floor);
  partial[0]=new int[3];exit.apply(300000,true,true,partial);assert partial[0][0]==0;
  android.content.SharedPreferences pref=new android.content.SharedPreferences();
  assert HybridMeasured.mode(pref)==1;
  for(int mode:new int[]{0,1,2}){
   android.content.SharedPreferences.response=mode;
   HybridMeasured test=new HybridMeasured(new android.content.Context(),Collections.singletonList(new RootSyncCore.Lamp(1,4,1,10)),"early");
   try{
    TvApiClient.level=0;
    for(int[] p:z)Arrays.fill(p,55000);
    test.onAir(z,elapsedRealtime());
    for(int[] p:z)Arrays.fill(p,51000);
    test.onAir(z,elapsedRealtime());
    Thread.sleep(65);assert read(test)==null;
    for(int[] p:z)Arrays.fill(p,30000);
    test.onAir(z,elapsedRealtime());
    if(mode==0){Thread.sleep(90);assert read(test)==null&&TvApiClient.reads==0;}
    else{
     assert await(test,0)!=null;
     for(int[] p:z)Arrays.fill(p,52000);
     test.onAir(z,elapsedRealtime());assert read(test)==null;
    }
    long now=System.nanoTime();
    int[][] a={{10969,10969,10969}},b={{1530,1530,1530}};
    test.finish(a,now,true);test.finish(b,now+40000000L,false);
    assert b[0][0]==(mode==0?1530:10969);
    int[][] zero={{0,0,0}};
    test.finish(zero,now+80000000L,false);assert zero[0][0]==0;
    int[][] x={{10000,10000,10000}};
    test.finish(x,now+120000000L,false);
    assert x[0][0]==(mode==0?10000:mode==1?22500:30000);
    int[][] y={{15000,10000,1234}};
    test.finish(y,now+300000000L,false);assert y[0][0]==15000;
   }finally{test.close();}
  }
  // Test confirmed black with nonzero smoothing, including Hybrid Off.
  for(int mode=0;mode<3;mode++){
   android.content.SharedPreferences.response=mode;
   DirectSmoothing.tau=55;
   HybridMeasured h=new HybridMeasured(new android.content.Context(),Collections.singletonList(new RootSyncCore.Lamp(1,4,1,10)),"black");
   RgbTrace tr=new RgbTrace();tr.start(h.profile);
   try{
    TvApiClient.level=10;
    for(int[] p:z)Arrays.fill(p,256);
    HybridMeasured.Sample grey=await(h,10);
    stamp=System.nanoTime();
    assert h.render(grey,stamp,new int[][]{{333,333,333}},tr,z)[0][0]>0;
    TvApiClient.level=0;
    int before=TvApiClient.reads;
    HybridMeasured.Sample confirmed=await(h,0);
    assert TvApiClient.reads-before>=2;
    assert h.render(confirmed,stamp+40000000L,new int[][]{{333,333,333}},tr,z)[0][0]==0;
   }finally{h.close();}
  }
  DirectSmoothing.tau=0;
  android.content.SharedPreferences.response=1;
  TvApiClient.reads=0;
  assert HybridGate.weight(null)==0&&HybridGate.weight(new int[9][3])==0;
  assert HybridGate.fresh(1,201,4,4)&&!HybridGate.fresh(1,202,4,4)&&!HybridGate.fresh(10,11,1,2);
  for(int[] p:z){Arrays.fill(p,256);}
  assert HybridGate.weight(z)==1;
  for(int[] p:z){p[2]=2304;assert HybridGate.weight(z)==.5;p[2]=4096;assert HybridGate.weight(z)==0;p[2]=292;assert HybridGate.weight(z)==1;}
  assert HybridGate.mix(new int[][]{{100,0,10}},new int[][]{{300,1,1}},.5)[0][0]==200;
  HybridMeasured h=new HybridMeasured(new android.content.Context(),Collections.singletonList(new RootSyncCore.Lamp(1,4,1,10)),"test");
  RgbTrace tr=new RgbTrace();tr.start(h.profile);
  try{
   z[8][0]=5000;
   assert read(h)==null&&TvApiClient.reads==0;
   z[8][0]=256;assert h.select(z,elapsedRealtime()-201)==null&&TvApiClient.reads==0;
   assert read(h)==null;
   HybridMeasured.Sample black=await(h,0);assert TvApiClient.reads>=2;
   assert h.render(black,System.nanoTime(),new int[][]{{333,333,333}},tr,z)[0][0]==0;
   TvApiClient.level=18;HybridMeasured.Sample grey=await(h,18);
   assert h.render(grey,System.nanoTime(),new int[][]{{333,333,333}},tr,z)[0][0]>6000;
   z[0][0]=5000;assert read(h)==null;
   TvApiClient.blocked=true;z[0][0]=256;
   assert read(h)==null;
   Thread.sleep(260);assert read(h)==null;
   TvApiClient.blocked=false;await(h,18);
   TvApiClient.fail=true;
   for(int j=0;j<100&&Diagnostics.failures==0;j++)Thread.sleep(5);
   assert Diagnostics.failures==1&&read(h)==null;
   int n=TvApiClient.reads;Thread.sleep(220);assert TvApiClient.reads==n;
   TvApiClient.fail=false;Thread.sleep(440);assert TvApiClient.reads>n;await(h,18);
  }finally{h.close();}
  for(int[] p:z)Arrays.fill(p,65270);
  TvApiClient.level=115;
  HybridMeasured light=new HybridMeasured(new android.content.Context(),Collections.singletonList(new RootSyncCore.Lamp(1,4,1,10)),"high");
  try{
   int[][] source={{65000,65000,65000}};
   assert light.select(z,elapsedRealtime(),source)==null;
   Thread.sleep(130);
   assert light.select(z,elapsedRealtime(),source)==null;
   int[][] grey=light.finish(new int[][]{{65000,65000,65000}},System.nanoTime(),false);
   assert grey[0][0]>53000&&grey[0][0]<55000;
   light.select(z,elapsedRealtime()-250,source);
   assert light.finish(new int[][]{{65000,65000,65000}},System.nanoTime(),false)[0][0]==65000;
  }finally{light.close();}
  int n=TvApiClient.reads;Thread.sleep(150);assert TvApiClient.reads==n&&TvApiClient.closes>=2;
 }
}
""")
   names='AirLead HybridGate HybridMeasured DirectZoneMapper DirectBorderCompensator MeasuredEdges RootSyncCore DirectColorCorrection AirColorCorrection RgbTrace SyncProfile DirectColorSmoother'.split()
   subprocess.run(['javac','-d',p,*p.glob('*.java'),*[src/(n+'.java') for n in names]],check=True)
   subprocess.run(['java','-ea','-cp',p,'local.tv.hue.Harness'],check=True,timeout=12)
