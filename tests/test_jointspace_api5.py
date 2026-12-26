from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import subprocess
import tempfile
import threading
import unittest

ROOT = Path(__file__).resolve().parents[1]


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/5/ambilight/topology":
            body = b'{"left":4,"top":9,"right":4,"bottom":0}'
            self.send_response(200)
        elif self.path == "/5/ambilight/measured":
            body = b'{"layer1":{"left":{"0":{"r":1,"g":2,"b":3}}}}'
            self.send_response(200)
        else:
            body = b"unavailable"
            self.send_response(404)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):
        pass


class LegacyApiTests(unittest.TestCase):
    def test_api5_paths_and_http_failure(self):
        server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        worker = threading.Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            with tempfile.TemporaryDirectory() as folder:
                root = Path(folder)
                harness = root / "Harness.java"
                harness.write_text('''package local.tv.hue;
public class Harness {
 public static void main(String[] args)throws Exception{
  LegacyJointSpace api=new LegacyJointSpace(Integer.parseInt(args[0]));
  if(!api.topology().contains("\\"top\\":9"))throw new AssertionError();
  if(!api.frame(false).contains("\\"r\\":1"))throw new AssertionError();
  try{api.frame(true);throw new AssertionError();}
  catch(java.io.IOException expected){if(!expected.getMessage().contains("404"))throw expected;}
 }
}''')
                subprocess.run([
                    "javac", "-d", folder,
                    ROOT / "src/local/tv/hue/LegacyJointSpace.java", harness,
                ], check=True)
                subprocess.run([
                    "java", "-cp", folder, "local.tv.hue.Harness",
                    str(server.server_port),
                ], check=True)
        finally:
            server.shutdown()
            server.server_close()
            worker.join()
