package local.tv.hue;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
 private String initialLanguage;
 @Override protected void attachBaseContext(android.content.Context base){initialLanguage=base.getSharedPreferences("app_language",0).getString("language","");super.attachBaseContext(AppLanguage.wrap(base));}
 static final String OPEN_WIZARD="open_native_wizard";
 private TextView status;
 private MainMenuFooter footer;
 private TextView startHint;private String lastAvailability="";
 private TextView stateSummary;private Button onButton,offButton,setupButton;
 private TextView setupHint;private long statusGeneration;
 private boolean statusReading,refreshPending,selectAfterSetup;
 private String retryMac="";
 private String previousSyncState="";
 private int focusedButton;
 private boolean initialFocus,skipExplained;
 private int pendingFocus=-1;
 private final android.os.Handler refreshHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 private final Runnable refreshTick=new Runnable(){public void run(){refreshStatus();refreshHandler.postDelayed(this,5000);}};
 private final Runnable recoveryChange=()->refreshHandler.post(this::refreshStatus);
 private boolean busy;
 private final NativeStopState nativeStop=new NativeStopState();
 private static final java.util.concurrent.ScheduledExecutorService wizardObserver=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
 private static final int WIZARD_REQUEST=104,SETUP_REQUEST=105;
 private String wizardPriorPower="";
 private final java.util.ArrayList<Button> buttons=new java.util.ArrayList<>();
 private final java.util.concurrent.ExecutorService apiWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
 private final java.util.concurrent.ExecutorService statusWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  initialFocus=state==null;
  if(state!=null)pendingFocus=state.getInt("focused_button",0);
  focusedButton=state==null?0:pendingFocus;
  wizardPriorPower=state==null?"":state.getString("wizard_prior_power","");
  Diagnostics.init(this);
  String installedVersion="unknown";
  try{installedVersion=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
  catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
  Diagnostics.event("lifecycle","create","version="+installedVersion+" sdk="+android.os.Build.VERSION.SDK_INT);
  statusWorker.execute(()->NativeDiscovery.report(getApplicationContext(),"lifecycle"));
  LinearLayout panel=new MenuLayout(this);
  panel.setOrientation(LinearLayout.VERTICAL);
  panel.setGravity(android.view.Gravity.CENTER);
  panel.setPadding(60,24,60,24);
  panel.setBackgroundColor(Color.rgb(25,38,65));
  TextView title=new TextView(this);
  String appTitle="Ambilight + Hue · "+DirectText.get(this,"native_mode");
  title.setText(appTitle);
  title.setTextSize(26);
  title.setTextColor(Color.WHITE);
  panel.addView(title);
  TextView intro=new TextView(this);
  intro.setTextColor(Color.WHITE);intro.setText(DirectText.get(this,"native_intro"));panel.addView(intro);
  stateSummary=new TextView(this);stateSummary.setTextColor(Color.WHITE);stateSummary.setTextSize(17);panel.addView(stateSummary);
  TextView description=new TextView(this);
  description.setText(Strings.get(this,"restore"));
  description.setTextColor(Color.LTGRAY); description.setTextSize(18);
  description.setPadding(0,12,0,24); panel.addView(description);
  LinearLayout grid=new MenuLayout(this);grid.setOrientation(LinearLayout.VERTICAL);panel.addView(grid,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout topRow=new MenuLayout(this);LinearLayout bottomRow=new MenuLayout(this);grid.addView(topRow);
  startHint=new TextView(this);startHint.setTextColor(UiColors.YELLOW);startHint.setTextSize(16);
  startHint.setVisibility(android.view.View.GONE);grid.addView(startHint);
  grid.addView(bottomRow);
  Button on=button(topRow,Strings.get(this,"on"));
  onButton=on;on.setEnabled(false);
  on.setOnClickListener(v -> sync(true,retryMac));
  InfoBadge.attach(on,14);
  on.setOnLongClickListener(v->showBridgeHelp());
  Button off=button(topRow,Strings.get(this,"off"));
  offButton=off;off.setEnabled(false);
  off.setOnClickListener(v -> sync(false));
  Button setup=setupButton=button(bottomRow,SetupStrings.get(this,"setup"));
  setup.setEnabled(!UiStatus.paired(this));
  setup.setOnClickListener(v -> {if(directBusy()){status.setText(DirectText.get(this,"busy"));return;}focusedButton=2;openSetup();});
  button(bottomRow,Strings.get(this,"back")).setOnClickListener(v->finish());
  setupHint=new TextView(this);
  setupHint.setText("ⓘ "+FeatureStrings.get(this,"native_setup_stop_first"));
  setupHint.setTextColor(Color.LTGRAY);
  setupHint.setVisibility(android.view.View.GONE);
  panel.addView(setupHint);
  status=new TextView(this); status.setTextColor(Color.WHITE); status.setTextSize(16);
  status.setPadding(0,20,0,0); panel.addView(status);
  android.widget.ScrollView scroll=new android.widget.ScrollView(this);
  scroll.setFillViewport(true); scroll.addView(panel);
  LinearLayout screen=new MenuLayout(this);screen.setOrientation(LinearLayout.VERTICAL);screen.setBackgroundColor(Color.rgb(25,38,65));
  screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  footer=new MainMenuFooter(this);screen.addView(footer,new LinearLayout.LayoutParams(-1,-2));
  setContentView(SetupWizard.childPage(this,screen)); restoreMenuFocus();
  if(getIntent().getBooleanExtra(OPEN_WIZARD,false)){
   if(state==null)openNativeWizard();
  }else command(getIntent());
 }
 private boolean showBridgeHelp(){
  if(!busy&&!isFinishing()&&!isDestroyed())
   new android.app.AlertDialog.Builder(this).setTitle(SetupStrings.get(this,"native_v2_title"))
       .setMessage(SetupStrings.get(this,"native_v2_help")).setPositiveButton(android.R.string.ok,null).show();
  return true;
 }
 @Override public boolean dispatchKeyEvent(android.view.KeyEvent event){
  if(event.getAction()==android.view.KeyEvent.ACTION_DOWN){
   int code=event.getKeyCode();
   if((code>=android.view.KeyEvent.KEYCODE_DPAD_UP&&code<=android.view.KeyEvent.KEYCODE_DPAD_CENTER)
       ||code==android.view.KeyEvent.KEYCODE_ENTER||code==android.view.KeyEvent.KEYCODE_TAB){
    initialFocus=false;
    pendingFocus=-1;
    selectAfterSetup=false;
   }
  }
  return super.dispatchKeyEvent(event);
 }
 private boolean directBusy(){return RootSyncService.sessionActive()||RootSessionGate.busy()||RootRecovery.pending(this);}
 private void discoveryWarning(boolean offerDirect){
  if(isFinishing()||isDestroyed())return;
  android.app.AlertDialog.Builder warning=new android.app.AlertDialog.Builder(this)
      .setMessage(SetupStrings.discoveryMessage(this))
      .setNegativeButton(Strings.get(this,"back"),null);
  if(offerDirect)warning.setPositiveButton(DirectText.get(this,"title"),(dialog,which)->{
   if(directBusy())return;
   startActivity(new Intent(this,RootAreasActivity.class)
       .setAction(RootAreasActivity.SHOW_DIRECT).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
   finish();
  });
  warning.show();
 }
 private void openNativeWizard(){
  if(directBusy()){status.setText(DirectText.get(this,"busy"));return;}
  if(busy)return;busy=true;for(Button b:buttons)b.setEnabled(false);
  apiWorker.execute(()->{try{
   if(NativeDiscovery.blocked(this,"wizard","BSB002")){
    runOnUiThread(()->{
     if(isDestroyed())return;
     busy=false;buttons.get(3).setEnabled(true);refreshStatus();
     discoveryWarning(false);
    });
    return;
   }
   String power=new TvApiClient(this).getPower();if(!"On".equals(power)&&!"Off".equals(power))throw new java.io.IOException("Unknown synchronization state");runOnUiThread(()->{if(isFinishing()||isDestroyed())return;wizardPriorPower=power;busy=false;buttons.get(3).setEnabled(true);refreshStatus();try{startActivityForResult(new Intent().setComponent(new ComponentName("org.droidtv.alhuewizard","org.droidtv.alhuewizard.ALHueWizardActivity")),WIZARD_REQUEST);}catch(RuntimeException e){wizardPriorPower="";status.setText(Strings.get(this,"wizard_missing"));}});}catch(Exception e){String id=Diagnostics.id();Diagnostics.error(id,"wizard.capture.error",e);runOnUiThread(()->{if(isDestroyed())return;busy=false;buttons.get(3).setEnabled(true);refreshStatus();status.setText(Strings.get(this,"request_failed",e.getClass().getSimpleName(),id));});}});
 }
 private void openSetup(){
  status.setText("");
  status.setTextColor(Color.WHITE);
  statusGeneration++;
  startActivityForResult(SetupWizard.childIntent(this,LightsActivity.class,SetupFlow.Step.NATIVE_LIGHTS),SETUP_REQUEST);
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
  if(request==SETUP_REQUEST){
   statusGeneration++;
   status.setText("");
   if(result==RESULT_OK){
    nativeStop.reset();
    retryMac="";
    selectAfterSetup=true;
    setupButton.setEnabled(false);
    onButton.setEnabled(false);
    offButton.setEnabled(false);
    stateSummary.setText("");
   }
   return;
  }
  if(request!=WIZARD_REQUEST||wizardPriorPower.isEmpty())return;
  String prior=wizardPriorPower;wizardPriorPower="";long token=NativeObservation.begin();busy=true;for(Button b:buttons)b.setEnabled(false);apiWorker.execute(()->{try{restoreWizardPower(prior,token);for(int seconds:new int[]{3,7,12,20})wizardObserver.schedule(()->{if(!NativeObservation.current(token))return;try{restoreWizardPower(prior,token);}catch(Exception e){Diagnostics.error("wizard","wizard.recheck.error",e);}},seconds,java.util.concurrent.TimeUnit.SECONDS);}catch(Exception e){String id=Diagnostics.id();Diagnostics.error(id,"wizard.restore.error",e);runOnUiThread(()->status.setText(Strings.get(this,"request_failed",e.getClass().getSimpleName(),id)));}finally{runOnUiThread(()->{if(isDestroyed())return;busy=false;buttons.get(3).setEnabled(true);refreshStatus();if(getIntent().getBooleanExtra(OPEN_WIZARD,false))finish();});}});}
 private void restoreWizardPower(String prior,long token)throws Exception{
  if(!NativeObservation.current(token))return;
  TvApiClient api=new TvApiClient(this);
  String current=api.getPower();
  if(prior.equals(current)||!NativeObservation.current(token))return;
  boolean on="On".equals(prior);
  if(on){
   NativeIdentity.refresh(this,"wizard",true);
   String mac=UiStatus.nativeMac(this);
   if(NativeDiscovery.blocked(this,"wizard")||!NativeBridgeSelection.hasLamps(this)||!NativeBridgeSelection.confirmed(this,mac,UiStatus.bridgeModel(this,mac))
       ||directBusy()||!NativeObservation.current(token))return;
  }
  String id=Diagnostics.id();
  Diagnostics.event(id,"wizard.restore.begin","desired="+prior+" observed="+current);
  if(on)api.guardRelease(NativeSession.settle(this,id,token,true));
  api.setPower(on,()->NativeLink.notifyService(this,on,id));
  if(on)NativeSession.started(this,token);
  Diagnostics.event(id,"wizard.restore.complete","desired="+prior);
 }

 private String directSummary(){String s=RootSyncService.state();if("starting".equals(s))return "\n"+DirectText.get(this,"starting");if("waiting".equals(s))return "\n"+DirectText.get(this,"resume_waiting");if("running".equals(s))return "\n"+DirectText.get(this,"running");if("recovery".equals(s))return "\n"+DirectText.get(this,"recovery");return "";}
 private void refreshStatus(){
  if(busy||isDestroyed())return;
  if(statusReading){refreshPending=true;return;}
  refreshPending=false;
  statusReading=true;
  long token=++statusGeneration;
  statusWorker.execute(()->{
   boolean paired=UiStatus.paired(this);
   String power="unknown";
   if(paired)try{
    TvApiClient tv=new TvApiClient(this);
    tv.limitOperationTime(4000);
    power=tv.getPower();
   }
   catch(Exception e){Diagnostics.error("status","power.read.failed",e);}
   String ambilight=FeatureStrings.get(this,"unknown"),ambilightObserved="unknown";
   boolean verifiedEco=false;
   if(paired)try{
    TvApiClient tv=new TvApiClient(this);
    tv.limitOperationTime(3500);
    String al=tv.getAmbilightPower();
    ambilightObserved=al;
    verifiedEco=UiStatus.ecoPanel()&&"Off".equals(al)&&!tv.usedPowerFallback();
    ambilight="On".equals(al)?"✓ "+FeatureStrings.get(this,"state_on"):"Off".equals(al)?"✕ "+FeatureStrings.get(this,"state_off"):ambilight;
   }catch(Exception e){Diagnostics.error("status","ambilight.read.failed",e);}
   String value=power;
   String nativeState=UiStatus.nativeActiveValue();
   final boolean eco=verifiedEco;
   String snapshot=value+"/"+nativeState+"/"+ambilightObserved+"/"+eco;
   if(!snapshot.equals(previousSyncState)){
    previousSyncState=snapshot;
    Diagnostics.event("status","sync.state.changed","saved="+value+" native_active="+nativeState+" ambilight="+ambilightObserved+" eco="+eco);
    String flags=UiStatus.tpm191eDiagnostics();
    if(!flags.isEmpty())Diagnostics.event("status","native.tpm191e.flags","saved="+value+" HueIsActive="+nativeState+" "+flags);
   }
   if(paired)NativeIdentity.refresh(this,"status",false);
   String targetMac=UiStatus.nativeMac(this);
   boolean skipped=NativeBootNotice.visible(this,value,nativeState,targetMac);
   String targetModel=UiStatus.bridgeModel(this,targetMac);
   boolean configured=!targetMac.isEmpty()&&NativeBridgeSelection.hasLamps(this);
   boolean supported=NativeBridgeSelection.confirmed(this,targetMac,targetModel);
   String identityHint=NativeIdentity.hint(this,targetMac);
   String targetLabel="BSB002".equalsIgnoreCase(targetModel)?"Hue Bridge V2":UiStatus.pro(targetModel)?"Hue Bridge Pro":targetMac;
   String hint=eco&&"On".equals(value)?FeatureStrings.get(this,"eco_off"):"";
   String extra=(hint.isEmpty()?"":"\n"+hint)+directSummary();
   String summary=DirectText.get(this,"native_bridge_configuration")+": "+UiStatus.configuredBridge(this)
       +"\n"+FeatureStrings.get(this,"tv_pairing")+": "+(UiStatus.paired(this)?"✓ "+FeatureStrings.get(this,"stored"):"✕ "+FeatureStrings.get(this,"not_ready"))
       +"\n"+FeatureStrings.get(this,"switch")+": "+("On".equals(value)?FeatureStrings.get(this,"state_on"):"Off".equals(value)?FeatureStrings.get(this,"state_off"):FeatureStrings.get(this,"unknown"))
       +"\n"+FeatureStrings.get(this,"ambilight")+": "+ambilight;
   runOnUiThread(()->{
    statusReading=false;
    if(isDestroyed()||busy)return;
    if(token!=statusGeneration){if(refreshPending)refreshStatus();return;}
    long now=android.os.SystemClock.elapsedRealtime();
    NativeStopState.State state=nativeStop.state(paired,value,nativeState,now);
    boolean recoveryPending=getSharedPreferences("native_setup_recovery",0).contains("snapshot");
    boolean blocked=directBusy();
    boolean setupAllowed=NativeStopState.allowSetup(blocked,recoveryPending,paired,value,nativeState);
    setupButton.setEnabled(setupAllowed);
    if(skipExplained!=skipped){
     skipExplained=skipped;
     setupHint.setText("ⓘ "+(skipped?SetupStrings.get(this,"native_boot_hint"):FeatureStrings.get(this,"native_setup_stop_first")));
     setupHint.setTextColor(skipped?UiColors.YELLOW:Color.LTGRAY);
     if(skipped){
      InfoBadge.attach(offButton,14);
      offButton.setOnLongClickListener(v->showBridgeHelp());
     }else{
      offButton.setForeground(null);
      offButton.setOnLongClickListener(null);
      offButton.setLongClickable(false);
     }
    }
    setupHint.setVisibility(!recoveryPending&&("On".equals(value)||"true".equals(nativeState))?android.view.View.VISIBLE:android.view.View.GONE);
    boolean requested="On".equals(value);
    boolean active="true".equals(nativeState);
    boolean stopping="Off".equals(value)&&active;
    boolean recovering=requested&&NativeObservation.recovering();
    boolean eligible=!eco&&!blocked&&configured&&supported&&!recoveryPending&&!recovering&&!skipped
        &&"BSB002".equalsIgnoreCase(targetModel)&&!JointSpace.privateOnly(this);
    boolean retryStop=nativeStop.retry(value,nativeState,now);
    boolean retryStart=nativeStop.retryStart(value,nativeState,eligible,now);
    state=nativeStop.display(state,recovering,eligible,retryStart,now);
    boolean switchOnly=TvFeedback.switchOnly(MainMenuFooter.firmware(),value,state);
    stateSummary.setText(UiColors.nativeSummary(this,summary,state,extra,switchOnly));
    retryMac=retryStart?targetMac:"";
    onButton.setText(retryStart?SetupStrings.get(this,"native_retry_start"):targetLabel.isEmpty()?Strings.get(this,"on"):String.format(SetupStrings.get(this,"native_start"),targetLabel));
    offButton.setText(retryStop?DirectText.get(this,"retry_native_stop"):
        stopping?DirectText.get(this,"stopping"):Strings.get(this,"off"));
    boolean canStart=paired&&!blocked&&(retryStart||"Off".equals(value))&&!active&&!recoveryPending&&configured&&supported;
    onButton.setEnabled(canStart);
    String why=canStart?"ready":!paired?"native_pair_tv":recoveryPending?"native_recovery":blocked?"native_busy":
        requested&&active?"active":switchOnly&&requested?"native_check_lights":active||!"Off".equals(value)?"native_status_wait":targetMac.isEmpty()?"native_configure":
        !supported?(UiStatus.pro(targetModel)?"pro_unconfirmed":identityHint):"native_configure";
    boolean explain=!canStart&&!"active".equals(why);
    startHint.setText(explain?"ⓘ "+SetupStrings.get(this,why):"");
    startHint.setVisibility(explain?android.view.View.VISIBLE:android.view.View.GONE);
    String availability="reason="+why+" configured="+configured+" supported="+supported+" active="+nativeState;
    if(!availability.equals(lastAvailability)){
     lastAvailability=availability;Diagnostics.event("status","native.start.availability",availability);
    }
    offButton.setEnabled(!blocked&&(!stopping||retryStop)&&(requested||active));
    // On and Off are disabled until the first asynchronous status read.
    // Never reposition the remote on the periodic refresh.
    if(selectAfterSetup||initialFocus||pendingFocus>=0){
     int preferred=selectAfterSetup?-1:pendingFocus;
     int target=NativeStopState.focus(preferred,onButton.isEnabled(),offButton.isEnabled(),setupAllowed);
     if(!paired||"Off".equals(value)||"On".equals(value)||active){
      selectAfterSetup=false;
      initialFocus=false;
      pendingFocus=-1;
      buttons.get(target).requestFocus();
     }
    }
   });
  });
 }
 @Override protected void onResume(){super.onResume();footer.refreshDeviceDetails();if(!initialLanguage.equals(getSharedPreferences("app_language",0).getString("language",""))){recreate();return;}if(RootRecovery.pending(this)&&!RootSessionGate.busy()){startActivity(new Intent(this,RootRecoveryActivity.class));return;}NativeObservation.listen(recoveryChange);restoreMenuFocus();refreshStatus();refreshHandler.removeCallbacks(refreshTick);refreshHandler.postDelayed(refreshTick,5000);}
 @Override protected void onPause(){NativeObservation.remove(recoveryChange);refreshHandler.removeCallbacks(refreshTick);super.onPause();}
 private void restoreMenuFocus(){final int target=focusedButton;getWindow().getDecorView().post(()->{if(!busy&&target>=0&&target<buttons.size()){buttons.get(target).requestFocus();}});}
 @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("focused_button",focusedButton);state.putString("wizard_prior_power",wizardPriorPower);}
 private Button button(LinearLayout panel,String text) {
  Button b=new Button(this);b.setFocusableInTouchMode(true);b.setText(text);b.setAllCaps(false);
  b.setGravity(android.view.Gravity.CENTER);
  b.setPadding(24,0,24,0);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,110,1);lp.setMargins(8,8,8,8);
  final int index=buttons.size();
  MenuStyle.apply(b);b.setOnFocusChangeListener((v,hasFocus)->{if(hasFocus&&!busy)focusedButton=index;});
  panel.addView(b,lp);buttons.add(b);return b;
 }
 private void sync(boolean on){sync(on,"");}
 private void sync(boolean on,String restartMac) {
  final boolean restart=on&&!restartMac.isEmpty();
  if(SettingsBackup.hasInterruptedRestore(this)){startActivity(new Intent(this,BackupActivity.class));return;}
  if(busy){Diagnostics.event("ui","request.ignored","busy=true");return;}
  if(directBusy()){status.setText(DirectText.get(this,"busy"));return;}
  if(on&&getSharedPreferences("native_setup_recovery",0).contains("snapshot")){openSetup();return;}
  final String id=Diagnostics.id();
  final long token=restart?NativeObservation.beginRetry():NativeObservation.begin();
  if(token<0){refreshStatus();return;}
  nativeStop.reset();retryMac="";
  final long began=android.os.SystemClock.elapsedRealtime();
  Diagnostics.event(id,"request.begin","desired="+(on?"On":"Off")+" restart_v2="+restart);Diagnostics.network(this,id);
  busy=true;for(Button b:buttons)b.setEnabled(false);
  statusGeneration++;
  stateSummary.setText("");
  status.setTextColor(UiColors.YELLOW);
  status.setText(restart?SetupStrings.get(this,"native_restarting"):DirectText.get(this,on?"starting":"stopping"));
  apiWorker.execute(() -> {
   String message;
   NativeWarmStart.Permit permit=null;
   try {
    if(on){
     NativeIdentity.refresh(this,id,true);
     String mac=UiStatus.nativeMac(this);
     String model=UiStatus.bridgeModel(this,mac);
     String reason=null;
     if(restart&&(!restartMac.equals(mac)||!"BSB002".equalsIgnoreCase(model)))reason=FeatureStrings.get(this,"not_ready");
     else if(mac.isEmpty())reason=FeatureStrings.get(this,"not_ready");
     else if(!NativeBridgeSelection.hasLamps(this))reason=SetupStrings.get(this,"choose");
     else if(!NativeBridgeSelection.confirmed(this,mac,model))
      reason=SetupStrings.get(this,UiStatus.pro(model)?"pro_unconfirmed":NativeIdentity.hint(this,mac));
     else if(!mac.equals(UiStatus.nativeMac(this))||!model.equals(UiStatus.bridgeModel(this,mac))||directBusy())
      reason=FeatureStrings.get(this,"not_ready");
     // A manual retry can reuse a live, verified V2 session just like Start.
     // A cold service or changed Bridge must still stop here, before Off.
     if(reason==null&&NativeDiscovery.blocked(this,id,model)
         &&(permit=NativeWarmStart.verify(this,id,mac))==null){
      Diagnostics.event(id,"request.end","blocked=discovery");
      runOnUiThread(()->{
       if(isDestroyed())return;
       status.setText("");busy=false;buttons.get(3).setEnabled(true);
       selectAfterSetup=true;refreshStatus();discoveryWarning(!restart);
      });
      return;
     }
     if(reason==null&&(!NativeObservation.current(token)||!mac.equals(UiStatus.nativeMac(this))||directBusy()))
      reason=FeatureStrings.get(this,"not_ready");
     if(reason!=null){
      final String denied=reason;
      runOnUiThread(()->{if(!isDestroyed()){status.setTextColor(UiColors.RED);status.setText(denied);busy=false;buttons.get(3).setEnabled(true);refreshStatus();}});
      return;
     }
    }
    if(on&&"true".equals(UiStatus.nativeActiveValue()))throw new IllegalStateException("Already active");
    // Stop itself changes HueIsActive. Sample immediately before the TV command.
    long beforeStop=on?0:HueEpoch.active();
    if(restart)NativeV2Target.restart(this,restartMac,id,token,permit);
    else{
     TvApiClient tv=new TvApiClient(this,id);
     if(on){
      tv.guardRelease(NativeSession.settle(this,id,token,false));
      NativeSession.capture(this,id,token);
     }
     if(permit!=null)permit.setPower(tv,token);
     else tv.setPower(on,() -> NativeLink.notifyService(this,on,id));
    }
    if(!on)NativeHandoff.stopped(UiStatus.nativeMac(this),token,android.os.SystemClock.elapsedRealtime());
    NativeObservation.observe(this,id,on,token);
    message="";
    if(on){
     NativeSession.started(this,token);
     NativeSession.watch(this,id,token);
     new Thread(()->NativeSession.timing(getApplicationContext(),id),"HueTiming").start();
    }
    else{
     Object stopGate=new Object();
     RootSessionGate.claim(stopGate);
     try{NativeSession.stop(this,id,token,beforeStop);}
     catch(Exception e){
      Diagnostics.error(id,"native.stop.failed",e);
      message=SetupStrings.get(this,"native_restore_error");
     }finally{RootSessionGate.release(stopGate);}
    }
   } catch(HueV2RestorePlan.DynamicScene scene){
    Diagnostics.event(id,"native.start.skipped","reason=dynamic_scene");
    message=SetupStrings.get(this,"native_dynamic");
   } catch(NativeWarmStart.Changed changed){
    message=SetupStrings.get(this,"native_discovery");
    Diagnostics.event(id,"native.v2.warm.changed","reason=recheck");
   } catch(Exception e) {Diagnostics.error(id,"request.error",e);message=Strings.get(this,"request_failed",e.getClass().getSimpleName(),id);NativeObservation.observe(this,id,on,token);}
   Diagnostics.event(id,"request.end","duration_ms="+(android.os.SystemClock.elapsedRealtime()-began));
   final String result=message;
   runOnUiThread(() -> {if(!isFinishing()&&!isDestroyed()){
    if(on&&result.isEmpty())nativeStop.started(android.os.SystemClock.elapsedRealtime());
    status.setTextColor(result.isEmpty()?Color.WHITE:UiColors.RED);
    statusGeneration++;
    boolean dynamic=SetupStrings.get(this,"native_dynamic").equals(result);
    status.setText(dynamic?"":result);
    selectAfterSetup=result.isEmpty()||dynamic;
    if(dynamic)new android.app.AlertDialog.Builder(this).setMessage(result)
        .setPositiveButton(android.R.string.ok,null).show();
    buttons.get(3).setEnabled(true);busy=false;restoreMenuFocus();refreshStatus();}});
  });
 }
 private void command(Intent i) {
  String value=i.getStringExtra("sync");i.removeExtra("sync");
  if("on".equals(value)) sync(true);
  if("off".equals(value)) sync(false);
 }
 @Override protected void onNewIntent(Intent i) {super.onNewIntent(i);setIntent(i);command(i);}
 @Override protected void onStart(){super.onStart();Diagnostics.event("lifecycle","start","");}
 @Override protected void onStop(){Diagnostics.event("lifecycle","stop","");super.onStop();}
 @Override protected void onDestroy(){Diagnostics.event("lifecycle","destroy","");refreshHandler.removeCallbacks(refreshTick);statusWorker.shutdown();apiWorker.shutdown();super.onDestroy();}
}
