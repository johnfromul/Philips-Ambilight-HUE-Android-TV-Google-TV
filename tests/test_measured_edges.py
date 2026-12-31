"""Session behaviour for a padded Measured response, independent of frame rate."""
from pathlib import Path
import tempfile,unittest,subprocess
SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue'

class MeasuredEdgesTest(unittest.TestCase):
 def test_detection_and_rollback(self):
  with tempfile.TemporaryDirectory() as work:
   harness=Path(work)/'Padding.java'
   harness.write_text(r"""package local.tv.hue;
import java.util.Arrays;
class Padding {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static int[][] edge(int n,int active,int value){
  int[][] p=new int[n][3];
  for(int i=0;i<active;i++)p[i][0]=value;
  return p;
 }
 static int[][][] frame(int x){
  return new int[][][]{edge(9,3,x),edge(28,8,x),edge(9,9,x),edge(0,0,x)};
 }
 static long time(int n){return n*500000000L;}
 public static void main(String[] args){
  MeasuredEdges m=new MeasuredEdges();
  int[][][] raw=frame(200);
  for(int i=0;i<20;i++)check(m.apply(raw,time(i))==raw); // static image
  raw=frame(120);
  int[][][] used=m.apply(raw,time(20));
  check(used[1].length==8&&used[0].length==3&&used[2].length==9);
  check(raw[1].length==28&&raw[0].length==9);
  raw[1][1][0]=0; // a real black in the active range must count
  used=m.apply(raw,time(21));
  check(used[1].length==8&&DirectZoneMapper.map(4,null,used[1],null,null,true)[0]==105*257);
  check(DirectZoneMapper.map(4,null,used[1],null,null,false)[0]==120*257);
  used=m.apply(frame(0),time(22));
  check(used[1].length==8&&DirectZoneMapper.map(4,null,used[1],null,null,true)[0]==0);
  raw[0][7][2]=1;
  used=m.apply(raw,time(23));
  check(used[0].length==9&&used[1].length==8);
  raw[1][27][1]=1;
  check(m.apply(raw,time(24))==raw);
  for(int i=25;i<60;i++){
   raw=frame(i%2==0?100:255);
   check(m.apply(raw,time(i))==raw); // permanently ruled out for this run
  }
  m=new MeasuredEdges();
  for(int i=0;i<15;i++){
   raw=frame(i%2==0?100:255);
   raw[0]=edge(9,3,44); // top signature alone cannot establish side padding
   raw[2]=edge(9,3,raw[1][0][0]);
   used=m.apply(raw,time(i));
   check(used[0].length==9&&used[1].length==(i<4?28:8)&&used[2].length==(i<4?9:3));
  }
  for(int count:new int[]{0,1,7,9,28}){
   m=new MeasuredEdges();
   for(int i=0;i<16;i++){
    raw=frame(90);
    raw[1]=edge(28,count,i%2==0?100:255);
    check(m.apply(raw,time(i))==raw);
   }
  }
  m=new MeasuredEdges();
  for(int i=0;i<16;i++){
   raw=frame(i%2==0?100:255);
   raw[3]=edge(1,1,150);
   check(m.apply(raw,time(i))==raw);
  }
 }
}
""")
   subprocess.run(['javac','-d',work,SRC/'MeasuredEdges.java',SRC/'DirectZoneMapper.java',harness],check=True)
   subprocess.run(['java','-cp',work,'local.tv.hue.Padding'],check=True)
