import pathlib
import tempfile
import subprocess
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1] / "src/local/tv/hue"
HARNESS = r"""
package local.tv.hue;
import java.util.Arrays;
public class NeutralHarness {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static int[] apply(int[] p,double strength){
  return DirectColorCorrection.apply(new int[][]{p},strength)[0];
 }
 static int[] grey(int v){return new int[]{v,v,v};}
 static void greyCheck(){
  for(int n=0;n<65536;n++){
   int[] p=grey(n);
   for(double gain:new double[]{.5,.75,1})
    check(Arrays.equals(p,apply(p,gain)));
  }
  for(int[] p:new int[][]{{118,59,118},{794,614,794},{1028,771,1028},{211,177,211},{186,182,186},{60,50,60}}){
   check(Arrays.equals(grey(p[0]),apply(p,.5)));
   check(Arrays.equals(grey(p[0]),apply(p,.75)));
   check(Arrays.equals(p,apply(p,0)));
  }
  for(double strength:new double[]{.5,.75}){
   int[] last=grey(40000);
   for(int c=0;c<=16000;c++){
    int[] p={40000,40000-c,40000-c/2};
    int[] q=apply(p,strength);
    if(c<=2400)check(Arrays.equals(p,q));
    for(int i=0;i<3;i++)check(Math.abs(q[i]-last[i])<=7);
    last=q;
   }
  }
  for(int n=2;n<2500;n++){
   int[] p={n,n-1,n};
   int[] q=apply(p,.5);
   if(n<=1285)check(Arrays.equals(q,grey(n)));
   if(n>=2056)check(Arrays.equals(q,p));
   check(q[1]==n||q[1]==n-1);
  }
  for(int[] p:new int[][]{{130,0,0},{0,350,0},{0,0,670},{65200,0,0}}){
   check(Arrays.equals(p,apply(p,.5)));
  }
  int[] tint={60000,58000,58000};
  check(Arrays.equals(tint,apply(tint,.75)));
  int[] pale={65535,56000,55000};
  int[] corrected=apply(pale,.5);
  check(!Arrays.equals(pale,corrected)&&corrected[0]>63000);
 }
 static void gateCheck(){
  DirectBlackLevel gate=new DirectBlackLevel();
  EntertainmentMapping.Entry[] map={new EntertainmentMapping.Entry(9,2,6),
                                     new EntertainmentMapping.Entry(3,1,10)};
  int[][] pixels=new int[10][3];
  int[] seq={0,1,11,63,64,65,90,95,96,95,83,65,64,66,95,96,65535,0};
  boolean[] open={false,false,false,false,false,false,false,false,true,true,true,true,false,false,false,true,true,false};
  for(int i=0;i<seq.length;i++){
   pixels[0]=new int[]{seq[i],0,0};
   pixels[1]=grey(159);
   gate.apply(map,pixels);
   HueStreamV2Frame.Channel[] ch=EntertainmentMapping.channels(map,pixels);
   check(ch[1].red==(open[i]?seq[i]:0)&&ch[1].green==0&&ch[1].blue==0);
   check(ch[0].red==0);
  }
  pixels[1]=grey(160);gate.apply(map,pixels);
  check(EntertainmentMapping.channels(map,pixels)[0].green==96);
  pixels[1]=grey(140);gate.apply(map,pixels);check(pixels[1][0]==140);
  gate.reset();pixels[1]=grey(140);gate.apply(map,pixels);check(pixels[1][0]==0);
  for(int level=1;level<=10;level++){
   gate.reset();
   EntertainmentMapping.Entry[] one={new EntertainmentMapping.Entry(0,1,level)};
   for(int n=2000;n>=0;n--){
    pixels[0]=grey(n);
    gate.apply(one,pixels);
    HueStreamV2Frame.Channel c=EntertainmentMapping.channels(one,pixels)[0];
    check(c.red==c.green&&c.green==c.blue&&(c.red==0||c.red>64));
   }
  }
 }
 static void floorCheck(){
  DirectBlackLevel gate=new DirectBlackLevel();
  int[][] pixels=new int[10][3];
  for(int brightness=1;brightness<=10;brightness++){
   EntertainmentMapping.Entry[] map={new EntertainmentMapping.Entry(9,2,brightness)};
   for(int percent=1;percent<=10;percent++){
    int floor=Math.round(65535*percent/100f);
    pixels[0]=grey(1);pixels[1]=grey(0);
    gate.apply(map,pixels,percent);
    int scaled=EntertainmentMapping.scale(floor,brightness);
    HueStreamV2Frame.Channel out=EntertainmentMapping.channels(map,pixels)[0];
    check(out.red==scaled&&out.green==scaled&&out.blue==scaled&&out.id==9);
    check(pixels[0][0]==1);
    for(int n=0;n<=floor+1;n++){
     pixels[1]=new int[]{n,n/2,0};
     gate.apply(map,pixels,percent);
     check(pixels[1][0]==Math.max(n,floor));
     check(pixels[1][0]-pixels[1][2]==n&&pixels[1][1]-pixels[1][2]==n/2);
    }
    pixels[1]=new int[]{65430,270,9};gate.apply(map,pixels,percent);
    check(Arrays.equals(pixels[1],new int[]{65430,270,9}));
   }
  }
 }
 static void liveCheck(){
  DirectBlackLevel gate=new DirectBlackLevel();
  int[][] pixels=new int[10][3];
  EntertainmentMapping.Entry[] map={new EntertainmentMapping.Entry(1,1,6),new EntertainmentMapping.Entry(0,2,10)};
  int[] levels={0,2,3,2,0,10,-1,11,2147483647};
  int[] expected={0,787,1180,787,0,3932,0,0,0};
  for(int i=0;i<levels.length;i++){
   pixels[0]=grey(0);pixels[1]=new int[]{60000,0,0};
   gate.apply(map,pixels,levels[i]);
   HueStreamV2Frame.Channel[] out=EntertainmentMapping.channels(map,pixels);
   check(out[0].red==expected[i]&&out[0].red==out[0].blue);
   check(out[1].red==60000&&out[1].green==0&&out[1].blue==0);
  }
  pixels[0]=grey(0);gate.apply(map,pixels,3);
  pixels[0]=grey(120);gate.apply(map,pixels,0);check(pixels[0][0]==0);
 }
 public static void main(String[] args){
  if("floor".equals(args[0])){floorCheck();return;}
  if("live".equals(args[0])){liveCheck();return;}
  if("grey".equals(args[0]))greyCheck();else gateCheck();
 }
}
"""

class NeutralTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        tmp = tempfile.TemporaryDirectory()
        cls.addClassCleanup(tmp.cleanup)
        cls.work = tmp.name
        source = pathlib.Path(tmp.name) / "NeutralHarness.java"
        source.write_text(HARNESS)
        files = ['DirectColorCorrection', 'DirectBlackLevel', 'EntertainmentMapping', 'HueStreamV2Frame']
        subprocess.run(['javac', '-d', tmp.name, *[str(ROOT / (f+'.java')) for f in files], str(source)], check=True)

    def test_neutral_axis_and_transition(self):
        subprocess.run(['java', '-cp', self.work, 'local.tv.hue.NeutralHarness', 'grey'], check=True)

    def test_per_lamp_low_level_hysteresis_after_scaling(self):
        subprocess.run(['java', '-cp', self.work, 'local.tv.hue.NeutralHarness', 'gate'], check=True)

    def test_floor_respects_lamp_levels_and_colour_transitions(self):
        subprocess.run(['java', '-cp', self.work, 'local.tv.hue.NeutralHarness', 'floor'], check=True)

    def test_floor_updates_and_returns_to_black(self):
        subprocess.run(['java', '-cp', self.work, 'local.tv.hue.NeutralHarness', 'live'], check=True)
