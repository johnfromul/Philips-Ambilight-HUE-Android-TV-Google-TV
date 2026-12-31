package local.tv.hue;

/** Per-session hysteresis at the bottom of the 16-bit Hue output range. */
final class DirectBlackLevel {
 // About 0.10% and 0.15% of full scale, after the lamp brightness setting.
 static final int OFF=64,ON=96;
 static final String KEY="black_floor_percent";
 static final int MAX_PERCENT=10;
 static int percent(int value){return value>=0&&value<=MAX_PERCENT?value:0;}
 static int floor16(int minimum){return (percent(minimum)*65535+50)/100;}
 private int active;
 void reset(){active=0;}

 // Only touch the frame copy. The smoothing history continues through black.
 int apply(EntertainmentMapping.Entry[] mapping,int[][] pixels){
  return apply(mapping,pixels,0);
 }

 int apply(EntertainmentMapping.Entry[] mapping,int[][] pixels,int minimum){
  return apply(mapping,pixels,minimum,0);
 }
 int apply(EntertainmentMapping.Entry[] mapping,int[][] pixels,int minimum,int tenths){
  int off=tenths>0&&tenths<=50?(65535*tenths+500)/1000:OFF;
  int on=off+ON-OFF;
  // Relative to each lamp's RGB range. Channel packing applies the lamp's
  // brightness once. Add only the missing neutral component to avoid a
  // jump from dim white to black when a zone first becomes nonzero.
  int floor=floor16(minimum);
  int muted=0;
  for(EntertainmentMapping.Entry lamp:mapping){
   int i=lamp.pixelIndex-1,bit=1<<i;
   int[] p=pixels[i];
   int rawPeak=Math.max(p[0],Math.max(p[1],p[2]));
   int peak=EntertainmentMapping.scale(rawPeak,lamp.brightness);
   if(peak<=off)active&=~bit;
   else if(peak>=on)active|=bit;
   // Track the existing hysteresis even while the floor is enabled.
   if(floor>0){
    int lift=floor-rawPeak;
    if(lift>0){p[0]+=lift;p[1]+=lift;p[2]+=lift;}
   }else if((active&bit)==0){
    if(peak>0)muted|=bit;
    p[0]=p[1]=p[2]=0;
   }
  }
  return muted;
 }
}
