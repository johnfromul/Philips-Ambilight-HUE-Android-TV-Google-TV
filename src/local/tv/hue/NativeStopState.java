package local.tv.hue;

/** Offer a second explicit OFF command without treating a saved switch as proof of inactivity. */
final class NativeStopState {
 private long since=-1,waiting=-1;
 boolean retryStart(String saved,String active,boolean eligible,long now){
  if(!eligible||!"On".equals(saved)||!"false".equals(active)){waiting=-1;return false;}
  if(waiting<0||now<waiting)waiting=now;
  return now-waiting>=15000;
 }
 void reset(){since=waiting=-1;}
 boolean retry(String saved,String active,long now){
  if(!"Off".equals(saved)||!"true".equals(active)){since=-1;return false;}
  if(since<0||now<since)since=now;
  return now-since>=15000;
 }
}
