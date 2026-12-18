package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Privileged access is opt-in. The two module checks always run as the app. */
final class RootFeatures {
    private final Activity host;
    private final SharedPreferences prefs;
    private final Runnable refreshMenu;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private int generation;
    private RootAccess.Status state = RootAccess.Status.UNCHECKED;
    private AlertDialog dialog;
    private Button check;
    private CheckBox network;
    private TextView access, pro, notifications;
    private boolean closed;
    private PhilipsStatus lastRead;

    RootFeatures(Activity host, Runnable refreshMenu) {
        this.host = host;
        this.refreshMenu = refreshMenu;
        prefs = host.getSharedPreferences("root_features",0);
    }

    private String text(String key) { return SetupStrings.get(host,"root_"+key); }
    private boolean enabled() { return prefs.getBoolean("enabled", false); }
    boolean hasSu(){return RootAccess.executable()!=null;}
    boolean granted() { return state == RootAccess.Status.GRANTED; }
    CharSequence title() { return UiColors.marks((granted() ? "✓ " : "") + text("title")); }
    private boolean visible() { return dialog != null && dialog.isShowing(); }

    void resume() {
        if (visible()) modules();
        if (enabled() || (visible() && state != RootAccess.Status.UNCHECKED)) probe();
        else { state = RootAccess.Status.UNCHECKED; render(); }
    }

    private void probe() {
        if (closed || state == RootAccess.Status.CHECKING) return;
        final int request = ++generation;
        state = RootAccess.Status.CHECKING;
        render();
        pending = worker.submit(() -> {
            RootAccess.Status result = RootAccess.check();
            PhilipsStatus status=null;
            if(result==RootAccess.Status.GRANTED&&PhilipsStatus.enabled(host)){
                PhilipsStatus.allowProbe();
                try{status=PhilipsStatus.read(host,false);}
                catch(InterruptedException e){Thread.currentThread().interrupt();return;}
            }
            PhilipsStatus observed=status;
            host.runOnUiThread(() -> {
                if (closed || request != generation) return;
                lastRead=observed;
                state = result;
                render();
            });
        });
    }

    private void render() {
        refreshMenu.run();
        if (!visible()) return;
        if(network!=null)network.setEnabled(granted()||network.isChecked());
        String status;
        switch (state) {
            case GRANTED: status = "✓ " + text("granted"); break;
            case CHECKING: status = text("checking"); break;
            case TIMEOUT: status = text("timeout"); break;
            case UNAVAILABLE: status = text("denied"); break;
            default: status = text(RootAccess.executable() == null ? "missing" : "unchecked");
        }
        if(granted()&&prefs.getBoolean("read_philips",false)){
            status+="\nPhilips · "+(lastRead==null?FeatureStrings.get(host,"unknown"):
                "Air "+(lastRead.air?"✓":"–")+" · Hue "+(lastRead.hue?"✓":"–")+
                " · Ambilight "+(lastRead.light?"✓":"–")+" · "+lastRead.style);
        }
        access.setText(UiColors.marks(status));
        check.setText(UiColors.marks((granted() ? "✓ " : "") + text("check")));
    }

    private int moduleGeneration;
    private void modules() {
        final int request = ++moduleGeneration;
        pro.setText(text("checking"));
        notifications.setText("");
        // Separate from the su worker so a prompt cannot delay the Philips result.
        new Thread(() -> {
            String mac = UiStatus.nativeMac(host);
            String model = UiStatus.bridgeModel(host, mac);
            boolean selected = UiStatus.pro(model);
            boolean supported = selected && NativeBridgeSelection.confirmed(host, mac, model);
            boolean overlay = UpdateChecks.moduleActive(host);
            host.runOnUiThread(() -> {
                if (closed || !visible() || request != moduleGeneration) return;
                String detail = !selected ? text("not_selected") :
                        supported ? "✓ " + text("confirmed") : text("unknown");
                pro.setText(UiColors.marks("Hue Bridge Pro · " + detail));
                notifications.setText(UiColors.marks(text("notifications") + " · " +
                        (overlay ? "✓ " + text("confirmed") : text("unknown"))));
            });
        }, "HueModuleStatus").start();
    }

    void help() {
        new AlertDialog.Builder(host).setTitle(text("title")).setMessage(text("help"))
                .setPositiveButton(android.R.string.ok, null).show();
    }

    void show() {
        if (visible() || closed) return;
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(12 * host.getResources().getDisplayMetrics().density);
        box.setPadding(pad,0,pad,0);
        CheckBox enable = new CheckBox(host);
        enable.setText(text("enable"));
        enable.setChecked(enabled());
        MenuStyle.apply(enable);
        box.addView(enable);
        CheckBox read = new CheckBox(host);
        read.setText(text("read_philips"));
        read.setChecked(prefs.getBoolean("read_philips",false));
        MenuStyle.apply(read);
        box.addView(read);
        read.setOnCheckedChangeListener((button,on)->{
            prefs.edit().putBoolean("read_philips",on).apply();
            if(on)probe();
            else render();
        });
        if(LoungeNetwork.supported(host)){
            network=new CheckBox(host);
            network.setText(text("lounge"));
            network.setChecked(prefs.getBoolean(LoungeNetwork.OPTION,false));
            network.setEnabled(granted()||network.isChecked());
            MenuStyle.apply(network);
            InfoBadge.attach(network,14);
            network.setOnLongClickListener(v->{
                new AlertDialog.Builder(host).setTitle(text("lounge")).setMessage(text("lounge_help"))
                    .setPositiveButton(android.R.string.ok,null).show();
                return true;
            });
            network.setOnCheckedChangeListener((b,on)->{
                if(on&&!granted()){b.setChecked(false);return;}
                prefs.edit().putBoolean(LoungeNetwork.OPTION,on).apply();
                b.setEnabled(granted()||on);
            });
            box.addView(network);
        }
        access = new TextView(host);
        pro = new TextView(host);
        notifications = new TextView(host);
        for (TextView row : new TextView[]{access, pro, notifications}) {
            row.setPadding(0,pad/2,0,pad/2);
            row.setTextSize(15);
            box.addView(row);
        }
        check = new Button(host);
        check.setAllCaps(false);
        MenuStyle.apply(check);
        InfoBadge.attach(check,14);
        box.addView(check);
        TextView hint = new TextView(host);
        hint.setGravity(Gravity.CENTER);
        hint.setText("ⓘ  " + DirectText.get(host,"calibration_help_hint"));
        box.addView(hint);
        ScrollView scroll = new ScrollView(host);
        scroll.addView(box);
        dialog = new AlertDialog.Builder(host).setTitle(text("title")).setView(scroll)
                .setNegativeButton(Strings.get(host,"back"),null).create();
        enable.setOnCheckedChangeListener((button, on) -> {
            prefs.edit().putBoolean("enabled",on).apply();
            if (on) probe();
            else {
                generation++;
                if (pending != null) pending.cancel(true);
                state = RootAccess.Status.UNCHECKED;
                render();
            }
        });
        check.setOnLongClickListener(v -> {help(); return true;});
        check.setOnClickListener(v -> {
            if (state == RootAccess.Status.CHECKING) return;
            modules();
            probe();
        });
        dialog.setOnShowListener(d -> {
            MenuStyle.apply(dialog.getButton(AlertDialog.BUTTON_NEGATIVE));
            check.requestFocus();
            render();
            modules();
        });
        dialog.setOnDismissListener(d -> { dialog = null; network=null; check = null; access = pro = notifications = null; });
        dialog.show();
    }

    void close() {
        closed = true;
        if (dialog != null) dialog.dismiss();
        worker.shutdownNow();
    }
}
