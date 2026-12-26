package local.tv.hue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Result of a callback that must be awaited by a worker, never the UI thread. */
final class CallbackResult<T> {
 private final CountDownLatch ready=new CountDownLatch(1);
 private boolean completed;
 private T value;
 private Throwable error;
 synchronized boolean complete(T result){
  if(completed)return false;
  value=result;completed=true;ready.countDown();return true;
 }
 synchronized boolean completeExceptionally(Throwable failure){
  if(failure==null)throw new IllegalArgumentException("Missing failure");
  if(completed)return false;
  error=failure;completed=true;ready.countDown();return true;
 }
 T get()throws InterruptedException,ExecutionException{
  ready.await();return result();
 }
 T get(long timeout,TimeUnit unit)throws InterruptedException,ExecutionException,TimeoutException{
  if(!ready.await(timeout,unit))throw new TimeoutException("Callback timed out");
  return result();
 }
 private synchronized T result()throws ExecutionException{
  if(error!=null)throw new ExecutionException(error);
  return value;
 }
}
