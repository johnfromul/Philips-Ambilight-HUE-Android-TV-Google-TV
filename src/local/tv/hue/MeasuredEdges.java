package local.tv.hue;

import java.util.Arrays;

/**
 * Session-local guard for the measured 28-zone response seen on the OLED908.
 * Detect fixed padding, never remove individual black pixels from a scene.
 * A single nonzero value in a candidate tail rules it out for the whole run.
 */
final class MeasuredEdges {
 private final Candidate top=new Candidate(8),left=new Candidate(3),right=new Candidate(3);
 private static final class Candidate {
  final int active;
  boolean excluded,confirmed;
  private long first,last;
  private int count;
  private final int[] low=new int[3],high=new int[3];

  Candidate(int active){this.active=active;}

  void observe(int[][] pixels,long now,int[][] reference){
   if(excluded)return;
   for(int i=active;i<pixels.length;i++){
    int[] p=pixels[i];
    if((p[0]|p[1]|p[2])!=0){excluded=true;confirmed=false;return;}
   }
   if(confirmed||count>0&&now-last<200_000_000L)return;
   // Only learn from a fully illuminated prefix. Side geometry is unverified,
   // so require agreement with a nearly uniform field across the top as well.
   for(int i=0;i<active;i++){
    int[] p=pixels[i];
    if(Math.max(p[0],Math.max(p[1],p[2]))<16)return;
    if(reference!=null&&!similar(p,reference[0]))return;
   }
   if(reference!=null)for(int i=1;i<8;i++)if(!similar(reference[i],reference[0]))return;
   if(count>0&&now-last>3_000_000_000L)count=0;
   if(count==0)first=now;
   last=now;
   int change=0;
   for(int c=0;c<3;c++){
    int sum=0;
    for(int i=0;i<active;i++)sum+=pixels[i][c];
    int value=sum/active;
    low[c]=count==0?value:Math.min(low[c],value);
    high[c]=count==0?value:Math.max(high[c],value);
    change=Math.max(change,high[c]-low[c]);
   }
   confirmed=++count>=4&&now-first>=2_000_000_000L&&change>=32;
  }
  private static boolean similar(int[] a,int[] b){
   for(int c=0;c<3;c++)if(Math.abs(a[c]-b[c])>16)return false;
   return true;
  }
  int[][] select(int[][] side){return confirmed?Arrays.copyOf(side,active):side;}
 }

 // The old trace recorded 28 top and 46 total pixels, without the left/right split.
 int[][][] apply(int[][][] frame,long now){
  int[][] l=frame[0],t=frame[1],r=frame[2],b=frame[3];
  if(t.length!=28||l.length+r.length+b.length!=18)return frame;
  top.observe(t,now,null);
  if(top.excluded)return frame;
  if(l.length==9)left.observe(l,now,t);
  if(r.length==9)right.observe(r,now,t);
  if(!top.confirmed)return frame;
  return new int[][][]{left.select(l),top.select(t),right.select(r),b};
 }
}
