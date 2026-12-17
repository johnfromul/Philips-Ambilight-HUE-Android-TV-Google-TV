package local.tv.hue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A preview phase must drain before the next phase or recovery can start. */
final class PreviewBatch implements AutoCloseable {
 interface Task {void run()throws Exception;}
 interface LampTask {void run(int id)throws Exception;}
 interface Pause {void sleep(int ms)throws InterruptedException;}

 private final ExecutorService pool=Executors.newFixedThreadPool(4);

 void together(Task... tasks)throws Exception{
  List<CompletableFuture<Exception>> pending=new ArrayList<>(tasks.length);
  try{
   for(Task task:tasks){
    pending.add(CompletableFuture.supplyAsync(()->{
     try{task.run();return null;}
     catch(Exception error){return error;}
    },pool));
   }
  }finally{
   // Even if scheduling a task fails, never race a late write against restoration.
   CompletableFuture.allOf(pending.toArray(new CompletableFuture<?>[0])).join();
  }
  Exception failure=null;
  for(CompletableFuture<Exception> result:pending){
   Exception error=result.join();
   if(error==null)continue;
   if(failure==null)failure=error;
   else if(failure!=error)failure.addSuppressed(error);
  }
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
