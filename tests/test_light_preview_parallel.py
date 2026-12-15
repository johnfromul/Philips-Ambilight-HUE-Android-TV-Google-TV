from pathlib import Path
import tempfile
import subprocess
import unittest


class PreviewWrites(unittest.TestCase):
    def test_wait_for_slow_light_even_if_another_fails(self):
        code = (Path(__file__).resolve().parents[1] / "src/local/tv/hue/HueLightPreview.java").read_text()
        block = code[code.index("    ExecutorService pool="):code.index("   Thread.sleep(1000)")].rstrip()
        java = """import java.util.*;
import java.util.concurrent.*;
class Preview {
 static CountDownLatch both=new CountDownLatch(2);
 static volatile boolean finished;
 static void white(Object api,String id,double percent)throws Exception{
  both.countDown();
  if(!both.await(2,TimeUnit.SECONDS))throw new AssertionError("sequential writes");
  if(id.equals("A"))throw new java.io.IOException();
  Thread.sleep(80);
  finished=true;
 }
 public static void main(String[] args){
  Map<Integer,Double> levels=Map.of(1,50.0,2,80.0);
  Map<Integer,String> snapshots=Map.of(1,"A",2,"B");
  Object api=new Object();
  try{
   if(true){
""" + block + """
   throw new AssertionError("error ignored");
  }catch(CompletionException ex){
   if(!(ex.getCause() instanceof java.io.IOException)||!finished)throw new AssertionError(ex);
  }
 }
}
"""
        with tempfile.TemporaryDirectory() as work:
            source = Path(work) / 'Preview.java'
            source.write_text(java)
            subprocess.run(['java', str(source)], timeout=15, check=True)
