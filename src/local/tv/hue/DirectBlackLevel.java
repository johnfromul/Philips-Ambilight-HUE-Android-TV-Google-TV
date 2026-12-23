package local.tv.hue;

/** Per-session hysteresis at the bottom of the 16-bit Hue output range. */
final class DirectBlackLevel {
 // About 0.10% and 0.15% of full scale, after the lamp brightness setting.
 static final int OFF=64,ON=96;
 private int active;
 void reset(){active=0;}

 // Only touch the frame copy. The smoothing history continues through black.
 int apply(EntertainmentMapping.Entry[] mapping,int[][] pixels){
  int muted=0;
  for(EntertainmentMapping.Entry lamp:mapping){
   int i=lamp.pixelIndex-1,bit=1<<i;
   int[] p=pixels[i];
   int peak=EntertainmentMapping.scale(Math.max(p[0],Math.max(p[1],p[2])),lamp.brightness);
   if(peak<=OFF)active&=~bit;
   else if(peak>=ON)active|=bit;
   if((active&bit)==0){
    if(peak>0)muted|=bit;
    p[0]=p[1]=p[2]=0;
   }
  }
  return muted;
 }
}
