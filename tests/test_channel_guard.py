import tempfile,subprocess,unittest
from pathlib import Path
src=Path(__file__).resolve().parents[1]/'src/local/tv/hue'
class Guard(unittest.TestCase):
 def test_transitions(self):
  with tempfile.TemporaryDirectory() as d:
   f=Path(d)/'Proof.java'
   f.write_text('''package local.tv.hue;
class Proof {
 static ChannelGuard fresh(){return new ChannelGuard(s->{});}
 public static void main(String[] args){
  ChannelGuard g=fresh();
  assert !g.hold(100,0,true,-1);
  assert !g.hold(500,210,false,-1);
  assert !g.hold(550,0,false,-1);
  assert !g.hold(620,140,true,-1);
  assert g.hold(700,0,true,-1);
  assert g.hold(1049,2,true,-1);
  assert !g.hold(1050,0,true,-1);
  assert !g.hold(1100,0,true,1100);
  g=fresh();assert !g.hold(1200,120,true,-1);
  assert g.hold(1300,0,true,-1);
  assert g.hold(1600,8,true,1600);
  assert g.hold(7499,10,true,1600);
  assert !g.hold(7500,10,true,1600);
  assert !g.hold(7550,12,true,1600);
  assert !g.hold(7600,150,true,1600);
  assert g.hold(7650,8,true,7600);
  assert g.hold(10800,8,true,10750);
  assert g.hold(11500,8,true,10750);
  assert g.hold(11540,17,true,10750);
  assert g.hold(12140,0,true,10750);
  assert g.hold(13000,0,true,13000);
  assert g.hold(15300,122,true,13000);
  assert !g.hold(16050,122,true,13000);
  g=fresh();
  assert !g.hold(100,190,true,100);
  assert !g.hold(2500,190,true,2500);
  assert g.hold(4180,7,true,2500);
  assert g.hold(5000,0,true,2500);
  assert g.hold(6100,100,true,2500);
  assert !g.hold(6900,50,true,2500);
  g=fresh();
  assert !g.hold(1000,70,true,980);
  assert g.hold(1100,1,true,980);
  assert !g.hold(1150,5,false,980);
  assert !g.hold(1200,120,true,980);
  assert g.hold(1300,0,true,980);
  assert !g.hold(1650,2,true,980);
  assert !g.hold(1750,22,true,-1);
  assert !g.hold(1800,0,true,-1);
  g=fresh();
  assert !g.tunerActive(false,true);
  assert !g.hold(100,190,true,-1);
  assert g.hold(200,7,true,174);
  assert g.tunerActive(false,true);
  assert !g.tunerActive(false,false);
  assert g.hold(2013,0,true,2013);
  assert g.hold(6177,0,true,6177);
  assert g.hold(6915,170,true,6177);
  assert g.hold(7815,170,true,6177);
  assert g.hold(7866,7,true,6177);
  assert g.hold(11600,180,true,6177);
  assert !g.hold(12350,180,true,6177);
  assert !g.tunerActive(false,true);
  DirectColorSmoother smooth=new DirectColorSmoother(.4);
  smooth.apply(new int[][]{{60000,0,0}},0);
  smooth.pauseAt(4900000000L);
  int x=smooth.apply(new int[][]{{0,60000,0}},4940000000L)[0][0];
  assert x>54000&&x<55000;
 }
}''')
   subprocess.run(['javac','-d',d,src/'ChannelGuard.java',src/'DirectColorSmoother.java',f],check=True)
   subprocess.run(['java','-ea','-cp',d,'local.tv.hue.Proof'],check=True)
