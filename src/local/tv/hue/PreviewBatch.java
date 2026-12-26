package local.tv.hue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** A preview phase must drain before the next phase or recovery can start. */
final class PreviewBatch implements AutoCloseable {
 interface Task {void run()throws Exception;}
 interface LampTask {void run(int id)throws Exception;}
 interface Pause {void sleep(int ms)throws InterruptedException;}

 private final ExecutorService pool=Executors.newFixedThreadPool(4);

 void together(Task... tasks)throws Exception{
  List<Future<Exception>> pending=new ArrayList<>(tasks.length);
  try{
   for(Task task:tasks){
    pending.add(pool.submit(()->{
     try{task.run();return null;}
     catch(Exception error){return error;}
    }));
   }
  }finally{
   // Even if scheduling a task fails, never race a late write against restoration.
   awaitAll(pending);
  }
  Exception failure=null;
  for(Future<Exception> result:pending){
   Exception error=result.get();
   if(error==null)continue;
   if(failure==null)failure=error;
   else if(failure!=error)failure.addSuppressed(error);
  }
  if(failure!=null)throw failure;
 }

 private static void awaitAll(List<Future<Exception>> pending)throws ExecutionException{
  boolean interrupted=false;
  ExecutionException failure=null;
  try{
   for(Future<Exception> result:pending){
    for(;;)try{result.get();break;}
    catch(InterruptedException e){interrupted=true;}
    catch(ExecutionException e){if(failure==null)failure=e;else failure.addSuppressed(e);break;}
   }
  }finally{if(interrupted)Thread.currentThread().interrupt();}
  if(failure!=null)throw failure;
 }

 void each(Set<Integer> ids,LampTask action)throws Exception{
  Task[] tasks=new Task[ids.size()];
  int index=0;
  for(int id:ids)tasks[index++]=()->action.run(id);
  together(tasks);
 }

 void pulse(Set<Integer> ids,boolean single,LampTask off,LampTask white,Pause pause)throws Exception{
  each(ids,off);
  pause.sleep(single?500:1000);
  each(ids,white);
  pause.sleep(1000);
 }

 @Override public void close(){pool.shutdown();}
}
