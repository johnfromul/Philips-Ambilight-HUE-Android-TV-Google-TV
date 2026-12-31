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
 private android.content.SharedPreferences tuning;
 private int measuredTint(){
  return MeasuredShadows.tintPercent(tuning.getInt(MeasuredShadows.TINT_KEY,MeasuredShadows.DEFAULT_TINT));
 }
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
   tuning=context.getSharedPreferences("direct_tuning",0);
   blendZones=tuning.getBoolean("blend_zones",true);compensateBorders=tuning.getBoolean("compensate_borders",true);borderCompensator=new DirectBorderCompensator();colorMode=tuning.getInt("color_mode",tuning.getBoolean("color_correction",true)?1:0);
   if(colorMode<0||colorMode>2)colorMode=1;
   Diagnostics.event(diagnosticId,"direct.tuning","blend_zones="+blendZones+" compensate_borders="+compensateBorders+" color_mode="+colorMode);
   JSONObject topology=client.getAmbilightTopology();
   sizes=JointSpace.topology(topology);
   JointSpace.rememberSides(context,sizes);
   processed="processed".equals(JointSpace.resolved(context));
   if(!processed)Diagnostics.event(diagnosticId,"direct.measured.profile","profile=measured tint_percent="+measuredTint()+" dim=19 unchanged=40");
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
 private JointSpaceFrames reader;
 private TunerWatch tuner;
 private ChannelGuard guard;
 private int[][] lastOutput;
 private boolean holding;
 boolean holding(){return holding;}
 private static int[][][] fetch(TvApiClient tv,boolean processed,int[] sizes,boolean reopen)throws Exception{
  try{
   if(reopen)tv.openMeasuredStream();
   return zones(tv.readFrame(processed).getJSONObject("layer1"),sizes);
  }catch(java.net.SocketException|java.net.SocketTimeoutException|java.io.EOFException e){
   throw new Disconnected(e);
  }
 }
 // The preflight above remains synchronous. Only start sampling once the
 // Entertainment session is ready, and never replay the preflight probe.
 void beginStreaming(String session){
  final TvApiClient tv=client;
  final int[] topology=sizes;
  final boolean useProcessed=processed;
  lastOutput=null;holding=false;
  reader=new JointSpaceFrames(new JointSpaceFrames.Input(){
   public int[][][] read(boolean reopen)throws Exception{
    tv.limitOperationTime(2400);
    return fetch(tv,useProcessed,topology,reopen);
   }
   public void cancel(){tv.cancelMeasuredStream();}
   public void close(){tv.closeMeasuredStream();}
  },session);
  reader.start();
  if(!processed){
   guard=new ChannelGuard(msg->Diagnostics.event(session,"direct.zap",msg));
   tuner=new TunerWatch(context,session);
   tuner.start();
  }
 }
 void stopStreaming(){
  if(tuner!=null){tuner.shutdown();tuner=null;guard=null;}
  if(reader!=null){
   reader.shutdown();
   reader=null;client=null;
  }
 }
 public int[][] read()throws Exception{
  if(client==null||sizes==null||lamps==null)throw new IllegalStateException("TV source not started");
  int[][][] frame=reader==null?fetch(client,processed,sizes,false):reader.take();
  holding=frame==null;
  if(holding){
   rawChanged=false;
   if(lastOutput==null)throw new IOException("No JointSpace frame to hold");
   return lastOutput;
  }
  int[][] left=frame[0],top=frame[1],right=frame[2],bottom=frame[3];
  int[] raw=flatten(left,top,right,bottom);
  if(guard!=null&&lastOutput!=null){
   int peak=0;for(int x:raw)peak=Math.max(peak,x);
   TunerWatch.State channel=tuner.state;
   long nanos=System.nanoTime(),ms=nanos/1000000L;
   if(guard.hold(ms,peak,guard.tunerActive(channel.live(ms),channel.at>=0),channel.changed)){
    smoother.pauseAt(nanos);
    holding=true;rawChanged=false;
    return lastOutput;
   }
  }
  if(!processed){
   long observed=System.nanoTime();
   int[][][] selected=edges.apply(frame,observed);
   left=selected[0];top=selected[1];right=selected[2];bottom=selected[3];
   trace.edges(diagnosticId,observed,frame,selected,blendZones);
  }
  if(compensateBorders){DirectBorderCompensator.Frame adjusted=borderCompensator.apply(left,top,right,bottom,System.nanoTime());left=adjusted.left;top=adjusted.top;right=adjusted.right;bottom=adjusted.bottom;}
  int[][] result=new int[lamps.size()][];
  for(int i=0;i<lamps.size();i++){
   int angle=lamps.get(i).angle;
   result[i]=DirectZoneMapper.map(angle,left,top,right,bottom,blendZones);
   if(!processed&&blendZones)result[i]=MeasuredShadows.mix(result[i],angle,top);
  }
  int[][] smoothed=smoother.apply(result,System.nanoTime());
  int[][] output=colorMode==0?smoothed:DirectColorCorrection.apply(smoothed,colorMode==2?.75:.5);
  int tint=processed?0:measuredTint();
  if(!processed){
   int minimum=DirectBlackLevel.percent(tuning.getInt(DirectBlackLevel.KEY,0));
   if(minimum>0){
    if(output==smoothed)output=smoothed.clone();
    for(int i=0;i<output.length;i++)output[i]=MeasuredShadows.fade(smoothed[i],output[i],minimum,tint);
   }
  }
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
   Diagnostics.event(diagnosticId,"direct.source.window","window_ms="+((now-diagnosticWindow)/1000000)+" samples="+samples+" zero_frames="+zeroFrames+" raw_changed="+changedFrames+" mapped_changed="+mappedChanges+" output_changed="+outputChanges+" zones="+(raw.length/3)+" lights="+output.length+(processed?"":" tint_percent="+tint));
   Diagnostics.event(diagnosticId,"direct.color.sample","scale=0-65535 mapped="+formatColors(result)+" smoothed="+formatColors(smoothed)+" corrected="+formatColors(output));
   diagnosticWindow=now;samples=zeroFrames=changedFrames=mappedChanges=outputChanges=0;
  }
  if(!processed)trace.capture(now,frame[1],top,result,smoothed,output,blendZones);
  lastOutput=rgbTrace.process(now,frame,null,result,smoother.beforeGain(),smoothed,output,blendZones,compensateBorders,colorMode);
  return lastOutput;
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
  stopStreaming();lastOutput=null;holding=false;
  if(client!=null)client.closeMeasuredStream();client=null;sizes=null;lamps=null;smoother=null;borderCompensator=null;
 }
}
