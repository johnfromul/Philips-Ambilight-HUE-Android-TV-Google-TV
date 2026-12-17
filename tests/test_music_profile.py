import subprocess,tempfile,unittest
from pathlib import Path
class Music(unittest.TestCase):
 def test_response(self):
  with tempfile.TemporaryDirectory() as d:
   f=Path(d)/'Music.java'
   f.write_text("""package local.tv.hue;
class Music {
 public static void main(String[] args){
  DirectColorSmoother a=new DirectColorSmoother(.7,100,true),b=new DirectColorSmoother(.7,100);
  int[][] x={{1000,1000,1000}};
  a.apply(x,0);b.apply(x,0);
  x[0][0]=1010;
  assert a.apply(x,40000000)[0][0]==b.apply(x,40000000)[0][0];
  x[0][0]=16000;
  assert a.apply(x,80000000)[0][0]>b.apply(x,80000000)[0][0];
  assert a.apply(x,120000000)[0][1]==1000;
  DirectColorSmoother z=new DirectColorSmoother(0,100,true);
  z.apply(x,0);x[0][0]=0;assert z.apply(x,40000000)[0][0]==0;
 }
}""")
   subprocess.run(['javac','-d',d,str(f),str(Path(__file__).resolve().parents[1]/'src/local/tv/hue/DirectColorSmoother.java')],check=True)
   subprocess.run(['java','-ea','-cp',d,'local.tv.hue.Music'],check=True)
