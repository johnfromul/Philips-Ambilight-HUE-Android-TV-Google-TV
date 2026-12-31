"""Simulate JointSpace and capture the output at the production Hue adapter."""
import ast,csv,io,os,subprocess,tempfile,unittest,zipfile
from pathlib import Path
APP=Path(__file__).resolve().parents[1]
class TopZones(unittest.TestCase):
 def test_measured_to_csv(self):
  with tempfile.TemporaryDirectory() as d:
   root=Path(d)
   # Share the existing mock JointSpace, preferences and 8-bit JSON pixels.
   tree=ast.parse((APP/'tests/test_jointspace_legacy.py').read_text())
   files=ast.literal_eval(next(a.value for a in ast.walk(tree) if isinstance(a,ast.Assign) and getattr(a.targets[0],'id',None)=='stubs'))
   files['Harness.java']=files['Harness.java'].split(' static void testBottom')[0].replace('static String bottom;', 'static String bottom; static RgbTrace.Export full=new RgbTrace.Export(); static TopZoneTrace.Export report=new TopZoneTrace.Export();').replace('if(b.equals("direct.bottom"))bottom=c;', 'if(b.equals(RgbTrace.EVENT))full.add(1234,a,c);if(b.equals(TopZoneTrace.EVENT))report.add(1234,a,c);if(b.equals(TopZoneTrace.EDGES))report.addEdges(1234,a,c);').replace('new DirectColorSmoother(0)','new DirectColorSmoother(0,200)')+r"""
 static long clock;
 static void simulate(int n,int lit,boolean processed)throws Exception{
  clock=0;Context c=new Context();
  c.getSharedPreferences("direct_tuning",0).putString("pixels",processed?"processed":"measured");
  JSONObject t=TvApiClient.topology=new JSONObject(),layer=new JSONObject();
  t.put("left",9);t.put("top",n);t.put("right",9);t.put("bottom",0);
  TvApiClient.frame=new JSONObject();TvApiClient.frame.put("layer1",layer);
  layer.put("left",edge(9,-1,0,0,0));layer.put("right",edge(9,-1,0,0,0));
  JSONObject top=new JSONObject();layer.put("top",top);
  for(int i=n-1;i>=0;i--){
   JSONObject p=new JSONObject();int x=i<lit?1:0;
   p.put("r",255*x);p.put("g",242*x);p.put("b",210*x);top.put(""+i,p);
  }
  DirectTvApiSource src=new DirectTvApiSource(c);
  java.util.List<RootSyncCore.Lamp> lamps=java.util.Collections.singletonList(new RootSyncCore.Lamp(6,4,1,10));
  EntertainmentMapping.Entry[] map={new EntertainmentMapping.Entry(0,1,10)};
  RootSyncLights lights=new RootSyncLights(new RootSyncLights.Restorer(){
    public String capture(int id){return "";} public void restore(int id,String value){}
  },new RootSyncLights.Stream(){
    public void validate(java.util.List<RootSyncCore.Lamp> l,EntertainmentMapping.Entry[] m){}
    public void start(){}public void stop(){}
    public void send(EntertainmentMapping.Entry[] m,int[][] p){
      if(n==28&&lit==8){
       int[] expected=clock==0?new int[]{37448,35540,30840}:new int[]{65535,0,0};
       check(java.util.Arrays.equals(p[0],expected));
      }
    }
  },map);
  boolean[] holding={false}; lights.holdWhen(()->holding[0]);
  lights.traceRgb(src.rgbTrace,"abcdef12");
  lights.traceTop(src.trace,"abcdef12",lamps);
  src.start(lamps);lights.applyFrame(lamps,src.read());lights.applyFrame(lamps,src.read());
  if(n==28&&lit==8){
   // The mock stream asserts the last exact RGB16 triplet on every call.
   // Replay must not advance any traces, smoothing, black gate or calibration.
   holding[0]=true;
   for(int i=0;i<190;i++)lights.applyFrame(lamps,new int[][]{{0,0,0}});
   holding[0]=false;
  }
  if(n==28&&lit==8&&!processed){
   for(int i=0;i<8;i++){
    top.getJSONObject(""+i).put("g",0);
    top.getJSONObject(""+i).put("b",0);
   }
   for(int i=1;i<=3;i++){clock=i*500000000L;src.read();}
   clock=2000000000L;lights.applyFrame(lamps,src.read());
   top.getJSONObject("27").put("g",1);
   clock+=1000000L;src.read();
  }
 }
 public static void main(String[] args)throws Exception{
  simulate(28,8,false);simulate(28,28,false);simulate(28,0,false);simulate(8,8,false);simulate(28,8,true);
  try(java.util.zip.ZipOutputStream zip=new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(args[0]))){
   Diagnostics.full.write(zip,new StringBuilder());
   Diagnostics.report.write(zip,new StringBuilder());
  }
 }
}
"""
   files['android/os/SystemClock.java']='package android.os; public class SystemClock {public static long elapsedRealtime(){return 0;}}'
   files['android/util/Log.java']='package android.util; public class Log {public static int i(String t,String m){return 0;}}'
   files['Adapters.java']='''package local.tv.hue;
class HueLightRestorer{String capture(int id){return "";}void restore(int i,String s){}}
class HueEntertainmentSession{
 void verifyMapping(java.util.List<RootSyncCore.Lamp> l,EntertainmentMapping.Entry[] m){}
 void start(){}void close(){} boolean send(EntertainmentMapping.Entry[] m,int[][] rgb){return true;}}
class LampCalibration{CalibrationPreview apply(java.util.List<RootSyncCore.Lamp> l,int[][] rgb){return null;}}
class CalibrationPreview{long sequence; String operation;String detail(){return "";}}
'''
   for name,code in files.items():
    p=root/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(code)
   src=APP/'src/local/tv/hue'
   names='ChannelGuard TunerWatch SyncProfile AirColorCorrection RgbTrace MeasuredShadows JointSpace MeasuredEdges TopZoneTrace JointSpaceFrames DirectTvApiSource RootSyncCore DirectZoneMapper DirectColorSmoother DirectColorCorrection DirectBorderCompensator RootSyncLights DirectBlackLevel EntertainmentMapping HueStreamV2Frame'.split()
   # Advance the source and adapter together without waiting on the wall clock.
   for name in ['DirectTvApiSource','RootSyncLights']:
    names.remove(name)
    (root/(name+'.java')).write_text((src/(name+'.java')).read_text().replace('System.nanoTime()','Harness.clock'))
   subprocess.run(['javac','-d',d,*[src/(n+'.java') for n in names],*root.rglob('*.java')],check=True)
   dest=root/'report.zip'
   subprocess.run(['java','-cp',d,'local.tv.hue.Harness',dest],check=True)
   with zipfile.ZipFile(dest) as z:
    rows=list(csv.DictReader(io.StringIO(z.read('measured-top.csv').decode()),delimiter=';'))
    edges=list(csv.DictReader(io.StringIO(z.read('measured-edges.csv').decode()),delimiter=';'))
    zones=list(csv.DictReader(io.StringIO(z.read('rgb-zones.csv').decode()),delimiter=';'))
    lamps=list(csv.DictReader(io.StringIO(z.read('rgb-lights.csv').decode()),delimiter=';'))
   self.assertEqual(len(zones),6)
   self.assertEqual(len(lamps),6)
   self.assertEqual(zones[-1]['source'],'processed')
   self.assertEqual(zones[-1]['top_rgb8_hex'],'FFF2D2'*8+'000000'*20)
   self.assertEqual(zones[0]['left_rgb8_hex'],'00FF00'*9)
   self.assertEqual(lamps[0]['position'],'T')
   self.assertEqual(lamps[0]['smoothed16_r'],'18724')
   self.assertEqual(lamps[0]['output16_r'],'37448')
   self.assertEqual(lamps[0]['dtls_sent'],'1')
   self.assertEqual(len(edges),7)  # Processed must never enter the Measured detector.
   self.assertEqual(edges[0]['top_raw_rgb_hex'],'FFF2D2'*8+'000000'*20)
   self.assertEqual(edges[0]['left_raw_rgb_hex'],'00FF00'*9)
   self.assertEqual(edges[0]['right_declared'],'9')
   self.assertEqual(edges[0]['top_used'],'28')  # two immediate reads are insufficient
   self.assertEqual(edges[0]['bottom_raw_rgb_hex'],'')
   self.assertEqual(edges[0]['session'],'abcdef12')
   self.assertEqual([x['top_used'] for x in edges[:4]],['28','28','8','28'])
   self.assertEqual(len(rows),5)
   self.assertEqual(rows[1]['mean16_r'],'18724')
   self.assertEqual(rows[1]['mapped16_r'],'65535')
   self.assertEqual(rows[1]['output16_r'],'65535')
   self.assertEqual([r['nonblack'] for r in rows],['8','8','28','0','8'])
   self.assertEqual([rows[0]['top_%d_r8'%i] for i in range(28)],['255']*8+['0']*20)
   self.assertEqual(rows[4]['top_27_b8'],'')
   self.assertEqual([rows[0]['mapped16_'+c] for c in 'rgb'],['18724','17770','15420'])
   self.assertEqual([rows[0]['output16_'+c] for c in 'rgb'],['37448','35540','30840'])
   self.assertEqual(rows[3]['output16_r'],'0')
   self.assertEqual(rows[0]['dtls_sent'],'true')
