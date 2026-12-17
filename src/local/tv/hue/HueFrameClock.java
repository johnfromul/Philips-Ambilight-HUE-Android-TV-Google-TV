package local.tv.hue;

/** Single writer. A slightly early frame waits for its slot, never a queue of frames. */
final class HueFrameClock {
 static final long PERIOD=40_000_000L;
 private long last;
 private boolean started;
 long remaining(long now){return started?Math.max(0,PERIOD-(now-last)):0;}
 void sent(long now){last=now;started=true;}
 void awaitSlot()throws InterruptedException{
  long left;
  while((left=remaining(System.nanoTime()))>0)
   java.util.concurrent.TimeUnit.NANOSECONDS.sleep(left);
 }
}
