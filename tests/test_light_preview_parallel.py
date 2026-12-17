from pathlib import Path
import tempfile
import subprocess
import unittest


class PreviewWrites(unittest.TestCase):
    def test_preview_phases_and_partial_failure(self):
        batch = Path(__file__).resolve().parents[1] / "src/local/tv/hue/PreviewBatch.java"
        java = """package local.tv.hue;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;

class Preview {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  try(PreviewBatch batch=new PreviewBatch()){
   Set<Integer> ids=Set.of(1,3);
   Set<Integer> off=ConcurrentHashMap.newKeySet(),white=ConcurrentHashMap.newKeySet();
   List<Integer> waits=new ArrayList<>();
   batch.pulse(ids,false,off::add,id->{
    check(off.equals(ids)&&waits.equals(List.of(1000)));
    white.add(id);
   },ms->{
    check(off.equals(ids));
    if(!waits.isEmpty())check(white.equals(ids));
    waits.add(ms);
   });
   check(waits.equals(List.of(1000,1000)));
   waits.clear();
   batch.pulse(Set.of(1),true,id->{},id->{},waits::add);
   check(waits.equals(List.of(500,1000)));
   waits.clear();
   batch.pulse(Set.of(1),false,id->{},id->{},waits::add);
   check(waits.equals(List.of(1000,1000)));

   CountDownLatch both=new CountDownLatch(2);
   Set<Integer> finished=ConcurrentHashMap.newKeySet();
   try{
    batch.pulse(ids,false,id->{},id->{
     both.countDown();
     check(both.await(2,TimeUnit.SECONDS));
     if(id==1)throw new IOException("simulated failure");
     Thread.sleep(80);
     finished.add(id);
    },ms->{});
    throw new AssertionError("error ignored");
   }catch(IOException expected){
    check(finished.equals(Set.of(3)));
   }
   Set<Integer> restored=ConcurrentHashMap.newKeySet();
   batch.each(ids,restored::add);
   check(restored.equals(ids));
  }
 }
}
"""
        with tempfile.TemporaryDirectory() as work:
            source = Path(work) / 'Preview.java'
            source.write_text(java)
            subprocess.run(['javac', '-d', work, str(batch), str(source)], timeout=15, check=True)
            subprocess.run(['java', '-cp', work, 'local.tv.hue.Preview'], timeout=15, check=True)
