package local.tv.hue;

import android.content.Context;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/** Rootless source. It reads measured TV colors and never changes TV settings. */
final class DirectTvApiSource implements RootSyncCore.Source {
 static final class Disconnected extends IOException {
  Disconnected(IOException cause){super("JointSpace stream disconnected",cause);}
 }
 static final String MARKER="tv_api_measured_v1";
 private final Context context;
 private TvApiClient client;
 private List<RootSyncCore.Lamp> lamps;
 final RgbTrace rgbTrace=new RgbTrace();
 final TopZoneTrace trace=new TopZoneTrace();
 private MeasuredEdges edges;
 private int[] sizes;
 private DirectColorSmoother smoother;
 private DirectBorderCompensator borderCompensator;
 private boolean blendZones,compensateBorders;
 private int colorMode;
 private boolean processed;
 private final String diagnosticId=Diagnostics.id();
 private long diagnosticWindow;
 private int samples,zeroFrames,changedFrames,mappedChanges,outputChanges;
 private boolean rawChanged;
 boolean rawChanged(){return rawChanged;}
 private int[] previousRaw,previousMapped,previousOutput;
 DirectTvApiSource(Context c){if(c==null)throw new IllegalArgumentException("Missing context");context=c.getApplicationContext();}
 public String capture()throws Exception{
  try{
   TvApiClient check=new TvApiClient(context);
   if(!"On".equals(check.getAmbilightPower()))throw new IOException("TV Ambilight is off or unavailable");
   if(!"Off".equals(check.getPower()))throw new IOException("Stop native Hue synchronization first");
   return MARKER;
  }catch(java.net.SocketException|java.net.SocketTimeoutException|java.io.EOFException e){
   throw new Disconnected(e);
  }
 }
 public void start(List<RootSyncCore.Lamp> selection)throws Exception{
  try{
   if(selection==null||selection.isEmpty()||selection.size()>10)throw new IllegalArgumentException("Invalid selection");
   lamps=new ArrayList<>(selection);client=new TvApiClient(context);diagnosticWindow=System.nanoTime();
   android.content.SharedPreferences tuning=context.getSharedPreferences("direct_tuning",0);
   blendZones=tuning.getBoolean("blend_zones",true);compensateBorders=tuning.getBoolean("compensate_borders",true);borderCompensator=new DirectBorderCompensator();colorMode=tuning.getInt("color_mode",tuning.getBoolean("color_correction",true)?1:0);
   if(colorMode<0||colorMode>2)colorMode=1;
   Diagnostics.event(diagnosticId,"direct.tuning","blend_zones="+blendZones+" compensate_borders="+compensateBorders+" color_mode="+colorMode);
   JSONObject topology=client.getAmbilightTopology();
   sizes=JointSpace.topology(topology);
   JointSpace.rememberSides(context,sizes);
   processed="processed".equals(JointSpace.resolved(context));
   SyncProfile profile=DirectSmoothing.settings(context,processed?"processed":"measured");
   rgbTrace.start(profile);
   smoother=DirectSmoothing.create(context,profile);
   JointSpace.Positions positions=new JointSpace.Positions(JointSpace.positionMask(sizes),true);
   boolean usesBottom=false;
   for(RootSyncCore.Lamp l:lamps){
    if(!positions.allows(l.angle))throw new IOException("Selected TV side has no Ambilight zones");
    if(l.angle==9)usesBottom=true;
   }
   if(usesBottom)Diagnostics.event(diagnosticId,"direct.bottom",positions.virtualBottom?"source=virtual average=L1,R1":"source=physical");
   edges=new MeasuredEdges();
   trace.reset();
   client.openMeasuredStream();
   read(); // Reject malformed data before starting Entertainment.
  }catch(java.net.SocketException|java.net.SocketTimeoutException|java.io.EOFException e){
   throw new Disconnected(e);
  }
 }
 static int[][][] zones(JSONObject root,int[] sizes)throws Exception{
  return new int[][][]{side(root,"left",sizes[0]),side(root,"top",sizes[1]),side(root,"right",sizes[2]),side(root,"bottom",sizes[3])};
 }
 public int[][] read()throws Exception{
  if(client==null||sizes==null||lamps==null)throw new IllegalStateException("TV source not started");
  JSONObject root;
  try{
   root=client.readFrame(processed).getJSONObject("layer1");
  }catch(java.net.SocketException|java.net.SocketTimeoutException|java.io.EOFException e){
   throw new Disconnected(e);
  }
  int[][][] frame=zones(root,sizes);
  int[][] left=frame[0],top=frame[1],right=frame[2],bottom=frame[3];
  int[] raw=flatten(left,top,right,bottom);
  if(!processed){
   long observed=System.nanoTime();
   int[][][] selected=edges.apply(frame,observed);
   left=selected[0];top=selected[1];right=selected[2];bottom=selected[3];
   trace.edges(diagnosticId,observed,frame,selected,blendZones);
  }
  if(compensateBorders){DirectBorderCompensator.Frame adjusted=borderCompensator.apply(left,top,right,bottom,System.nanoTime());left=adjusted.left;top=adjusted.top;right=adjusted.right;bottom=adjusted.bottom;}
  int[][] result=new int[lamps.size()][];
  for(int i=0;i<lamps.size();i++)result[i]=DirectZoneMapper.map(lamps.get(i).angle,left,top,right,bottom,blendZones);
  int[][] smoothed=smoother.apply(result,System.nanoTime());
  int[][] output=colorMode==0?smoothed:DirectColorCorrection.apply(smoothed,colorMode==2?.75:.5);
  int[] mapped=flatten(result),sent=flatten(output);
  boolean allZero=true;for(int value:raw)if(value!=0){allZero=false;break;}
  if(!allZero)JointSpace.processedBlack=false;
  samples++;if(allZero)zeroFrames++;
  rawChanged=previousRaw!=null&&!java.util.Arrays.equals(previousRaw,raw);
  if(rawChanged)changedFrames++;
  if(previousMapped!=null&&!java.util.Arrays.equals(previousMapped,mapped))mappedChanges++;
  if(previousOutput!=null&&!java.util.Arrays.equals(previousOutput,sent))outputChanges++;
  previousRaw=raw;previousMapped=mapped;previousOutput=sent;
  long now=System.nanoTime();if(now-diagnosticWindow>=5_000_000_000L){
   Diagnostics.event(diagnosticId,"direct.source.window","window_ms="+((now-diagnosticWindow)/1000000)+" samples="+samples+" zero_frames="+zeroFrames+" raw_changed="+changedFrames+" mapped_changed="+mappedChanges+" output_changed="+outputChanges+" zones="+(raw.length/3)+" lights="+output.length);
   Diagnostics.event(diagnosticId,"direct.color.sample","scale=0-65535 mapped="+formatColors(result)+" smoothed="+formatColors(smoothed)+" corrected="+formatColors(output));
   diagnosticWindow=now;samples=zeroFrames=changedFrames=mappedChanges=outputChanges=0;
  }
  if(!processed)trace.capture(now,frame[1],top,result,smoothed,output,blendZones);
  return rgbTrace.process(now,frame,null,result,smoother.beforeGain(),smoothed,output,blendZones,compensateBorders,colorMode);
 }
 private static int[] flatten(int[][]... groups){int n=0;for(int[][] group:groups)n+=group.length*3;int[] out=new int[n];int i=0;for(int[][] group:groups)for(int[] rgb:group)for(int v:rgb)out[i++]=v;return out;}
 private static String formatColors(int[][] colors){StringBuilder out=new StringBuilder();for(int i=0;i<colors.length;i++){if(i>0)out.append(';');out.append(i).append(':').append(colors[i][0]).append(',').append(colors[i][1]).append(',').append(colors[i][2]);}return out.toString();}
 private static int[][] side(JSONObject root,String name,int count)throws Exception{
  int[][] out=new int[count][3];if(count==0)return out;JSONObject side=root.getJSONObject(name);
  if(side.length()!=count)throw new IOException("Ambilight topology changed");
  for(int i=0;i<count;i++){
   JSONObject pixel=side.getJSONObject(Integer.toString(i));
   for(int c=0;c<3;c++){
    Object value=pixel.get(new String[]{"r","g","b"}[c]);
    if(!(value instanceof Number)||((Number)value).doubleValue()!=((Number)value).intValue())throw new IOException("Invalid color data");
    int n=((Number)value).intValue();if(n<0||n>255)throw new IOException("Invalid color data");out[i][c]=n;
   }
  }
  return out;
 }
 public void restore(String marker)throws Exception{
  if(!MARKER.equals(marker))throw new IOException("Unknown source recovery record");
  if(client!=null)client.closeMeasuredStream();client=null;sizes=null;lamps=null;smoother=null;borderCompensator=null;
 }
}
