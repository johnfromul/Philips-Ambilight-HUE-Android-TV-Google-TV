package local.tv.hue;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

public final class UpdateInstallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        Diagnostics.init(context);
        Diagnostics.event("update","update.installer","status="+status);
        int id = intent.getIntExtra(UpdateSync.EXTRA,-1);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirmation = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirmation != null) {
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(confirmation);
                    return;
                } catch (RuntimeException error) {
                    Diagnostics.error("update","update.confirm.error",error);
                }
            }
            if(id>=0)try{context.getPackageManager().getPackageInstaller().abandonSession(id);}
            catch(RuntimeException ignored){}
            UpdateSync.cancelled(context,id);
            showError(context);
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            UpdateSync.cancelled(context,id);
            if(status==PackageInstaller.STATUS_FAILURE_ABORTED)return;
            Diagnostics.event(Diagnostics.id(), "update.install.error", "status=" + status);
            showError(context);
        }
    }

    private static void showError(Context context) {
        Context localized = AppLanguage.wrap(context);
        android.widget.Toast.makeText(localized, AppUpdates.label(localized, "error"),
                android.widget.Toast.LENGTH_LONG).show();
    }
}
