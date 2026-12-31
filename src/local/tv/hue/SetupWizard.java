package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import static local.tv.hue.SetupFlow.Step.*;
import local.tv.hue.SetupFlow.Step;

/** Owns navigation, never the light session, pairing secrets or a second light draft. */
final class SetupWizard {
 static final int BRIDGE_REQUEST=821, TV_REQUEST=822, AIR_REQUEST=823, NATIVE_REQUEST=824;
 private final RootAreasActivity host;
 private final SharedPreferences prefs;
 final LinearLayout panel;
 private Step step;
 private LinearLayout content;
 private Button initial;
 private int generation;
 private boolean nativeAvailable, proUnsupported, checked, stopping, fromMenu, newPage, testingBridge;
 private long started;
 private String lastState="", note="";
 private static final int WHITE=Color.WHITE, MUTED=0xffc9d6ec, ACCENT=0xff76dfe8;

 SetupWizard(RootAreasActivity host){
  this.host=host;
  prefs=host.getSharedPreferences("setup_wizard",0);
  panel=column();
  panel.setGravity(Gravity.CENTER);
  panel.setPadding(dp(36),dp(15),dp(36),dp(16));
 }

 static String text(Context c,String key){
  return c.getString(c.getResources().getIdentifier("wizard_"+key,"string",c.getPackageName()));
 }
 private String t(String key){return text(host,key);}
 private String d(String key){return DirectText.get(host,key);}
 private String s(String key){return SetupStrings.get(host,key);}
 private boolean air(){return JointSpace.useAir(host);}
 private boolean airSet(){return host.getSharedPreferences("air_setup_state",0).getBoolean("configured",false);}
 private boolean legacy(){return JointSpace.privateOnly(host);}
 private DirectBridgeProfiles.Profile bridge(){return DirectBridgeProfiles.currentProfile(host);}
 private int lamps(){
  DirectBridgeProfiles.Profile b=bridge();
  if(b!=null)try{
   RootSyncPreferences p=new RootSyncPreferences(host,b.mac);
   return p.loadConfiguration(p.loadArea()).size();
  }catch(Exception ignored){}
  return 0;
 }
 private boolean established(){
  for(String store:new String[]{"direct_bridge","bridge_profiles","hue_bridge",TvApiClient.PREFS,
      "root_sync_private","direct_tuning","app_language","light_drafts","air_setup_state","bridge_tls"})
   if(!host.getSharedPreferences(store,0).getAll().isEmpty())return true;
  return RootSyncService.resumeRequested(host);
 }
 private static Step decode(String name){
  try{return Step.valueOf(name);}catch(IllegalArgumentException e){return null;}
 }
 private Step pending(){return decode(prefs.getString("step",""));}
 boolean active(){return step!=null;}
 boolean visible(){return active()&&panel.getParent()!=null;}
 private boolean blocked(){
  return SettingsBackup.hasInterruptedRestore(host)||host.getSharedPreferences("native_setup_recovery",0).contains("snapshot")
      ||RootRecovery.pending(host)||UpdateSync.pending(host);
 }
 void launch(Bundle saved){
  Intent i=host.getIntent();
  boolean normal=Intent.ACTION_MAIN.equals(i.getAction())||i.getAction()==null;
  fromMenu=saved!=null&&saved.getBoolean("wizard_from_menu");
  Step current=saved==null?null:decode(saved.getString("wizard_page",""));
  Step entry=SetupFlow.entry(normal,blocked()||RootSyncService.sessionActive(),established(),
      prefs.getBoolean("dismissed",false),pending());
  if(current!=null&&normal&&(!blocked()||RootSyncService.sessionActive()))entry=current;
  if(entry!=null)go(entry);
 }
 void save(Bundle state){
  if(active()){
   state.putString("wizard_page",step.name());
   state.putBoolean("wizard_from_menu",fromMenu);
  }
 }
 void open(){
  String reason=host.wizardBlock(blocked());
  if(reason!=null){
   new AlertDialog.Builder(host).setMessage(d(reason)).setPositiveButton(android.R.string.ok,null).show();
   return;
  }
  fromMenu=true;checked=false;
  go(pending()!=null?RESUME:MODE);
 }
 private void exit(){
  generation++;
  prefs.edit().clear().putBoolean("dismissed",true).apply();
  step=null;
  host.wizardPanel(false);
 }
 private void resume(){
  Step saved=pending();
  if(saved==null){go(MODE);return;}
  Step target=SetupFlow.resume(saved,bridge()!=null,UiStatus.paired(host),air(),airSet(),lamps()>0,RootSyncService.sessionActive());
  if(target==NATIVE||target==NATIVE_TV||target==NATIVE_CHECK){
   note=t("checking");render();
   checkNative(()->go(nativeAvailable?(!legacy()&&!UiStatus.paired(host)?NATIVE_TV:target):MODE));
  }else go(target);
 }
 private void go(Step to){
  generation++;
  newPage=true;testingBridge=false;
  step=to;
  note="";lastState="";
  if(to==MODE&&checked){checked=false;nativeAvailable=false;}
  if(to!=WELCOME&&to!=RESUME)prefs.edit().remove("dismissed").putString("step",to.name()).apply();
  else if(to==WELCOME)prefs.edit().remove("step").apply();
  host.wizardPanel(true);
  render();
 }
 void back(){
  if(step==WELCOME){host.finish();return;}
  if(step==RESUME){if(fromMenu)exit();else host.finish();return;}
  if(step==VERIFY){exit();return;}
  if(step==MODE){if(fromMenu)exit();else go(WELCOME);return;}
  go(SetupFlow.back(step,air()));
 }

 // Do not infer native support from a TV model, root or an Air capability flag.
 private boolean accessible(ComponentInfo info,String permission){
  return info.enabled&&info.applicationInfo.enabled&&info.exported&&
     (permission==null||host.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED);
 }
 // Modern Philips settings and Direct Sync may refer to two different Bridges.
 // With a fresh install there is no target yet. The native editor rechecks it before saving.
 private boolean blockedPro(){
  if(legacy())return host.selectedBridgePro();
  String mac=UiStatus.nativeMac(host);
  String model=UiStatus.bridgeModel(host,mac);
  return UiStatus.pro(model)&&!NativeBridgeSelection.moduleHandles(host,mac,model);
 }
 private boolean probeNative(){
  PackageManager pm=host.getPackageManager();
  try{
   if(legacy()){
    android.content.pm.ActivityInfo info=pm.getActivityInfo(philipsWizard(),0);
    return accessible(info,info.permission);
   }
   android.content.pm.ServiceInfo hue=pm.getServiceInfo(
       new ComponentName("org.droidtv.alhuewizard","org.droidtv.ambihue.HueService"),0);
   if(!accessible(hue,hue.permission))return false;
   try(NativeLink link=new NativeLink(host)){
    link.bridgeStatus();
    link.rows("HueBridgeInfo");
    return true;
   }
  }catch(Exception unavailable){return false;}
 }
 private static ComponentName philipsWizard(){
  return new ComponentName("org.droidtv.alhuewizard","org.droidtv.alhuewizard.ALHueWizardActivity");
 }
 private void checkNative(Runnable after){
  int token=++generation;
  host.wizardTask(()->{
   boolean supported=probeNative();
   boolean unsupported=supported&&blockedPro();
   host.runOnUiThread(()->{
    if(host.isDestroyed()||host.isFinishing()||token!=generation)return;
    checked=true;proUnsupported=unsupported;nativeAvailable=supported&&!unsupported;
    after.run();
   });
  });
 }
 private void openNative(){
  if(host.wizardBusy())return;
  Intent i=legacy()?new Intent().setComponent(philipsWizard()):guidedIntent(MainActivity.class);
  try{host.startActivityForResult(i,NATIVE_REQUEST);}
  catch(RuntimeException e){go(MODE);note=Strings.get(host,"wizard_missing");render();}
 }
 private void chooseNative(){
  if(nativeAvailable&&!host.wizardBusy())go(legacy()||UiStatus.paired(host)?NATIVE:NATIVE_TV);
 }
 void directRequested(){
  if(active()&&!host.wizardBusy())go(BRIDGE);
 }
 private void pairTv(){
  if(host.wizardBusy())return;
  Runnable pair=()->host.startActivityForResult(guidedIntent(QrPairingActivity.class),TV_REQUEST);
  if(!UiStatus.paired(host)){pair.run();return;}
  new AlertDialog.Builder(host).setMessage(s("tv_qr_again"))
      .setNegativeButton(android.R.string.cancel,null)
      .setPositiveButton(android.R.string.ok,(dialog,which)->pair.run()).show();
 }
 private void pairBridge(){
  if(!testingBridge&&!host.wizardBusy())host.startActivityForResult(guidedIntent(LightsActivity.class)
      .putExtra("direct_bridge_setup",true),BRIDGE_REQUEST);
 }
 private void afterBridge(){go(UiStatus.paired(host)?SOURCE:TV);}
 private void checkBridge(){
  DirectBridgeProfiles.Profile selected=bridge();
  if(selected==null||testingBridge||host.wizardBusy())return;
  testingBridge=true;
  note=d("bridge_checking");render();
  int token=++generation;
  host.wizardTask(()->{
   boolean verified=false;
   try{
    HueEntertainmentApi api=new HueEntertainmentApi(host,selected.host,selected.token);
    api.verifyBridge(selected.mac);
    api.applicationId();
    verified=true;
   }catch(Exception unavailable){Diagnostics.event("wizard","wizard.bridge.unavailable",unavailable.getClass().getSimpleName());}
   boolean valid=verified;
   host.runOnUiThread(()->{
    if(host.isDestroyed()||host.isFinishing()||generation!=token)return;
    testingBridge=false;
    DirectBridgeProfiles.Profile now=bridge();
    if(valid&&now!=null&&selected.mac.equals(now.mac)&&selected.host.equals(now.host))afterBridge();
    else{note=s("bridge_check_failed");render();}
   });
  });
 }
 boolean result(int request,int result,Intent data){
  if(!active()||request<BRIDGE_REQUEST||request>NATIVE_REQUEST)return false;
  boolean ok=result==Activity.RESULT_OK;
  if(request==NATIVE_REQUEST)host.invalidateNativeSample();
  if(request==BRIDGE_REQUEST&&step==BRIDGE&&ok&&bridge()!=null)afterBridge();
  else if(request==TV_REQUEST&&(step==TV||step==NATIVE_TV)){
   if(ok&&UiStatus.paired(host)){
    host.wizardTvPaired();
    go(step==TV?SOURCE:NATIVE);
   }else{
    String message=data==null?null:data.getStringExtra("message");
    note=s(message==null?"tv_qr_cancelled":message);
    render();
   }
  }else if(request==AIR_REQUEST&&step==AIR&&ok&&airSet())go(LIGHTS);
  else if(request==NATIVE_REQUEST&&step==NATIVE)go(NATIVE_CHECK);
  else render();
  return true;
 }
 void lightsClosed(boolean saved){go(saved?START:LIGHTS);}
 private void chooseSource(String mode){
  if(host.wizardBusy())return;
  SharedPreferences p=host.getSharedPreferences("direct_tuning",0);
  boolean useAir="air".equals(mode);
  if(useAir&&!AirCapability.available(host)){render();return;}
  boolean changed=useAir!=air()||!useAir&&!JointSpace.selected(host).equals(mode);
  Runnable apply=()->{
   if(step!=SOURCE||host.wizardBusy())return;
   if(changed||!p.contains("use_air")){
    SharedPreferences.Editor edit=p.edit().putBoolean("use_air",useAir);
    if(!useAir)edit.putString("pixels",mode);
    edit.apply();
    JointSpace.processedBlack=false;
    host.wizardSourceChanged();
   }
   if(useAir)go(airSet()?LIGHTS:AIR);
   else host.wizardProbe();
  };
  if(changed&&(p.contains("use_air")||p.contains("pixels")||lamps()>0))
   new AlertDialog.Builder(host).setMessage(t("change")).setNegativeButton(android.R.string.cancel,null)
       .setPositiveButton(android.R.string.ok,(dialog,which)->apply.run()).show();
  else apply.run();
 }
 void probed(boolean ok){
  if(step!=SOURCE&&step!=START)return;
  if(ok)go(step==START?START:LIGHTS);
  else{note=s("zones_failed");render();}
 }
 void probeStarted(){note=s("zones_wait");render();}
 private void start(){
  if(host.wizardBusy())return;
  if(!UiStatus.paired(host)){go(TV);return;}
  if(bridge()==null){go(BRIDGE);return;}
  if(lamps()==0){go(LIGHTS);return;}
  if(host.wizardStart()){
   stopping=false;started=SystemClock.elapsedRealtime();go(VERIFY);
  }else if(visible())render();
 }
 private void stop(){
  if(!stopping&&RootSyncService.sessionActive()){
   stopping=true;
   host.startService(new Intent(host,RootSyncService.class).setAction(RootSyncService.STOP));
   render();
  }
 }
 void tick(){
  if(!visible())return;
  if(step==VERIFY){
   if("recovery".equals(RootSyncService.state())&&!RootSyncService.sessionActive()){
    exit();
    if(RootRecovery.pending(host))host.startActivity(new Intent(host,RootRecoveryActivity.class));
    return;
   }
   if(!RootSyncService.sessionActive()&&!host.wizardBusy()&&(stopping||SystemClock.elapsedRealtime()-started>2500)){
    boolean error=!stopping&&"error".equals(RootSyncService.state());
    stopping=false;
    go(error?START:LIGHTS);
    if(error){
     SyncIssue issue=RootSyncService.issue();
     note=issue==null?d(RootSyncService.failureKey()):issue.message(host);
     render();
    }
    return;
   }
   String state=RootSyncService.state()+RootSyncService.wizardVerified()+RootSyncService.retryLabel(host);
   if(!state.equals(lastState)){lastState=state;render();}
  }else if(step==NATIVE_CHECK||step==START||step==BRIDGE){
   String state=host.wizardNativeActivity()+host.wizardNativePower()+host.wizardNativeOn();
   if(!state.equals(lastState)){lastState=state;render();}
  }
 }

 private int dp(int value){return Math.round(value*host.getResources().getDisplayMetrics().density);}
 private LinearLayout column(){
  LinearLayout box=new MenuLayout(host);
  box.setOrientation(LinearLayout.VERTICAL);
  return box;
 }
 private TextView label(LinearLayout parent,String value,int size,int color){
  TextView v=new TextView(host);
  v.setText(value);v.setTextSize(size);v.setTextColor(color);
  v.setPadding(0,dp(3),0,dp(3));
  v.setGravity(Gravity.CENTER);
  parent.addView(v,new LinearLayout.LayoutParams(-1,-2));
  return v;
 }
 private Button button(LinearLayout parent,String title,Runnable run){
  Button b=new Button(host);
  b.setText(title);b.setAllCaps(false);b.setTextSize(17);b.setTextColor(WHITE);
  b.setFocusableInTouchMode(true);b.setGravity(Gravity.CENTER);
  MenuStyle.apply(b);
  b.setMinHeight(dp(48));b.setPadding(dp(12),dp(7),dp(12),dp(7));
  b.setOnClickListener(v->{if(visible()&&v.isShown())run.run();});
  LinearLayout.LayoutParams params=parent==content?new LinearLayout.LayoutParams(-1,-2):
      new LinearLayout.LayoutParams(0,-2,1);
  params.setMargins(dp(4),dp(5),dp(4),dp(5));
  parent.addView(b,params);
  if(initial==null)initial=b;
  return b;
 }
 private void action(String value,Runnable run){button(content,value,run);}
 private void offerBackup(){
  label(content,t("backup_notice"),16,UiColors.YELLOW);
  action(s("backup_export")+"…",()->host.startActivity(new Intent(host,BackupActivity.class)
      .putExtra(BackupActivity.EXPORT_ONLY,true)));
 }
 private void body(String value){label(content,value,16,MUTED);}
 private void title(String value){label(content,value,27,WHITE).setTypeface(Typeface.DEFAULT_BOLD);}
 private void bottom(){
  LinearLayout row=new MenuLayout(host);content.addView(row,new LinearLayout.LayoutParams(-1,-2));
  if(step!=VERIFY)button(row,Strings.get(host,"back"),this::back);
  button(row,t("exit"),this::exit);
 }
 private void logo(){
  ImageView icon=new ImageView(host);
  icon.setImageResource(host.getApplicationInfo().icon);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(82),dp(82));
  lp.gravity=Gravity.CENTER_HORIZONTAL;
  content.addView(icon,lp);
 }
 private SetupFlow.NativeResult nativeResult(){
  return SetupFlow.nativeResult(legacy(),TvFeedback.legacy(MainMenuFooter.firmware()),
      host.wizardNativePower(),host.wizardNativeActivity());
 }
 private void modeButton(String name,String description,Runnable run){
  android.text.SpannableString span=new android.text.SpannableString(name+"\n"+description);
  span.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,name.length(),0);
  span.setSpan(new android.text.style.RelativeSizeSpan(.86f),name.length()+1,span.length(),0);
  Button b=button(content,name,run);
  b.setText(span);b.setLineSpacing(dp(2),1);
  b.setPadding(dp(20),dp(10),dp(20),dp(10));
 }
 private static final String PAGE="guided_setup_page";
 private Intent guidedIntent(Class<?> activity){
  return new Intent(host,activity).putExtra(PAGE,step.name());
 }
 static Step childStep(Activity activity){
  String value=activity.getIntent().getStringExtra(PAGE);
  return value==null?null:decode(value);
 }
 static Intent childIntent(Activity parent,Class<?> target,Step page){
  Intent intent=new Intent(parent,target);
  if(childStep(parent)!=null)intent.putExtra(PAGE,page.name());
  return intent;
 }
 static TextView header(Context context){
  TextView v=new TextView(context);
  v.setVisibility(View.GONE);
  v.setTextColor(ACCENT);v.setTextSize(15);v.setTypeface(Typeface.DEFAULT_BOLD);
  v.setGravity(Gravity.CENTER);
  int pad=Math.round(8*context.getResources().getDisplayMetrics().density);
  v.setPadding(pad,pad,pad,pad);
  return v;
 }
 static void updateHeader(TextView v,Step page){
  if(page==null){v.setVisibility(View.GONE);return;}
  Context context=v.getContext();
  String mode="";
  switch(page){
   case WELCOME: case RESUME: case MODE: break;
   case NATIVE_TV: case NATIVE: case NATIVE_LIGHTS: case NATIVE_CHECK:
    mode="   ·   "+DirectText.get(context,"native_mode");break;
   default: mode="   ·   "+text(context,"direct");
  }
  v.setText(text(context,"name")+mode+"     "+SetupFlow.phase(page)+"/5");
  v.setVisibility(View.VISIBLE);
 }
 void showHeader(TextView v){
  Step saved=step==RESUME?pending():null;
  updateHeader(v,saved==null?step:saved);
 }
 // Only activities launched by this wizard receive a page. Manual menus
 // never infer it from stored progress, even after an interrupted setup.
 static View childPage(Activity activity,View body){
  Step page=childStep(activity);
  if(page==null)return body;
  LinearLayout layout=new MenuLayout(activity);
  layout.setOrientation(LinearLayout.VERTICAL);layout.setBackgroundColor(Color.rgb(25,38,65));
  TextView title=header(activity);
  updateHeader(title,page);
  layout.addView(title,new LinearLayout.LayoutParams(-1,-2));
  layout.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  return layout;
 }
 private boolean network(){
  ConnectivityManager cm=host.getSystemService(ConnectivityManager.class);
  return cm!=null&&cm.getActiveNetwork()!=null;
 }
 private void render(){
  if(!active()||host.isDestroyed())return;
  CharSequence focus=!newPage&&host.getCurrentFocus() instanceof Button?((Button)host.getCurrentFocus()).getText():null;
  newPage=false;initial=null;panel.removeAllViews();
  content=column();
  panel.addView(content,new LinearLayout.LayoutParams(Math.min(dp(660),(int)(host.getResources().getDisplayMetrics().widthPixels*.81)),-2));
  switch(step){
   case WELCOME:
    logo();title(t("welcome"));body(t("intro"));
    action(t("name")+"   ·   "+t("recommended"),()->go(MODE));
    action(t("manual"),this::exit);body(t("restore"));break;
   case RESUME:
    logo();title(t("resume"));
    if(established())offerBackup();else body(t("intro"));
    action(t("next"),this::resume);action(t("manual"),this::exit);break;
   case MODE:
    title(t("mode"));
    if(fromMenu&&established())offerBackup();
    modeButton(t("direct"),t("direct_info"),()->go(BRIDGE));
    if(!checked){body(t("checking"));checkNative(this::render);}
    else if(nativeAvailable)modeButton(d("native_mode")+" · Philips",t("philips"),this::chooseNative);
    else body(proUnsupported?s("pro_unconfirmed"):t("unsupported"));
    break;
   case NATIVE_TV: case TV:
    title(s("tv_qr_pair"));body(t("tv"));
    if(UiStatus.paired(host))action(t("next"),()->go(step==TV?SOURCE:NATIVE));
    action(s("tv_qr_pair"),this::pairTv);break;
   case NATIVE:
    title("Philips Ambilight + Hue");
    body(t(legacy()?"legacy":"native_setup"));
    action(d("native_mode"),this::openNative);break;
   case NATIVE_CHECK:
    title(t("test"));
    SetupFlow.NativeResult nativeState=nativeResult();
    boolean on=nativeState==SetupFlow.NativeResult.ACTIVE;
    boolean manual=nativeState==SetupFlow.NativeResult.VISUAL;
    body(t(on?"confirm":manual?"visual":"unverified"));
    if(on||manual)action(t("finish"),()->{
     if(nativeResult()==nativeState)exit();else render();
    });
    action(d("native_mode"),this::openNative);
    action(t("mode"),()->go(MODE));break;
   case BRIDGE:
    title("Hue Bridge");
    if(host.wizardNativeOn()){
     body(t("native"));action(d("native_mode"),this::openNative);
     break;
    }
    DirectBridgeProfiles.Profile selected=bridge();
    if(selected!=null){
     body(t("saved")+" · "+selected.name+" · "+selected.host);
     action(t("next"),this::checkBridge);
    }
    body(t("bridge"));
    if(!network())label(content,t("network"),15,UiColors.YELLOW);
    action(d("bridge_manage"),this::pairBridge);break;
   case SOURCE:
    title(t("source"));
    boolean hasAir=AirCapability.available(host);
    body(t("auto")+(hasAir?" "+t("alternative"):""));
    SharedPreferences tuning=host.getSharedPreferences("direct_tuning",0);
    boolean prior=tuning.contains("use_air")||tuning.contains("pixels")||lamps()>0;
    String source=air()?"air":JointSpace.selected(host);
    if(prior&&!"auto".equals(source))action(t("keep")+" · "+(air()?"Ambilight Air":"JointSpace / "+source),()->chooseSource(source));
    action(s("pixels_auto")+" · "+t("recommended"),()->chooseSource("auto"));
    if(hasAir&&(!prior||!air()))action("Ambilight Air",()->chooseSource("air"));
    break;
   case AIR:
    title("Ambilight Air");body(t("air"));
    if(!airSet()&&AirSetupActivity.receiverDetected())body(s("air_detected_hint"));
    if(airSet()||AirSetupActivity.receiverDetected())action(t("next"),()->go(LIGHTS));
    action(d("air_setup"),()->host.startActivityForResult(guidedIntent(AirSetupActivity.class),AIR_REQUEST));
    break;
   case LIGHTS:
    title(d("lights_settings"));body(t("editor"));
    if(lamps()>0)action(t("next")+"   ·   "+t("lights")+"  "+lamps(),()->go(START));
    action(d("lights_settings"),host::wizardLights);break;
   case START:
    title(t("test"));
    body((air()?"Ambilight Air":"JointSpace / "+JointSpace.resolved(host))+"   ·   "+t("lights")+"  "+lamps());
    if(host.wizardNativeOn()){body(t("native"));action(d("native_mode"),this::openNative);}
    else{body(t("ready"));action(d("start"),this::start);}
    break;
   case VERIFY:
    title(t("test"));
    if(stopping)body(d("stopping"));
    else if(RootSyncService.wizardVerified()){
     label(content,"✓  "+RootSyncService.activeAreaName(),18,UiColors.GREEN);
     body(t("confirm"));
     action(t("finish"),()->{if(RootSyncService.wizardVerified())exit();else render();});
     action(t("fix"),this::stop);
    }else{
     body("waiting".equals(RootSyncService.state())?d("resume_waiting"):t("check"));
     String retry=RootSyncService.retryLabel(host);if(!retry.isEmpty())body(retry);
     action(d("stop"),this::stop);
    }
    break;
  }
  if(!note.isEmpty())label(content,note,15,UiColors.YELLOW);
  if(step!=WELCOME&&step!=RESUME)bottom();
  if(focus!=null)for(int i=0;i<content.getChildCount();i++){
   View child=content.getChildAt(i);
   if(child instanceof Button&&focus.toString().contentEquals(((Button)child).getText()))initial=(Button)child;
  }
  if(initial!=null)initial.requestFocus();
 }
}
