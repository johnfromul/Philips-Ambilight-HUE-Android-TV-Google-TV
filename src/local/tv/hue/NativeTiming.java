package local.tv.hue;

/** Model of Philips per-lamp transitions on the two verified builds, in ms.
 * This is not a measurement of transport latency or an Entertainment stream. */
final class NativeTiming {
 static int transition(int immersion,int placement,boolean falling){
  if(immersion<0||immersion>10||placement<0||placement>3)return -1;
  int distance=Math.min(2,3-placement);
  float slow=10+4*distance,fast=3+distance,slope=(fast-slow)/.8f;
  float value=slope*(immersion/10f)+(slow-.2f*slope);
  int steps=(int)Math.max(fast,Math.min(slow,value));
  return (falling?(int)(steps*1.6f+.5):steps)*100;
 }
}
