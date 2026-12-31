package local.tv.hue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.TextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.graphics.Color;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Temporary local receiver for the Philips Air wizard. */
public final class AirSetupActivity extends Activity {
    private static volatile AirSetupActivity current;
    static void stopCurrent(){
        AirSetupActivity active=current;
        if(active!=null)active.closeSetup();
    }

    static boolean isRunning(){AirSetupActivity active=current;return active!=null&&!active.stopped;}

    @Override protected void attachBaseContext(Context base){super.attachBaseContext(AppLanguage.wrap(base));}
    private final String diagnosticId=Diagnostics.id();
    private TextView status,remoteHint,receiverHelp;
    private Button wizard,remotePermission;
    private boolean wizardLaunched,receiverReady,requestedEnable,visitedSettings,openingSettings,initialFocus=true;
    private AirWizardRemote remote;
    private final Runnable refresh=this::updateSetupButtons;
    private String previousState="";
    private final Handler handler = new Handler(android.os.Looper.getMainLooper());
    private volatile ServerSocket server;
    private volatile boolean stopped;
    private volatile int configured;
    private final TvFeedback.Receiver evidence=new TvFeedback.Receiver();
    private boolean legacy,directWizard,wizardPaused;
    private static volatile boolean lastDetected;
    static boolean receiverDetected(){return lastDetected;}
    private void updateReceiverStatus(){
        if(stopped||!receiverReady)return;
        String label=DirectText.get(this,"air_setup_ready");
        if(configured==1)label=DirectText.get(this,"air_setup_complete");
        else if(legacy&&evidence.detected())label=SetupStrings.get(this,"air_detected_help");
        status.setText(UiColors.marks("✓ "+label));
    }
    private boolean streaming;
    private String sessionKey;
    private String angle = "TopRight";
    private int brightness = 5;
    private static final int PORT = AirLocalDiscovery.PORT;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if(!AirCapability.available(this)){
            Diagnostics.event("air","air.setup.unsupported","wizard_unavailable=true");
            android.widget.Toast.makeText(this,DirectText.get(this,"air_not_supported_short"),
                android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if(isRunning()||RootSessionGate.busy()||RootRecovery.pending(this)
                ||RootSyncService.sessionActive()){
            android.widget.Toast.makeText(this,DirectText.get(this,"busy"),android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        current=this;
        lastDetected=false;
        legacy=TvFeedback.legacy(MainMenuFooter.firmware());
        Diagnostics.init(this);
        LinearLayout layout=new MenuLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48,32,48,32);
        layout.setBackgroundColor(Color.rgb(25,38,65));
        TextView intro=new TextView(this);
        intro.setText(DirectText.get(this,"air_intro"));intro.setTextColor(Color.WHITE);
        intro.setPadding(0,0,0,16);layout.addView(intro);
        status=new TextView(this);
        status.setTextColor(Color.WHITE);status.setText(DirectText.get(this,"air_setup_starting"));

        wizard=addButton(layout,FeatureStrings.get(this,"speakers_open"),()->confirmWizard(false));
        wizard.setEnabled(false);
        remotePermission=addButton(layout,FeatureStrings.get(this,"speakers_assist"),this::help);
        layout.addView(status);
        remoteHint=new TextView(this);
        remoteHint.setText(DirectText.get(this,"air_remote_hint"));
        remoteHint.setTextColor(Color.LTGRAY);
        remoteHint.setTextSize(12);
        remoteHint.setGravity(android.view.Gravity.CENTER);
        Button stop=new Button(this);
        stop.setAllCaps(false);
        stop.setText(DirectText.get(this,"air_setup_stop_back"));
        MenuStyle.apply(stop);
        int buttonWidth=(int)(getResources().getDisplayMetrics().widthPixels*.65f);
        int gap=(int)(5*getResources().getDisplayMetrics().density);
        layout.removeView(remotePermission);
        LinearLayout assistance=new MenuLayout(this);assistance.setGravity(android.view.Gravity.CENTER_VERTICAL);
        layout.addView(assistance,2,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams assistButton=new LinearLayout.LayoutParams(0,-2,1);
        assistButton.setMargins(0,gap,gap*2,gap);assistance.addView(remotePermission,assistButton);
        assistance.addView(remoteHint,new LinearLayout.LayoutParams(0,-2,1));
        receiverHelp=new TextView(this);receiverHelp.setText(DirectText.get(this,"air_receiver_help"));
        receiverHelp.setTextColor(Color.LTGRAY);receiverHelp.setTextSize(13);
        receiverHelp.setPadding(0,gap*2,0,gap*2);layout.addView(receiverHelp);
        layout.addView(stop);
        for(Button button:new Button[]{wizard,stop}){
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(buttonWidth,-2);
            params.gravity=android.view.Gravity.CENTER_HORIZONTAL;params.setMargins(0,gap,0,gap);
            button.setLayoutParams(params);
        }
        stop.setOnClickListener(v->closeSetup());
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(25,38,65));scroll.addView(layout);setContentView(SetupWizard.childPage(this,scroll));
        wizard.setFocusableInTouchMode(true);
        // Keep focus on the first choice while the receiver advertises.
        remotePermission.setOnFocusChangeListener((v,focused)->{
            if(focused&&visitedSettings)initialFocus=false;
        });
        handler.postDelayed(this::closeSetup,10*60*1000L);
        new Thread(this::serve,"air-setup").start();
    }

    private Button addButton(LinearLayout layout,String label,Runnable action){
        Button b=new Button(this);
        b.setAllCaps(false);b.setText(label);
        MenuStyle.apply(b);layout.addView(b);
        b.setOnClickListener(v->{initialFocus=false;action.run();});
        return b;
    }

    // A checked service can still be waiting for Android to bind it.
    private String permission(){
        try{
            String list=android.provider.Settings.Secure.getString(getContentResolver(),
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            android.content.ComponentName self=new android.content.ComponentName(this,PairingAccessibility.class);
            if(list!=null)for(String item:list.split(":"))
                if(self.equals(android.content.ComponentName.unflattenFromString(item)))return "enabled";
            return "off";
        }catch(SecurityException unavailable){return "unknown";}
    }
    private void help(){
        if(PairingAccessibility.ready()){confirmWizard(true);return;}
        new android.app.AlertDialog.Builder(this).setMessage(FeatureStrings.get(this,"speakers_help")+"\n\n"+
            SpeakerMenu.enableInstructions(this))
            .setNegativeButton(Strings.get(this,"cancel"),null)
            .setPositiveButton(FeatureStrings.get(this,"speakers_access"),(dialog,which)->{
                try{
                    requestedEnable="off".equals(permission())&&!PairingAccessibility.ready();
                    visitedSettings=true;
                    openingSettings=true;
                    startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                }catch(RuntimeException error){
                    requestedEnable=openingSettings=false;
                    Diagnostics.error(diagnosticId,"air.setup.access.error",error);
                    android.widget.Toast.makeText(this,FeatureStrings.get(this,"speakers_no_access"),1).show();
                }
            }).show();
    }
    // startActivity can return successfully even if the vendor settings UI
    // remains hidden. Offer guidance without launching a second activity.
    private final Runnable checkLaunch=()->{
        if(!wizardLaunched||stopped||isFinishing()||isDestroyed())return;
        Diagnostics.event(diagnosticId,"air.setup.outcome","result=still_in_setup");
        endRemoteAssist("no_transition");
        showManualPath();
    };
    private void showManualPath(){
        if(stopped||isFinishing()||isDestroyed())return;
        receiverHelp.setText(DirectText.get(this,"air_manual"));
        receiverHelp.setTextColor(UiColors.YELLOW);
    }
    private void confirmWizard(boolean assisted){
        if(wizardLaunched||(!receiverReady&&!hasSavedAirSetup()))return;
        new android.app.AlertDialog.Builder(this).setMessage(DirectText.get(this,"air_pair_instructions"))
            .setNegativeButton(Strings.get(this,"cancel"),null)
            .setPositiveButton(android.R.string.ok,(dialog,which)->openWizard(assisted)).show();
    }
    private void openWizard(boolean assisted){
        if(stopped||wizardLaunched||(!receiverReady&&!hasSavedAirSetup()))return;
        receiverHelp.setText(DirectText.get(this,"air_receiver_help"));
        receiverHelp.setTextColor(Color.LTGRAY);
        try{
            if(assisted){
                remote=PairingAccessibility.startSpeakerRemote(requestedEnable);
                if(remote==null){updateSetupButtons();return;}
                requestedEnable=false; // The remote owns cleanup on Home, timeout and Back.
            }else releasePending("manual");
            AirSetupLauncher.Route route=AirSetupLauncher.open(this,diagnosticId);
            Diagnostics.event(diagnosticId,"air.setup.route","route="+route+" assisted="+assisted);
            if(route==AirSetupLauncher.Route.MANUAL){
                endRemoteAssist("manual_settings");
                showManualPath();
                return;
            }
            directWizard=route==AirSetupLauncher.Route.WIZARD;
            wizardPaused=false;
            wizardLaunched=true;
            handler.postDelayed(checkLaunch,3000);
            Diagnostics.event(diagnosticId,"air.setup.open","assisted="+assisted+" route="+route);
        }catch(RuntimeException error){
            endRemoteAssist("launch_failed");
            showManualPath();
            Diagnostics.error(diagnosticId,"air.setup.settings.error",error);
            status.setText(DirectText.get(this,"air_setup_failed"));
        }
    }

    @Override public void onBackPressed(){closeSetup();}
    @Override protected void onResume(){
        super.onResume();
        if(wizardLaunched){
            boolean done=TvFeedback.finishSetup(legacy,directWizard,wizardPaused,configured==1,evidence.detected());
            endRemoteAssist("return");
            if(done){
                Diagnostics.event(diagnosticId,"air.setup.return","main=true confirmed="+(configured==1));
                // closeSetup reports RESULT_OK only for a real configuration acknowledgement.
                closeSetup();
                return;
            }
        }
        updateReceiverStatus();
        if(openingSettings){
            openingSettings=false;
            String state=permission();
            if("off".equals(state)&&!PairingAccessibility.ready())requestedEnable=false;
            Diagnostics.event(diagnosticId,"air.setup.permission.return","permission="+state+
                " bound="+PairingAccessibility.ready()+" temporary="+requestedEnable);
        }
        PairingAccessibility.setReadinessListener(refresh);
        updateSetupButtons();
        handler.postDelayed(refresh,700);
    }
    @Override protected void onUserLeaveHint(){
        super.onUserLeaveHint();
        // Home from the setup page after granting access, before opening any wizard.
        if(!openingSettings&&!wizardLaunched)releasePending("left_setup");
    }
    @Override protected void onPause(){
        handler.removeCallbacks(checkLaunch);
        if(wizardLaunched){
            wizardPaused=true;
            Diagnostics.event(diagnosticId,"air.setup.outcome","result=setup_paused");
        }
        PairingAccessibility.removeReadinessListener(refresh);
        handler.removeCallbacks(refresh);
        super.onPause();
    }
    private void updateSetupButtons(){
        if(remotePermission==null||stopped)return;
        boolean ready=PairingAccessibility.ready(),canOpen=receiverReady||hasSavedAirSetup();
        String grant=permission();
        String detail="permission="+grant+" bound="+ready+" receiver="+receiverReady+
            " saved="+hasSavedAirSetup()+" temporary="+requestedEnable+" returned="+visitedSettings;
        if(!previousState.equals(detail)){
            Diagnostics.event(diagnosticId,"air.setup.helper",detail);
            previousState=detail;
        }
        remotePermission.setText(UiColors.marks((ready?"✓ ":"")+FeatureStrings.get(this,
                ready?"speakers_assisted_open":"speakers_assist")));
        remoteHint.setText(ready?FeatureStrings.get(this,requestedEnable?"speakers_temporary":"speakers_enabled"):
            DirectText.get(this,"enabled".equals(grant)?"air_connecting":visitedSettings?"air_not_enabled":"air_remote_hint"));
        wizard.setEnabled(canOpen);
        remotePermission.setEnabled(!ready||canOpen);
        if(initialFocus&&canOpen){
            initialFocus=false;
            if(getCurrentFocus()==null||remotePermission.hasFocus())wizard.requestFocus();
        }
    }
    private void releasePending(String reason){
        if(!requestedEnable)return;
        requestedEnable=false;
        Diagnostics.event(diagnosticId,"air.setup.helper.release","reason="+reason+" bound="+PairingAccessibility.ready());
        PairingAccessibility.disableAfterPairing();
    }
    private void endRemoteAssist(String reason){
        handler.removeCallbacks(checkLaunch);
        wizardLaunched=false;
        if(remote!=null){
            Diagnostics.event(diagnosticId,"air.setup.remote.end","reason="+reason);
            remote.close();remote=null;
        }
        releasePending(reason);
    }

    private boolean hasSavedAirSetup(){
        return getSharedPreferences("air_setup_state",0).getBoolean("configured",false);
    }

    private void fail(String stage,Exception error){
        Diagnostics.error(diagnosticId,"air.setup."+stage+".error",error);
        receiverReady=false;
        closeListener();
        status.setText(DirectText.get(this,"air_setup_failed"));
        updateSetupButtons();
    }

    private void serve() {
        try (ServerSocket listener = new ServerSocket()) {
            server = listener;
            if(stopped)return;
            listener.bind(new InetSocketAddress("127.0.0.1", PORT));
            new Thread(() -> {
                try {
                    AirLocalDiscovery.advertise(this, true, () -> stopped, () -> handler.post(() -> {
                        if (stopped) return;
                        receiverReady=true;
                        updateSetupButtons();
                        updateReceiverStatus();
                        Diagnostics.event(diagnosticId,"air.setup.ready","local port="+PORT);
                    }));
                } catch (IOException | InterruptedException error) {
                    handler.post(() -> { if (!stopped) fail("mdns",error); });
                }
            }, "air-local-discovery").start();
            while (!stopped) {
                try (Socket connection = listener.accept()) {
                    connection.setSoTimeout(1500);
                    respond(connection);
                } catch (Exception error) {
                    if (!stopped && !(error instanceof EOFException)) Diagnostics.event(diagnosticId,"air.setup.request.error",error.getClass().getSimpleName());
                }
            }
        } catch (IOException error) {
            handler.post(()->{if(!stopped)fail("listen",error);});
        }
    }

    private void respond(Socket socket) throws Exception {
        BufferedInputStream in = new BufferedInputStream(socket.getInputStream());
        String[] request = line(in).split(" ", 3);
        if (request.length != 3) return;
        int count = 0;
        while (!line(in).isEmpty()) if (++count > 64) return;
        String target = request[1];
        if (!target.startsWith(AirLocalDiscovery.PATH_PREFIX + "/1/ambiair/")) {
            reply(socket,404,"application/json","{}");
            return;
        }
        String path = URLDecoder.decode(target.substring(AirLocalDiscovery.PATH_PREFIX.length()), "UTF-8");
        int separator = path.indexOf("/post_value=");
        String route = separator < 0 ? path : path.substring(0, separator);
        String base = "/1/ambiair/multicast/";
        JSONObject result = new JSONObject().put("success", true);
        int status = 200;
        if ((base + "config").equals(route) && "GET".equals(request[0])) {
            result = new JSONObject().put("capability", true).put("multicast", streaming)
                .put("speaker type", "Ambilight Air TV").put("MAC address", "02:00:00:00:29:20")
                .put("configured", configured).put("status", new JSONObject().put("angle", angle).put("brightness", brightness));
        } else if ("POST".equals(request[0])) {
            JSONObject value = separator < 0 ? new JSONObject() : new JSONObject(path.substring(separator + 12));
            if ((base + "key").equals(route)) {
                String key = value.optString("key");
                if (!key.matches("[0-9A-Fa-f]{16}") || (sessionKey != null && !sessionKey.equals(key))) {
                    reply(socket,200,"application/json","{\"error\":\"invalid pairing key\"}");
                    return;
                }
                sessionKey = key;
            } else if (!"/1/ambiair/light/state".equals(route) && !value.optString("key").equals(sessionKey)) {
                reply(socket,200,"application/json","{\"error\":\"invalid pairing key\"}");
                return;
            } else if ((base + "configured").equals(route)) {configured = value.optInt("configured");getSharedPreferences("air_setup_state",0).edit().putBoolean("configured",configured==1).apply();}
            else if ((base + "stream").equals(route)) streaming = value.optBoolean("status");
            else if ((base + "config").equals(route)) {
                JSONObject settings = value.getJSONObject("status");
                angle = settings.optString("angle", angle);
                brightness = settings.optInt("brightness", brightness);
            } else if ((base + "clearkey").equals(route)) {
                configured = 0; streaming = false;getSharedPreferences("air_setup_state",0).edit().putBoolean("configured",false).apply();
            } else if (!(base + "key").equals(route) && !(base + "checkkey").equals(route)
                    && !"/1/ambiair/light/state".equals(route)) status = 404;
        } else status = 404;
        if(status==200&&!stopped&&current==this){
            boolean changed=legacy&&evidence.observe(request[0],route,android.os.SystemClock.elapsedRealtime());
            if(changed||(base+"configured").equals(route)||(base+"clearkey").equals(route)){
                lastDetected=evidence.detected();
                Diagnostics.event(diagnosticId,"air.setup.indicator","detected="+lastDetected+" confirmed="+(configured==1));
                handler.post(this::updateReceiverStatus);
            }
        }
        if (status == 200) Diagnostics.event(diagnosticId,"air.setup.request",request[0]+" "+route+" configured="+configured);
        reply(socket, status, "application/json", status == 200 ? result.toString() : "{}");
    }

    private static void reply(Socket socket, int status, String contentType, String content) throws IOException {
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        OutputStream out = socket.getOutputStream();
        out.write(("HTTP/1.1 " + (status == 200 ? "200 OK" : "404 Not Found") +
            "\r\nContent-Type: " + contentType + "\r\nConnection: close\r\nContent-Length: " + body.length + "\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private static String line(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        while (bytes.size() < 4096) {
            int next = in.read();
            if (next == -1) throw new EOFException();
            if (next == '\n') return bytes.toString("UTF-8");
            if (next != '\r') bytes.write(next);
        }
        throw new IOException("HTTP line too long");
    }

    private void closeSetup(){
        if(configured==1)setResult(RESULT_OK);
        closeListener();
        finish();
    }

    private void closeListener(){
        if(stopped)return;
        stopped=true;
        endRemoteAssist("setup_closed");
        PairingAccessibility.removeReadinessListener(refresh);
        handler.removeCallbacksAndMessages(null);
        if(server!=null)try{server.close();}catch(IOException ignored){}
        if(current==this)current=null;
        Diagnostics.event(diagnosticId,"air.setup.stopped","listener=closed");
    }

    @Override public void onDestroy(){
        if(current==this)closeListener();
        super.onDestroy();
    }
}
