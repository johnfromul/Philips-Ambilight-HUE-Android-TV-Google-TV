package local.tv.hue;

import java.io.IOException;

/** Only the explicit V2 retry button may cycle the saved switch. */
final class NativeV2Restart {
 private NativeV2Restart(){}
 interface Port {
  void verifyTarget() throws Exception;
  String power() throws Exception;
  String active();
  void set(boolean on) throws Exception;
  void awaitFree() throws Exception;
  void pause(long millis) throws Exception;
  void stage(String name);
 }

 static void run(Port port)throws Exception{
  port.stage("preflight");
  port.verifyTarget();
  if(!"On".equals(port.power())||!"false".equals(port.active()))
   throw new IOException("V2 retry is no longer applicable");
  port.stage("switch_off");
  port.set(false);
  // An idle Bridge can be reported before a cold service processes OFF.
  port.stage("settling");
  port.pause(5000);
  port.stage("wait_inactive");
  for(int attempt=0;!"false".equals(port.active());attempt++){
   if(attempt>=10)throw new IOException("Native stop unconfirmed");
   port.pause(250);
  }
  port.stage("recheck");
  port.verifyTarget();
  port.stage("wait_free");
  port.awaitFree();
  if(!"Off".equals(port.power())||!"false".equals(port.active()))
   throw new IOException("Native state changed during restart");
  port.stage("switch_on");
  port.set(true);
  port.stage("requested");
 }
}
