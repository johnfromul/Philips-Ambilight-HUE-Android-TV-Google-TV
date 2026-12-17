import tempfile,unittest,subprocess
from pathlib import Path
src=Path(__file__).resolve().parents[1]/'src/local/tv/hue'

class Response(unittest.TestCase):
 def test_clock_profiles(self):
  with tempfile.TemporaryDirectory() as tmp:
   path=Path(tmp)/'Response.java'
   cfg=(src/'DirectSmoothing.java').read_text()
   path.write_text('''package local.tv.hue;
class Response {
'''+cfg[cfg.index(' static int standard'):cfg.index(' static void migrate')]+'''
 public static void main(String[] args)throws Exception{
  assert standard("air")==55&&standard("measured")==75&&standard("processed")==70&&standard("music")==20;
  assert !key("air").equals(key("music"));
  HueFrameClock c=new HueFrameClock();
  long t=0;
  for(int i=0;i<1000;i++){
   long next=t+new long[]{39800000,39600000,39000000,40010000}[i%4];
   next+=c.remaining(next);
   if(i>0)assert next-t>=40000000;
   c.sent(next);t=next;
  }
  assert t<40100000000L;
  assert c.remaining(t+90000000)==0;
  c.sent(t+90000000);assert c.remaining(t+90000001)==39999999;
  boolean[] music={false};
  DirectColorSmoother f=new DirectColorSmoother(0);
  f.musicMode(.20,()->music[0]);
  int[][] x={{0,0,0}};f.apply(x,0);
  x[0][0]=20000;assert f.apply(x,40000000)[0][0]==20000;
  music[0]=true;x[0][0]=0;
  assert f.apply(x,80000000)[0][0]>0;
  music[0]=false;assert f.apply(x,120000000)[0][0]==0;
 }
}''')
   subprocess.run(['javac','-d',tmp,str(path),str(src/'HueFrameClock.java'),str(src/'DirectColorSmoother.java')],check=True)
   subprocess.run(['java','-ea','-cp',tmp,'local.tv.hue.Response'],check=True)
