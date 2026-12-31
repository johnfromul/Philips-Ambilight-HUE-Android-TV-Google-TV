from pathlib import Path
import tempfile,unittest,subprocess
SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
class AirColor(unittest.TestCase):
 def test_modes_and_export(self):
  with tempfile.TemporaryDirectory() as td:
   harness=Path(td)/'AirTest.java'
   harness.write_text(r"""package local.tv.hue;
import java.util.*;
import java.util.zip.*;
import java.io.*;
class AirTest {
 static int peak(int[] v){return Math.max(v[0],Math.max(v[1],v[2]));}
 public static void main(String[] args)throws Exception{
  Map<String,Integer> p=new HashMap<>();
  assert new SyncProfile("air",p::getOrDefault).airCorrection==0;
  p.put("rgb_air_correction",7);
  assert new SyncProfile("air",p::getOrDefault).airCorrection==0;
  p.put("rgb_air_correction",1);
  p.put("rgb_measured_correction",2);
  assert new SyncProfile("measured",p::getOrDefault).airCorrection==0;
  assert new SyncProfile("processed",p::getOrDefault).airCorrection==0;
  SyncProfile profile=new SyncProfile("air",p::getOrDefault);
  p.put("rgb_air_correction",2);
  assert profile.airCorrection==1 && new SyncProfile("air",p::getOrDefault).airCorrection==2;
  int[][] in={{0,65535,45773},{65535,53775,24086},{65535,50115,38550},{0,33713,24778}};
  assert AirColorCorrection.apply(in,0)==in;
  int[][] mild=AirColorCorrection.apply(in,1),strong=AirColorCorrection.apply(in,2);
  assert Arrays.equals(mild[0],new int[]{0,65535,63559});
  assert Arrays.equals(mild[3],new int[]{0,33713,32820});
  assert Arrays.equals(strong[1],new int[]{65535,64359,61390});
  assert strong[1][2]>mild[1][2] && mild[1][2]>in[1][2];
  assert Arrays.equals(mild[2],in[2]) && !Arrays.equals(strong[2],in[2]);
  int[][] locked={{0,0,0},{512,401,280},{0,65535,65535},{65535,65535,0},{65535,0,0},{0,65535,0},{0,0,65535},{41003,41003,41003}};
  for(int mode=1;mode<=2;mode++){
   assert Arrays.deepEquals(locked,AirColorCorrection.apply(locked,mode));
   Random gen=new Random(157);
   for(int i=0;i<100000;i++){
    int[] a={gen.nextInt(65536),gen.nextInt(65536),gen.nextInt(65536)},old=a.clone();
    int[] b=AirColorCorrection.apply(new int[][]{a},mode)[0];
    assert Arrays.equals(a,old) && peak(a)==peak(b) && b[0]>=0 && b[1]>=0 && b[2]>=0;
   }
  }
  RgbTrace t=new RgbTrace(); t.start(profile);
  int[][] out=t.process(0,null,new int[10][3],in,in,in,mild,false,false,profile.airCorrection);
  t.outputs(true,false,0);
  t.lamp(0,22,4,0,10,out[0],out[0],false,out[0]);
  RgbTrace.Export e=new RgbTrace.Export();e.add(100,"sid",t.finish(1));
  String view=RgbTrace.snapshot(k->k.equals("air_correct_title")?"Air correction":k.equals("color_normal")?"Standard":k);
  assert view.contains("Air correction Standard")&&!view.contains("{"):view;
  assert RgbTrace.snapshot(k->"DE_"+k).contains("DE_air_correct_title DE_color_normal");
  try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(args[0]))){e.write(zip,new StringBuilder());}
 }
}""")
   deps=['AirColorCorrection','SyncProfile','RgbTrace']
   subprocess.run(['javac','-d',td,harness,*[SRC/(x+'.java') for x in deps]],check=True)
   dest=Path(td)/'export.zip'
   subprocess.run(['java','-ea','-cp',td,'local.tv.hue.AirTest',dest],check=True)
   import csv,zipfile,io
   with zipfile.ZipFile(dest) as z:
    def row(n):return next(csv.DictReader(io.StringIO(z.read('rgb-'+n+'.csv').decode()),delimiter=';'))
    self.assertEqual(row('zones')['correction_mode'],'1')
    light=row('lights')
    self.assertEqual([light[x+'16_b']for x in ['gain','corrected','output']],['45773','63559','63559'])
