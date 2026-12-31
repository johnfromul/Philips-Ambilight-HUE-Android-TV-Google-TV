package local.tv.hue;

/** Weight the shadow range continuously. A single bright zone keeps normal Air. */
final class HybridGate {
 static final int MAX_AGE_MS=200;
 // Enter a little below the exit threshold. Retain the continuous
 // blend curve in the band, without keeping any obsolete sample alive.
 static double weight(int[][] zones){return weight(zones,true);}
 static double weight(int[][] zones,boolean inShadow){
  if(zones==null||zones.length!=10)return 0;
  int peak=0;
  for(int[] p:zones){
   if(p==null||p.length!=3)return 0;
   for(int c:p){if(c<0||c>=4096)return 0;peak=Math.max(peak,c);}
  }
  return !inShadow&&peak>=3584?0:fade(peak,512,4096);
 }
 static double fade(int peak,int low,int high){
  if(peak<=low)return 1;
  if(peak>=high)return 0;
  double u=(peak-low)/(double)(high-low);
  return 1-u*u*(3-2*u);
 }
 static int[][] mix(int[][] air,int[][] measured,double w){
  if(w>=1)return measured;
  if(w<=0)return air;
  int[][] out=new int[air.length][3];
  for(int i=0;i<air.length;i++)for(int k=0;k<3;k++)
   out[i][k]=(int)Math.round(air[i][k]+w*(measured[i][k]-air[i][k]));
  return out;
 }
 static int peak(int[][][] edges){
  int peak=0;
  for(int[][] side:edges)for(int[] p:side)for(int c:p)peak=Math.max(peak,c);
  return peak;
 }
 static boolean fresh(long request,long now,long measuredEpoch,long epoch){
  return measuredEpoch==epoch&&now>=request&&now-request<=MAX_AGE_MS;
 }
}
