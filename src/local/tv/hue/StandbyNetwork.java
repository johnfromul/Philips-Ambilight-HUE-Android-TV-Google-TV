package local.tv.hue;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Build;
import android.os.PowerManager;

/** Observe Android's decision for this app. Never change TV power or network policy. */
final class StandbyNetwork extends ConnectivityManager.NetworkCallback {
 private final Runnable signal;
 private volatile boolean blocked;
 private Network current;
 private ConnectivityManager manager;
 StandbyNetwork(Runnable signal){this.signal=signal;}
 void start(Context context){
  if(Build.VERSION.SDK_INT<29)return;
  try{
   ConnectivityManager cm=context.getSystemService(ConnectivityManager.class);
   cm.registerDefaultNetworkCallback(this);
   manager=cm;
  }catch(RuntimeException ignored){Diagnostics.event("direct","direct.network.unavailable","");}
 }
 void close(){
  if(manager!=null)try{manager.unregisterNetworkCallback(this);}catch(RuntimeException ignored){}
  manager=null;
 }
 @Override public void onAvailable(Network network){current=network;}
 @Override public void onLost(Network network){
  if(network.equals(current))current=null;
 }
 @Override public void onBlockedStatusChanged(Network network,boolean value){
  if(!network.equals(current)||blocked==value)return;
  blocked=value;
  Diagnostics.event("direct","direct.network.blocked","active="+value);
  if(!value)signal.run();
 }
 boolean blocked(){return blocked;}
 static boolean restricted(Context context){
  if(Build.VERSION.SDK_INT<33)return false;
  try{
   PowerManager power=context.getSystemService(PowerManager.class);
   return power.isLowPowerStandbyEnabled()&&(Build.VERSION.SDK_INT<34||!power.isExemptFromLowPowerStandby());
  }catch(RuntimeException ignored){return false;}
 }
}
