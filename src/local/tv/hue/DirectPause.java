package local.tv.hue;

/** Decisions made only for a session that was explicitly started and is still requested. */
final class DirectPause {
 enum Decision { WAIT, RESUME, CANCEL }
 // Missing frames alone are never evidence of a switched-off TV.
 static boolean airOff(String nativePower,String menu,boolean streamingAgain,boolean specialMode,boolean cancelled){
  return !cancelled&&!specialMode&&!streamingAgain&&"Off".equals(nativePower)&&"Off".equals(menu);
 }
 static Decision decide(boolean requested,boolean stopping,boolean recovery,boolean nativeActive,
                        String nativePower,String ambilight,boolean fallback){
  if(!requested||stopping||recovery||nativeActive||"On".equals(nativePower))return Decision.CANCEL;
  if(fallback||!"Off".equals(nativePower)||!"On".equals(ambilight))return Decision.WAIT;
  return Decision.RESUME;
 }
 static boolean needsBlack(String reason,boolean streaming,boolean stopping,boolean updating){
  return streaming&&!stopping&&!updating&&
    ("screen_not_interactive".equals(reason)||"ambilight_off".equals(reason));
 }
 interface Sender {boolean send(int[][] black)throws Exception;}
 // Use the active Entertainment transport and its normal frame clock. Never
 // write to individual lights after releasing an area to another application.
 static int sendBlack(Sender sender)throws Exception{
  int[][] black=new int[10][3];
  int sent=0;
  for(int tries=0;tries<6&&sent<4;tries++){
   if(sender.send(black))sent++;
  }
  return sent;
 }
 private DirectPause(){}
}
