package local.tv.hue;

/** Selection rules shared by the native menu, setup and boot recovery. */
final class NativeSelectionPolicy {
 private NativeSelectionPolicy() {}

 static boolean pro(String model){
  return "BSB003".equalsIgnoreCase(model)||"BSB004".equalsIgnoreCase(model);
 }

 static boolean matches(String mac,String host,String model,String pairedHost,String pairedModel,
                        String id,String pin){
  return rejection(mac,host,model,pairedHost,pairedModel,id,pin)==null;
 }

 // Return only fixed reason codes. Never copy a Bridge address or credential to diagnostics.
 static String rejection(String mac,String host,String model,String pairedHost,String pairedModel,
                         String id,String pin){
  if(!mac.matches("[0-9a-f]{12}"))return "invalid_mac";
  if(!id.matches("[0-9a-f]{16}"))return "invalid_bridge_id";
  if(!host.equals(pairedHost))return "address_mismatch";
  if(!model.equalsIgnoreCase(pairedModel))return "paired_model_mismatch";
  if(!"BSB002".equalsIgnoreCase(model)&&!pro(model))return "unsupported_model";
  if(!pin.matches("[0-9a-f]{64}"))return "invalid_certificate_pin";
  String[] octets=host.split("\\.",-1);
  if(octets.length!=4)return "invalid_address";
  for(String part:octets)if(!part.matches("0|[1-9][0-9]{0,2}")||Integer.parseInt(part)>255)return "invalid_address";
  int a=Integer.parseInt(octets[0]),b=Integer.parseInt(octets[1]);
  boolean local=a==10||(a==192&&b==168)||(a==172&&b>=16&&b<=31);
  return local?null:"nonlocal_address";
 }

 static boolean emptySwitch(boolean switching,boolean trial,boolean noChoices,String model){
  return switching&&!trial&&noChoices&&"BSB002".equalsIgnoreCase(model);
 }
}
