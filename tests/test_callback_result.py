from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]


class CallbackResultTests(unittest.TestCase):
    def test_completion_cancellation_and_timeout(self):
        source = '''package local.tv.hue;
import java.util.concurrent.*;
public class Harness {
 public static void main(String[] args)throws Exception{
  CallbackResult<Boolean> decision=new CallbackResult<>();
  try{decision.get(1,TimeUnit.MILLISECONDS);throw new AssertionError();}
  catch(TimeoutException expected){}
  Thread ui=new Thread(()->decision.complete(true));ui.start();
  if(!decision.get(2,TimeUnit.SECONDS))throw new AssertionError();
  ui.join();
  if(decision.complete(false)||!decision.get())throw new AssertionError();
  CallbackResult<Boolean> denied=new CallbackResult<>();
  denied.completeExceptionally(new IllegalStateException("failed"));
  try{denied.get();throw new AssertionError();}
  catch(ExecutionException expected){
   if(!(expected.getCause() instanceof IllegalStateException))throw expected;
  }
 }
}'''
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "Harness.java"
            path.write_text(source)
            subprocess.run([
                "javac", "-d", folder,
                ROOT / "src/local/tv/hue/CallbackResult.java", path,
            ], check=True)
            subprocess.run(["java", "-cp", folder, "local.tv.hue.Harness"], check=True)
