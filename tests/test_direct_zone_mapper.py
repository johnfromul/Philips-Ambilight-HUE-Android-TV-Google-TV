import pathlib
import subprocess
import tempfile
import unittest

ROOT=pathlib.Path(__file__).resolve().parents[1]
HARNESS=r'''package local.tv.hue;
import java.util.Arrays;
public class ZoneHarness {
 static void eq(int[] actual,int r,int g,int b){if(!Arrays.equals(actual,new int[]{r,g,b}))throw new AssertionError(Arrays.toString(actual));}
 public static void main(String[] args){
  int[][] left={{0,0,0},{90,30,0},{180,60,0}};
  int[][] top={{0,0,0},{0,100,0},{0,200,0}};
  int[][] right={{0,0,30},{0,0,90},{0,0,150},{0,0,210}};
  int[][] bottom={{100,0,0},{120,0,0}};
  eq(DirectZoneMapper.map(0,left,top,right,bottom,false),0,0,0);
  eq(DirectZoneMapper.map(1,left,top,right,bottom,false),60*257,20*257,0);
  eq(DirectZoneMapper.map(3,left,top,right,bottom,false),180*257,60*257,0);
  eq(DirectZoneMapper.map(4,left,top,right,bottom,false),0,100*257,0);
  eq(DirectZoneMapper.map(5,left,top,right,bottom,false),0,0,30*257);
  eq(DirectZoneMapper.map(8,left,top,right,bottom,false),0,0,210*257);
  eq(DirectZoneMapper.map(9,left,top,right,bottom),110*257,0,0);
  // With different side and upper colors, upper corner lights use a broad upper contribution.
  int[][] red={{200,0,0},{200,0,0},{200,0,0}},blue={{0,0,200},{0,0,200}};
  int[] l=DirectZoneMapper.map(3,blue,red,blue,bottom),r=DirectZoneMapper.map(5,blue,red,blue,bottom);
  eq(l,43690,0,7710);eq(r,43690,0,7710);
  // Upper lamps on both sides stay symmetric, and legacy and no-top fallbacks remain available.
  eq(DirectZoneMapper.map(3,blue,new int[0][],blue,bottom),0,0,51400);
  eq(DirectZoneMapper.map(5,blue,red,blue,bottom,false),0,0,51400);
  // L3/R3 favor the upper band on a three-zone side, independently of the other side.
  int[] warm={240,0,0},cool={0,0,240};
  for(boolean reverse:new boolean[]{false,true}){
   int[] high=reverse?cool:warm,low=reverse?warm:cool;
   int[][] a={low,low,high},b={high,low,low},t={high,high};
   int[] expected=reverse?new int[]{15*257,0,225*257}:new int[]{225*257,0,15*257};
   if(!Arrays.equals(DirectZoneMapper.map(2,a,t,right,bottom,false),expected)
      ||!Arrays.equals(DirectZoneMapper.map(6,blue,t,b,bottom,false),expected)
      ||!Arrays.equals(DirectZoneMapper.map(2,a,null,b,bottom,true),expected))throw new AssertionError("three bands");
   int[] m=DirectZoneMapper.map(2,a,t,b,bottom,true);
   if(!Arrays.equals(m,DirectZoneMapper.map(6,a,t,b,bottom,true))
      ||m[reverse?2:0]!=(int)Math.round((225+15*.85*8/27)*257))throw new AssertionError("top weight");
   eq(DirectZoneMapper.map(6,a,t,right,bottom,false),0,0,90*257);
   eq(DirectZoneMapper.map(2,new int[][]{warm,cool},t,b,bottom,false),80*257,0,160*257);
   eq(DirectZoneMapper.map(6,a,t,new int[][]{cool},bottom,false),0,0,240*257);
  }
  // With constant upper bands a moving middle boundary must change output monotonically.
  for(boolean mix:new boolean[]{false,true}){
   int previous=-1;
   for(int v=0;v<=255;v++){
    int[] mid={255-v,0,v};
    int[][] a={cool,mid,warm},b={warm,mid,cool},t={warm,warm};
    int[] out=DirectZoneMapper.map(2,a,t,b,bottom,mix);
    if(!Arrays.equals(out,DirectZoneMapper.map(6,a,t,b,bottom,mix))
       ||out[2]<=previous||out[2]-previous>17)throw new AssertionError("middle transition "+v);
    previous=out[2];
   }
  }
  // Uniform colors are unchanged for all ten positions.
  int[][] uniform={{33,42,51},{33,42,51}};
  for(int i=0;i<10;i++)eq(DirectZoneMapper.map(i,uniform,uniform,uniform,uniform),33*257,42*257,51*257);
  // Top center uses the whole upper edge, not just the middle pixel.
  eq(DirectZoneMapper.map(4,uniform,new int[][]{{0,0,0},{0,0,0},{0,0,240}},uniform,uniform),0,0,80*257);
  // An asymmetric upper edge keeps each upper lamp associated with its own corner.
  int[][] split={{200,0,0},{200,0,0},{200,0,0},{200,0,0},{0,0,200},{0,0,200},{0,0,200},{0,0,200}};
  int[] upperLeft=DirectZoneMapper.map(3,red,split,blue,bottom);
  int[] upperRight=DirectZoneMapper.map(5,red,split,blue,bottom);
  if(upperLeft[0]<upperLeft[2]*3||upperRight[2]<upperRight[0]*3)throw new AssertionError("upper corners must remain distinct");
  int[][] absent=new int[0][],black={{0,0,0}};
  // 4+9+4 and 3+7+3 have opposite side order. Only L1 and R1 contribute to B.
  for(int n:new int[]{4,3}){
   int[][] a=new int[n][3],b=new int[n][3],t=new int[n*2+1][3];
   a[0]=new int[]{255,0,0};b[n-1]=new int[]{0,0,255};
   a[n-1]=b[0]=t[n]=new int[]{0,255,0};
   for(boolean blend:new boolean[]{true,false}){
    eq(DirectZoneMapper.map(9,a,t,b,absent,blend),32768,0,32768);
    eq(DirectZoneMapper.map(9,a,t,b,black,blend),0,0,0);
    eq(DirectZoneMapper.map(9,a,t,b,bottom,blend),110*257,0,0);
    for(int i=0;i<9;i++)if(!Arrays.equals(DirectZoneMapper.map(i,a,t,b,absent,blend),
        DirectZoneMapper.map(i,a,t,b,bottom,blend)))throw new AssertionError("changed zone "+i);
   }
   a[0]=b[n-1]=black[0];eq(DirectZoneMapper.map(9,a,t,b,absent),0,0,0);
   a[0]=b[n-1]=new int[]{255,255,255};eq(DirectZoneMapper.map(9,a,t,b,absent),65535,65535,65535);
  }
  eq(DirectZoneMapper.map(9,uniform,uniform,uniform,absent),33*257,42*257,51*257);
  for(int side=0;side<4;side++){
   int[][][] frame={left,top,right,absent};
   frame[side]=side==3?null:absent;
   try{DirectZoneMapper.map(9,frame[0],frame[1],frame[2],frame[3]);throw new AssertionError("missing side "+side);}catch(IllegalArgumentException expected){}
  }
  try{DirectZoneMapper.map(9,left,top,new int[][]{{0,-1,0}},absent);throw new AssertionError("bad R1");}catch(IllegalArgumentException expected){}
  try{DirectZoneMapper.map(9,left,top,right,new int[][]{{0,0}});throw new AssertionError("malformed B");}catch(IllegalArgumentException expected){}
  try{DirectZoneMapper.map(0,new int[][]{{256,0,0}},top,right,bottom);throw new AssertionError("bad data");}catch(IllegalArgumentException expected){}
  System.out.println("ok");
 }
}'''

class MappingTests(unittest.TestCase):
 def test_positions_interpolation_and_validation(self):
  with tempfile.TemporaryDirectory() as temp:
   path=pathlib.Path(temp)/'ZoneHarness.java';path.write_text(HARNESS)
   subprocess.run(['javac','-d',temp,str(ROOT/'src/local/tv/hue/DirectZoneMapper.java'),str(path)],check=True)
   out=subprocess.run(['java','-cp',temp,'local.tv.hue.ZoneHarness'],check=True,capture_output=True,text=True)
   self.assertEqual(out.stdout.strip(),'ok')
