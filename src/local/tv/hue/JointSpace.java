package local.tv.hue;

import android.content.Context;
import java.io.IOException;
import java.util.Arrays;
import org.json.JSONObject;

/** A missing Air wizard is not evidence that the TV provides usable RGB frames. */
final class JointSpace {
 private JointSpace(){}
 static volatile boolean processedBlack;
 static boolean useAir(Context c){
  return AirCapability.available(c)&&c.getSharedPreferences("direct_tuning",0).getBoolean("use_air",true);
 }
 static boolean privateOnly(Context c){
  // Older Philips LinkService shares the descriptor but assigns different operations
  // to the same Binder numbers. Never write the newer schema on these TVs.
  return android.os.Build.VERSION.SDK_INT<29||(!QrPairingActivity.hasQr(c)&&!AirCapability.available(c));
 }
 static String selected(Context c){
  return c.getSharedPreferences("direct_tuning",0).getString("pixels","auto");
 }
 static String resolved(Context c){
  String choice=selected(c);
  return "auto".equals(choice)?c.getSharedPreferences("zone_probe",0).getString("source","measured"):choice;
 }
 static void rememberSides(Context c,int[] sizes){
  c.getSharedPreferences("zone_probe",0).edit().putString("side_mask",Integer.toString(positionMask(sizes))).apply();
 }
 static int positionMask(int[] sizes){
  return (sizes[0]>0?15:0)|(sizes[1]>0?16:0)|(sizes[2]>0?480:0)|(sizes[3]>0?512:0);
 }
 // Keep the stored mask physical. Only Direct Sync using TV pixels can synthesize B.
 static final class Positions {
  private static final int BOTTOM=1<<9, THREE_SIDED=BOTTOM-1;
  final int mask;
  final boolean virtualBottom;
  Positions(int physicalMask,boolean allowVirtualBottom){
   virtualBottom=allowVirtualBottom&&physicalMask==THREE_SIDED;
   mask=virtualBottom?physicalMask|BOTTOM:physicalMask;
  }
  boolean allows(int angle){return angle>=0&&angle<10&&(mask&(1<<angle))!=0;}
 }
 static Positions directPositions(Context c){
  return new Positions(positions(c),!useAir(c));
 }
 static int positions(Context c){
  String saved=c.getSharedPreferences("zone_probe",0).getString("side_mask","");
  try{
   int mask=Integer.parseInt(saved);
   if(mask>0&&mask<=1023)return mask;
  }catch(NumberFormatException ignored){}
  return 1023;
 }
 static void refreshSides(Context c){
  try{
   TvApiClient api=new TvApiClient(c);
   api.limitOperationTime(3000);
   int[] sizes=topology(api.getAmbilightTopology());
   rememberSides(c,sizes);
   Diagnostics.event("zones","topology.positions","left,top,right,bottom="+Arrays.toString(sizes)+" mask="+positionMask(sizes));
  }catch(Exception e){
   Diagnostics.event("zones","topology.positions_unavailable",e.getClass().getSimpleName());
  }
 }
 static int[] topology(JSONObject topology)throws Exception{
  int[] sizes=new int[4];int total=0;
  for(int i=0;i<4;i++){
   String side=new String[]{"left","top","right","bottom"}[i];
   int n=i==3&&!topology.has(side)?0:topology.getInt(side);
   if(n<0||n>128)throw new IOException("Invalid Ambilight topology");
   sizes[i]=n;total+=n;
  }
  if(total==0)throw new IOException("No Ambilight zones");
  return sizes;
 }
 static final class Sample {
  int frames,changes,lit;
  boolean usable(){return frames>=2;}
  public String toString(){return "frames="+frames+" changes="+changes+" nonblack="+lit;}
 }
 static Sample sample(Context c,int[] sizes,boolean processed){
  Sample result=new Sample();
  String name=processed?"processed":"measured";
  TvApiClient api=null;
  try{
   api=new TvApiClient(c);api.limitOperationTime(6500);api.openMeasuredStream();
   int[][][] previous=null;
   for(int i=0;i<4;i++){
    JSONObject frame=api.readFrame(processed).getJSONObject("layer1");
    int[][][] rgb=DirectTvApiSource.zones(frame,sizes);
    boolean lit=false;
    for(int[][] side:rgb)for(int[] pixel:side)for(int channel:pixel)lit|=channel!=0;
    if(lit)result.lit++;
    if(previous!=null&&!Arrays.deepEquals(previous,rgb))result.changes++;
    previous=rgb;result.frames++;
    if(i<3)Thread.sleep(180);
   }
  }catch(Exception e){Diagnostics.error("zones","probe."+name+".error",e);}
  finally{if(api!=null)api.closeMeasuredStream();}
  Diagnostics.event("zones","probe."+name,result.toString());
  return result;
 }
 static String choose(String mode,Sample measured,Sample processed){
  if("processed".equals(mode))return processed.usable()?"processed":null;
  if("measured".equals(mode))return measured.usable()?"measured":null;
  if(measured.usable()&&measured.lit>0&&processed.lit==0)return "measured";
  if(MainMenuFooter.qm161() && measured.usable()) return "measured";
  // A static image or a black scene is valid. Prefer changing samples when available.
  if(processed.usable()&&(!measured.usable()||measured.changes==0&&processed.changes>0
      ||measured.lit==0&&processed.lit>0))return "processed";
  return measured.usable()?"measured":null;
 }
 static boolean blackDuringProbe(String source,Sample measured,Sample processed){
  return "processed".equals(source)&&processed.usable()&&processed.lit==0
      &&measured.usable()&&measured.lit>0;
 }
 static String probe(Context c)throws Exception{
  TvApiClient api=new TvApiClient(c);
  api.limitOperationTime(8000);
  try{Diagnostics.event("zones","probe.native_power","power="+api.getPower());}
  catch(Exception e){Diagnostics.error("zones","probe.native_power.failed",e);}
  api.limitOperationTime(8000);
  try{Diagnostics.event("zones","probe.ambilight_power","power="+api.getAmbilightPower());}
  catch(Exception e){Diagnostics.error("zones","probe.ambilight_power.failed",e);}
  api.limitOperationTime(8000);
  int[] sizes=topology(api.getAmbilightTopology());
  rememberSides(c,sizes);
  Diagnostics.event("zones","probe.topology","left,top,right,bottom="+Arrays.toString(sizes));
  Sample measured=sample(c,sizes,false),processed=sample(c,sizes,true);
  String source=choose(selected(c),measured,processed);
  if(source==null)throw new IOException("No readable colour source");
  c.getSharedPreferences("zone_probe",0).edit().putString("source",source).apply();
  processedBlack=blackDuringProbe(source,measured,processed);
  if(processedBlack)
   Diagnostics.event("zones","probe.processed_black","measured_nonblack="+measured.lit);
  Diagnostics.event("zones","probe.selected","mode="+selected(c)+" source="+source);
  return source;
 }
}
