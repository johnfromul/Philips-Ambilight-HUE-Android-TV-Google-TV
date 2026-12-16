package local.tv.hue;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;

public final class UpdateCheckJob extends JobService {
    private final Handler main = new Handler(Looper.getMainLooper());
    private Thread worker;
    @Override public boolean onStartJob(JobParameters params) {
        if(!UpdateChecks.scheduled(this)){
            UpdateChecks.reconcile(this);
            return false;
        }
        Context c=AppLanguage.wrap(this);
        worker=new Thread(()->{
            String tag=null;
            boolean retry=false;
            try {
                String version=UpdateChecks.version(c);
                JSONObject release=AppUpdates.findRelease(version,UpdateChecks.includeBeta(c,version));
                if(release!=null)tag=release.getString("tag_name");
            } catch(Exception e){
                retry=true;
                android.util.Log.w("HueUpdateCheck","Release check failed",e);
            }
            String result=tag;
            boolean failed=retry;
            Thread current=Thread.currentThread();
            main.post(()->{
                if(worker!=current)return;
                worker=null;
                if(!UpdateChecks.scheduled(c)){jobFinished(params,false);return;}
                UpdateChecks.record(c,result,failed);
                try {
                    if(result!=null &&
                            UpdateVersion.eligible(result,UpdateVersion.preview(result),UpdateChecks.includeBeta(c,UpdateChecks.version(c))))
                        UpdateChecks.notifyIfNew(c,result);
                } catch(Exception e){android.util.Log.w("HueUpdateCheck","Notification failed",e);}
                android.util.Log.i("HueUpdateCheck",failed?"Check failed":result==null?"Up to date":"Available "+result);
                jobFinished(params,failed);
            });
        },"hue-update-check");
        worker.start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params) {
        if(worker!=null)worker.interrupt();
        worker=null;
        return UpdateChecks.scheduled(this);
    }
}
