package local.tv.hue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Shared by one source and its Hue adapter on the sync thread. A frame only
 * enters the log after the send attempt. Probes and abandoned reads are replaced. */
final class RgbTrace {
 static final String EVENT="direct.rgb.frame";
 private static volatile String lastSnapshot="";
 private static final String[] SIDE_KEYS={"rgb_left","rgb_top","rgb_right","rgb_bottom"};
 // Resolve labels only when the dialog opens, including after a language change.
 static String snapshot(java.util.function.Function<String,String> text){
  String sample=lastSnapshot;
  if(sample.isEmpty())return sample;
  sample=sample.replace("{rgb_preview}",text.apply("rgb_preview"))
               .replace("{rgb_tv_input}",text.apply("rgb_tv_input"));
  for(String key:SIDE_KEYS)sample=sample.replace("{"+key+"}",text.apply(key));
  for(String key:new String[]{"air_correct_title","air_compress","color_normal","color_off","color_strong","rgb_on"})
   sample=sample.replace("{"+key+"}",text.apply(key));
  return sample;
 }
 private static final String HEX="0123456789ABCDEF";
 private static final String[] ANGLES={"L1","L2","L3","L4","T","R4","R3","R2","R1","B"};
 private SyncProfile config;
 private long last,first;
 private int[][][] sourceEdges;
 private int[][] airInput;
 private int sample;
 private StringBuilder zones,channels,screen;
 private int[][] mapped,smooth,gain,corrected;
 void start(SyncProfile profile){
  config=profile;sample=0;zones=null;lastSnapshot="";
 }
 int threshold(){return config==null?0:config.threshold;}
 void profile(SyncProfile next){config=next;}
 boolean pending(){return zones!=null;}
 private static void edge(StringBuilder text,int[][] values,int digits){
  text.append(';');
  for(int[] pixel:values)for(int c:pixel)
   for(int shift=4*(digits-1);shift>=0;shift-=4)text.append(HEX.charAt((c>>shift)&15));
 }
 int[][] process(long now,int[][][] frame,int[][] air,int[][] selected,int[][] filtered,
                 int[][] amplified,int[][] colour,boolean blend,boolean borders,int correction){
  zones=null;
  if(config==null)return colour;
  int[][] result=config.adjust(colour);
  // Keep the test clip at full diagnostic resolution. Limit storage traffic
  // if the tester leaves synchronization running for the rest of the day.
  if(sample==0)first=now;
  long interval=now-first<300_000_000_000L?250_000_000L:2_000_000_000L;
  if(sample>0&&now-last<interval)return result;
  sourceEdges=frame;airInput=air;
  mapped=selected;smooth=filtered;gain=amplified;corrected=colour;
  zones=new StringBuilder(480).append(sample+1).append(';').append(config.source)
    .append(';').append(config.gain).append(';').append(config.gamma).append(';').append(config.saturation)
    .append(';').append(config.threshold).append(';').append(blend?1:0).append(';').append(borders?1:0)
    .append(';').append(correction);
  if(air!=null)edge(zones,air,4);else zones.append(';');
  if(frame!=null){for(int[][] side:frame)edge(zones,side,2);}else zones.append(";;;;");
  // A downstream predictor may update the adjusted channels in place.
  // Snapshot only sampled frames where the identity profile returned an alias.
  if(result==colour){
   if(snapshot==null||snapshot.length!=colour.length)snapshot=new int[colour.length][3];
   for(int i=0;i<colour.length;i++)System.arraycopy(colour[i],0,snapshot[i],0,3);
   corrected=snapshot;
   if(gain==colour)gain=snapshot;
   if(smooth==colour)smooth=snapshot;
   if(mapped==colour)mapped=snapshot;
  }
  return result;
 }
 private int[][] snapshot;
 private static void rgb(StringBuilder text,int[] value){for(int c:value)text.append(';').append(c);}
 private static String display(int[] p){return p[0]+","+p[1]+","+p[2];}
 void outputs(boolean sent,boolean preview,int minimum){
  zones.append(';').append(sent?1:0).append(';').append(preview?1:0).append(';').append(minimum).append(';').append(config.compression?1:0);
  channels=new StringBuilder(1300);
  screen=new StringBuilder(config.source).append("   RGB16   ").append(sent?"Hue ✓":"Hue —");
  if("air".equals(config.source))screen.append("   {air_correct_title} ")
      .append(config.airCorrection==1?"{color_normal}":config.airCorrection==2?"{color_strong}":"{color_off}")
      .append("   {air_compress} ").append(config.compression?"{rgb_on}":"{color_off}");
  if(preview)screen.append("   {rgb_preview}");
 }
 void lamp(int index,int id,int angle,int channel,int level,int[] adjusted,int[] calibrated,
           boolean gated,int[] output){
  channels.append('|').append(id).append(';').append(ANGLES[angle]).append(';').append(channel)
          .append(';').append(level).append(';').append(gated?1:0);
  for(int[][] stage:new int[][][]{mapped,smooth,gain,corrected})rgb(channels,stage[index]);
  rgb(channels,adjusted);rgb(channels,calibrated);rgb(channels,output);
  screen.append("\n#").append(id).append(' ').append(ANGLES[angle]).append("   ")
        .append(display(mapped[index])).append(" → ").append(display(output));
 }
 String finish(long now){
  last=now;sample++;
  screen.append("\n\n{rgb_tv_input}");
  if(airInput!=null){
   screen.append(" · Air RGB16");
   for(int i=0;i<airInput.length;i++)screen.append('\n').append(ANGLES[i]).append("   ").append(display(airInput[i]));
  }
  if(sourceEdges!=null){
   screen.append(" · JointSpace RGB8");
   for(int side=0;side<sourceEdges.length;side++)
    for(int i=0;i<sourceEdges[side].length;i++)
     screen.append('\n').append('{').append(SIDE_KEYS[side]).append('}').append(' ').append(i).append("   ").append(display(sourceEdges[side][i]));
  }
  sourceEdges=null;airInput=null;
  lastSnapshot=screen.toString();
  String detail=zones.append(channels).toString();
  zones=channels=screen=null;mapped=smooth=gain=corrected=null;
  return detail;
 }

 static final class Export {
  private final ArrayDeque<String> records=new ArrayDeque<>();
  private int size;
  void add(long time,String session,String detail){
   if(!session.matches("[a-zA-Z0-9_-]+")||detail.length()>12500||detail.isEmpty())return;
   // The fields are generated locally. Never accept arbitrary CSV expressions.
   for(int i=0;i<detail.length();i++){
    char c=detail.charAt(i);
    if(!(c>='0'&&c<='9'||c>='a'&&c<='z'||c>='A'&&c<='Z'||c==';'||c=='|'))return;
   }
   String row=time+";"+session+";"+detail;
   while(records.size()>=1600||size+row.length()>3200000)size-=records.removeFirst().length();
   records.addLast(row);size+=row.length();
  }
  private static void writeLine(ZipOutputStream zip,String row)throws IOException{
   zip.write((row+"\n").getBytes(StandardCharsets.UTF_8));
  }
  void write(ZipOutputStream zip,StringBuilder summary)throws IOException{
   if(records.isEmpty())return;
   String base="time_ms;session;sample;source";
   zip.putNextEntry(new ZipEntry("rgb-zones.csv"));
   writeLine(zip,base+";gain_percent;gamma_x100;saturation_percent;threshold_tenths_percent;blend;compensate_borders;correction_mode;air_rgb16_hex;left_rgb8_hex;top_rgb8_hex;right_rgb8_hex;bottom_rgb8_hex;dtls_sent;preview;floor_percent;highlight_compression");
   for(String row:records){
    int end=row.indexOf('|');
    if(end>0){
     String header=row.substring(0,end);
     writeLine(zip,header.split(";",-1).length==19?header+";":header);
    }
   }
   zip.closeEntry();
   zip.putNextEntry(new ZipEntry("rgb-lights.csv"));
   StringBuilder head=new StringBuilder(base+";dtls_sent;preview;light;position;channel;level_1_10;gated");
   for(String stage:new String[]{"mapped","smoothed","gain","corrected","adjusted","calibrated","output"})
    for(String c:new String[]{"r","g","b"})head.append(';').append(stage).append("16_").append(c);
   writeLine(zip,head.toString());
   for(String row:records){
    String[] split=row.split("[|]");
    String[] f=split[0].split(";",-1);
    if(f.length!=19&&f.length!=20)continue;
    String prefix=f[0]+";"+f[1]+";"+f[2]+";"+f[3]+";"+f[16]+";"+f[17]+";";
    for(int i=1;i<split.length;i++)writeLine(zip,prefix+split[i]);
   }
   zip.closeEntry();
   summary.append("RGB trace: ").append(records.size()).append(" recent frames, sampled approximately every 250 ms for the first 5 minutes, then every 2 s. Join rgb-zones.csv and rgb-lights.csv by session, sample and time_ms.\n")
    .append("Hybrid: rows with both Air and measured edges use the Measured profile. Other Air rows use Air.\n")
    .append("Air: 10 RRRRGGGGBBBB records in ID order 1–10. JointSpace: RRGGBB per zone in API order from 0. Empty means absent.\n")
    .append("For Air, correction_mode is 0 Off, 1 Standard, 2 Strong. Compare gain16 with corrected16 before gamma. JointSpace uses its own correction.\n")
    .append("Threshold 0 uses legacy gate. Adjusted includes gamma and saturation. Output includes lamp brightness, valid as sent only when dtls_sent=1. Exclude preview=1 for video analysis.\n");
  }
 }
}
