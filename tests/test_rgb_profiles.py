"""Test57r. Verify independent settings, gate and CSV with a full Air frame."""
import csv, io, subprocess, tempfile, unittest, zipfile
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / 'src/local/tv/hue'

class RGBProfiles(unittest.TestCase):
 def test_profiles_and_air(self):
  with tempfile.TemporaryDirectory() as tmp:
   root=Path(tmp)
   harness=root/'TestRGB.java'
   harness.write_text(r"""package local.tv.hue;
import java.util.*;
import java.util.zip.*;
class TestRGB {
 public static void main(String[] args) throws Exception {
  Map<String,Integer> prefs=new HashMap<>();
  prefs.put("source_gain",150);
  prefs.put("rgb_air_gain",100);
  prefs.put("rgb_air_threshold",10);
  prefs.put("rgb_measured_gamma",80);
  prefs.put("rgb_processed_saturation",0);
  SyncProfile air=new SyncProfile("air",prefs::getOrDefault);
  SyncProfile measured=new SyncProfile("measured",prefs::getOrDefault);
  SyncProfile processed=new SyncProfile("processed",prefs::getOrDefault);
  assert air.gain==100 && measured.gain==150 && processed.gain==150;
  assert air.threshold==10 && measured.threshold==0 && processed.threshold==0;
  int[][] in={{0,0,0},{65535,65535,65535},{0,1000,2000}};
  assert air.adjust(in)==in;
  int[][] bright=measured.adjust(in);
  assert Arrays.equals(bright[0],in[0]) && Arrays.equals(bright[1],in[1]);
  assert bright[2][2]>2000 && Math.abs(2*bright[2][1]-bright[2][2])<=1 && bright[2][0]==0;
  assert Arrays.equals(processed.adjust(in)[2],new int[]{2000,2000,2000});
  DirectBlackLevel gate=new DirectBlackLevel();
  EntertainmentMapping.Entry[] map={new EntertainmentMapping.Entry(1,1,5)};
  assert gate.apply(map,new int[][]{{1300,0,0}},0,air.threshold)==1;
  assert gate.apply(map,new int[][]{{1340,0,0}},0,air.threshold)==1;
  assert gate.apply(map,new int[][]{{1400,0,0}},0,air.threshold)==0;
  assert gate.apply(map,new int[][]{{1340,0,0}},0,air.threshold)==0;
  assert gate.apply(map,new int[][]{{1300,0,0}},0,air.threshold)==1;
  int[][] black={{0,0,0}};
  gate.apply(map,black,1,air.threshold);assert black[0][0]==655;
  gate.reset();assert gate.apply(map,new int[][]{{192,0,0}},0,0)==0;
  assert gate.apply(map,new int[][]{{128,0,0}},0,0)==1;

  RgbTrace t=new RgbTrace(); t.start(air);
  int[][] zones=new int[10][3];
  t.process(0,null,zones,zones,zones,zones,zones,false,false,0);
  for(int i=0;i<10;i++)zones[i]=new int[]{i,0,65535-i};
  int[][] out=t.process(1,null,zones,zones,zones,zones,zones,false,false,0);
  assert t.pending();
  t.outputs(true,false,0);
  for(int i=9;i>=0;i--)t.lamp(i,100+i,i,9-i,10,out[i],out[i],false,out[i]);
  RgbTrace.Export export=new RgbTrace.Export();
  String row=t.finish(2);
  assert !t.pending();
  export.add(2000,"abcdef12",row);
  export.add(2000,"abcdef12","=BAD"+row);
  t.process(150000000,null,zones,zones,zones,zones,zones,false,false,0);
  assert !t.pending();
  t.process(300000000,null,zones,zones,zones,zones,zones,false,false,0);
  assert t.pending();
  t.outputs(false,true,0);
  t.lamp(0,100,0,9,10,out[0],out[0],false,out[0]);
  export.add(2300,"abcdef12",t.finish(300000001));
  try(ZipOutputStream zip=new ZipOutputStream(new java.io.FileOutputStream(args[0]))){
   export.write(zip,new StringBuilder());
  }
 }
}
""")
   classes=['SyncProfile','AirColorCorrection','RgbTrace','DirectBlackLevel','EntertainmentMapping','HueStreamV2Frame']
   subprocess.run(['javac','-d',tmp,harness,*[SRC/(x+'.java') for x in classes]],check=True)
   dest=root/'rgb.zip'
   subprocess.run(['java','-ea','-cp',tmp,'local.tv.hue.TestRGB',dest],check=True)
   with zipfile.ZipFile(dest) as z:
    def read(name):
     return list(csv.DictReader(io.StringIO(z.read(name).decode()),delimiter=';'))
    zones=read('rgb-zones.csv')
    lights=read('rgb-lights.csv')
   self.assertEqual(len(zones),2)
   self.assertEqual(len(lights),11)
   self.assertEqual(zones[0]['air_rgb16_hex'],''.join(f'{i:04X}0000{65535-i:04X}' for i in range(10)))
   self.assertEqual(zones[0]['top_rgb8_hex'],'')
   for i,angle in enumerate('B R1 R2 R3 R4 T L4 L3 L2 L1'.split()):
    self.assertEqual(lights[i]['position'],angle)
    self.assertEqual(lights[i]['light'],str(109-i))
    self.assertEqual(lights[i]['output16_r'],str(9-i))
    self.assertEqual(lights[i]['channel'],str(i))
    self.assertEqual(lights[i]['sample'],zones[0]['sample'])
   self.assertEqual(lights[-1]['dtls_sent'],'0')
   self.assertEqual(lights[-1]['preview'],'1')
   self.assertEqual(lights[-1]['sample'],'2')

 def test_snapshot_uses_current_ui_language(self):
  with tempfile.TemporaryDirectory() as tmp:
   root=Path(tmp)
   context=root/'Context.java'
   context.write_text("""package android.content;
public class Context {
 public java.util.Locale locale;
 public Context(String language){locale=java.util.Locale.forLanguageTag(language);}
 public Context getResources(){return this;}
 public Context getConfiguration(){return this;}
}""")
   harness=root/'SnapshotTest.java'
   harness.write_text(r"""package local.tv.hue;
import android.content.Context;
class SnapshotTest {
 static String read(String language){
  Context c=new Context(language);
  return RgbTrace.snapshot(key->DirectText.get(c,key));
 }
 public static void main(String[] args){
  RgbTrace t=new RgbTrace();
  t.start(new SyncProfile("measured",(k,d)->d));
  assert read("fr").isEmpty();
  int[][][] sides={{{1,2,3}},{{4,5,6}},{{7,8,9}},{{10,11,12}}};
  t.process(0,sides,null,sides[0],sides[0],sides[0],sides[0],false,false,0);
  t.outputs(false,true,0);
  t.finish(1);
  String[][] labels={
   {"cs","náhled","Vstup z TV","Vlevo","Nahoře","Vpravo","Dole"},
   {"en","preview","TV input","Left","Top","Right","Bottom"},
   {"de","Vorschau","Eingangssignal vom TV","Links","Oben","Rechts","Unten"},
   {"fr","aperçu","Signal du téléviseur","Gauche","Haut","Droite","Bas"},
   {"es","vista previa","Señal del televisor","Izquierda","Arriba","Derecha","Abajo"},
   {"pl","podgląd","Sygnał z telewizora","Lewo","Góra","Prawo","Dół"}
  };
  for(String[] l:labels){
   String expected="measured   RGB16   Hue —   "+l[1]+"\n\n"+l[2]+" · JointSpace RGB8"
    +"\n"+l[3]+" 0   1,2,3\n"+l[4]+" 0   4,5,6\n"+l[5]+" 0   7,8,9\n"+l[6]+" 0   10,11,12";
   assert read(l[0]).equals(expected):read(l[0]);
  }
  assert read("en").equals(read("it"));
  t.start(new SyncProfile("air",(k,d)->d));
  t.process(0,null,sides[0],sides[0],sides[0],sides[0],sides[0],false,false,0);
  t.outputs(true,false,0);
  t.finish(1);
  assert read("fr").equals("air   RGB16   Hue ✓   Correction des couleurs Air Désactivée   Compression des hautes lumières Désactivée\n\nSignal du téléviseur · Air RGB16\nL1   1,2,3"):read("fr");
 }
}""")
   subprocess.run(['javac','-encoding','UTF-8','-d',tmp,context,harness,
                   *[SRC/(x+'.java') for x in ('SyncProfile','AirColorCorrection','RgbTrace','DirectText','SetupStrings')]],check=True)
   subprocess.run(['java','-ea','-cp',tmp,'local.tv.hue.SnapshotTest'],check=True)
