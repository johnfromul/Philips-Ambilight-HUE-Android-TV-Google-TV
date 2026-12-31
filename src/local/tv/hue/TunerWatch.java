package local.tv.hue;

import android.content.Context;
import org.json.JSONObject;

/** Separate bounded JointSpace connection. A saved preset alone is not proof of live TV. */
final class TunerWatch extends Thread {
 static final class State {
  final long at,changed;
  State(long at,long changed){this.at=at;this.changed=changed;}
  boolean live(long now){return at>=0&&now-at<=1500;}
 }
 static final State OFF=new State(-1,-1);
 volatile State state=OFF;
 private final Context context;
 private final String id;
 private volatile TvApiClient tv;
 private volatile boolean closed;
 TunerWatch(Context c,String session){super("jointspace-channel");context=c;id=session;}
 private static long now(){return System.nanoTime()/1000000L;}
 private void event(String msg){Diagnostics.event(id,"direct.tuner",msg);}
 void shutdown(){
  closed=true;interrupt();
  TvApiClient c=tv;if(c!=null)c.cancelMeasuredStream();
 }
 @Override public void run(){
  try{
   tv=new TvApiClient(context,id);
   long check=0,previous=-1;
   int errors=0;
   while(!closed){
    long start=now();
    try{
     if(start>=check){
      if(!"WatchTv".equalsIgnoreCase(tv.readActivity(true).optString("level1"))){
       if(previous>0)event("left");
       state=OFF;previous=-1;check=0;errors=0;
       tv.closeMeasuredStream();
       Thread.sleep(1500);continue;
      }
      check=start+1000;
     }
     if(closed)break;
     JSONObject channel=tv.readActivity(false).optJSONObject("channel");
     long next=channel==null?-1:channel.optLong("ccid",-1);
     if(next<=0)throw new java.io.IOException("No current channel");
     long t=now();
     State last=state;
     boolean baseline=previous<=0||!last.live(t);
     boolean changed=!baseline&&next!=previous;
     state=new State(t,baseline?-1:changed?t:last.changed);
     if(changed||baseline)event((changed?"change":"ready")+" request_ms="+(t-start));
     previous=next;errors=0;
     Thread.sleep(Math.max(30,180-(now()-start)));
    }catch(InterruptedException stop){break;}
    catch(Exception e){
     if(closed)break;
     tv.closeMeasuredStream();check=0;
     if(++errors==1)event("unavailable "+e.getClass().getSimpleName());
     Thread.sleep(errors==1?150:errors<4?1000:15000);
    }
   }
  }catch(InterruptedException stop){interrupt();}
  catch(Exception unavailable){if(!closed)event("disabled "+unavailable.getClass().getSimpleName());}
  finally{state=OFF;if(tv!=null)tv.closeMeasuredStream();}
 }
}
