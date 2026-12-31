from pathlib import Path
import tempfile, subprocess, unittest

SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
HARNESS="""package local.tv.hue;
import java.util.*;
public class ShadowCheck {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static int[] floor(int[] p,int percent){
  int[][] pixels=new int[10][3];
  pixels[0]=p.clone();
  EntertainmentMapping.Entry[] map={new EntertainmentMapping.Entry(0,1,6)};
  new DirectBlackLevel().apply(map,pixels,percent);
  HueStreamV2Frame.Channel v=EntertainmentMapping.channels(map,pixels)[0];
  return new int[]{v.red,v.green,v.blue};
 }
 static int[] shade(int[] p,int percent){
  int[] corrected=DirectColorCorrection.apply(new int[][]{p})[0];
  return floor(MeasuredShadows.fade(p,corrected,percent,40),percent);
 }
 static void dark(){
  for(int percent:new int[]{1,2,3,10}){
   int[] black=shade(new int[3],percent);
   check(black[0]==black[1]&&black[1]==black[2]&&black[0]>0);
   for(int[] p:new int[][]{{14,14,14},{6,7,7},{0,0,1},{0,3,0},{10,11,11}}){
    int[] raw=Arrays.stream(p).map(c->c*257).toArray();
    check(Arrays.equals(black,shade(raw,percent)));
    check(MeasuredShadows.fade(raw,raw,0,40)==raw);
   }
  }
 }
 static void tint(){
  check(Arrays.equals(shade(new int[]{3598,4883,3598},1),new int[]{329,393,343}));
  check(Arrays.equals(shade(new int[]{0,19*257,0},1),new int[]{236,393,236}));
  for(int p=0;p<=40*257;p++){
   int[] input={p/2,p,p/4};
   int[] result=MeasuredShadows.fade(input,input,1,40);
   check(result[1]>=result[0]&&result[0]>=result[2]);
   if(p<=3*257)check(result[1]==result[2]);
   if(p>=12*257&&p<=19*257)check(result[1]==655&&result[2]<result[0]);
   if(p==40*257)check(Arrays.equals(input,result));
  }
 }
 static void slider(){
  check(MeasuredShadows.DEFAULT_TINT==25);
  for(int bad:new int[]{-1,101,Integer.MIN_VALUE,Integer.MAX_VALUE})
   check(MeasuredShadows.tintPercent(bad)==25);
  int[] green={0,19*257,0}, grey={3600,3600,3600}, black={0,0,0}, sand={52000,41000,15000};
  for(int value=0;value<=100;value++){
   check(MeasuredShadows.tintPercent(value)==value);
   int[] out=MeasuredShadows.fade(green,green,1,value);
   check(out[1]==655&&out[0]==out[2]&&Math.abs(out[0]-655*(100-value)/100.0)<0.501);
   check(MeasuredShadows.fade(green,green,0,value)==green);
   check(MeasuredShadows.fade(sand,sand,1,value)==sand);
   for(int[] raw:new int[][]{black,grey}){
    int[] lamp=floor(MeasuredShadows.fade(raw,raw,1,value),1);
    check(Arrays.equals(lamp,new int[]{393,393,393}));
   }
  }
 }
 static void ramp(){
  for(int f:new int[]{1,2,3,10}){
   int last=0;
   for(int p=0;p<=65535;p++){
    int[] a={p,p,p}, out=MeasuredShadows.fade(a,a,f,40);
    int v=Math.max(out[0],DirectBlackLevel.floor16(f));
    check(out[0]==out[1]&&out[1]==out[2]&&v>=last&&(p==0||v-last<=4));
    if(p>=40*257)check(out==a);
    last=v;
   }
  }
 }
 static void mix(){
  int[] base={1588,4001,4044};
  int[][] top=new int[8][3];
  top[0]=top[7]=new int[]{22,22,15};top[1]=top[6]=new int[]{3,11,13};
  int[] l=MeasuredShadows.mix(base,3,top), r=MeasuredShadows.mix(base,5,top);
  check(Arrays.equals(l,r)&&l[0]<base[0]&&l[2]>l[1]);
  for(int i=0;i<10;i++)if(i!=3&&i!=5)check(MeasuredShadows.mix(base,i,top)==base);
  check(MeasuredShadows.mix(base,3,new int[7][3])==base);
  top[1]=top[0];check(MeasuredShadows.mix(base,3,top)==base);
  top[1]=new int[]{0,0,0};check(MeasuredShadows.mix(base,3,top)==base);
  top[1]=new int[]{10,255,170};check(MeasuredShadows.mix(base,3,top)==base);
 }
 static void range(){
  Random random=new Random(909);
  for(int i=0;i<20000;i++){
   int[] raw=new int[3];int[][] top=new int[8][3];
   for(int c=0;c<3;c++){
    raw[c]=random.nextInt(i%2==0?65536:11000);
    for(int[] px:top)px[c]=random.nextInt(42);
   }
   int[] original=raw.clone();
   int[] adjusted=MeasuredShadows.mix(raw,5,top);
   int[] corrected=DirectColorCorrection.apply(new int[][]{adjusted})[0];
   int[] out=MeasuredShadows.fade(adjusted,corrected,1,40);
   check(MeasuredShadows.fade(adjusted,corrected,0,40)==corrected);
   check(Arrays.equals(raw,original));
   for(int v:out)check(v>=0&&v<=65535);
   if(Arrays.stream(raw).max().getAsInt()>=40*257)check(adjusted==raw&&out==corrected);
  }
 }
 public static void main(String[] args){
  switch(args[0]){
   case "slider": slider();break;
   case "dark": dark();break;
   case "tint": tint();break;
   case "ramp": ramp();break;
   case "mix": mix();break;
   case "range": range();break;
   default: throw new AssertionError();
  }
 }
}
"""
class MeasuredShadowsTests(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  folder=tempfile.TemporaryDirectory()
  cls.addClassCleanup(folder.cleanup)
  cls.path=folder.name
  harness=Path(cls.path)/'ShadowCheck.java'
  harness.write_text(HARNESS)
  names=['MeasuredShadows','DirectBlackLevel','DirectColorCorrection','EntertainmentMapping','HueStreamV2Frame']
  subprocess.run(['javac','-d',cls.path,*[SRC/(n+'.java') for n in names],harness],check=True)
 def run_case(self,case):
  subprocess.run(['java','-cp',self.path,'local.tv.hue.ShadowCheck',case],check=True)
 def test_manual_tint_range(self): self.run_case("slider")
 def test_neutral_floor(self): self.run_case('dark')
 def test_40_percent_tint(self): self.run_case('tint')
 def test_all_gray_levels(self): self.run_case('ramp')
 def test_adaptive_mix(self): self.run_case('mix')
 def test_bounds_and_bright(self): self.run_case('range')
