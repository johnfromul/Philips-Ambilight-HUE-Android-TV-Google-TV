from pathlib import Path
import tempfile,unittest,subprocess
SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
class Highlights(unittest.TestCase):
 def test_levels(self):
  with tempfile.TemporaryDirectory() as td:
   harness=Path(td)/'HighlightsTest.java'
   harness.write_text(r"""package local.tv.hue;
import java.util.*;
class HighlightsTest {
 static int peak(int[] a){return Math.max(a[0],Math.max(a[1],a[2]));}
 static SyncProfile profile(int gain,int mode){
  return new SyncProfile("air",(k,d)->k.endsWith("compression")?1:k.endsWith("correction")?mode:k.endsWith("gain")?gain:d);
 }
 static int check(int[] rgb,SyncProfile p){
  int[][] in={rgb};int[] orig=rgb.clone();
  int[][] boosted=new DirectColorSmoother(0,p.gain).apply(in,0);
  int[] pre=boosted[0].clone();
  int[][] colour=AirColorCorrection.apply(boosted,p.airCorrection);int[] prev=colour[0].clone();
  int[] a=AirColorCorrection.highlights(in,boosted,colour,p)[0];
  assert Arrays.equals(boosted[0],pre)&&Arrays.equals(rgb,orig);
  int old=peak(prev),now=peak(a);
  assert now<=old;
  if(p.gain<=100||old<22936||Arrays.stream(prev).min().getAsInt()<=.73*old)assert Arrays.equals(prev,a);
  for(int c=0;c<3;c++){
   assert a[c]>=0 && Math.abs((long)a[c]*old-(long)prev[c]*now)<=old;
  }
  return now;
 }
 public static void main(String[] args){
  assert !new SyncProfile("air",(k,d)->d).compression;
  assert !new SyncProfile("measured",(k,d)->1).compression;
  assert !new SyncProfile("processed",(k,d)->1).compression;
  Random rand=new Random(161);
  for(int g:new int[]{50,100,101,110,130,150,200}){
   SyncProfile p=profile(g,2);
   int last=-1;
   for(int a=0;a<=65535;a++){
    int now=check(new int[]{a,a,a},p);
    assert now>=last : a;
    last=now;
   }
   if(g>=100)assert last==65535;
   for(int mode=0;mode<3;mode++){
    SyncProfile conf=profile(g,mode);
    for(int i=0;i<5000;i++)check(new int[]{rand.nextInt(65536),rand.nextInt(65536),rand.nextInt(65536)},conf);
   }
  }
  SyncProfile p=profile(130,2);
  int a=check(new int[]{61069,48239,23144},p),b=check(new int[]{65274,52044,24220},p),c=check(new int[]{65278,53564,23992},p);
  System.out.println(a+" "+b+" "+c);assert a+5*257<b&&b+2*257<c&&c>253*257;
 }
}""")
   deps=['AirColorCorrection','DirectColorSmoother','SyncProfile']
   subprocess.run(['javac','-d',td,harness,*[SRC/(x+'.java') for x in deps]],check=True)
   subprocess.run(['java','-ea','-cp',td,'local.tv.hue.HighlightsTest'],check=True)
