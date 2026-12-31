package local.tv.hue;

/** Experimental Measured profile. Thresholds are TV codes, not percentages of lamp output. */
final class MeasuredShadows {
 private MeasuredShadows(){}
 static final String TINT_KEY="measured_tint_percent";
 static final int DEFAULT_TINT=25;
 static int tintPercent(int value){return value>=0&&value<=100?value:DEFAULT_TINT;}
 private static final double DIM=19, UNCHANGED=40;
 private static int peak(int[] rgb){return Math.max(rgb[0],Math.max(rgb[1],rgb[2]));}
 private static double ramp(double x,double from,double to){
  double t=Math.min(1,Math.max(0,(x-from)/(to-from)));
  return t*t*(3-2*t);
 }

 // Only L4/R4 on the eight-zone upper edge measured on the OLED909.
 // When the corner and its neighbour disagree, favour the inward zone.
 // Do this before temporal smoothing, and keep bright boundaries unchanged.
 static int[] mix(int[] standard,int angle,int[][] top){
  if((angle!=3&&angle!=5)||top==null||top.length!=8)return standard;
  int[] inner=top[angle==3?1:6],outer=top[angle==3?0:7];
  int a=peak(inner),b=peak(outer);
  double level=Math.max(Math.max(a,b),peak(standard)/257.0);
  if(a<=2||b<=2||level>=UNCHANGED)return standard;
  double distance=0;
  for(int c=0;c<3;c++){
   double d=inner[c]/(double)a-outer[c]/(double)b;
   distance+=d*d;
  }
  double w=.58*ramp(Math.sqrt(distance),.16,.65)*ramp(Math.min(a,b),2,9)
          *(1-ramp(level,24,UNCHANGED));
  if(w==0)return standard;
  int[] result=new int[3];
  for(int c=0;c<3;c++)result[c]=(int)Math.round(standard[c]+w*(257*inner[c]-standard[c]));
  return result;
 }

 // Leave the smoothing history intact, including when correction is off.
 // The usual output stage still applies calibration, the floor and lamp gain.
 static int[] fade(int[] smoothed,int[] corrected,int percent,int tintPercent){
  int max=peak(smoothed);
  if(DirectBlackLevel.percent(percent)==0||max==0||max>=UNCHANGED*257)return corrected;
  int white=Math.min(max,DirectBlackLevel.floor16(percent));
  double factor=ramp(max/257.0,DIM,UNCHANGED);
  // Keep the 57a peak. Below the brightness knee blend a little of the
  // corrected hue into the floor, fading out near black and near grey.
  int min=Math.min(smoothed[0],Math.min(smoothed[1],smoothed[2]));
  double tint=(tintPercent(tintPercent)/100.0)*ramp(max/257.0,3,12)*ramp((max-min)/257.0,1,3);
  double scale=white*tint/Math.max(1,peak(corrected));
  int[] result=new int[3];
  for(int c=0;c<3;c++){
   double dim=white*(1-tint)+corrected[c]*scale;
   result[c]=(int)Math.round(dim+factor*(corrected[c]-dim));
  }
  return result;
 }
}
