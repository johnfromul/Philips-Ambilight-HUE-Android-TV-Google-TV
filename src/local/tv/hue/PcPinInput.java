package local.tv.hue;

import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import java.io.*;
import java.util.function.Consumer;

/** One explicitly requested entry via the existing DUMP-protected provider.
 * No LAN listener, persistent file, command-line argument or logging of digits.
 */
final class PcPinInput {
 static final int TIMEOUT_MS=30000;
 private static PcPinInput active;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final Consumer<String> callback;
 private final long deadline=SystemClock.elapsedRealtime()+TIMEOUT_MS;
 private final Runnable timeout=()->deliver(null);
 private ParcelFileDescriptor reader;
 PcPinInput(Consumer<String> callback){
  this.callback=callback;
  synchronized(PcPinInput.class){
   if(active!=null)active.cancel();
   active=this;
  }
  main.postDelayed(timeout,TIMEOUT_MS);
 }
 static synchronized ParcelFileDescriptor open()throws FileNotFoundException{
  PcPinInput request=active;
  if(request==null||request.reader!=null||SystemClock.elapsedRealtime()>=request.deadline)
   throw new FileNotFoundException("No pending pairing");
  try{
   ParcelFileDescriptor[] ends=ParcelFileDescriptor.createPipe();
   request.reader=ends[0];
   new Thread(()->request.read(ends[0]),"PC-PIN").start();
   return ends[1];
  }catch(IOException e){throw new FileNotFoundException("PIN input unavailable");}
 }
 private void read(ParcelFileDescriptor fd){
  try(InputStream input=new ParcelFileDescriptor.AutoCloseInputStream(fd)){
   StringBuilder digits=new StringBuilder(4);
   for(int i=0;i<4;i++){
    int ch=input.read();
    if(ch<'0'||ch>'9')throw new IOException();
    digits.append((char)ch);
   }
   main.post(()->deliver(digits.toString()));
  }catch(IOException failure){main.post(()->deliver(null));}
 }
 private void deliver(String value){
  synchronized(PcPinInput.class){
   if(active!=this)return;
   cancel();
  }
  callback.accept(SystemClock.elapsedRealtime()>=deadline?null:value);
 }
 void cancel(){
  synchronized(PcPinInput.class){
   if(active==this)active=null;
   main.removeCallbacks(timeout);
   if(reader!=null)try{reader.close();}catch(IOException ignored){}
  }
 }
}
