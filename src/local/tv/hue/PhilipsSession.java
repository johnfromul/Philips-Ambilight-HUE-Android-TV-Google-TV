package local.tv.hue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** One read-only child per Direct Sync session. No socket, shell input or setting IDs. */
final class PhilipsSession implements AutoCloseable {
 private Process child;
 private boolean closed;

 // A new su invocation checks current authorization before reusing a privileged process.
 String request(String su,String apk)throws IOException,InterruptedException{
  final Process current;
  final boolean reuse;
  synchronized(this){
   if(closed||Thread.currentThread().isInterrupted())throw new InterruptedException();
   reuse=child!=null&&child.isAlive();
   if(!reuse){
    child=new ProcessBuilder(su,"-c","CLASSPATH='"+apk+"' /system/bin/app_process32 /system/bin local.tv.hue.PhilipsRead session").start();
   }
   current=child;
  }
  if(reuse&&RootAccess.verify(new ProcessBuilder(su,"-c","/system/bin/id -u").start(),1500)!=RootAccess.Status.GRANTED){
   reset();
   if(Thread.currentThread().isInterrupted())throw new InterruptedException();
   throw new IOException("Philips access unavailable");
  }
  if(Thread.currentThread().isInterrupted())throw new InterruptedException();
  return exchange(current,reuse?4800:6000);
 }

 static String exchange(Process process,long timeoutMs)throws IOException,InterruptedException{
  FutureTask<String> reply=new FutureTask<>(()->{
   OutputStream out=process.getOutputStream();
   out.write('S');
   out.flush();
   InputStream in=process.getInputStream();
   byte[] line=new byte[256];
   int used=0;
   while(used<line.length){
    int count=in.read(line,used,line.length-used);
    if(count<=0)throw new IOException("Missing Philips response");
    used+=count;
    if(line[used-1]=='\n')return new String(line,0,used-1,java.nio.charset.StandardCharsets.US_ASCII);
   }
   throw new IOException("Oversized Philips response");
  });
  Thread io=new Thread(reply,"philips-response");
  io.setDaemon(true);
  io.start();
  try{return reply.get(timeoutMs,TimeUnit.MILLISECONDS);}
  catch(ExecutionException|TimeoutException e){throw new IOException("Philips read failed",e);}
  finally{reply.cancel(true);}
 }

 @Override public void close(){
  synchronized(this){closed=true;}
  reset();
 }
 void reset(){
  Process p;
  synchronized(this){p=child;child=null;}
  if(p==null)return;
  // EOF terminates the child even when su relays the descriptors.
  try{p.getOutputStream().close();}catch(IOException ignored){}
  try{p.waitFor(250,TimeUnit.MILLISECONDS);}
  catch(InterruptedException e){Thread.currentThread().interrupt();}
  if(p.isAlive())p.destroyForcibly();
 }
}
