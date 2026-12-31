package local.tv.hue;

/** Optional Air-only adjustment of RGB16 ratios after gain and before profile gamma.
 * Never writes into received zones, smoothing history or pre-correction diagnostics. */
final class AirColorCorrection {
 static final int OFF=0,STANDARD=1,STRONG=2;
 private AirColorCorrection(){}
 static int valid(int mode){return mode==STANDARD||mode==STRONG?mode:OFF;}
 static String label(int mode){return mode==STANDARD?"Standard":mode==STRONG?"Strong":"Off";}
 private static double ramp(double x,double low,double high){
  double t=Math.min(1,Math.max(0,(x-low)/(high-low)));
  return t*t*(3-2*t);
 }
 // Only modifies the new colour buffer. Keep the original gain stage for diagnostics.
 static int[][] highlights(int[][] before,int[][] amplified,int[][] colour,SyncProfile profile){
  if(!profile.compression||profile.gain<=100)return colour;
  final double g=profile.gain/100.0,k=.35/g;
  // Rational shoulder: slope g at the knee, full scale at peak white.
  final double bend=(g-1)/((1-g*k)*(1-k));
  int[][] out=colour;
  for(int i=0;i<colour.length;i++){
   int[] v=before[i],q=colour[i];
   double x=Math.max(v[0],Math.max(v[1],v[2]))/65535.0;
   if(x<=k)continue;
   int peak=Math.max(q[0],Math.max(q[1],q[2]));
   double neutral=ramp(Math.min(q[0],Math.min(q[1],q[2]))/(double)peak,.73,.92);
   if(neutral==0)continue;
   double d=x-k;
   // On the 807 the red peak plateaus before white. Green retains some contrast.
   // Use a bounded hint only for Strong-corrected warm neutrals, fading in near white.
   if(profile.airCorrection==STRONG&&v[0]>v[1]&&v[1]>v[2]){
    double hint=Math.min(.06,Math.max(0,x-v[1]/(.82*65535.0)));
    double t=d/(1-k);
    d-=.80*hint*t*t*Math.min(1,(g-1)/.30);
   }
   double y=g*k+g*d/(1+bend*d);
   double factor=1+neutral*(Math.min(1,y*65535.0/peak)-1);
   if(factor>=1)continue;
   if(out==amplified)out=colour.clone();
   if(q==amplified[i])out[i]=q.clone();
   for(int c=0;c<3;c++)out[i][c]=(int)Math.round(q[c]*factor);
  }
  return out;
 }
 static int[][] apply(int[][] input,int mode){
  if(valid(mode)==OFF)return input;
  boolean strong=mode==STRONG;
  int[][] out=new int[input.length][3];
  for(int i=0;i<input.length;i++)correct(input[i],out[i],strong);
  return out;
 }
 static void correct(int[] v,int[] q,boolean strong){
   int peak=Math.max(v[0],Math.max(v[1],v[2]));
   if(peak<=512){System.arraycopy(v,0,q,0,3);return;}
   double r=(double)v[0]/peak,g=(double)v[1]/peak,b=(double)v[2]/peak;
   double weight=.9*ramp(peak,512,1024);
   // Green is the peak in the cyan window. Already balanced cyan stays as is.
   double cyan=(1-ramp(r,.04,.30))*ramp(g,.9,1)*ramp(b,.48,.68)*(1-ramp(b,.78,.98));
   // Standard avoids oranges and peach tones with less green than the test greys.
   // Strong deliberately covers a wider warm range for comparison.
   double warm=ramp(r,.95,1)*(strong?ramp(g,.54,.75):ramp(g,.765,.79))
               *ramp(b,.23,.35)*ramp(g-b,.01,.10);
   double dg=warm*(Math.min(1,g*(strong?2.0:1.2))-g);
   double db=warm*(Math.min(1,b*(strong?3.0:1.6))-b)+cyan*(g-b);
   q[0]=v[0];
   q[1]=(int)Math.round(peak*(g+weight*dg));
   q[2]=(int)Math.round(peak*(b+weight*db));
 }
}
