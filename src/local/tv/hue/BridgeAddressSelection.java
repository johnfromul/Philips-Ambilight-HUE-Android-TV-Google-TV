package local.tv.hue;

import java.util.List;

/** Only an explicit pick or a matching address change may replace a non-empty IP. */
final class BridgeAddressSelection {
 private boolean edited;

 int index(List<String> hosts,String input){
  return hosts.indexOf(input.trim());
 }

 void edited(){edited=true;}

 String onDiscovery(List<String> hosts,String input){
  if(!edited&&input.trim().isEmpty()&&!hosts.isEmpty())return hosts.get(0);
  return input;
 }

 String onVerifiedMove(String input,String oldHost,String newHost){
  return !edited&&input.trim().equals(oldHost)?newHost:input;
 }
}
