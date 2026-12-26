package local.tv.hue;

/** Bounded startup diagnostics for one socket. No raw datagrams or zone colours are logged. */
final class AirFrameStats {
 private final long[] gaps=new long[16];
 private final long start;
 private long first=-1,last=-1,minGap=Long.MAX_VALUE,maxGap,runStart,longest;
 private int frames,rejected,nonBlack,chromatic,changed,peak,largestDelta;
 private int[][] previous;
 private boolean finished;
 // Diagnose timing independently of colours. A short gap followed by a second
 // of silence does not represent two regularly spaced updates per second.
 private int shortGaps,secondGaps,blackFirst,blackSecond,litComparisons,litChanges;
 private boolean previousLit;
 private int[][] lastLit;
 synchronized boolean pairedBursts(){
  // Allow the capture to start/end halfway through a pair. Require all gaps to alternate.
  return frames>=8&&shortGaps+secondGaps==frames-1&&alternating;
 }
 private boolean alternating=true,lastShort;
 private void noteBurst(long now,int[][] zones,boolean lit){
  if(frames>0){
   long gap=now-last;
   boolean near=gap>=0&&gap<=25;
   if(frames>1&&near==lastShort)alternating=false;
   lastShort=near;
   if(near){
    shortGaps++;
    if(previousLit&&!lit)blackSecond++;
    if(!previousLit&&lit)blackFirst++;
   }else if(gap>=850&&gap<=1150)secondGaps++;
  }
  if(lit){
   if(lastLit!=null){
    litComparisons++;
    if(!java.util.Arrays.deepEquals(lastLit,zones))litChanges++;
   }
   lastLit=zones;
  }
  previousLit=lit;
 }

 AirFrameStats(long start){this.start=start;}
 synchronized void rejected(){if(!finished)rejected++;}

 synchronized void sample(long now,int[][] zones){
  if(finished)return;
  if(frames==0)first=runStart=now;
  else{
   long gap=now-last;
   if(frames<=gaps.length)gaps[frames-1]=gap;
   minGap=Math.min(minGap,gap);
   maxGap=Math.max(maxGap,gap);
   if(gap>=250)runStart=now;
  }
  longest=Math.max(longest,now-runStart);
  int high=0,delta=0;
  boolean colour=false;
  for(int z=0;z<zones.length;z++){
   int[] rgb=zones[z];
   colour|=rgb[0]!=rgb[1]||rgb[1]!=rgb[2];
   for(int c=0;c<3;c++){
    high=Math.max(high,rgb[c]);
    if(previous!=null)delta=Math.max(delta,Math.abs(rgb[c]-previous[z][c]));
   }
  }
  noteBurst(now,zones,high>0);
  if(high>0)nonBlack++;
  if(colour)chromatic++;
  if(delta>0)changed++;
  peak=Math.max(peak,high);
  largestDelta=Math.max(largestDelta,delta);
  previous=zones;
  last=now;
  frames++;
 }

 synchronized String finish(long now){
  finished=true;
  previous=null;lastLit=null;
  int count=Math.max(0,Math.min(frames-1,gaps.length));
  return "frames="+frames+" rejected="+rejected+" duration_ms="+(now-start)
      +" first_ms="+(frames==0?-1:first-start)+" last_age_ms="+(frames==0?-1:now-last)
      +" min_gap_ms="+(frames<2?-1:minGap)+" max_gap_ms="+(frames<2?-1:maxGap)
      +" mean_gap_ms="+(frames<2?-1:(last-first)/(frames-1))+" longest_run_ms="+longest
      +" nonblack="+nonBlack+" chromatic="+chromatic+" changed="+changed
      +" peak="+peak+" max_delta="+largestDelta
      +" paired_bursts="+pairedBursts()+" black_first="+blackFirst+" black_second="+blackSecond
      +" lit_comparisons="+litComparisons+" lit_changes="+litChanges
      +" first_gaps_ms="+java.util.Arrays.toString(java.util.Arrays.copyOf(gaps,count));
 }
}
