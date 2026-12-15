package local.tv.hue;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import java.util.concurrent.TimeUnit;

final class UpdateChecks {
    static final String OPEN_UPDATE = "local.tv.hue.REVIEW_UPDATE";
    private static final String CHANNEL = "app_updates";
    private static final int JOB = 31532, NOTICE = 31533;
    private static final int[] DAYS = {0, 1, 7, 30};
    private static final String[] PERIOD_LABELS = {"off", "daily", "weekly", "monthly"};

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(CHANNEL, 0); }
    static int days(Context c) { return prefs(c).getInt("days", 0); }
    static boolean includeBeta(Context c, String version) {
        return prefs(c).getBoolean("beta", UpdateVersion.preview(version));
    }
    static String version(Context c) throws PackageManager.NameNotFoundException {
        return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
    }

    static void addOptions(RootAreasActivity activity, LinearLayout options) {
        Button frequency = new Button(activity);
        options.addView(frequency);
        String[] labels = new String[DAYS.length];
        for (int i=0; i<labels.length; i++) labels[i]=AppUpdates.label(activity, PERIOD_LABELS[i]);
        Runnable update = () -> frequency.setText(AppUpdates.label(activity,"frequency")+" · "+labels[index(days(activity))]);
        update.run();
        frequency.setOnClickListener(v -> new AlertDialog.Builder(activity)
                .setTitle(AppUpdates.label(activity,"frequency"))
                .setSingleChoiceItems(labels,index(days(activity)),(dialog, which)->{
                    dialog.dismiss();
                    int days=DAYS[which];
                    if (!schedule(activity,days)) {
                        new AlertDialog.Builder(activity).setMessage(AppUpdates.label(activity,"schedule_failed"))
                                .setPositiveButton(android.R.string.ok,null).show();
                        return;
                    }
                    prefs(activity).edit().putInt("days",days).apply();
                    update.run();
                    if (days==0) clearNotice(activity);
                    else {
                        ensureChannel(activity);
                        if (Build.VERSION.SDK_INT>=33 && activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                                !=PackageManager.PERMISSION_GRANTED)
                            activity.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 432);
                    }
                }).show());
        CheckBox beta=new CheckBox(activity);
        beta.setText(AppUpdates.label(activity,"include_beta"));
        try { beta.setChecked(includeBeta(activity,version(activity))); }
        catch (PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
        options.addView(beta);
        beta.setOnCheckedChangeListener((button, checked)->{
            prefs(activity).edit().putBoolean("beta",checked).apply();
            if (!checked && UpdateVersion.preview(prefs(activity).getString("notified",""))) clearNotice(activity);
        });
        Button details=new Button(activity);
        details.setText(AppUpdates.label(activity,"diagnostics"));
        details.setOnClickListener(v->showDiagnostics(activity));
        options.addView(details);
    }

    private static boolean allowed(Context c){
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        ensureChannel(c);
        NotificationChannel channel=manager.getNotificationChannel(CHANNEL);
        return manager.areNotificationsEnabled() && channel!=null && channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }

    private static String stamp(long time){
        return time==0?"—":java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                java.text.DateFormat.MEDIUM).format(new java.util.Date(time));
    }

    static void record(Context c,String tag,boolean failed){
        SharedPreferences.Editor edit=prefs(c).edit().putLong("checkedAt",System.currentTimeMillis())
                .putString("result",failed?"failed":tag==null?"none_found":"found");
        if(!failed)edit.putString("available",tag==null?"":tag);
        edit.apply();
    }

    static String banner(Context c){
        String tag=prefs(c).getString("available","");
        if(tag.isEmpty()||days(c)==0)return "";
        try{
            String installed=version(c);
            if(UpdateVersion.eligible(tag,UpdateVersion.preview(tag),includeBeta(c,installed))
                    && UpdateVersion.compare(tag,installed)>0)return AppUpdates.label(c,"found")+": "+tag;
        }catch(PackageManager.NameNotFoundException ignored){}
        return "";
    }

    private static void showDiagnostics(RootAreasActivity c){
        SharedPreferences p=prefs(c);
        String result=p.getString("result","");
        String summary=AppUpdates.label(c,"last_auto")+": "+stamp(p.getLong("checkedAt",0))
                +(result.isEmpty()?"":"\n"+AppUpdates.label(c,result)+("found".equals(result)?": "+p.getString("available",""):""))
                +"\n\n"+AppUpdates.label(c,"notifications")+": "+AppUpdates.label(c,allowed(c)?"enabled":"blocked")
                +"\n"+AppUpdates.label(c,"last_post")+": "+stamp(p.getLong("postedAt",0))+" "+p.getString("postedTag","");
        AlertDialog dialog=new AlertDialog.Builder(c).setTitle(AppUpdates.label(c,"diagnostics")).setMessage(summary)
                .setNegativeButton(Strings.get(c,"back"),null)
                .setPositiveButton(AppUpdates.label(c,"test_notice"),(d,w)->{
                    String message;
                    try{
                        if(allowed(c)){
                            post(c,NOTICE+1,AppUpdates.label(c,"test_notice"));
                            message=AppUpdates.label(c,"sent");
                        }else message=AppUpdates.label(c,"notifications")+": "+AppUpdates.label(c,"blocked");
                    }catch(RuntimeException error){message=error.getClass().getSimpleName();}
                    new AlertDialog.Builder(c).setMessage(message).setPositiveButton(android.R.string.ok,null).show();
                }).show();
        MenuStyle.apply(dialog.getButton(AlertDialog.BUTTON_POSITIVE));
        MenuStyle.apply(dialog.getButton(AlertDialog.BUTTON_NEGATIVE));
    }

    private static int index(int days) {
        for(int i=1;i<DAYS.length;i++) if(DAYS[i]==days)return i;
        return 0;
    }

    static void reconcile(Context c) {
        schedule(c, days(c));
        String last=prefs(c).getString("notified","");
        try { if(!last.isEmpty() && UpdateVersion.compare(last,version(c))<=0) clearNotice(c); }
        catch(PackageManager.NameNotFoundException e){throw new IllegalStateException(e);}
    }

    private static boolean schedule(Context c,int days) {
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        JobInfo existing=scheduler.getPendingJob(JOB);
        if(days==0){if(existing!=null)scheduler.cancel(JOB);return true;}
        long interval=TimeUnit.DAYS.toMillis(days);
        if(existing!=null && existing.getIntervalMillis()==interval)return true;
        JobInfo job=new JobInfo.Builder(JOB,new ComponentName(c,UpdateCheckJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(interval).setPersisted(true).build();
        return scheduler.schedule(job)==JobScheduler.RESULT_SUCCESS;
    }

    private static void clearNotice(Context c) {
        c.getSystemService(NotificationManager.class).cancel(NOTICE);
        prefs(c).edit().remove("notified").apply();
    }
    private static void ensureChannel(Context c) {
        c.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL,AppUpdates.label(c,"frequency"),NotificationManager.IMPORTANCE_DEFAULT));
    }
    static void notifyIfNew(Context c,String tag) {
        if(tag.equals(prefs(c).getString("notified","")))return;
        if(!allowed(c))return;
        post(c,NOTICE,tag);
        prefs(c).edit().putString("notified",tag).putString("postedTag",tag)
                .putLong("postedAt",System.currentTimeMillis()).apply();
    }

    private static void post(Context c,int id,String tag){
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        Intent launch=new Intent(c,RootAreasActivity.class).setAction(OPEN_UPDATE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent open=PendingIntent.getActivity(c,id,launch,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification notification=new Notification.Builder(c,CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Ambilight + Hue · "+tag)
                .setContentText(AppUpdates.label(c,"review_update")).setContentIntent(open).setAutoCancel(true)
                .extend(new Notification.TvExtender().setContentIntent(open).setChannelId(CHANNEL)).build();
        manager.notify(id,notification);
    }
}
