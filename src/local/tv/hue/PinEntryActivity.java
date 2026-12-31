package local.tv.hue;

import android.app.Activity;
import android.os.Bundle;
import android.view.*;

/** A normal, private, floating Activity. No overlay permission. */
public final class PinEntryActivity extends Activity {
    private QrPairingActivity owner;
    private long run;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        run=getIntent().getLongExtra("run",0);
        owner=QrPairingActivity.owner.get();
        if(saved!=null||owner==null||!owner.canAttach(run)){finish();return;}
        setFinishOnTouchOutside(false);
        Window w=getWindow();
        w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        RemotePad pad=new RemotePad(this,owner,run);
        owner.attached(this,pad);
        setContentView(pad);
        WindowManager.LayoutParams lp=w.getAttributes();
        lp.y=owner.ui.px(30);lp.width=owner.ui.px(802);lp.height=WindowManager.LayoutParams.WRAP_CONTENT;
        w.setAttributes(lp);
    }
    @Override public void onBackPressed(){if(owner!=null)owner.cancel(run,"CANCELLED");finish();}
    @Override protected void onStop(){super.onStop();if(owner!=null&&owner.floating==this)owner.cancel(run,"PANEL_STOPPED");}
}
