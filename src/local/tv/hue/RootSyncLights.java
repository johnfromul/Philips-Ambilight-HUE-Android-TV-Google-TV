package local.tv.hue;

import java.util.List;

/** Bridges the recovery coordinator to our own Hue light and stream implementations. */
final class RootSyncLights implements RootSyncCore.Lights {
 interface Restorer {String capture(int id)throws Exception;void restore(int id,String snapshot)throws Exception;}
 interface Stream {void validate(List<RootSyncCore.Lamp> lamps,EntertainmentMapping.Entry[] mapping)throws Exception;void start()throws Exception;void stop()throws Exception;void send(EntertainmentMapping.Entry[] mapping,int[][] pixels)throws Exception;
  default boolean sendFrame(EntertainmentMapping.Entry[] mapping,int[][] pixels)throws Exception{send(mapping,pixels);return true;}
 }
 private final Restorer restorer;private final Stream stream;private final EntertainmentMapping.Entry[] mapping;
 private long lastMeasure,lastDiagnostic,lastPreviewSequence;
 // Aggregate final RGB16 levels for every sent lamp between diagnostic
 // samples. A one-second snapshot alone misses short colour flashes.
 private int sentSamples,litSamples,tintedSamples,maxSpread,minLitPeak=65536;
 private void measureSent(int[][] pixels){
  for(EntertainmentMapping.Entry e:mapping){
   int[] p=pixels[e.pixelIndex-1];
   int peak=EntertainmentMapping.scale(Math.max(p[0],Math.max(p[1],p[2])),e.brightness);
   sentSamples++;
   if(peak==0)continue;
   litSamples++;
   minLitPeak=Math.min(minLitPeak,peak);
   int spread=peak-EntertainmentMapping.scale(Math.min(p[0],Math.min(p[1],p[2])),e.brightness);
   if(spread>0)tintedSamples++;
   maxSpread=Math.max(maxSpread,spread);
  }
 }
 private LampCalibration calibration;
 private final DirectBlackLevel blackLevel=new DirectBlackLevel();
 RootSyncLights(HueLightRestorer lights,HueEntertainmentSession session,EntertainmentMapping.Entry[] map,LampCalibration calibration){
  this(new Restorer(){public String capture(int id)throws Exception{return lights.capture(id);}public void restore(int id,String s)throws Exception{lights.restore(id,s);}},
   new Stream(){public void validate(List<RootSyncCore.Lamp> lamps,EntertainmentMapping.Entry[] m)throws Exception{session.verifyMapping(lamps,m);}public void start()throws Exception{session.start();}public void stop()throws Exception{session.close();}public void send(EntertainmentMapping.Entry[] m,int[][] p)throws Exception{session.send(m,p);}public boolean sendFrame(EntertainmentMapping.Entry[] m,int[][] p)throws Exception{return session.send(m,p);}},map);
  this.calibration=calibration;
 }
 RootSyncLights(Restorer lights,Stream stream,EntertainmentMapping.Entry[] map){
  if(lights==null||stream==null||map==null||map.length==0)throw new IllegalArgumentException("Missing light adapter");
  this.restorer=lights;this.stream=stream;this.mapping=map.clone();
  EntertainmentMapping.channels(mapping,new int[10][3]); // Validate before any hardware changes.
 }
 public String capture(int id)throws Exception{return restorer.capture(id);}
 public void restore(int id,String snapshot)throws Exception{restorer.restore(id,snapshot);}
 public void validate(List<RootSyncCore.Lamp> lamps)throws Exception{
  for(EntertainmentMapping.Entry e:mapping)if(e.pixelIndex>lamps.size())throw new IllegalArgumentException("Mapping refers to unconfigured pixel");
  stream.validate(lamps,mapping);
 }
 public void start(List<RootSyncCore.Lamp> lamps)throws Exception{blackLevel.reset();stream.start();}
 public void stop()throws Exception{stream.stop();}
 public void applyFrame(List<RootSyncCore.Lamp> lamps,int[][] rgb)throws Exception{
  if(rgb==null||rgb.length!=lamps.size()||rgb.length>10)throw new IllegalArgumentException("Invalid pixel frame");
  int[][] pixels=new int[10][3];
  for(int i=0;i<rgb.length;i++){
   if(rgb[i]==null||rgb[i].length!=3)throw new IllegalArgumentException("Invalid pixel");
   System.arraycopy(rgb[i],0,pixels[i],0,3);
  }
  CalibrationPreview preview=calibration==null?null:calibration.apply(lamps,pixels);
  long diagnosticNow=android.os.SystemClock.elapsedRealtime();
  long previewSequence=preview==null?0:preview.sequence;
  boolean changed=previewSequence!=lastPreviewSequence;
  long interval=preview==null?5000:1000;
  boolean logFrame=diagnosticNow-lastDiagnostic>=interval||changed&&diagnosticNow-lastDiagnostic>=250;
  String[] calibrated=null;
  if(logFrame){
   calibrated=new String[rgb.length];
   for(int i=0;i<rgb.length;i++)calibrated[i]=java.util.Arrays.toString(pixels[i]);
  }
  // Evaluate the final level after user calibration and brightness.
  // Never gate manual calibration previews or change saved lamp settings.
  int muted=preview==null?blackLevel.apply(mapping,pixels):0;
  boolean sent;
  try{sent=stream.sendFrame(mapping,pixels);}
  catch(Exception error){
   if(preview!=null)Diagnostics.error(preview.operation,"calibration.frame.send_failed",error);
   throw error;
  }
  if(sent)measureSent(pixels);
  if(logFrame){
   lastDiagnostic=diagnosticNow;lastPreviewSequence=previewSequence;
   HueStreamV2Frame.Channel[] channels=EntertainmentMapping.channels(mapping,pixels);
   StringBuilder detail=new StringBuilder("dtls_sent=").append(sent);
   if(preview!=null)detail.append(' ').append(preview.detail());
   else detail.append(" preview=none");
   for(int i=0;i<mapping.length;i++){
    EntertainmentMapping.Entry entry=mapping[i];
    int index=entry.pixelIndex-1;
    RootSyncCore.Lamp lamp=lamps.get(index);
    HueStreamV2Frame.Channel channel=channels[i];
    detail.append(" light=").append(lamp.id).append(" angle=").append(lamp.angle)
        .append(" brightness=").append(entry.brightness).append(" input_rgb16=").append(java.util.Arrays.toString(rgb[index]))
        .append(" calibrated_rgb16=").append(calibrated[index])
        .append(" entertainment_channel=").append(channel.id).append(" sent_rgb16=")
        .append(channel.red).append(',').append(channel.green).append(',').append(channel.blue)
        .append(" black_gate=").append((muted&(1<<index))!=0);
   }
   detail.append(" sent_samples=").append(sentSamples).append(" lit_samples=").append(litSamples)
       .append(" tinted_samples=").append(tintedSamples).append(" max_spread=").append(maxSpread)
       .append(" min_lit_peak=").append(litSamples==0?0:minLitPeak);
   sentSamples=litSamples=tintedSamples=maxSpread=0;minLitPeak=65536;
   Diagnostics.event(preview==null?"direct":preview.operation,
       preview==null?"direct.colors.output":"calibration.frame.output",detail.toString());
  }
  long now=android.os.SystemClock.elapsedRealtime();if(sent&&now-lastMeasure>=1000){lastMeasure=now;HueStreamV2Frame.Channel[] actual=EntertainmentMapping.channels(mapping,pixels);StringBuilder text=new StringBuilder("wall_ms=").append(System.currentTimeMillis()).append(" elapsed_ms=").append(now);for(int i=0;i<mapping.length;i++){EntertainmentMapping.Entry e=mapping[i];HueStreamV2Frame.Channel c=actual[i];text.append(" light=").append(lamps.get(e.pixelIndex-1).id).append(" channel=").append(c.id).append(" rgb=").append(c.red).append(',').append(c.green).append(',').append(c.blue);}android.util.Log.i("SpectrumDirect",text.toString());}
 }
}
