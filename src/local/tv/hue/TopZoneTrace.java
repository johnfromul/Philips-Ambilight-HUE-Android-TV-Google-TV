package local.tv.hue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Per-session observation for the Measured source. The sync worker calls read
 * and send in order. Never sample the start-up probe or a previous frame. */
final class TopZoneTrace {
 static final String EVENT="direct.measured.top";
 static final String EDGES="direct.measured.edges";
 String session;
 private long next,number,lastEdges;
 private int previousMask;
 void reset(){raw=null;next=number=lastEdges=0;previousMask=-1;}
 // Independent of the configured lamp positions. Capture changes immediately,
 // including rollback to the advertised size, and a heartbeat once a second.
 void edges(String fallback,long now,int[][][] frame,int[][][] used,boolean blendZones){
  int mask=0;
  for(int i=0;i<4;i++)if(used[i].length!=frame[i].length)mask|=1<<i;
  if(mask==previousMask&&now-lastEdges<1_000_000_000L)return;
  previousMask=mask;lastEdges=now;
  StringBuilder row=new StringBuilder(400).append(blendZones);
  String digits="0123456789ABCDEF";
  for(int i=0;i<4;i++){
   row.append(';').append(frame[i].length).append(';').append(used[i].length).append(';');
   for(int[] p:frame[i])for(int c:p)row.append(digits.charAt(c>>4)).append(digits.charAt(c&15));
  }
  Diagnostics.event(session==null?fallback:session,EDGES,row.toString());
 }
 private int[][] raw,adjusted,mapped,smoothed,corrected;
 private boolean blend;
 void capture(long now,int[][] top,int[][] afterBorders,int[][] positions,int[][] filtered,int[][] output,boolean blendZones){
  raw=null;
  if(top.length==0 || (number>0 && now<next))return;
  // These arrays are new on each read and are never modified by the sender.
  raw=top;adjusted=afterBorders;mapped=positions;smoothed=filtered;corrected=output;blend=blendZones;
 }
 boolean pending(){return raw!=null;}
 private static void rgb(StringBuilder text,int[] value){
  for(int v:value)text.append(';').append(v);
 }
 String finish(long now,int lamp,int channel,int index,int brightness,boolean preview,boolean sent,
               int red,int green,int blue){
  int[][] top=raw;
  raw=null;
  next=now+1_000_000_000L;
  StringBuilder text=new StringBuilder(512);
  int lit=0;
  for(int[] p:top)if((p[0]|p[1]|p[2])!=0)lit++;
  text.append(++number).append(';').append(top.length).append(';').append(lit)
      .append(';').append(blend).append(';').append(lamp).append(';').append(channel)
      .append(';').append(brightness).append(';').append(preview).append(';').append(sent);
  for(int[][] side:new int[][][]{top,adjusted}){
   for(int c=0;c<3;c++){
    int sum=0;
    for(int[] p:side)sum+=p[c];
    text.append(';').append(Math.round(sum*257.0/side.length));
   }
  }
  rgb(text,mapped[index]);rgb(text,smoothed[index]);rgb(text,corrected[index]);
  text.append(';').append(red).append(';').append(green).append(';').append(blue);
  for(int[] p:top)rgb(text,p);
  return text.toString();
 }

 // Keep the CSV small even when syncing for hours. Full history rotates with normal diagnostics.
 static final class Export {
  private final ArrayDeque<String> rows=new ArrayDeque<>();
  private int width;
  private final ArrayDeque<String> edgeRows=new ArrayDeque<>();
  private final String[] sides={"left","top","right","bottom"};
  private String latest;
  void addEdges(long time,String session,String detail){
   if(!session.matches("[a-zA-Z0-9_-]+"))return;
   String[] fields=detail.split(";",-1);
   if(fields.length!=13||!("true".equals(fields[0])||"false".equals(fields[0])))return;
   StringBuilder label=new StringBuilder(session);
   for(int i=0;i<4;i++){
    String declared=fields[1+3*i],used=fields[2+3*i],raw=fields[3+3*i];
    if(!declared.matches("[0-9]{1,3}")||!used.matches("[0-9]{1,3}")||
       Integer.parseInt(used)>Integer.parseInt(declared)||raw.length()!=6*Integer.parseInt(declared)||
       !raw.matches("[0-9A-F]*"))return;
    label.append(' ').append(sides[i]).append('=').append(used).append('/').append(declared);
   }
   latest=label.toString();
   if(edgeRows.size()==600)edgeRows.removeFirst();
   edgeRows.addLast(time+";"+session+";"+detail);
  }
  void add(long time,String session,String detail){
   String[] fields=detail.split(";",3);
   if(fields.length!=3)return;
   int size=Integer.parseInt(fields[1]);
   if(size<1||size>128||!session.matches("[a-zA-Z0-9_-]+"))return;
   if(rows.size()==600)rows.removeFirst();
   rows.addLast(time+";"+session+";"+detail);
   width=Math.max(width,size);
  }
  void write(ZipOutputStream zip,StringBuilder summary)throws IOException{
   if(!edgeRows.isEmpty()){
    StringBuilder columns=new StringBuilder("time_ms;session;blend");
    for(String side:sides)columns.append(';').append(side).append("_declared;").append(side)
        .append("_used;").append(side).append("_raw_rgb_hex");
    zip.putNextEntry(new ZipEntry("measured-edges.csv"));
    zip.write(columns.append('\n').toString().getBytes(StandardCharsets.UTF_8));
    for(String row:edgeRows)zip.write((row+"\n").getBytes(StandardCharsets.UTF_8));
    zip.closeEntry();
    summary.append("Measured edges, latest used/declared (0/0 = absent): ").append(latest)
        .append("\nmeasured-edges.csv: ").append(edgeRows.size())
        .append(" samples, raw RRGGBB per zone from index 0, before trimming and border compensation.\n");
   }
   if(rows.isEmpty())return;
   StringBuilder header=new StringBuilder("time_ms;session;sample;zones;nonblack;blend;light;channel;level_1_10;preview;dtls_sent");
   for(String key:new String[]{"mean16","after_borders_mean16","mapped16","smoothed_gain16","corrected16","output16"})
    for(String c:new String[]{"r","g","b"})header.append(';').append(key).append('_').append(c);
   for(int i=0;i<width;i++)for(String c:new String[]{"r","g","b"})
    header.append(";top_").append(i).append('_').append(c).append('8');
   zip.putNextEntry(new ZipEntry("measured-top.csv"));
   zip.write((header+"\n").getBytes(StandardCharsets.UTF_8));
   for(String row:rows){
    int size=Integer.parseInt(row.split(";",5)[3]);
    StringBuilder line=new StringBuilder(row);
    for(int j=size;j<width;j++)line.append(";;;");
    zip.write(line.append('\n').toString().getBytes(StandardCharsets.UTF_8));
   }
   zip.closeEntry();
   summary.append("Measured top samples in measured-top.csv: ").append(rows.size())
       .append(" (latest 600, first lamp at T, raw RGB8 in JointSpace index order from 0, output16 valid when dtls_sent=true)\n");
  }
 }
}
