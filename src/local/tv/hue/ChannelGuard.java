package local.tv.hue;

/** Single consumer on the colour thread. All timestamps are monotonic ms. */
final class ChannelGuard {
 static final int BEFORE=500, WAIT=350, LIMIT=6200;
 // In fast zapping the previous channel can still surface briefly after a new ccid.
 static final int BURST=5000, LAG=2300, STABLE=750;
 interface Events {void log(String message);}
 private final Events events;
 private int previous=-1;
 private long since=-1,until,used=-1,seen=-1,picture=-1;
 private boolean confirmed,rapid;
 ChannelGuard(Events events){this.events=events;}
 // A transient poll timeout cannot cancel an already verified switch.
 // A known source change still cancels it immediately.
 boolean tunerActive(boolean recent,boolean lastWasTv){
  return recent||(confirmed&&lastWasTv);
 }
 boolean hold(long now,int peak,boolean live,long changed){
  boolean drop=previous>=30&&peak<=12;
  previous=peak;
  if(!live){
   seen=-1;rapid=false;
   return since>=0&&release(now,"source");
  }
  if(changed>seen&&changed<=now){
   rapid=confirmed||(seen>=0&&changed-seen<=BURST);
   seen=changed;
  }
  boolean fresh=seen>used&&seen>=now-LAG;
  if(since<0){
   if(!drop&&!(rapid&&fresh&&peak<=12))return false;
   since=now;until=now+WAIT;
   events.log("pending peak="+peak);
  }
  if(seen>used&&seen>=since-(rapid?LAG:BEFORE)&&seen<=until){
   used=seen;
   until=(confirmed?seen:since)+LIMIT;
   confirmed=true;picture=-1;
   events.log("confirmed delta_ms="+(seen-since)+" remain_ms="+(until-now)+" rapid="+rapid);
  }
  if(peak>16){
   if(!confirmed||!rapid)return release(now,"picture");
   if(picture<0)picture=now;
   if(now-used>=LAG&&now-picture>=STABLE)return release(now,"stable");
  }else picture=-1;
  if(now>=until)return release(now,confirmed?"limit":"unchanged");
  return true;
 }
 private boolean release(long now,String why){
  events.log("release reason="+why+" duration_ms="+(now-since)+" confirmed="+confirmed);
  since=picture=-1;confirmed=false;
  return false;
 }
}
