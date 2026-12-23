package local.tv.hue;

/** Approximate external-lamp colors using the TV's measured perimeter zones. */
final class DirectZoneMapper {
 private static final double UPPER_MIX=0.85;
 // Keep a small, fixed share of the middle band as a boundary moves past L3/R3.
 private static final double THREE_ZONE_MIDDLE_SHARE=1.0/16.0;
 private DirectZoneMapper(){}
 static int[] map(int angle,int[][] left,int[][] top,int[][] right,int[][] bottom){
  return map(angle,left,top,right,bottom,true);
 }
 static int[] map(int angle,int[][] left,int[][] top,int[][] right,int[][] bottom,boolean blend){
  if(angle<0||angle>9)throw new IllegalArgumentException("Unknown position");
  if(angle==4)return blend?average(top):sample(top,0.5);
  if(angle==9)return bottom!=null&&bottom.length==0?virtualBottom(left,top,right):sample(bottom,0.5);
  boolean isLeft=angle<=3;
  int[][] side=isLeft?left:right;
  double at=isLeft?angle/3.0:(angle-5)/3.0;
  // Three measured bands must serve four lamp heights. The middle band straddles
  // a horizontal split. Bias only L3/R3 toward their upper side band, keeping
  // the lamp height used for the optional top-edge contribution unchanged.
  double sideAt=at;
  if(side!=null&&side.length==3&&(angle==2||angle==6)){
   double offset=THREE_ZONE_MIDDLE_SHARE/2;
   sideAt=isLeft?1-offset:offset;
  }
  int[] local=sample(side,sideAt);
  if(!blend||top==null||top.length==0)return local;
  // Left samples run bottom-to-top; right samples run top-to-bottom.
  double nearTop=isLeft?at:1-at;
  double topWeight=UPPER_MIX*nearTop*nearTop*nearTop;
  if(topWeight==0)return local;
  int[] upper=upperEdge(top,isLeft),result=new int[3];
  for(int c=0;c<3;c++)result[c]=(int)Math.round(local[c]*(1-topWeight)+upper[c]*topWeight);
  return result;
 }
 // Only an absent edge qualifies. A real bottom edge can legitimately be black.
 private static int[] virtualBottom(int[][] left,int[][] top,int[][] right){
  validate(left);validate(top);validate(right);
  int[] l1=left[0],r1=right[right.length-1],result=new int[3];
  // Average in 16-bit space to retain half steps between 8-bit TV values.
  for(int c=0;c<3;c++)result[c]=(int)Math.round((l1[c]+r1[c])*257.0/2);
  return result;
 }
 private static void validate(int[][] side){
  if(side==null||side.length==0||side.length>128)throw new IllegalArgumentException("Selected side unavailable");
  for(int[] rgb:side){if(rgb==null||rgb.length!=3)throw new IllegalArgumentException("Malformed pixel");for(int v:rgb)if(v<0||v>255)throw new IllegalArgumentException("Invalid pixel");}
 }
 private static int[] sample(int[][] side,double at){
  validate(side);
  double pos=at*(side.length-1);int a=(int)pos,b=Math.min(a+1,side.length-1);double f=pos-a;
  int[] result=new int[3];for(int c=0;c<3;c++)result[c]=(int)Math.round((side[a][c]*(1-f)+side[b][c]*f)*257.0);
  return result;
 }
 private static int[] average(int[][] side){
  validate(side);int[] result=new int[3];
  for(int c=0;c<3;c++){long total=0;for(int[] rgb:side)total+=rgb[c];result[c]=(int)Math.round(total*257.0/side.length);}
  return result;
 }
 /** Prefer the upper edge near each corner, while blending smoothly to its neighbours. */
 private static int[] upperEdge(int[][] side,boolean isLeft){
  validate(side);if(side.length==1)return sample(side,0);
  double center=isLeft?.10:.90,weightSum=0;double[] sums=new double[3];
  for(int i=0;i<side.length;i++){
   double position=(double)i/(side.length-1),delta=(position-center)/.08;
   double weight=Math.exp(-.5*delta*delta);weightSum+=weight;
   for(int c=0;c<3;c++)sums[c]+=side[i][c]*weight;
  }
  if(weightSum<1e-12)return sample(side,isLeft?0:1);
  int[] result=new int[3];for(int c=0;c<3;c++)result[c]=(int)Math.round(sums[c]*257.0/weightSum);
  return result;
 }
}
