from pathlib import Path
import subprocess, tempfile, unittest

ROOT = Path(__file__).resolve().parents[1]

class LegacySources(unittest.TestCase):
    def test_auto_manual_and_invalid_frames(self):
        stubs = {
            'android/content/Context.java': '''package android.content;
public class Context {
 private final java.util.Map<String,SharedPreferences> prefs=new java.util.HashMap<>();
 public SharedPreferences getSharedPreferences(String n,int m){return prefs.computeIfAbsent(n,k->new SharedPreferences());}
 public Context getApplicationContext(){return this;}
}''',
            'android/content/SharedPreferences.java': '''package android.content;
public class SharedPreferences extends java.util.HashMap<String,String>{
 public boolean getBoolean(String n,boolean b){return b;}
 public int getInt(String n,int d){return "color_mode".equals(n)?0:Integer.parseInt(getOrDefault(n,""+d));}
 public String getString(String n,String d){return getOrDefault(n,d);}
 public SharedPreferences edit(){return this;}
 public SharedPreferences putString(String n,String v){put(n,v);return this;}
 public void apply(){}
}''',
            'android/os/Build.java': 'package android.os; public class Build {public static class VERSION {public static int SDK_INT=26;}}',
            'org/json/JSONObject.java': '''package org.json;
public class JSONObject extends java.util.HashMap<String,Object>{
 public String optString(String k){return "";} public JSONObject optJSONObject(String k){return (JSONObject)get(k);} public long optLong(String k,long d){return d;}
 public boolean has(String k){return containsKey(k);}
 public int getInt(String k){return (Integer)get(k);}
 public int length(){return size();}
 public JSONObject getJSONObject(String k){return (JSONObject)get(k);}
}''',
            'Harness.java': '''package local.tv.hue;
import android.content.Context;
import org.json.JSONObject;
class MainMenuFooter {static String fw=""; static String firmware(){return fw;} static boolean legacy; static boolean qm161(){return legacy;}}
class AirCapability {static boolean air; static boolean available(Context c){return air;}}
class QrPairingActivity {static boolean hasQr(Context c){return false;}}
class Diagnostics {
 static String bottom;
 static String id(){return "test";}
 static void error(String a,String b,Exception e){}
 static void event(String a,String b,String c){if(b.equals("direct.bottom"))bottom=c;}
}
class DirectSmoothing {static SyncProfile settings(Context c,String s){return new SyncProfile(s,c.getSharedPreferences("direct_tuning",0)::getInt);} static DirectColorSmoother create(Context c,SyncProfile config){return new DirectColorSmoother(0);}}
class TvApiClient {
 static JSONObject topology,frame;
 static boolean processed; static int failures,calls;
 TvApiClient(Context c,String id){} JSONObject readActivity(boolean context){return new JSONObject();}
 TvApiClient(Context c){} String getPower()throws java.io.IOException{return "Off";} String getAmbilightPower(){return "On";} void limitOperationTime(long t){} void openMeasuredStream(){} void closeMeasuredStream(){} void cancelMeasuredStream(){}
 JSONObject getAmbilightTopology(){return topology;}
 JSONObject readFrame(boolean p)throws java.io.IOException{calls++; if(failures-->0)throw new java.io.IOException();processed=p;return frame;}
}
public class Harness {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static JSONObject edge(int n,int index,int r,int g,int b){
  JSONObject edge=new JSONObject();
  for(int i=0;i<n;i++){
   JSONObject pixel=new JSONObject();
   pixel.put("r",i==index?r:0);pixel.put("g",i==index?g:255);pixel.put("b",i==index?b:0);
   edge.put(""+i,pixel);
  }
  return edge;
 }
 static void testBottom(int n,String mode)throws Exception{
  Context c=new Context();
  check(!JointSpace.directPositions(c).virtualBottom);
  c.getSharedPreferences("direct_tuning",0).putString("pixels",mode);
  JSONObject t=TvApiClient.topology=new JSONObject(),layer=new JSONObject();
  t.put("left",n);t.put("top",2*n+1);t.put("right",n);
  if(n==4)t.put("bottom",0); // Some firmware omits the key entirely.
  TvApiClient.frame=new JSONObject();TvApiClient.frame.put("layer1",layer);
  layer.put("left",edge(n,0,255,0,0));layer.put("top",edge(2*n+1,-1,0,0,0));
  layer.put("right",edge(n,n-1,0,0,255));
  JointSpace.refreshSides(c);
  check(JointSpace.positions(c)==511);
  check(JointSpace.directPositions(c).virtualBottom&&JointSpace.directPositions(c).allows(9));
  check(!new JointSpace.Positions(511,false).allows(9));
  AirCapability.air=true;
  JointSpace.Positions air=JointSpace.directPositions(c);
  check(air.allows(4)&&air.allows(9)&&air.airBottom&&!air.virtualBottom);
  JointSpace.rememberSides(c,new int[]{3,7,3,7});
  air=JointSpace.directPositions(c);
  check(air.allows(4)&&air.allows(9)&&air.airBottom&&!air.virtualBottom);
  JointSpace.refreshSides(c);
  check(JointSpace.positions(c)==511&&!new JointSpace.Positions(511,false).allows(9));
  JointSpace.rememberSides(c,new int[]{3,0,3,0});
  check(!JointSpace.directPositions(c).allows(9));
  JointSpace.refreshSides(c);AirCapability.air=false;
  DirectTvApiSource source=new DirectTvApiSource(c);
  java.util.List<RootSyncCore.Lamp> lamps=java.util.Collections.singletonList(new RootSyncCore.Lamp(1,9,1,6));
  String marker=source.capture();
  source.start(lamps);
  check(java.util.Arrays.equals(source.read()[0],new int[]{32768,0,32768}));
  check(!source.rawChanged());
  check(TvApiClient.processed==mode.equals("processed")&&Diagnostics.bottom.contains("virtual"));
  check(JointSpace.positions(c)==511);
  layer.put("left",edge(n,0,0,0,0));layer.put("right",edge(n,n-1,0,0,0));
  check(java.util.Arrays.equals(source.read()[0],new int[]{0,0,0}));
  check(source.rawChanged());source.read();check(!source.rawChanged());
  source.restore(marker);
  // A fresh start must respect a real bottom even if the cached topology lacked one.
  t.put("bottom",1);layer.put("bottom",edge(1,0,9,13,16));source.start(lamps);
  check(!JointSpace.directPositions(c).virtualBottom&&JointSpace.positions(c)==1023);
  check(java.util.Arrays.equals(source.read()[0],new int[]{9*257,13*257,16*257}));
  // Change the floor without restarting the stream. Processed must bypass the experiment.
  c.getSharedPreferences("direct_tuning",0).putString("black_floor_percent","1");
  check(java.util.Arrays.equals(source.read()[0],mode.equals("processed")
       ?new int[]{9*257,13*257,16*257}:new int[]{583,624,655}));
  int[][] expectedTint={{655,655,655},{540,606,655},{368,532,655},{560,614,655}};
  int index=0;
  for(String tint:new String[]{"0","40","100","33"}){
   c.getSharedPreferences("direct_tuning",0).putString("measured_tint_percent",tint);
   check(java.util.Arrays.equals(source.read()[0],mode.equals("processed")
       ?new int[]{9*257,13*257,16*257}:expectedTint[index]));
   index++;
  }
  c.getSharedPreferences("direct_tuning",0).putString("black_floor_percent","0");
  check(java.util.Arrays.equals(source.read()[0],new int[]{9*257,13*257,16*257}));
  check(Diagnostics.bottom.contains("physical"));
  // The merged source must take the profile of the resolved source, after
  // shadow tinting. A different profile or a mid-run edit must not leak in.
  source.restore(marker);
  android.content.SharedPreferences prefs=c.getSharedPreferences("direct_tuning",0);
  prefs.putString("black_floor_percent","1");
  prefs.putString("measured_tint_percent","25");
  prefs.putString("rgb_measured_saturation","0");
  prefs.putString("rgb_measured_threshold","10");
  prefs.putString("rgb_air_threshold","20");
  source.start(lamps);
  check(source.rgbTrace.threshold()==(mode.equals("processed")?0:10));
  prefs.putString("rgb_measured_saturation","100");
  check(java.util.Arrays.equals(source.read()[0],mode.equals("processed")
      ?new int[]{9*257,13*257,16*257}:new int[]{655,655,655}));
  source.restore(marker);
  source.start(lamps);
  check(java.util.Arrays.equals(source.read()[0],mode.equals("processed")
      ?new int[]{9*257,13*257,16*257}:new int[]{583,624,655}));

  layer.put("bottom",new JSONObject());
  try{source.read();throw new AssertionError("missing physical pixels");}catch(java.io.IOException expected){}
  source.restore(marker);
  t.put("top",0);t.put("bottom",0);
  try{source.start(lamps);throw new AssertionError("incomplete topology");}catch(java.io.IOException expected){}
  check(!JointSpace.directPositions(c).allows(9));source.restore(marker);
 }
 public static void main(String[] args)throws Exception{
  for(int n:new int[]{3,4})for(String mode:new String[]{"auto","measured","processed"})testBottom(n,mode);
  JointSpace.Sample m=new JointSpace.Sample(),p=new JointSpace.Sample();
  check(!m.usableForSwitch());
  m.frames=1;m.lit=1;check(!m.usableForSwitch());
  m.frames=2;check(m.usableForSwitch());
  m.lit=0;check(!m.usableForSwitch());m.frames=0;
  check(JointSpace.choose("auto",m,p)==null);
  p.frames=4;check("processed".equals(JointSpace.choose("auto",m,p)));
  check(JointSpace.choose("measured",m,p)==null);
  m.frames=4;check("measured".equals(JointSpace.choose("auto",m,p)));
  m.changes=1;check("measured".equals(JointSpace.choose("auto",m,p)));
  p.frames=0;check("measured".equals(JointSpace.choose("auto",m,p)));
  p.frames=4;m.changes=0;
  p.changes=2;check("processed".equals(JointSpace.choose("auto",m,p)));
  check("measured".equals(JointSpace.choose("measured",m,p)));
  m.changes=2;check("processed".equals(JointSpace.choose("processed",m,p)));
  m.lit=4;m.changes=0;p.lit=0;p.changes=0;
  check("measured".equals(JointSpace.choose("auto",m,p)));
  check("processed".equals(JointSpace.choose("processed",m,p)));
  check(JointSpace.blackDuringProbe("processed",m,p));
  check(!JointSpace.blackDuringProbe("measured",m,p));
  p.lit=1;check(!JointSpace.blackDuringProbe("processed",m,p));p.lit=0;
  m.frames=1;check(!JointSpace.blackDuringProbe("processed",m,p));m.frames=4;
  p.frames=0;check(!JointSpace.blackDuringProbe("processed",m,p));p.frames=4;
  m.lit=0;check(!JointSpace.blackDuringProbe("processed",m,p));
  MainMenuFooter.legacy=true;
  m.changes=0; p.changes=2;
  check("measured".equals(JointSpace.choose("auto",m,p)));
  check("processed".equals(JointSpace.choose("processed",m,p)));
  m.frames=0;check("processed".equals(JointSpace.choose("auto",m,p)));
  MainMenuFooter.legacy=false;
  for(String suffix:new String[]{"107.002","228.214"}){
   MainMenuFooter.fw="TPM231WW_R.201.100."+suffix;
   p.frames=4;p.lit=0;
   for(int n=0;n<2;n++){
    m.frames=n;m.lit=n;
    check(JointSpace.choose("auto",m,p)==null);
    check("processed".equals(JointSpace.choose("processed",m,p)));
   }
   m.frames=4;m.lit=0;
   check("measured".equals(JointSpace.choose("auto",m,p)));
   Context cached=new Context();
   cached.getSharedPreferences("zone_probe",0).putString("source","processed");
   check("measured".equals(JointSpace.resolved(cached)));
   TvApiClient.failures=2;TvApiClient.calls=0;
   check(!JointSpace.measuredProbe(cached,new int[]{1,1,1,0},"auto").usable()&&TvApiClient.calls==2);
  }
  MainMenuFooter.fw="TPM231WW_R.201.100.228.215";
  m.frames=0;check("processed".equals(JointSpace.choose("auto",m,p)));
  JSONObject t=new JSONObject();t.put("left",6);t.put("top",10);t.put("right",6);
  check(java.util.Arrays.equals(JointSpace.topology(t),new int[]{6,10,6,0}));
  check(JointSpace.positionMask(JointSpace.topology(t))==511);
  t.put("bottom",9);
  check(JointSpace.positionMask(JointSpace.topology(t))==1023);
  t.put("bottom",0);
  t.put("top",-1);try{JointSpace.topology(t);throw new AssertionError();}catch(java.io.IOException expected){}
  t.replaceAll((k,v)->0);try{JointSpace.topology(t);throw new AssertionError();}catch(java.io.IOException expected){}
 }
}'''
        }
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            for name, text in stubs.items():
                path = root / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text)
            code=ROOT/'src/local/tv/hue'
            names=('ChannelGuard','TunerWatch','SyncProfile','AirColorCorrection','RgbTrace','JointSpace','MeasuredEdges','TopZoneTrace','JointSpaceFrames','DirectTvApiSource','RootSyncCore','DirectZoneMapper',
                   'MeasuredShadows','DirectBlackLevel','EntertainmentMapping','HueStreamV2Frame',
                   'DirectColorSmoother','DirectColorCorrection','DirectBorderCompensator')
            subprocess.run(['javac','-d',folder,*[code/(name+'.java') for name in names],*root.rglob('*.java')],check=True)
            subprocess.run(['java','-cp',folder,'local.tv.hue.Harness'],check=True)
