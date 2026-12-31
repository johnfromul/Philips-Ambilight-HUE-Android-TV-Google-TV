package local.tv.hue;

/** Time-based low-pass filter; independent of the frame rate and reset for every session. */
final class DirectColorSmoother {
 private final double timeConstantSeconds;
 DirectColorSmoother(){this(0.65);}
 DirectColorSmoother(double seconds){this(seconds,100);}
 DirectColorSmoother(double seconds,int gain){this(seconds,gain,false);}
 private final boolean adaptive;
 private java.util.function.BooleanSupplier music;
 private double audioSeconds;
 private boolean previousMode;
 void musicMode(double seconds,java.util.function.BooleanSupplier active){
  audioSeconds=seconds;music=active;
 }
 private int[][] raw;
 private double activity;
 DirectColorSmoother(double seconds,int gain,boolean adaptive){this.adaptive=adaptive;this.timeConstantSeconds=seconds;this.gain=gain;}
 private final int gain;
 private int[][] beforeGain;
 int[][] beforeGain(){return beforeGain;}
 private double[][] previous;
 // Used only by Hybrid response Standard/Fast, independently per lamp.
 // Follow the signal within the current RGB segment. A single-frame
 // colour spike, a grey ramp or a step to black keep the normal filter.
 private double colourSpeed;
 private int[][] lastInput;
 void followColour(double speed,long ageMs){
  colourSpeed=ageMs>=0&&ageMs<200?speed:0;
  if(colourSpeed==0)lastInput=null;
 }
 private boolean confirmedColour(int i,int[] p){
  int[] last=lastInput[i];double[] base=previous[i];
  double old=Math.max(base[0],Math.max(base[1],base[2]));
  int peak=Math.max(p[0],Math.max(p[1],p[2]));
  if(old<4096||peak<4096)return false;
  double movement=0,common=0,distance=0;
  for(int c=0;c<3;c++){
   movement=Math.max(movement,Math.abs(p[c]/(double)peak-base[c]/old));
   double d=p[c]-base[c];
   common+=d*(last[c]-base[c]);distance+=d*d;
  }
  return movement>=.12&&distance>=4096.0*4096&&common>=.32*distance;
 }
 private long lastNanos;
 // Rebase just the outgoing lamp, in the Air filter's pre-gain space.
 // The next real sample still advances the normal time-based filter.
 void resume(int i,int[] incoming,int peak){
  if(previous==null||peak<=0)return;
  double[] v=previous[i];
  if(Math.max(v[0],Math.max(v[1],v[2]))>=peak)return;
  int raw=Math.max(incoming[0],Math.max(incoming[1],incoming[2]));
  if(raw==0)return;
  for(int c=0;c<3;c++)v[c]=incoming[c]*(double)peak/raw;
 }
 void pauseAt(long nowNanos){lastNanos=nowNanos;}
 int[][] apply(int[][] input,long nowNanos){
  if(previous==null||previous.length!=input.length){previous=new double[input.length][3];for(int i=0;i<input.length;i++)for(int c=0;c<3;c++)previous[i][c]=input[i][c];lastNanos=nowNanos;}
  double dt=Math.max(0,Math.min(2,(nowNanos-lastNanos)/1_000_000_000.0));
  boolean active=music==null?adaptive:music.getAsBoolean();
  if(active!=previousMode){activity=0;raw=null;previousMode=active;}
  double tau=active&&music!=null?audioSeconds:timeConstantSeconds;
  if(active && tau>0){
   if(raw==null||raw.length!=input.length){
    raw=new int[input.length][3];
    for(int i=0;i<input.length;i++)System.arraycopy(input[i],0,raw[i],0,3);
    activity=0;
   }
   double change=0;
   for(int i=0;i<input.length;i++)for(int c=0;c<3;c++){
    int value=input[i][c],old=raw[i][c];
    change=Math.max(change,Math.abs(value-old)/(double)Math.max(4096,Math.max(value,old)));
    raw[i][c]=value;
   }
   // Track relative RGB motion with fast attack and a slower release.
   double target=Math.min(1,Math.max(0,change-.01)/Math.max(.04,dt*4));
   activity+=(target-activity)*(1-Math.exp(-dt/(target>activity?.035:.32)));
   tau=1/((1-activity)/tau+activity/Math.min(.075,tau));
  }
  double alpha=tau<=0?1:1-Math.exp(-dt/tau);lastNanos=nowNanos;
  int[][] output=new int[input.length][3];
  boolean follow=colourSpeed>0&&tau>0;
  boolean history=follow&&lastInput!=null&&lastInput.length==input.length&&dt>=.020&&dt<=.080;
  if(follow&&(lastInput==null||lastInput.length!=input.length))lastInput=new int[input.length][3];
  double faster=history?1-Math.exp(-dt*(1+colourSpeed)/tau):alpha;
  for(int i=0;i<input.length;i++){
   double a=history&&confirmedColour(i,input[i])?faster:alpha;
   for(int c=0;c<3;c++){
    previous[i][c]+=a*(input[i][c]-previous[i][c]);
    output[i][c]=(int)Math.round(previous[i][c]);
   }
   if(follow)System.arraycopy(input[i],0,lastInput[i],0,3);
  }
  if(gain==100)beforeGain=output;
  else{
   if(beforeGain==null||beforeGain.length!=output.length)beforeGain=new int[output.length][3];
   for(int i=0;i<output.length;i++)System.arraycopy(output[i],0,beforeGain[i],0,3);
  }
  if(gain!=100)for(int[] rgb:output){
   int peak=Math.max(rgb[0],Math.max(rgb[1],rgb[2]));
   if(peak==0)continue;
   double factor=Math.min(gain/100.0,65535.0/peak);
   for(int c=0;c<3;c++)rgb[c]=(int)Math.round(rgb[c]*factor);
  }
  return output;
 }
}
