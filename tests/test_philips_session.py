"""Fresh read for every request, hard failure on invalid input and bounded replies."""
import subprocess
import tempfile
import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[1] / "src/local/tv/hue"


class PhilipsSessionTest(unittest.TestCase):
    def test_pipeline(self):
        harness = r"""
package local.tv.hue;
import java.io.*;
public class Pipeline {
 public static void main(String[] args)throws Exception{
  if(args.length>0){
   if("slow".equals(args[0]))Thread.sleep(15000);
   if("oversize".equals(args[0]))System.out.println("x".repeat(256));
   if("read".equals(args[0]))PhilipsRead.serve(k->0,System.in,System.out);
   return;
  }
  ByteArrayOutputStream data=new ByteArrayOutputStream();
  int[] count={0};
  int batch=PhilipsRead.statusKeys().length*3;
  PhilipsRead.serve(k->count[0]++/batch,new ByteArrayInputStream(new byte[]{'S','S'}),new PrintStream(data));
  String[] rows=data.toString().split("\n");
  assert count[0]==batch*2&&rows.length==2;
  assert rows[0].contains("575=0")&&rows[1].contains("575=1");
  try{
   PhilipsRead.serve(k->0,new ByteArrayInputStream(new byte[]{'X'}),System.out);
   throw new AssertionError();
  }catch(IOException expected){}
  for(String mode:new String[]{"read","slow","oversize","eof"}){
   Process p=new ProcessBuilder("java","-cp",System.getProperty("java.class.path"),Pipeline.class.getName(),mode).start();
   try{
    if(mode.equals("read")){
     for(int i=0;i<3;i++)assert PhilipsSession.exchange(p,2000).contains("120=0");
     p.getOutputStream().close();
     assert p.waitFor(2,java.util.concurrent.TimeUnit.SECONDS)&&p.exitValue()==0;
    }else{
     try{PhilipsSession.exchange(p,mode.equals("slow")?100:2000);throw new AssertionError();}
     catch(IOException expected){}
    }
   }finally{p.destroyForcibly();}
  }
  PhilipsSession closed=new PhilipsSession();
  closed.close();
  try{closed.request("not-run","");throw new AssertionError();}
  catch(InterruptedException expected){}
 }
}
"""
        with tempfile.TemporaryDirectory() as work:
            source = Path(work) / "Pipeline.java"
            source.write_text(harness)
            subprocess.run(["javac", "-d", work, str(source),
                            *(str(SRC / f"{name}.java") for name in
                              ("PhilipsRead", "PhilipsSession", "RootAccess"))], check=True)
            subprocess.run(["java", "-ea", "-cp", work, "local.tv.hue.Pipeline"],
                           check=True, timeout=15)
