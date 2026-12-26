from pathlib import Path
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[1]


class BackupCipherTest(unittest.TestCase):
    def test_passphrase_round_trip_wrong_password_tamper_and_legacy_compatibility(self):
        harness = """package local.tv.hue;
import java.util.Arrays;
public class Harness {
 static void check(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  byte[] plain="app settings and credentials".getBytes("UTF-8");
  char[] password="correct horse battery staple".toCharArray();
  byte[] protectedFile=BackupCipher.encrypt(plain,password);
  check(Arrays.equals(plain,BackupCipher.decrypt(protectedFile,password)));
  try{BackupCipher.decrypt(protectedFile,"incorrect passphrase".toCharArray());throw new AssertionError();}
  catch(javax.crypto.AEADBadTagException expected){}
  byte[] damaged=protectedFile.clone();damaged[9]^=1;
  try{BackupCipher.decrypt(damaged,password);throw new AssertionError();}
  catch(javax.crypto.AEADBadTagException expected){}
  byte[] legacy=BackupCipher.encrypt(plain);
  check(Arrays.equals(plain,BackupCipher.decrypt(legacy)));
  try{BackupCipher.decrypt(legacy,"unused-but-long".toCharArray());}
  catch(Exception error){throw new AssertionError(error);}
  try{BackupCipher.encrypt(plain,"too-short".toCharArray());throw new AssertionError();}
  catch(java.io.IOException expected){}
 }
}"""
        with tempfile.TemporaryDirectory() as tmp:
            source = Path(tmp) / "Harness.java"
            source.write_text(harness)
            subprocess.run([
                "javac", "-d", tmp,
                ROOT / "src/local/tv/hue/BackupCipher.java", source,
            ], check=True)
            subprocess.run(["java", "-cp", tmp, "local.tv.hue.Harness"], check=True)
