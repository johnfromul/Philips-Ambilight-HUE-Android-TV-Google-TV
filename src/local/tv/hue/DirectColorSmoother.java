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
 private double[][] previous;
 private long lastNanos;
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
  for(int i=0;i<input.length;i++)for(int c=0;c<3;c++){previous[i][c]+=alpha*(input[i][c]-previous[i][c]);output[i][c]=(int)Math.round(previous[i][c]);}
  if(gain!=100)for(int[] rgb:output){
   int peak=Math.max(rgb[0],Math.max(rgb[1],rgb[2]));
   if(peak==0)continue;
   double factor=Math.min(gain/100.0,65535.0/peak);
   for(int c=0;c<3;c++)rgb[c]=(int)Math.round(rgb[c]*factor);
  }
  return output;
 }
}
