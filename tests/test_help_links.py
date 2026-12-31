from pathlib import Path
import tempfile,unittest,subprocess
ROOT=Path(__file__).resolve().parents[1]
SRC=ROOT/'src/local/tv/hue'

class HelpLinks(unittest.TestCase):
 def test_offline_roundtrip(self):
  with tempfile.TemporaryDirectory() as d:
   check=Path(d)/'Check.java'
   check.write_text('''package local.tv.hue;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.Decoder;
class Check {
 public static void main(String[] args)throws Exception{
  for(HelpLink link:HelpLink.values()){
   if(!link.url.startsWith("https://"))throw new AssertionError();
   if(link==HelpLink.GUIDE&&!link.url.endsWith("/docs/INSTALL.md#enter-a-tv-pin-from-a-computer"))throw new AssertionError();
   if(link==HelpLink.TOOLS&&!link.url.endsWith("/archive/refs/tags/v1.15.1-test56.zip"))throw new AssertionError();
   if(link==HelpLink.PHILIPS&&!link.url.startsWith("https://tv-sound-monitors.philips.com/"))throw new AssertionError();
   for(int size:new int[]{154,231,308}){
    BitMatrix qr=link.code(size);
    int[] start=qr.getTopLeftOnBit();
    int x=start[0],y=start[1],run=0;
    while(qr.get(x+run,y))run++;
    int step=run/7;
    if(x<4*step||y<4*step)throw new AssertionError("quiet zone");
    int n=qr.getEnclosingRectangle()[2]/step;
    BitMatrix inner=new BitMatrix(n);
    for(int i=0;i<n;i++)for(int j=0;j<n;j++)
     if(qr.get(x+i*step+step/2,y+j*step+step/2))inner.set(i,j);
    if(!new Decoder().decode(inner).getText().equals(link.url))throw new AssertionError();
   }
  }
 }
}''')
   jar=str(ROOT/'libs/zxing-core-3.5.3.jar')
   subprocess.run(['javac','-cp',jar,'-d',d,str(SRC/'HelpLink.java'),str(check)],check=True)
   subprocess.run(['java','-cp',d+':'+jar,'local.tv.hue.Check'],check=True)

 def test_wiring(self):
  self.assertIn('windows?HelpLink.GUIDE:HelpLink.TOOLS',(SRC/'QrPairingActivity.java').read_text())
  self.assertIn('HelpLink.PHILIPS',(SRC/'SpeakerMenu.java').read_text())
  self.assertNotIn('requestPin(', (SRC/'HelpPanel.java').read_text())
