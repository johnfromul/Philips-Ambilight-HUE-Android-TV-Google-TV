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
 static boolean knownBlack(){
  String fw=MainMenuFooter.firmware();
  return "TPM231WW_R.201.100.107.002".equals(fw)||"TPM231WW_R.201.100.228.214".equals(fw);
 }
 static String resolved(Context c){
  String choice=selected(c);
  if("auto".equals(choice)&&knownBlack())return "measured";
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
  final boolean airBottom;
  Positions(int physicalMask,boolean allowVirtualBottom){
   this(physicalMask,allowVirtualBottom,false);
  }
  private Positions(int physicalMask,boolean allowVirtualBottom,boolean air){
   virtualBottom=allowVirtualBottom&&physicalMask==THREE_SIDED;
   // Air packets have ten distinct IDs regardless of the physical bottom strip.
   airBottom=air&&(physicalMask==THREE_SIDED||physicalMask==(THREE_SIDED|BOTTOM));
   mask=(virtualBottom||airBottom)?physicalMask|BOTTOM:physicalMask;
  }
  boolean allows(int angle){return angle>=0&&angle<10&&(mask&(1<<angle))!=0;}
 }
 static Positions directPositions(Context c){
  boolean air=useAir(c);
  return new Positions(positions(c),!air,air);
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
  boolean usableForSwitch(){return usable()&&lit>0;}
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
  }catch(InterruptedException e){Thread.currentThread().interrupt();}
  catch(Exception e){Diagnostics.error("zones","probe."+name+".error",e);}
  finally{if(api!=null)api.closeMeasuredStream();}
  Diagnostics.event("zones","probe."+name,result.toString());
  return result;
 }
 static String choose(String mode,Sample measured,Sample processed){
  if("auto".equals(mode)&&knownBlack())return measured.usable()?"measured":null;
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
 static Sample measuredProbe(Context c,int[] sizes,String mode)throws InterruptedException{
  Sample result=sample(c,sizes,false);
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  if(!result.usable()&&knownBlack()&&!"processed".equals(mode)){
   Diagnostics.event("zones","probe.measured.retry","first_frames="+result.frames);
   Thread.sleep(250);
   result=sample(c,sizes,false);
  }
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  return result;
 }
 // The caller of the interactive test always gets the full comparison.
 // During a resume skip Processed only if it cannot affect choose or the warning.
 static boolean skipProcessed(String mode,Sample measured,boolean resume){
  if("auto".equals(mode)&&knownBlack())return true;
  if(!resume)return false;
  if("measured".equals(mode))return true;
  return "auto".equals(mode)&&measured.usable()&&
         (MainMenuFooter.qm161()||measured.lit>0&&measured.changes>0);
 }
 static final class Probe {
  final String mode,source;
  final int[] sizes;
  final boolean black;
  Probe(String mode,String source,int[] sizes,boolean black){
   this.mode=mode;this.source=source;this.sizes=sizes;this.black=black;
  }
  String publish(Context c){
   c.getSharedPreferences("zone_probe",0).edit().putString("source",source)
      .putString("side_mask",Integer.toString(positionMask(sizes))).apply();
   processedBlack=black;
   Diagnostics.event("zones","probe.selected","mode="+mode+" source="+source);
   return source;
  }
 }
 static String probe(Context c)throws Exception{
  return inspect(c,selected(c),false).publish(c);
 }
 // Background inspection may be discarded. It must not update preferences,
 // the active colour source, or any device settings.
 static Probe inspect(Context c,String mode,boolean resume)throws Exception{
  TvApiClient api=new TvApiClient(c);
  if(!resume){
   api.limitOperationTime(8000);
   try{Diagnostics.event("zones","probe.native_power","power="+api.getPower());}
   catch(Exception e){Diagnostics.error("zones","probe.native_power.failed",e);}
   api.limitOperationTime(8000);
   try{Diagnostics.event("zones","probe.ambilight_power","power="+api.getAmbilightPower());}
   catch(Exception e){Diagnostics.error("zones","probe.ambilight_power.failed",e);}
  }
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  api.limitOperationTime(resume?2500:8000);
  int[] sizes=topology(api.getAmbilightTopology());
  Diagnostics.event("zones","probe.topology","left,top,right,bottom="+Arrays.toString(sizes));
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  Sample measured=measuredProbe(c,sizes,mode);
  boolean skip=skipProcessed(mode,measured,resume);
  Sample processed=skip?new Sample():sample(c,sizes,true);
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  String source=choose(mode,measured,processed);
  Diagnostics.event("zones","probe.decision","mode="+mode+" known_black="+knownBlack()+
      " measured_frames="+measured.frames+" processed_frames="+(skip?"skipped":processed.frames)+" selected="+source);
  if(source==null)throw new IOException("No readable colour source");
  boolean black=blackDuringProbe(source,measured,processed)||knownBlack()&&"processed".equals(source);
  if(black)Diagnostics.event("zones","probe.processed_black","measured_nonblack="+measured.lit);
  return new Probe(mode,source,sizes,black);
 }
}
