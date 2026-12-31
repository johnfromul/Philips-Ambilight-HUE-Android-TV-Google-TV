package local.tv.hue;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.List;

/** One demand-driven reader. The Hue writer never waits for a JointSpace call. */
final class HybridMeasured implements Runnable {
 static final String KEY="hybrid_measured_159";
 static final String LIGHTS="hybrid_measured_highlights";
 private final boolean highlights;
 private boolean brightDemand;
 private Sample lightSample;
 private int lightFrames,lightReads;
 private final double[] scales;
 private long lastLight;
 static final String RESPONSE="hybrid_response";
 static final String[] LABELS={"Off","Standard","Fast"};
 static int mode(SharedPreferences p){
  int value=p.getInt(RESPONSE,1);
  return value>=0&&value<LABELS.length?value:1;
 }
 static final String TITLE="Hybrid · Air + JointSpace Measured";
 static boolean enabled(Context context){return context.getSharedPreferences("direct_tuning",0).getBoolean(KEY,false);}
 final SyncProfile profile;
 final boolean blend,borders;
 final int correction;
 private final Context context;
 private final String id;
 private final List<RootSyncCore.Lamp> lamps;
 private Thread worker;
 private volatile TvApiClient client;
 private volatile boolean closed;
 private boolean wanted;
 private long epoch;
 private volatile Sample latest;
 private volatile int requests,errors,black,valid;
 private int frames,used,episodes;
 private long nextLog;
 private boolean using;
 private double weight;
 private long smoothEpoch=-1;
 private DirectColorSmoother darkFilter;
 final int response;
 private boolean shadow;
 private final Excursions monitor;
 private final ColourTrace colours;
 private final BlackGuard blackGuard=new BlackGuard();
 private boolean holdBlack;
 private int blackHolds;
 private String sourceReason="start";
 private final int speed;
 private final AirLead lead;
 private final Handoff handoff;
 // All handoff state belongs to the Hue writer, never the receiver thread.
 void prepareAir(int[][] raw,long now,SyncProfile air,DirectColorSmoother filter,long ageMs){
  handoff.prepare(raw,now,air,filter,ageMs);
  // Only follow a change confirmed by consecutive Air samples.
  if(speed!=0&&response>0)filter.followColour(speed==2?.55:.28,ageMs);
 }
 static final class Handoff {
  private final int[] rawPeak,anchor,previous;
  private final boolean[] colourCut;
  private final int[] corrected=new int[3];
  private final long[] until;
  private long last,measuredAt;
  int resumed,protectedFrames;
  Handoff(int n){colourCut=new boolean[n];rawPeak=new int[n];anchor=new int[n];previous=new int[n];until=new long[n];}
  private static boolean neutral(int[] p,int peak){return min(p)*5>=peak*4;}
  private boolean neutralAir(int[] p,int peak,int mode){
   if(neutral(p,peak))return true;
   // Some sets send visibly warm raw greys. Use the same chroma
   // correction as the Air path before deciding to protect a lamp.
   if(mode==AirColorCorrection.OFF||p[0]!=peak)return false;
   AirColorCorrection.correct(p,corrected,mode==AirColorCorrection.STRONG);
   return neutral(corrected,peak);
  }
  void prepare(int[][] raw,long now,SyncProfile air,DirectColorSmoother filter,long ageMs){
   boolean fresh=last!=0&&now>last&&now-last<=100000000L&&ageMs>=0&&ageMs<200;
   boolean leaving=fresh&&measuredAt!=0&&now-measuredAt<=120000000L;
   for(int i=0;i<raw.length;i++){
    int[] p=raw[i];int peak=max(p),old=rawPeak[i];rawPeak[i]=peak;
    if(now>=until[i]){anchor[i]=0;colourCut[i]=false;}
    boolean start=leaving&&old<4096&&peak>old+128&&previous[i]>0;
    if(anchor[i]==0){colourCut[i]=false;if(!start)continue;}
    // A real cut to a brighter saturated target can also leave the Air
    // filter far below the last blue or warm Measured value. Require a
    // strong rise in this lamp, never infer it from another zone.
    boolean grey=neutralAir(p,peak,air.airCorrection);
    // A widening spectrum can precede a white cut by several frames
    // (e.g. 0/392/1052 to 8142/8400/5718). Require a large local
    // rise and a target already near the outgoing brightness.
    boolean pale=min(p)*5>=peak*3&&peak>=4*old&&peak*air.gain>=75*previous[i];
    // OLED810 Air also reports a warm white ramp when correction
    // is off. Rebase in its actual hue without altering the colour.
    boolean warm=p[0]==peak&&p[1]>=p[2]&&p[1]*4>=peak*3&&p[2]*20>=peak*9;
    // A saturated cut may start at 60–100% of the outgoing level
    // even though the smoothed Air output still sits at the floor.
    // Bridge only the first tick of this uncertain rise. Never
    // promote an isolated dim colour or latch the guard on a plateau.
    boolean firstStep=old<=1024&&peak>=4096&&peak>=old*4&&
        peak*air.gain>=60*previous[i]&&peak*air.gain<125*previous[i]&&!pale;
    boolean cut=firstStep||(peak>=4096&&(peak*air.gain>=125*previous[i]||pale))||
        (warm&&old>=1024&&peak>old+1024);
    if(anchor[i]!=0&&!grey&&cut)colourCut[i]=true;
    if(!fresh||peak==0||peak<old||(!grey&&!cut&&!colourCut[i])){
     anchor[i]=0;colourCut[i]=false;continue;
    }
    // A real increase in this lamp's Air zone distinguishes a rising exit
    // from a timeout, another lamp brightening or a genuine fade to black.
    if(anchor[i]==0){
     colourCut[i]=!grey;
     anchor[i]=previous[i];until[i]=now+(grey?320000000L:firstStep?38000000L:120000000L);resumed++;
     // The last output already includes the Measured gain and gamma. Undo
     // Air gamma and gain before rebasing the filter in the incoming hue.
     double x=anchor[i]/65535.0;
     if(air.gamma!=100)x=Math.pow(x,100.0/air.gamma);
     filter.resume(i,p,(int)Math.min(65535,Math.round(x*65535*100/air.gain)));
    }
   }
   if(!fresh)measuredAt=0;
  }
  // The Air ramp itself can still start below the outgoing level, even
  // with smoothing disabled. Protect only a short, locally rising exit.
  void protect(int[][] rgb,long now,boolean measured){
   for(int i=0;i<rgb.length;i++){
    int floor=anchor[i];
    if(floor==0)continue;
    int[] p=rgb[i];int peak=max(p);
    if(peak==0||(!colourCut[i]&&!neutral(p,peak))||now>=until[i]){anchor[i]=0;continue;}
    if(peak>=floor){if(!measured)anchor[i]=0;continue;}
    protectedFrames++;
    for(int k=0;k<3;k++)p[k]=(int)Math.round(p[k]*(double)floor/peak);
   }
  }
  void remember(int[][] rgb,long now,boolean measured){
   last=now;
   if(measured)measuredAt=now;
   for(int i=0;i<rgb.length;i++){
    int peak=max(rgb[i]);
    // Only retain a Measured anchor. An intervening low Air frame
    // must not erase the outgoing level before the real rise arrives.
    if(measured)previous[i]=peak;
    if(peak==0)anchor[i]=0;
   }
  }
 }
 private int previousPeak,bursts,earlyBlack,dropStart;
 private boolean renderingBlack;
 private long lastAir,probeUntil,nextProbe;
 private volatile long fastUntil, risingUntil;
 int[][] finish(int[][] rgb,long now,boolean measured){
  return finish(rgb,now,measured,null);
 }
 int[][] finish(int[][] rgb,long now,boolean measured,int[][] beforeGain){
  if(holdBlack&&!measured){
   for(int[] pixel:rgb)java.util.Arrays.fill(pixel,0);
   blackHolds++;
  }
  handoff.protect(rgb,now,measured);
  colours.capture(rgb);
  if(lead!=null){
   boolean handoff=measured&&weight<1&&SystemClock.elapsedRealtime()<risingUntil;
   lead.apply(now/1000L,measured,handoff,rgb);
  }
  if(!measured&&lightSample!=null){
   boolean adjusted=false;
   double alpha=response==0||lastLight==0?1:1-Math.exp(-(now-lastLight)/(response*10000000.0));
   for(int i=0;i<rgb.length;i++){
    int[] p=rgb[i];
    double target=lightScale(p,lightSample.mapped[i],beforeGain==null?p:beforeGain[i]);
    // Never carry dimming over to a saturated lamp or a stale sample.
    double scale=target==1||scales[i]==0?target:scales[i]+alpha*(target-scales[i]);
    scales[i]=scale;
    if(scale<1){
     for(int c=0;c<3;c++)p[c]=(int)Math.round(p[c]*scale);
     adjusted=true;
    }
   }
   if(adjusted)lightFrames++;
   lastLight=now;
  }else if(lastLight!=0){lastLight=0;java.util.Arrays.fill(scales,0);}
  handoff.remember(rgb,now,measured);
  monitor.observe(now,rgb,measured);
  colours.observe(now,rgb,measured,sourceReason);
  return rgb;
 }
 // Ring of three input/output pairs per lamp. Log the strongest chroma
 // change and the latest route change per reporting window, even if the
 // peak was constant or too small for the brightness excursion monitor.
 static final class ColourTrace {
  private final int[][] ring;
  private final int[] saved=new int[18];
  private final long[] times=new long[3];
  private int slot,history,best,lamp,span,route,mask,changes;
  private long last,at;
  private String prev="start",transition="none";
  ColourTrace(int n){ring=new int[3][n*6];}
  void capture(int[][] rgb){
   for(int i=0;i<rgb.length;i++)System.arraycopy(rgb[i],0,ring[slot],6*i,3);
  }
  void observe(long now,int[][] pixels,boolean measured,String why){
   if(now<=last||now-last>100000000L){history=0;mask=0;}
   if(history>0&&!why.equals(prev)){transition=prev+"-"+why;changes++;}
   last=now;prev=why;times[slot]=now;mask=((mask<<1)|(measured?1:0))&7;
   int[] here=ring[slot],old=ring[(slot+2)%3];
   for(int i=0;i<pixels.length;i++){
    int j=6*i;
    System.arraycopy(pixels[i],0,here,j+3,3);
    if(history<2)continue;
    int x=max(pixels[i]),y=Math.max(old[j+3],Math.max(old[j+4],old[j+5]));
    if(Math.min(x,y)<192)continue;
    int delta=0;
    for(int c=j+3;c<j+6;c++)delta=Math.max(delta,Math.abs(here[c]*1000/x-old[c]*1000/y));
    if(delta>=60&&delta>best){
     best=delta;lamp=i;at=now;route=mask;
     span=(int)((now-times[(slot+1)%3])/1000000);
     for(int k=0;k<3;k++)System.arraycopy(ring[(slot+1+k)%3],j,saved,k*6,6);
    }
   }
   slot=(slot+1)%3;history=Math.min(history+1,3);
  }
  String drain(){
   StringBuilder b=new StringBuilder(" route=").append(prev).append(" route_changes=").append(changes)
     .append(" last_change=").append(transition).append(" chroma_permille=").append(best);
   if(best>0){
    b.append(" chroma_lamp_index=").append(lamp).append(" chroma_age_ms=").append(Math.max(0,(System.nanoTime()-at)/1000000))
     .append(" chroma_span_ms=").append(span).append(" chroma_mask=").append(route).append(" pre_post_rgb16=");
    for(int k=0;k<18;k++){if(k>0)b.append(k%6==0?'|':k%3==0?'/':',');b.append(saved[k]);}
   }
   best=changes=0;transition="none";return b.toString();
  }
 }

 // Largest reversal before lamp calibration per reporting window.
 static final class Excursions {
  private final int[] older,last;
  private long time,previousTime,at;
  private boolean wasMeasured;
  int switches,events,worst,index,a,b,c,span,route;
  private int history;
  Excursions(int n){older=new int[n];last=new int[n];}
  void observe(long now,int[][] pixels,boolean measured){
   if(now<=time||now-time>100000000L){previousTime=0;time=0;history=0;}
   if(time!=0&&measured!=wasMeasured)switches++;
   history=((history<<1)|(measured?1:0))&7;
   for(int i=0;i<pixels.length;i++){
    int x=max(pixels[i]),y=last[i],z=older[i];
    if(previousTime!=0 && ((y>x&&y>z)||(y<x&&y<z))){
     int magnitude=Math.min(Math.abs(y-z),Math.abs(y-x));
     if(magnitude>=1024){
      events++;
      if(magnitude>worst){
       worst=magnitude;index=i;at=time;a=z;b=y;c=x;route=history;
       span=(int)((now-previousTime)/1000000);
      }
     }
    }
    older[i]=y;last[i]=x;
   }
   previousTime=time;time=now;wasMeasured=measured;
  }
  String drain(){
   String s=" switches="+switches+" excursions="+events+" max_delta16="+worst;
   if(worst>0)s+=" lamp_index="+index+" peaks16="+a+","+b+","+c+" span_ms="+span+
       " peak_age_ms="+Math.max(0,(System.nanoTime()-at)/1000000)+" measured_mask="+route;
   switches=events=worst=0;
   return s;
  }
 }
 private static int max(int[] v){return Math.max(v[0],Math.max(v[1],v[2]));}
 private static int min(int[] v){return Math.min(v[0],Math.min(v[1],v[2]));}
 // Use post-correction Air chroma so the warm OLED807 Strong profile qualifies.
 private static boolean candidate(int[] p){int peak=max(p);return peak>92*257&&min(p)*100>peak*81;}
 static double lightScale(int[] p,int[] measured){
  return lightScale(p,measured,p);
 }
 static double lightScale(int[] p,int[] measured,int[] beforeGain){
  if(!candidate(p))return 1;
  int peak=max(p),m=max(measured);
  if(m<65*257||min(measured)*100<m*70)return 1;
  double neutral=1-HybridGate.fade(min(p)*1000/peak,810,925);
  double confidence=(1-HybridGate.fade(m,65*257,76*257))*(1-HybridGate.fade(min(measured)*1000/m,700,795));
  // Measured peak is a luminance hint only. Preserve Air hue, never increase gain.
  double ceiling=65535*Math.min(1,1-.0032*(170-m/257.0));
  // Some Air streams plateau near half scale even on white. Use the
  // unamplified signal so the user's gain doesn't select another curve.
  // Crossfade back to the original limit on full-range Air. No history,
  // extra polling or brightness boost. Never change the Air hue.
  int air=max(beforeGain);
  // A full-range neutral ramp can pass through the same 50% Air level.
  // Only apply the extra relative curve to warm pre-correction Air
  // (blue/peak about 0.6–0.7 on the compressed stream). Ease it out
  // towards balanced RGB. Keep the original absolute ceiling throughout.
  double warm=air==0?0:HybridGate.fade(beforeGain[2]*1000/air,750,920);
  double lowRange=warm*HybridGate.fade(air,135*257,158*257)
      *(1-HybridGate.fade(air,62*257,120*257))
      *(1-HybridGate.fade(peak,92*257,120*257));
  double absolute=Math.max(0,1-ceiling/peak);
  double relative=Math.min(.25,.00215*(255-m/257.0));
  return 1-neutral*confidence*(absolute+lowRange*(relative-absolute));
 }
 private boolean bright(int[][] pixels){
  if(!highlights||pixels==null)return false;
  for(int[] p:pixels)if(candidate(p))return true;
  return false;
 }
 private void demand(boolean need){
  if(need==wanted||closed)return;
  epoch++;latest=null;wanted=need;
  if(need){
   episodes++;
   if(worker==null){worker=new Thread(this,"hue-dark-detail");worker.setDaemon(true);worker.start();}
  }
  notifyAll();
 }
 // Wake the reader as soon as the strongest channel starts falling, before the next Hue tick.
 // Keep a short cooldown so high-motion scenes cannot force full-rate polling.
 synchronized void onAir(int[][] zones,long time){
  if(speed==0||closed)return;
  int peak=0;
  for(int[] p:zones)for(int c:p)peak=Math.max(peak,c);
  int old=previousPeak;previousPeak=peak;
  long dt=time-lastAir;lastAir=time;
  if(dt<=160&&old<4096&&peak>old+128)risingUntil=time+90;
  else if(dt>160||peak<old)risingUntil=0;
  if(dt>160||peak>old+Math.max(512,old/10)){
   probeUntil=0;
   if(peak>=4096)demand(false);
  }else if(old>=4096&&time>=nextProbe&&(old-peak)*100>=old*(speed==2?4:7)){
   bursts++;dropStart=old;nextProbe=time+550;probeUntil=time+300;fastUntil=time+140;
   demand(true);
  }
 }
 int[][] render(Sample s,long now,int[][] airOutput,RgbTrace trace,int[][] zones){
  boolean blackNow=HybridGate.peak(s.edges)==0;
  if(smoothEpoch!=s.epoch||darkFilter==null||(blackNow&&!renderingBlack)){
   darkFilter=new DirectColorSmoother(response/100.0,profile.gain);
   smoothEpoch=s.epoch;
  }
  renderingBlack=blackNow;
  int[][] amplified=darkFilter.apply(s.mapped,now);
  int[][] corrected=correction==0?amplified:DirectColorCorrection.apply(amplified,correction==2?.75:.5);
  trace.profile(profile);
  int[][] dark=trace.process(now,s.edges,zones,s.mapped,darkFilter.beforeGain(),amplified,corrected,blend,borders,correction);
  softenShadows(dark,darkFilter.beforeGain());
  return HybridGate.mix(airOutput,dark,weight);
 }
 // Preserve hue and real dark detail. Only remove extra amplification
 // in the first few source levels, with a smooth return by RGB8 peak 8.
 // Never brighten a deliberately dim profile or modify standalone Measured.
 static void softenShadows(int[][] adjusted,int[][] beforeGain){
  for(int i=0;i<adjusted.length;i++){
   int input=max(beforeGain[i]);
   if(input>=8*257)continue;
   int[] p=adjusted[i];int out=max(p);
   if(out<=input)continue;
   double scale=1-HybridGate.fade(input,257,8*257)*(out-input)/out;
   for(int c=0;c<3;c++)p[c]=(int)Math.round(p[c]*scale);
  }
 }
 // Hold only a recent confirmed all-zone blackout while a fresh Air frame
 // still has the known achromatic bottom code. Never latch a dark scene.
 static final class BlackGuard {
  private long at=-1;
  boolean update(long now,boolean fresh,int[][] zones,boolean valid,boolean black,long sampleTime){
   if(valid){at=black?sampleTime:-1;return false;}
   if(at<0)return false;
   if(!fresh||now<at||now-at>900||zones==null||zones.length!=10){at=-1;return false;}
   for(int[] p:zones){
    if(p==null||p.length!=3||max(p)>256||min(p)!=max(p)){at=-1;return false;}
   }
   return true;
  }
 }
 static int retryMs(int failures){return failures<=1?300:failures==2?900:3000;}
 static final class Sample {
  final long epoch,time;
  final int[][][] edges;
  final int[][] mapped;
  Sample(long e,long t,int[][][] src,int[][] rgb){epoch=e;time=t;edges=src;mapped=rgb;}
 }
 HybridMeasured(Context c,List<RootSyncCore.Lamp> selection,String session){
  context=c;lamps=selection;id=session;
  SharedPreferences p=c.getSharedPreferences("direct_tuning",0);
  highlights=p.getBoolean(LIGHTS,true);
  scales=new double[selection.size()];monitor=new Excursions(selection.size());
  colours=new ColourTrace(selection.size());
  handoff=new Handoff(selection.size());
  speed=mode(p);
  lead=speed==0?null:new AirLead(selection.size(),speed==2?2.0:1.25);
  profile=DirectSmoothing.settings(c,"measured");response=DirectSmoothing.load(c,"hybrid");
  blend=p.getBoolean("blend_zones",true);
  borders=p.getBoolean("compensate_borders",true);
  int mode=p.getInt("color_mode",p.getBoolean("color_correction",true)?1:0);
  correction=mode>=0&&mode<=2?mode:1;
  Diagnostics.event(id,"direct.hybrid.start","response="+LABELS[speed]+" revision=test59-165 smoothing_cs="+response+" gain="+profile.gain+" gamma="+profile.gamma+" highlights="+highlights+" max_age_ms="+HybridGate.MAX_AGE_MS);
 }
 private void report(String stage){
  Diagnostics.event(id,stage,"response="+LABELS[speed]+" bursts="+bursts+" early_black="+earlyBlack+" frames="+frames+" episodes="+episodes+" polls="+requests+" valid="+valid+" black="+black+" used="+used+" errors="+errors+" lead_brakes="+(lead==null?0:lead.brakes)+" handoff_resumes="+handoff.resumed+" highlight_reads="+lightReads+" highlight_frames="+lightFrames+" current="+(using?"measured":"air")+" guarded="+handoff.protectedFrames+" black_holds="+blackHolds+
     " chroma_guards="+(lead==null?0:lead.chromaGuards)+" grey_guards="+(lead==null?0:lead.greyGuards)+
     monitor.drain()+colours.drain());
 }
 Sample select(int[][] zones,long airTime){return select(zones,airTime,null);}
 synchronized Sample select(int[][] zones,long airTime,int[][] corrected){
  lightSample=null;
  long now=SystemClock.elapsedRealtime();
  boolean freshAir=now>=airTime&&now-airTime<200;
  weight=freshAir?HybridGate.weight(zones,shadow):0;
  shadow=weight>0;
  frames++;
  boolean probing=freshAir&&speed!=0&&now<probeUntil;
  brightDemand=freshAir&&weight==0&&bright(corrected);
  demand(weight>0||probing||brightDemand);
  Sample s=latest;
  boolean use=wanted&&s!=null&&HybridGate.fresh(s.time,now,s.epoch,epoch);
  boolean validReading=use;
  int peak=use?HybridGate.peak(s.edges):-1;
  if(use){
   if(brightDemand&&peak>=64)lightSample=s;
   if(probing&&peak==0&&previousPeak*4<=dropStart*3){
    // Only the worker's double-confirmed all-zone zero can bypass the Air tail.
    if(weight<1)earlyBlack++;
    weight=1;
    probeUntil=Math.min(nextProbe+500,now+180);
   }else if(peak==0&&weight>0)weight=1;
   else weight*=HybridGate.fade(peak,48,64);
   use=weight>0;
  }
  holdBlack=blackGuard.update(now,freshAir,zones,validReading,use&&peak==0,validReading?s.time:0);
  sourceReason=holdBlack?"black_hold":use?(peak==0?"black":weight<1?"blend":"shadow"):
     !freshAir?"air_stale":!wanted?"air":!validReading?(s==null?"waiting":"expired"):
     lightSample!=null?"highlight":"bright";
  if(use)used++;else darkFilter=null;
  using=use;
  if(now>=nextLog){report("direct.hybrid.window");nextLog=now+5000;}
  return use?s:null;
 }
 public void run(){
  int[] sizes=null;
  int zeros=0,failures=0;
  long retryAt=0;
  long previous=-1,delayUntil=0,previousBlack=0;
  MeasuredEdges trim=new MeasuredEdges();
  DirectBorderCompensator bc=new DirectBorderCompensator();
  try{
   while(!closed){
    long gen;boolean wantLight;
    synchronized(this){
     while(!closed&&!wanted){
      if(client==null)wait();
      else {wait(4000);if(!wanted&&client!=null)break;}
     }
     if(closed)return;
     gen=wanted?epoch:-1;wantLight=brightDemand;
    }
    if(gen<0){disconnect();continue;}
    // A change of demand must not bypass backoff on a broken API.
    long delay=Math.max(retryAt,previous==gen?delayUntil:0)-SystemClock.elapsedRealtime();
    if(delay>0){synchronized(this){if(!closed&&wanted&&epoch==gen)wait(delay);}continue;}
    try{
     if(previous!=gen){previous=gen;zeros=0;bc=new DirectBorderCompensator();delayUntil=0;}
     if(client==null){
      client=new TvApiClient(context,id);
      if(closed)return;
      client.limitOperationTime(1200);
      if(sizes==null){
       sizes=JointSpace.topology(client.getAmbilightTopology());
       if(sizes[0]==0||sizes[1]==0||sizes[2]==0)throw new java.io.IOException("Incomplete sides");
      }
      client.openMeasuredStream();
     }
     synchronized(this){if(closed||!wanted||epoch!=gen)continue;}
     long start=SystemClock.elapsedRealtime();
     client.limitOperationTime(500);
     requests++;if(wantLight)lightReads++;
     int[][][] raw=DirectTvApiSource.zones(client.readFrame(false).getJSONObject("layer1"),sizes);
     int peak=HybridGate.peak(raw);
     if(!HybridGate.fresh(start,SystemClock.elapsedRealtime(),gen,gen)){zeros=0;latest=null;continue;}
     failures=0;retryAt=0;
     if(peak==0){zeros=start-previousBlack>200?1:zeros+1;previousBlack=start;}else zeros=0;
     delayUntil=start+(speed!=0&&(zeros==1||start<fastUntil)?35:wantLight?100:80);
     // Two zero readings confirm black. Discard a bright prior scene while the TV catches up.
     if(peak>=64&&!wantLight){latest=null;continue;}
     if(zeros==1)continue;
     int[][][] e=trim.apply(raw,System.nanoTime());
     int[][] l=e[0],t=e[1],r=e[2],b=e[3];
     if(borders){
      DirectBorderCompensator.Frame f=bc.apply(l,t,r,b,System.nanoTime());
      l=f.left;t=f.top;r=f.right;b=f.bottom;
     }
     int[][] rgb=new int[lamps.size()][];
     for(int i=0;i<rgb.length;i++)rgb[i]=DirectZoneMapper.map(lamps.get(i).angle,l,t,r,b,blend);
     synchronized(this){
      if(!closed&&wanted&&epoch==gen){
       latest=new Sample(gen,start,raw,rgb);valid++;if(peak==0)black++;
      }
     }
    }catch(Exception e){
     if(closed)return;
     errors++;latest=null;sizes=null;zeros=0;disconnect();
     int retry=retryMs(++failures);retryAt=SystemClock.elapsedRealtime()+retry;
     if(errors==1||errors%20==0)Diagnostics.event(id,"direct.hybrid.fallback","source=air error="+e.getClass().getSimpleName()+" retry_ms="+retry);
    }
   }
  }catch(InterruptedException exit){Thread.currentThread().interrupt();}
  finally{disconnect();}
 }
 private void disconnect(){TvApiClient api=client;client=null;if(api!=null)api.closeMeasuredStream();}
 void close(){
  synchronized(this){closed=true;wanted=false;latest=null;notifyAll();}
  TvApiClient api=client;if(api!=null)api.cancelHybridRead();
  if(worker!=null){
   worker.interrupt();
   try{worker.join(300);}catch(InterruptedException e){Thread.currentThread().interrupt();}
  }
  report("direct.hybrid.end");
 }
}
