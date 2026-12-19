package local.tv.hue;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.ResultReceiver;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** One handoff per verified installer session, outside user backups. */
final class UpdateSync {
    private static final String SESSION="install_session", TARGET="install_target",
            BRIDGE="install_bridge", SEEN="seen_build", CANCELLED="install_cancelled";
    static final String EXTRA="local.tv.hue.install_session";
    private UpdateSync(){}

    static boolean pending(Context c){return prefs(c).contains(SESSION);}

    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences(RootSyncService.RESUME_PREFS,0);
    }
    static SharedPreferences.Editor clear(SharedPreferences.Editor edit){
        return edit.remove(SESSION).remove(TARGET).remove(BRIDGE).remove(CANCELLED);
    }

    // Called on the service main thread, before requesting a clean stop.
    static synchronized boolean arm(Context c,int id,long target){
        RootSyncService.SessionInfo active=RootSyncService.calibrationSession();
        if(id<0||target<=0||active==null||!RootSyncService.resumeRequested(c))return false;
        SharedPreferences p=prefs(c);
        if(p.contains(SESSION))return false;
        if(p.edit().putInt(SESSION,id).putLong(TARGET,target).putString(BRIDGE,active.bridge)
                .putBoolean(CANCELLED,false).putBoolean("requested",false).commit())return true;
        clear(p.edit()).putBoolean("requested",true).apply();
        return false;
    }

    // Installer worker only. Never commit an APK while the old stream owns the area.
    static void prepare(Context c,int id,long target)throws IOException {
        if(prefs(c).contains(SESSION))throw new IOException("Update already pending");
        if(RootSyncService.sessionActive()){
            if(RootSyncService.calibrationSession()==null)throw new IOException("Direct Sync is transitioning");
            CountDownLatch done=new CountDownLatch(1);
            ResultReceiver result=new ResultReceiver(null){
                @Override protected void onReceiveResult(int code,android.os.Bundle data){done.countDown();}
            };
            Intent pause=new Intent(c,RootSyncService.class).setAction(RootSyncService.PAUSE_UPDATE)
                    .putExtra(EXTRA,id).putExtra(TARGET,target).putExtra("reply",result);
            if(c.startService(pause)==null)throw new IOException("Could not pause Direct Sync");
            try{
                if(!done.await(30,TimeUnit.SECONDS))throw new IOException("Update pause timed out");
            }catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
            if(prefs(c).getInt(SESSION,-1)!=id||!"off".equals(RootSyncService.state()))
                throw new IOException("Update pause failed");
        }
        if(RootSyncService.sessionActive()||RootSessionGate.busy()||RootRecovery.pending(c))
            throw new IOException("Direct Sync cleanup incomplete");
    }

    static synchronized void cancelled(Context c,int id){
        SharedPreferences p=prefs(c);
        if(id<0||p.getInt(SESSION,-1)!=id)return;
        p.edit().putBoolean(CANCELLED,true).commit();
        if(!RootSyncService.sessionActive()&&!RootSessionGate.busy()&&!RootRecovery.pending(c))
            dispatch(c,id);
    }

    static synchronized void afterPause(Context c,int id){
        if(prefs(c).getBoolean(CANCELLED,false))cancelled(c,id);
    }

    // test42 and older cannot create an installer handoff. Require both the
    // service's durable request and a confirmed, matching Direct Sync lease.
    private static boolean interrupted(Context c){
        if(!RootSyncService.resumeRequested(c)||!RootSyncPreferences.hasRecovery(c))return false;
        try{
            String bridge=RootSyncPreferences.recoveryBridge(c);
            EntertainmentJournal journal=new EntertainmentJournal(c);
            String source=new RootSyncPreferences(c,bridge).loadSource();
            return bridge.equals(DirectBridgeProfiles.current(c).getString("mac",""))
                    &&journal.pending()&&journal.confirmed()&&bridge.equals(journal.bridge())
                    &&(DirectTvApiSource.MARKER.equals(source)||AmbilightAirSource.MARKER.equals(source));
        }catch(Exception invalid){return false;}
    }

    static synchronized boolean onOpen(Context c,PackageInfo app){
        if(app==null)return false;
        SharedPreferences p=prefs(c);
        long version=android.os.Build.VERSION.SDK_INT>=28?app.getLongVersionCode():app.versionCode;
        long seen=p.getLong(SEEN,0);
        int id=p.getInt(SESSION,-1);
        boolean upgraded=version>seen&&(seen!=0||app.lastUpdateTime>app.firstInstallTime);
        if(seen!=version&&!p.edit().putLong(SEEN,version).commit())return false;
        if(RootSyncService.sessionActive()||RootSessionGate.busy())return false;
        if(id>=0){
            if(!p.getBoolean(CANCELLED,false)&&version<p.getLong(TARGET,Long.MAX_VALUE)){
                try{
                    if(c.getPackageManager().getPackageInstaller().getSessionInfo(id)!=null)return false;
                }catch(RuntimeException unavailable){return false;}
            }
            if(RootRecovery.pending(c))return false;
            return dispatch(c,id);
        }
        if(!upgraded||!interrupted(c))return false;
        return dispatch(c,-1);
    }

    private static boolean dispatch(Context c,int id){
        SharedPreferences p=prefs(c);
        if("true".equals(UiStatus.nativeActiveValue())){
            clear(p.edit()).putBoolean("requested",false).commit();
            Diagnostics.event("update","update.sync.skipped","native_active");
            return false;
        }
        if(id>=0&&!p.getString(BRIDGE,"").equals(DirectBridgeProfiles.current(c).getString("mac",""))){
            clear(p.edit()).commit();
            return false;
        }
        if(SettingsBackup.hasInterruptedRestore(c)||AirSetupActivity.isRunning()
                ||c.getSharedPreferences("native_setup_recovery",0).contains("snapshot"))return false;
        try{
            Intent command=new Intent(c,RootSyncService.class).setAction(RootSyncService.RESUME_UPDATE)
                    .putExtra(EXTRA,id);
            return c.startForegroundService(command)!=null;
        }catch(RuntimeException e){
            Diagnostics.error("update","update.sync.deferred",e);
            return false;
        }
    }

    static synchronized boolean consume(Context c,int id){
        SharedPreferences p=prefs(c);
        if(id<0)return interrupted(c);
        if(id!=p.getInt(SESSION,-1))return false;
        boolean allowed=!RootRecovery.pending(c)&&p.getString(BRIDGE,"").equals(
                DirectBridgeProfiles.current(c).getString("mac",""));
        return clear(p.edit()).putBoolean("requested",allowed).commit()&&allowed;
    }
    static long target(Intent intent){return intent.getLongExtra(TARGET,-1);}
}
