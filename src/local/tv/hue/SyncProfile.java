package local.tv.hue;

/** Immutable snapshot for the actual source at session start, including Auto. */
final class SyncProfile {
 interface Read { int get(String key,int fallback); }
 final String source;
 final boolean compression;
 final int gain,gamma,saturation,threshold,airCorrection;
 static String key(String source,String name){return "rgb_"+source+"_"+name;}
 SyncProfile(String source,Read prefs){
  this.source=source;
  compression="air".equals(source)&&prefs.get(key(source,"compression"),0)==1;
  airCorrection="air".equals(source)?AirColorCorrection.valid(prefs.get(key(source,"correction"),0)):0;
  gain=limit(prefs.get(key(source,"gain"),prefs.get("source_gain",100)),50,200);
  gamma=limit(prefs.get(key(source,"gamma"),100),50,150);
  saturation=limit(prefs.get(key(source,"saturation"),100),0,150);
  threshold=limit(prefs.get(key(source,"threshold"),0),0,50);
 }
 private static int limit(int n,int min,int max){return Math.max(min,Math.min(max,n));}

 // Apply the exponent to the peak only, keeping RGB ratios, black and peak white.
 // Saturation scales distance from the peak, keeping neutrals exactly neutral.
 int[][] adjust(int[][] in){
  if(gamma==100&&saturation==100)return in;
  int[][] out=new int[in.length][3];
  for(int i=0;i<in.length;i++){
   int[] p=in[i];int peak=Math.max(p[0],Math.max(p[1],p[2]));
   if(peak==0)continue;
   double scale=gamma==100?1:Math.pow(peak/65535.0,gamma/100.0-1);
   for(int c=0;c<3;c++){
    double channel=peak-(peak-p[c])*(saturation/100.0);
    out[i][c]=(int)Math.round(Math.max(0,Math.min(65535,channel*scale)));
   }
  }
  return out;
 }
}
