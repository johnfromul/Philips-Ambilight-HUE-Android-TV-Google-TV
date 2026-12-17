package local.tv.hue;

/** Offer a second explicit OFF command without treating a saved switch as proof of inactivity. */
final class NativeStopState {
 private long since=-1;
 void reset(){since=-1;}
 boolean retry(String saved,String active,long now){
  if(!"Off".equals(saved)||!"true".equals(active)){reset();return false;}
  if(since<0||now<since)since=now;
  return now-since>=15000;
 }
}
