package local.tv.hue;

/** Selection rules shared by the native menu, setup and boot recovery. */
final class NativeSelectionPolicy {
 private NativeSelectionPolicy() {}

 static boolean pro(String model){
  return "BSB003".equalsIgnoreCase(model)||"BSB004".equalsIgnoreCase(model);
 }

 static boolean matches(String mac,String host,String model,String pairedHost,String pairedModel,
                        String id,String pin){
  if(!mac.matches("[0-9a-f]{12}")||!id.matches("[0-9a-f]{16}")||!pin.matches("[0-9a-f]{64}")
      ||!host.equals(pairedHost)||!model.equalsIgnoreCase(pairedModel)
      ||!("BSB002".equalsIgnoreCase(model)||pro(model)))return false;
  String[] octets=host.split("\\.",-1);
  if(octets.length!=4)return false;
  for(String part:octets)if(!part.matches("0|[1-9][0-9]{0,2}")||Integer.parseInt(part)>255)return false;
  int a=Integer.parseInt(octets[0]),b=Integer.parseInt(octets[1]);
  return a==10||(a==192&&b==168)||(a==172&&b>=16&&b<=31);
 }

 static boolean emptySwitch(boolean switching,boolean trial,boolean noChoices,String model){
  return switching&&!trial&&noChoices&&"BSB002".equalsIgnoreCase(model);
 }
}
