package local.tv.hue;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.ResultReceiver;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.view.Gravity;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Experimental ROOT setup and bounded session control. */
public final class RootAreasActivity extends Activity {
 @Override protected void attachBaseContext(android.content.Context base){initialLanguage=base.getSharedPreferences("app_language",0).getString("language","");super.attachBaseContext(AppLanguage.wrap(base));}
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final ExecutorService nativeStatusWorker=Executors.newSingleThreadExecutor();
 private final List<String> areaIds=new ArrayList<>();
 private final List<String> areaNames=new ArrayList<>();
 private final List<String> areaLabels=new ArrayList<>();
 private ArrayAdapter<String> areaAdapter;
 private volatile int usageGeneration;
 private final Runnable pollUsage=this::refreshUsage;
 private Spinner areas;
 private int lightRequest;
 private Button saveLights;
 private TextView lightMessage;
 private String displayedIssue="";
 private void showIssue(SyncIssue issue){
  if(issue==null||issue.operation.equals(displayedIssue)||!foreground||isFinishing()||isDestroyed()
     ||!hasWindowFocus()||mainPanel.getParent()!=screen||advancedMenu!=null)return;
  displayedIssue=issue.operation;
  boolean airIssue="air_bursts".equals(issue.reason)||"air_intermittent".equals(issue.reason)
      ||"air_unavailable".equals(issue.reason);
  if(airIssue)focusDirectStart(issue);
  android.app.AlertDialog.Builder dialog=new android.app.AlertDialog.Builder(this)
      .setTitle(DirectText.get(this,"option")).setMessage(issue.message(this))
      .setPositiveButton(SetupStrings.get(this,"again"),(d,w)->startSession())
      .setNegativeButton(Strings.get(this,"cancel"),null);
  if("air_bursts".equals(issue.reason)&&JointSpace.useAir(this)&&UiStatus.paired(this))
   dialog.setNeutralButton(SetupStrings.get(this,"try_measured"),(d,w)->tryMeasured(issue));
  else if(issue.available>0)dialog.setNeutralButton(SetupStrings.get(this,"available_only"),
      (d,w)->startSession(issue.consent));
  if(airIssue)dialog.setOnDismissListener(d->start.post(()->focusDirectStart(issue)));
  dialog.show();
 }
 private void focusDirectStart(SyncIssue issue){
  if(isFinishing()||isDestroyed()||!foreground||probing||mainPanel.getParent()!=screen
      ||advancedMenu!=null||RootSyncService.issue()!=issue||!"error".equals(RootSyncService.state()))return;
  updateDirectStart();
  // syncFocus disables focusability while probing. Restore it before asking
  // Android to focus Start, even if it already moved to the language selector.
  syncFocus();
  if(start.isEnabled())start.requestFocus();
 }
 private String loadedLightArea="";
 private Spinner bridgePicker;
 private final List<DirectBridgeProfiles.Profile> bridgeProfiles=new ArrayList<>();
 private boolean switchingBridge;
 private TextView status;
 private MainMenuFooter footer;
 private String initialLanguage;
 private boolean showingRecovery;
 private String lastSyncState="off";
 private static final int PAIR_TV=410, SETUP_AIR=412;
 private Button load,start,stop,airSettings,openLights,pairTv,bridgeSetup;
 private TextView setupStatus,mainInfo;
 private String nativeSummary="";
 private boolean nativeSyncOn,nativeStatusReading,recentNativeStop;
 private String lastNativeStatus="";
 private boolean airAvailable,probing,sourceHelpVisible;
 private String zoneState="zones_pending";
 private android.app.AlertDialog advancedMenu;
 private ArrayAdapter<String> advancedOptions;
 private Button advanced,speakers;
 private SpeakerMenu speakerMenu;
 private RootFeatures rootFeatures;
 private boolean nativeOptionBlocked;
 private LinearLayout lightRows;
 private LinearLayout mainPanel,lightsPanel;
 private SetupWizard wizard;
 private TextView wizardHeader;
 private boolean wizardSaved;
 void wizardPanel(boolean show){
  if(lightsPanel.getParent()==screen)return;
  if(show)wizard.showHeader(wizardHeader);else wizardHeader.setVisibility(View.GONE);
  View target=show?wizard.panel:mainPanel;
  if(screen.getChildAt(0)!=target){
   screen.removeAllViews();
   screen.addView(target);
   screen.scrollTo(0,0);
  }
  if(!show){
   // The main panel was hidden when the service moved from starting to running.
   String state=RootSyncService.state();
   if("running".equals(state)&&DirectText.get(this,"starting").contentEquals(status.getText()))
    status.setText("");
   refreshIndicators(state);
   if(!airAvailable&&UiStatus.paired(this)&&!directBusy()&&!"zones_ready".equals(zoneState))probeZones();
   restoreMainFocus();
   screen.post(this::updateLaunchNotice);
  }
 }
 void wizardTask(Runnable work){worker.execute(work);}
 String wizardBlock(boolean blocked){
  return SetupFlow.manualBlock(blocked||directBusy(),switchingBridge,probing);
 }
 boolean wizardBusy(){return wizardBlock(false)!=null;}
 boolean wizardNativeOn(){return nativeSyncOn;}
 private int nativeSample;
 private String nativeActivity="unknown",nativePowerValue="unknown";
 String wizardNativeActivity(){return nativeActivity;}
 String wizardNativePower(){return nativePowerValue;}
 void invalidateNativeSample(){
  nativeSample++;
  nativeActivity="unknown";
  nativePowerValue="unknown";
 }
 void wizardTvPaired(){
  getSharedPreferences("zone_probe",0).edit().clear().apply();
  wizardSourceChanged();
  refreshNativeStatus();
 }
 void wizardSourceChanged(){zoneState="zones_pending";refreshPositions();updateDirectStart();}
 void wizardProbe(){
  if(!wizardBusy()&&UiStatus.paired(this)){wizard.probeStarted();probeZones();}
 }
 void wizardLights(){
  if(wizardBusy())return;
  wizardSaved=false;
  lightsEntry=openLights;
  showLights(true);
  if(!loadingAreas)loadAreas();
 }
 boolean wizardStart(){
  if(wizardNativeOn()||wizardBusy())return false;
  if(!JointSpace.useAir(this)&&!"zones_ready".equals(zoneState)){wizardProbe();return false;}
  return startSession("");
 }
 private int mainStatusIndex;
 private boolean notificationModule,launchPending,offerPending,foreground;
 private String installedVersion="";
 private android.content.pm.PackageInfo installedPackage;
 private ScrollView screen;
 private Button lightsEntry;
 private int focusedAction=2;
 private Button[] actions;
 private AirWizardActivation airActivation;
 private boolean acceptAirActivation;
 private final List<CheckBox> lightChoices=new ArrayList<>();
 private final List<Integer> positions=new ArrayList<>();
 private final List<Spinner> brightness=new ArrayList<>();
 private final List<Integer> lightIds=new ArrayList<>();
 private SeekBar smoothing,gain;
 private TextView smoothingNotice,smoothingValue;
 private String editedProfile;
 private android.view.View smoothingScale;
 private String initialLights="",initialArea="";
 private final List<Button> positionButtons=new ArrayList<>();
 private final android.os.Handler stateHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 private final Runnable nativeStatusRefresh=new Runnable(){
  @Override public void run(){
   refreshNativeStatus();
   stateHandler.postDelayed(this,nativeSyncOn&&recentNativeStop?1000:5000);
  }
 };
 private final Runnable stateRefresh=new Runnable(){
  public void run(){
   String s=RootSyncService.state();
   updateDirectStart();updateAdvancedOptions();stop.setEnabled(RootSyncService.sessionActive());
   refreshBridgePicker();refreshIndicators(s);
   if(mainPanel.getParent()==screen){
    if("starting".equals(s))status.setText(DirectText.get(RootAreasActivity.this,"starting"));
    else if("waiting".equals(s))status.setText(DirectText.get(RootAreasActivity.this,"resume_waiting"));
    else if("recovery".equals(s))status.setText(DirectText.get(RootAreasActivity.this,"recovery"));
    else if("error".equals(s)){
     SyncIssue issue=RootSyncService.issue();
     if(!s.equals(lastSyncState))status.setText(issue==null?DirectText.get(RootAreasActivity.this,RootSyncService.failureKey()):
        issue.message(RootAreasActivity.this).split("\n")[0]+" · "+issue.operation);
     showIssue(issue);
    }else if(!s.equals(lastSyncState))status.setText("");
   }
   if(wizard!=null)wizard.tick();
   syncFocus();lastSyncState=s;stateHandler.postDelayed(this,1000);
  }
 };
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  rootFeatures=new RootFeatures(this,()->{if(footer!=null)footer.setRooted(rootFeatures.granted());if(advancedOptions!=null)advancedOptions.notifyDataSetChanged();});
  if(state!=null){pendingUpdateAsset=state.getString("update_asset");pendingUpdateTag=state.getString("update_tag");}
  Diagnostics.init(this);
  try{
   android.content.pm.PackageInfo app=getPackageManager().getPackageInfo(getPackageName(),0);
   installedPackage=app;installedVersion=app.versionName;
   Diagnostics.event("app","app.open","version="+app.versionName+" api="+android.os.Build.VERSION.SDK_INT);
  }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
  nativeStatusWorker.execute(()->NativeDiscovery.report(getApplicationContext(),"app"));
  AirCapability.updateHelper(this);
  airAvailable=AirCapability.available(this);

  if(state!=null)focusedAction=state.getInt("focused_action",2);
  getWindow().getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_FULLSCREEN|android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  LinearLayout layout=new MenuLayout(this);
  layout.setOrientation(LinearLayout.VERTICAL);
  layout.setPadding(48,22,48,8);
  layout.setBackgroundColor(Color.rgb(25,38,65));
  TextView heading=new TextView(this);
  heading.setText("Ambilight + Hue · "+DirectText.get(this,"title"));
  heading.setTextColor(Color.WHITE);heading.setTextSize(26);layout.addView(heading);
  airSettings=new Button(this);
  airSettings.setText(DirectText.get(this,"air_setup"));
  MenuStyle.apply(airSettings);
  int airInset=Math.round(24*getResources().getDisplayMetrics().density);
  airSettings.setPaddingRelative(airInset,airSettings.getPaddingTop(),airInset,airSettings.getPaddingBottom());
  airSettings.setOnClickListener(v->{
   if(!airAvailable){probeZones();return;}
   if(!JointSpace.useAir(this)){showSourceOptions();return;}
   if(directBusy()){status.setText(DirectText.get(this,"busy"));return;}
   status.setText("");
   startActivityForResult(new Intent(this,AirSetupActivity.class),SETUP_AIR);
  });
  bridgePicker=new Spinner(this);MenuStyle.apply(bridgePicker);layout.addView(bridgePicker);
  bridgeSetup=new Button(this);bridgeSetup.setText(DirectText.get(this,"bridge_manage"));
  bridgeSetup.setOnClickListener(v->{if(!directBusy())startActivity(new android.content.Intent(this,LightsActivity.class).putExtra("direct_bridge_setup",true));});
  setupStatus=new TextView(this);setupStatus.setTextColor(Color.WHITE);setupStatus.setGravity(Gravity.CENTER);setupStatus.setMinLines(3);layout.addView(setupStatus);
  mainPanel=layout;
  lightsPanel=new MenuLayout(this);lightsPanel.setOrientation(LinearLayout.VERTICAL);lightsPanel.setPadding(48,32,48,32);lightsPanel.setBackgroundColor(Color.rgb(25,38,65));
  TextView lightsHeading=new TextView(this);
  lightsHeading.setText(DirectText.get(this,"lights_settings"));
  lightsHeading.setTextColor(Color.WHITE);
  lightsHeading.setTextSize(26);
  lightsPanel.addView(lightsHeading);
  smoothingNotice=new TextView(this);
  smoothingNotice.setText(DirectText.get(this,"smoothing_restart"));
  smoothingNotice.setTextColor(UiColors.YELLOW);
  smoothingNotice.setTextSize(12);
  smoothingNotice.setGravity(Gravity.CENTER);
  smoothingNotice.setVisibility(android.view.View.INVISIBLE);
  load=new Button(this);load.setText(DirectText.get(this,"load_areas"));lightsPanel.addView(load);
  areas=new Spinner(this);lightsPanel.addView(areas,new LinearLayout.LayoutParams(standardWidth(),(int)(52*getResources().getDisplayMetrics().density)));
  TextView areaHint=new TextView(this);areaHint.setGravity(Gravity.CENTER);areaHint.setTextColor(Color.LTGRAY);areaHint.setTextSize(14);
  areaHint.setText("ⓘ  "+DirectText.get(this,"calibration_help_hint"));lightsPanel.addView(areaHint,2);
  areas.setDropDownWidth(standardWidth());
  ((LinearLayout.LayoutParams)areas.getLayoutParams()).gravity=Gravity.CENTER_HORIZONTAL;
  areas.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(android.widget.AdapterView<?> parent){clearLights();}
   public void onItemSelected(android.widget.AdapterView<?> parent,android.view.View view,int position,long id){
    if(position>=0&&position<areaIds.size()&&!areaIds.get(position).equals(selectedEditorArea))loadLights();
   }
  });
  lightRows=new MenuLayout(this);lightRows.setOrientation(LinearLayout.VERTICAL);lightsPanel.addView(lightRows);
  gainLabel=new TextView(this);gainLabel.setTextColor(Color.WHITE);gainLabel.setTextSize(17);gainLabel.setGravity(Gravity.CENTER);lightsPanel.addView(gainLabel);
  gain=new SeekBar(this);gain.setMax(150);gain.setKeyProgressIncrement(1);
  gain.setContentDescription(SetupStrings.get(this,"gain"));
  int sliderHeight=Math.round(32*getResources().getDisplayMetrics().density);
  int labelPadding=Math.round(3*getResources().getDisplayMetrics().density);
  gainLabel.setPadding(0,labelPadding,0,0);
  LinearLayout.LayoutParams gainParams=new LinearLayout.LayoutParams(standardWidth(),sliderHeight);gainParams.gravity=Gravity.CENTER_HORIZONTAL;
  lightsPanel.addView(gain,gainParams);
  Button overallPreview=new Button(this);
  overallPreview.setText(DirectText.get(this,"preview_overall"));
  overallPreview.setAllCaps(false);MenuStyle.apply(overallPreview);
  LinearLayout.LayoutParams previewParams=new LinearLayout.LayoutParams(standardWidth(),-2);
  previewParams.gravity=Gravity.CENTER_HORIZONTAL;
  lightsPanel.addView(overallPreview,previewParams);
  HueLightPreview.register(overallPreview);
  InfoBadge.attach(overallPreview,14);
  HueLightPreview.attachHelp(overallPreview,"preview_overall");
  overallPreview.setOnClickListener(v->previewOverall());
  gainSource=DirectSmoothing.source(this);
  gain.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar bar,int value,boolean user){
    gainLabel.setText(SetupStrings.get(RootAreasActivity.this,"gain")+" · "+gainSource+": "+(50+value)+" %");
    if(user)smoothingNotice.setVisibility(android.view.View.VISIBLE);
   }
   public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}
  });
  gain.setProgress(DirectSmoothing.settings(this,gainSource).gain-50);
  gainLabel.setText(SetupStrings.get(this,"gain")+" · "+gainSource+": "+DirectSmoothing.settings(this,gainSource).gain+" %");
  DirectSmoothing.migrate(this);editedProfile=DirectSmoothing.profile(this);
  smoothingValue=new TextView(this);smoothingValue.setTextColor(Color.WHITE);smoothingValue.setTextSize(17);smoothingValue.setGravity(Gravity.CENTER);lightsPanel.addView(smoothingValue);
  smoothingValue.setPadding(0,labelPadding,0,0);
  smoothing=new SeekBar(this);smoothing.setMax(DirectSmoothing.MAX-DirectSmoothing.MIN);smoothing.setKeyProgressIncrement(1);smoothing.setProgress(DirectSmoothing.load(this,editedProfile)-DirectSmoothing.MIN);
  android.view.View.OnKeyListener keepSliderFocus=(v,key,event)->{
   SeekBar bar=(SeekBar)v;
   boolean left=key==android.view.KeyEvent.KEYCODE_DPAD_LEFT;
   if(!left && key!=android.view.KeyEvent.KEYCODE_DPAD_RIGHT)return false;
   boolean decrease=left!=(v.getLayoutDirection()==android.view.View.LAYOUT_DIRECTION_RTL);
   return decrease?bar.getProgress()==0:bar.getProgress()==bar.getMax();
  };
  gain.setOnKeyListener(keepSliderFocus);
  smoothing.setOnKeyListener(keepSliderFocus);
  LinearLayout.LayoutParams smoothingParams=new LinearLayout.LayoutParams(standardWidth(),sliderHeight);smoothingParams.gravity=Gravity.CENTER_HORIZONTAL;lightsPanel.addView(smoothing,smoothingParams);
  smoothing.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int value,boolean user){smoothingValue.setText(smoothTitle()+String.format(getResources().getConfiguration().locale,"%.2f s",(value+DirectSmoothing.MIN)/100.0));
    smoothingNotice.setVisibility(value+DirectSmoothing.MIN!=DirectSmoothing.load(RootAreasActivity.this,editedProfile)||gain.getProgress()+50!=DirectSmoothing.settings(RootAreasActivity.this,gainSource).gain
      ?android.view.View.VISIBLE:android.view.View.INVISIBLE);
   }public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}});
  smoothingValue.setText(smoothTitle()+String.format(getResources().getConfiguration().locale,"%.2f s",DirectSmoothing.load(this,editedProfile)/100.0));
  smoothingScale=new android.view.View(this){
   final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
   @Override protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float density=getResources().getDisplayMetrics().density;float inset=smoothing.getPaddingLeft()+smoothing.getThumbOffset();float left=inset,right=getWidth()-smoothing.getPaddingRight()-smoothing.getThumbOffset();float x=left+(right-left)*(DirectSmoothing.standard(editedProfile)-DirectSmoothing.MIN)/(float)(DirectSmoothing.MAX-DirectSmoothing.MIN);paint.setColor(Color.LTGRAY);paint.setStrokeWidth(2*density);canvas.drawLine(x,0,x,11*density,paint);paint.setTextSize(13*density);paint.setTextAlign(android.graphics.Paint.Align.LEFT);canvas.drawText(DirectText.get(RootAreasActivity.this,"smoothing_fast"),0,30*density,paint);paint.setTextAlign(android.graphics.Paint.Align.CENTER);if(DirectSmoothing.standard(editedProfile)>=50)canvas.drawText(DirectText.get(RootAreasActivity.this,"smoothing_default"),x,30*density,paint);paint.setTextAlign(android.graphics.Paint.Align.RIGHT);canvas.drawText(DirectText.get(RootAreasActivity.this,"smoothing_smooth"),getWidth(),30*density,paint);}
  };
  float density=getResources().getDisplayMetrics().density;
  android.widget.FrameLayout scaleRow=new android.widget.FrameLayout(this);
  LinearLayout.LayoutParams scaleParams=new LinearLayout.LayoutParams(standardWidth(),Math.round(56*density));
  scaleParams.gravity=Gravity.CENTER_HORIZONTAL;
  lightsPanel.addView(scaleRow,scaleParams);
  scaleRow.addView(smoothingScale,new android.widget.FrameLayout.LayoutParams(-1,-1));
  scaleRow.addView(smoothingNotice,new android.widget.FrameLayout.LayoutParams(0,-2));
  scaleRow.addOnLayoutChangeListener((v,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
   int width=right-left;
   if(width==oldRight-oldLeft)return;
   float startInset=smoothing.getPaddingLeft()+smoothing.getThumbOffset();
   float endInset=smoothing.getPaddingRight()+smoothing.getThumbOffset();
   float fraction=(DirectSmoothing.standard(editedProfile)-DirectSmoothing.MIN)/(float)(DirectSmoothing.MAX-DirectSmoothing.MIN);
   float marker=startInset+(width-startInset-endInset)*fraction;
   android.graphics.Paint labelPaint=new android.graphics.Paint();
   labelPaint.setTextSize(13*density);
   int noticeLeft=(int)Math.ceil(Math.max(marker,width*.35f)+labelPaint.measureText(DirectText.get(this,"smoothing_default"))/2+12*density);
   int noticeRight=(int)Math.floor(width-labelPaint.measureText(DirectText.get(this,"smoothing_smooth"))-12*density);
   android.widget.FrameLayout.LayoutParams noticeParams=new android.widget.FrameLayout.LayoutParams(
     Math.max(0,noticeRight-noticeLeft),Math.round(38*density));
   noticeParams.leftMargin=noticeLeft;
   noticeParams.topMargin=Math.round(7*density);
   smoothingNotice.setLayoutParams(noticeParams);
  });
  pairTv=new Button(this);pairTv.setOnClickListener(v->pairTv());
  openLights=new Button(this);openLights.setText(DirectText.get(this,"lights_settings"));
  openLights.setOnClickListener(v->{if(switchingBridge||directBusy()){status.setText(DirectText.get(this,"busy"));return;}lightsEntry=openLights;showLights(true);});
  start=new Button(this);start.setText(DirectText.get(this,"start"));
  Button save=saveLights=new Button(this);save.setEnabled(false);save.setText(DirectText.get(this,"save"));lightsPanel.addView(save);
  Button lightsBack=new Button(this);lightsBack.setText(Strings.get(this,"back"));lightsPanel.addView(lightsBack);lightsBack.setOnClickListener(v->leaveLights());
  stop=new Button(this);stop.setText(DirectText.get(this,"stop"));
  status=new TextView(this);status.setTextColor(Color.WHITE);mainStatusIndex=layout.getChildCount()+1;
  status.setVisibility(android.view.View.GONE);
  mainInfo=new TextView(this);mainInfo.setTextColor(Color.WHITE);mainInfo.setMinLines(1);layout.addView(mainInfo);
  layout.addView(status,new LinearLayout.LayoutParams(-1,-2));
  status.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){updateInfoLine();}
   public void afterTextChanged(android.text.Editable s){}
  });
  Button language=new Button(this);
  String[] languages=languageLabels();
  language.setText(DirectText.get(this,"language")+": "+languages[Math.max(0,languageIndex())]);
  language.setOnClickListener(v->showLanguages());
  advanced=new Button(this);advanced.setText(DirectText.get(this,"advanced_settings"));
  advanced.setOnClickListener(v->showAdvanced(-1));
  speakers=new Button(this);speakers.setText(SpeakerMenu.TITLE);
  speakerMenu=new SpeakerMenu(this,()->AirSetupActivity.isRunning()
      ||airActivation!=null||(acceptAirActivation&&"starting".equals(RootSyncService.state())));
  speakers.setOnClickListener(v->speakerMenu.show());
  for(Button button:new Button[]{load,pairTv,openLights,start,save,stop,language,lightsBack,bridgeSetup,advanced,speakers}){button.setAllCaps(false);button.setFocusableInTouchMode(true);MenuStyle.apply(button);}
  MenuStyle.showDropdown(language);
  airSettings.setAllCaps(false);airSettings.setFocusableInTouchMode(true);
  addActionRow(layout,bridgeSetup,pairTv,airSettings);
  addActionRow(layout,start,stop,openLights);
  Button exit=new Button(this);exit.setText(DirectText.get(this,"exit_app"));exit.setAllCaps(false);
  MenuStyle.apply(exit);exit.setOnClickListener(v->ExitApp.show(this));
  addActionRow(layout,language,advanced,speakers);
  int navGap=Math.round(4*getResources().getDisplayMetrics().density);
  LinearLayout.LayoutParams exitSize=new LinearLayout.LayoutParams(standardWidth()-2*navGap,
      Math.round(52*getResources().getDisplayMetrics().density));
  exitSize.gravity=Gravity.CENTER_HORIZONTAL;
  int exitGap=Math.round(5*getResources().getDisplayMetrics().density);
  exitSize.setMargins(0,exitGap,0,exitGap);
  layout.addView(exit,exitSize);

  actions=new Button[]{airSettings,openLights,start,stop,language,pairTv,bridgeSetup,advanced,exit,speakers};
  for(int i=0;i<actions.length;i++){final int index=i;actions[i].setOnFocusChangeListener((view,focused)->{if(focused)focusedAction=index;});}
  styleActionButtons(lightsPanel,load,save,lightsBack);
  lightsPanel.removeView(load);lightsPanel.removeView(areas);
  LinearLayout areaRow=new MenuLayout(this);
  LinearLayout.LayoutParams areaLayout=new LinearLayout.LayoutParams(standardWidth(),-2);areaLayout.gravity=Gravity.CENTER_HORIZONTAL;
  lightsPanel.addView(areaRow,1,areaLayout);
  int gap=Math.round(4*getResources().getDisplayMetrics().density);
  for(android.view.View control:new android.view.View[]{load,areas}){
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,Math.round(52*getResources().getDisplayMetrics().density),1);
   params.setMargins(gap,gap,gap,gap);areaRow.addView(control,params);
  }
  areas.setDropDownWidth(standardWidth()/2);
  lightMessage=new TextView(this);lightMessage.setTextColor(Color.WHITE);
  lightMessage.setGravity(Gravity.CENTER);lightMessage.setTextSize(15);
  lightsPanel.addView(lightMessage,2,new LinearLayout.LayoutParams(-1,-2));
  lightsPanel.removeView(save);lightsPanel.removeView(lightsBack);
  LinearLayout saveRow=new MenuLayout(this);lightsPanel.addView(saveRow, new LinearLayout.LayoutParams(standardWidth(),-2));
  ((LinearLayout.LayoutParams)saveRow.getLayoutParams()).gravity=Gravity.CENTER_HORIZONTAL;
  for(Button button:new Button[]{save,lightsBack}){
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,Math.round(52*getResources().getDisplayMetrics().density),1);
   params.setMargins(gap,gap,gap,gap);saveRow.addView(button,params);
  }
  MenuStyle.apply(areas);
  screen=new ScrollView(this);screen.setFillViewport(true);screen.setBackgroundColor(Color.rgb(25,38,65));screen.addView(layout);
  LinearLayout page=new MenuLayout(this);
  page.setOrientation(LinearLayout.VERTICAL);page.setBackgroundColor(Color.rgb(25,38,65));
  wizardHeader=SetupWizard.header(this);page.addView(wizardHeader,new LinearLayout.LayoutParams(-1,-2));
  page.addView(screen,new LinearLayout.LayoutParams(-1,0,1));
  footer=new MainMenuFooter(this);page.addView(footer,new LinearLayout.LayoutParams(-1,-2));
  setContentView(page);
  InfoBadge.attach(load,14);
  View.OnLongClickListener areaHelp=v->{
   new android.app.AlertDialog.Builder(this).setTitle(load.getText())
     .setMessage(SetupStrings.get(this,"area_usage_help")+"\n\n"+SetupStrings.get(this,"area_help"))
     .setPositiveButton(Strings.get(this,"back"),null)
     .setOnDismissListener(dialog->v.requestFocus()).show();
   return true;
  };
  load.setOnLongClickListener(areaHelp);
  areas.setOnLongClickListener(areaHelp);
  load.setOnClickListener(v->{if(!loadingAreas)loadAreas(true);});
  start.setOnClickListener(v->startSession());
  save.setOnClickListener(v->{if(saveSelection()){smoothingNotice.setVisibility(android.view.View.INVISIBLE);showLights(false);status.setText(DirectText.get(this,"saved"));}});
  stop.setOnClickListener(v->{if(!RootSyncService.sessionActive()){status.setText(DirectText.get(this,"direct_stopped"));return;}acceptAirActivation=false;startService(new android.content.Intent(this,RootSyncService.class).setAction(RootSyncService.STOP));status.setText(DirectText.get(this,"stopping"));});
  bridgePicker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(android.widget.AdapterView<?> p){}
   public void onItemSelected(android.widget.AdapterView<?> p,android.view.View view,int position,long id){
    if(position>=0&&position<bridgeProfiles.size())selectBridge(bridgeProfiles.get(position));
   }
  });
  refreshProfiles();refreshBridgePicker();loadAreas();restoreMainFocus();
  notificationModule=UpdateChecks.reconcile(this);
  if(state==null)handleLaunch(getIntent());
  else{
   offerPending=state.getBoolean("offer_update");
  }
  wizard=new SetupWizard(this);
  wizard.launch(state);
  if(!wizard.active()&&state!=null&&state.containsKey("advanced_position"))showAdvanced(state.getInt("advanced_position"));
  if(!wizard.active()&&android.os.Build.VERSION.SDK_INT<29&&state==null&&
      checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED&&
      !getSharedPreferences("diagnostics_downloads",0).getBoolean("asked",false)){
   getSharedPreferences("diagnostics_downloads",0).edit().putBoolean("asked",true).apply();
   new android.app.AlertDialog.Builder(this).setMessage(SetupStrings.get(this,"diag_permission"))
       .setNegativeButton(Strings.get(this,"cancel"),null)
       .setPositiveButton(android.R.string.ok,(d,w)->requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},730)).show();
  }

 }
 boolean hasNotificationModule(){return notificationModule;}
 String installedVersion(){return installedVersion;}
 void refreshUpdateHint(){footer.setUpdateHint(UpdateChecks.banner(this));}
 private void handleLaunch(Intent intent){
  launchPending=Intent.ACTION_MAIN.equals(intent.getAction())&&
      (intent.hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)||intent.hasCategory(Intent.CATEGORY_LAUNCHER));
  offerPending=false;
  if(UpdateChecks.OPEN_UPDATE.equals(intent.getAction()))AppUpdates.check(this);
 }
 static final String SHOW_DIRECT="local.tv.hue.SHOW_DIRECT";
 @Override protected void onNewIntent(Intent intent){
  super.onNewIntent(intent);
  if(SHOW_DIRECT.equals(intent.getAction())){
   if(advancedMenu!=null)advancedMenu.dismiss();
   if(wizard!=null)wizard.directRequested();
  }
  setIntent(intent);
  handleLaunch(intent);
 }
 private void updateLaunchNotice(){
  if(!foreground||showingRecovery||isFinishing()||isDestroyed()||!hasWindowFocus()||
      mainPanel.getParent()!=screen)return;
  if(launchPending){
   launchPending=false;
   offerPending=!notificationModule;
   UpdateChecks.onLaunch(this);
  }
  if(offerPending&&!UpdateChecks.waitingForCheck()){
   offerPending=false;
   refreshUpdateHint();
   UpdateChecks.offer(this);
  }
 }
 @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
  super.onRequestPermissionsResult(code,names,results);
  if(code==730)Diagnostics.event("storage","diagnostics.permission","granted="+(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED));
 }
 private String floorLabel(){
  int value=DirectBlackLevel.percent(getSharedPreferences("direct_tuning",0).getInt(DirectBlackLevel.KEY,0));
  return DirectText.get(this,"black_floor")+" · "+value+" %";
 }
 private SeekBar addFloorControl(LinearLayout box,String title,String key,int initial,int max,
     SharedPreferences prefs,android.app.AlertDialog dialog){
  TextView label=new TextView(box.getContext());
  label.setGravity(Gravity.CENTER);label.setTextSize(18);
  box.addView(label,new LinearLayout.LayoutParams(-1,-2));
  SeekBar slider=new SeekBar(box.getContext());
  slider.setMax(max);slider.setKeyProgressIncrement(1);
  slider.setContentDescription(title);slider.setProgress(initial);
  label.setText(title+" · "+initial+" %");
  slider.setOnFocusChangeListener((v,focused)->label.setTextColor(focused?0xffffda55:Color.WHITE));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar bar,int value,boolean user){
    label.setText(title+" · "+value+" %");
    if(user)prefs.edit().putInt(key,value).apply();
   }
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){}
  });
  box.addView(slider,new LinearLayout.LayoutParams(-1,-2));
  slider.setOnKeyListener((v,keyCode,e)->{
   if(keyCode!=android.view.KeyEvent.KEYCODE_DPAD_CENTER&&keyCode!=android.view.KeyEvent.KEYCODE_ENTER)return false;
   if(e.getAction()==android.view.KeyEvent.ACTION_UP&&!e.isCanceled())dialog.dismiss();
   return true;
  });
  return slider;
 }
 private void showBlackFloor(boolean helpOnly){
  String floorTitle=DirectText.get(this,"black_floor"),tintTitle=DirectText.get(this,"floor_tint");
  String tintHelp=DirectText.get(this,"floor_tint_help");
  android.app.AlertDialog.Builder builder=new android.app.AlertDialog.Builder(this)
      .setTitle(floorTitle).setPositiveButton(android.R.string.ok,null);
  if(helpOnly){
   builder.setMessage(DirectText.get(this,"black_floor_help")+"\n\n"+tintTitle+"\n"+tintHelp).show();
   return;
  }
  SharedPreferences prefs=getSharedPreferences("direct_tuning",0);
  LinearLayout box=new LinearLayout(builder.getContext());
  box.setOrientation(LinearLayout.VERTICAL);
  int pad=Math.round(20*getResources().getDisplayMetrics().density);
  box.setPadding(pad,pad/2,pad,0);
  android.app.AlertDialog dialog=builder.setView(box).create();
  int minimum=DirectBlackLevel.percent(prefs.getInt(DirectBlackLevel.KEY,0));
  int tint=MeasuredShadows.tintPercent(prefs.getInt(MeasuredShadows.TINT_KEY,MeasuredShadows.DEFAULT_TINT));
  SeekBar floorBar=addFloorControl(box,floorTitle,DirectBlackLevel.KEY,minimum,DirectBlackLevel.MAX_PERCENT,prefs,dialog);
  TextView hint=new TextView(box.getContext());
  hint.setTextSize(16);hint.setText(DirectText.get(this,"floor_hint"));hint.setPadding(0,0,0,pad);
  box.addView(hint);
  SeekBar tintBar=addFloorControl(box,tintTitle,MeasuredShadows.TINT_KEY,tint,100,prefs,dialog);
  TextView explanation=new TextView(box.getContext());
  explanation.setTextSize(16);explanation.setText(tintHelp);box.addView(explanation);
  // Keep the saved tint when the minimum is temporarily disabled.
  tintBar.setEnabled(minimum>0);
  SharedPreferences.OnSharedPreferenceChangeListener enabled=(store,key)->{
   if(DirectBlackLevel.KEY.equals(key))tintBar.setEnabled(DirectBlackLevel.percent(store.getInt(key,0))>0);
  };
  prefs.registerOnSharedPreferenceChangeListener(enabled);
  dialog.setOnDismissListener(d->{
   prefs.unregisterOnSharedPreferenceChangeListener(enabled);
   if(advancedOptions!=null)advancedOptions.notifyDataSetChanged();
  });
  dialog.show();floorBar.requestFocus();
 }
 private void showAdvanced(int restoreItem){
  if(advancedMenu!=null||isFinishing()||isDestroyed())return;
  String[] labels={DirectText.get(this,"native_mode"),SetupStrings.get(this,"native_wizard"),
      AppUpdates.label(this,"check"),SetupStrings.get(this,"backup_menu"),FeatureStrings.get(this,"identity_title"),
      DirectText.get(this,"source_options"),DirectText.get(this,"calibration_direct_menu"),rootFeatures.title().toString()};
  boolean legacy=JointSpace.privateOnly(this);
  boolean preview=false;
  try{preview=UpdateVersion.preview(getPackageManager().getPackageInfo(getPackageName(),0).versionName);}
  catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
  final boolean hideWizard=legacy||!preview;
  if(hideWizard)labels=new String[]{legacy?SetupStrings.get(this,"legacy_native"):labels[0],labels[2],labels[3],labels[4],labels[5],labels[6],labels[7]};
  final boolean showRoot=rootFeatures.hasSu();
  if(!showRoot)labels=java.util.Arrays.copyOf(labels,labels.length-1);
  final int rootIndex=labels.length-1;
  final int setupIndex=labels.length;
  labels=java.util.Arrays.copyOf(labels,labels.length+5);
  labels[setupIndex]=SetupWizard.text(this,"name");
  labels[setupIndex+1]=DirectText.get(this,"rgb_menu");
  final int count=labels.length;
  labels[count-3]=floorLabel();
  labels[count-2]=SetupStrings.get(this,"skip_offline");
  labels[count-1]=SetupStrings.get(this,"export_zip");
  nativeOptionBlocked=directBusy();
  advancedOptions=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,labels){
   @Override public boolean areAllItemsEnabled(){return false;}
   @Override public boolean isEnabled(int position){int item=hideWizard&&position>0?position+1:position;return ((item>1&&item!=3&&item!=5)||!nativeOptionBlocked)&&!(item==5&&probing);}
   @Override public android.view.View getView(int position,android.view.View item,android.view.ViewGroup parent){
    android.view.View row=super.getView(position,item,parent);
    if(showRoot&&position==rootIndex){
     ((TextView)row).setText(rootFeatures.title());
     InfoBadge.attach(row,14);
    }else if(position==count-3){
     ((TextView)row).setText(floorLabel());InfoBadge.attach(row,14);
    }else if(position==count-2)InfoBadge.attach(row,14);
    else row.setForeground(null);
    row.setEnabled(isEnabled(position));
    row.setAlpha(isEnabled(position)?1f:.45f);
    return row;
   }
  };
  // A Builder item callback dismisses the dialog. Let the ListView handle
  // clicks so the parent and its current selection survive child screens.
  android.app.AlertDialog menu=new android.app.AlertDialog.Builder(this)
      .setTitle(DirectText.get(this,"advanced_settings")).setAdapter(advancedOptions,null)
      .setNegativeButton(Strings.get(this,"back"),null).create();
  advancedMenu=menu;
  android.widget.ListView options=menu.getListView();
  options.setOnItemClickListener((parent,row,position,id)->{
   if(advancedMenu!=menu||!advancedOptions.isEnabled(position))return;
   int item=hideWizard&&position>0?position+1:position;
   if(position==setupIndex+1){options.setSelection(position);RgbSettings.show(this,airAvailable);return;}
   if(position==setupIndex){menu.dismiss();wizard.open();return;}
   if(position==count-1){DiagnosticsZip.export(this);return;}
   if(position==count-3){options.setSelection(position);showBlackFloor(false);return;}
   if(position==count-2){
    SharedPreferences tuning=getSharedPreferences("direct_tuning",0);
    android.app.AlertDialog.Builder builder=new android.app.AlertDialog.Builder(this);
    CheckBox auto=new CheckBox(builder.getContext());
    auto.setText(SetupStrings.get(this,"skip_help"));
    auto.setChecked(tuning.getBoolean("skip_unreachable",false));
    auto.setOnCheckedChangeListener((button,on)->tuning.edit().putBoolean("skip_unreachable",on).apply());
    LinearLayout box=new LinearLayout(builder.getContext());
    int pad=Math.round(20*getResources().getDisplayMetrics().density);
    box.setPadding(pad,pad/2,pad,0);box.addView(auto,new LinearLayout.LayoutParams(-1,-2));
    builder.setTitle(SetupStrings.get(this,"skip_offline"))
        .setMessage(SetupStrings.get(this,"skip_explain")).setView(box)
        .setPositiveButton(android.R.string.ok,null).show();
    auto.requestFocus();
    return;
   }
   if(item<=1&&directBusy())return;
   options.setSelection(position);
   switch(item){
    case 0:openNative(false);break;
    case 1:openNative(true);break;
    case 2:offerPending=false;AppUpdates.showOptions(this,false);break;
    case 3:if(!directBusy())startActivityForResult(new Intent(this,BackupActivity.class),411);break;
    case 4:new android.app.AlertDialog.Builder(this).setMessage(FeatureStrings.get(this,"identity")).setPositiveButton(android.R.string.ok,null).show();break;
    case 5:showSourceOptions();break;
    case 7:rootFeatures.show();break;
    case 6:
     RootSyncService.SessionInfo session=RootSyncService.calibrationSession();
     Diagnostics.event("calibration","calibration.menu.requested","state="+RootSyncService.state()+" has_session="+(session!=null));
     if(session!=null)startActivity(new Intent(this,ColorCalibrationActivity.class));
     else{
      status.setText("");
      new android.app.AlertDialog.Builder(this).setMessage(DirectText.get(this,"calibration_start"))
          .setPositiveButton(android.R.string.ok,null).show();
     }
     break;
   }
  });
  options.setOnItemLongClickListener((parent,row,position,id)->{
   if(position==count-3){showBlackFloor(true);return true;}
   if(position==count-2){
    new android.app.AlertDialog.Builder(this).setTitle(SetupStrings.get(this,"skip_offline"))
        .setMessage(SetupStrings.get(this,"skip_example")+"\n\n"+SetupStrings.get(this,"skip_explain"))
        .setPositiveButton(Strings.get(this,"back"),null).show();
    return true;
   }
   if(!showRoot||position!=rootIndex)return false;
   rootFeatures.help();return true;
  });
  options.setOnKeyListener((view,key,event)->{
   if(key!=android.view.KeyEvent.KEYCODE_DPAD_UP||event.getAction()!=android.view.KeyEvent.ACTION_DOWN
       ||event.getRepeatCount()!=0||options.getSelectedItemPosition()!=0)return false;
   options.setSelection(count-1);
   return true;
  });
  menu.setOnShowListener(dialog->{
   options.requestFocus();
   int preferred=restoreItem>=0&&restoreItem<count&&advancedOptions.isEnabled(restoreItem)
       ?restoreItem:(nativeOptionBlocked?(hideWizard?1:2):0);
   options.setSelection(preferred);
  });
  menu.setOnDismissListener(dialog->{
   if(advancedMenu!=menu)return;
   advancedMenu=null;
   advancedOptions=null;
   if(!isFinishing()&&!isDestroyed())advanced.requestFocus();
  });
  menu.show();
 }
 private static final String[] LANGUAGE_CODES={"","cs","en","de","fr","es","pl"};
 private int languageIndex(){return java.util.Arrays.asList(LANGUAGE_CODES).indexOf(initialLanguage);}
 private String[] languageLabels(){return new String[]{DirectText.get(this,"system_language"),"Čeština","English","Deutsch","Français","Español","Polski"};}
 private void showLanguages(){
  new android.app.AlertDialog.Builder(this).setTitle(DirectText.get(this,"language")).setSingleChoiceItems(languageLabels(),languageIndex(),(dialog,index)->{
   dialog.dismiss();
   if(!LANGUAGE_CODES[index].equals(initialLanguage)){
    getSharedPreferences("app_language",0).edit().putString("language",LANGUAGE_CODES[index]).apply();
    recreate();
   }
  }).setNegativeButton(Strings.get(this,"back"),null).show();
 }
 private void updateAdvancedOptions(){
  if(advancedOptions==null)return;
  boolean blocked=directBusy();
  if(blocked==nativeOptionBlocked)return;
  nativeOptionBlocked=blocked;
  advancedOptions.notifyDataSetChanged();
 }

 private String pendingUpdateAsset,pendingUpdateTag;
 private static final int UPDATE_PERMISSION=414, MANAGE_INSTALL_PERMISSION=413;
 private void openInstallPermissionSettings(int request){
  startActivityForResult(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
      android.net.Uri.parse("package:"+getPackageName())),request);
 }
 void manageInstallPermission(){
  openInstallPermissionSettings(MANAGE_INSTALL_PERMISSION);
 }
 void requestUpdatePermission(String asset,String tag){
  pendingUpdateAsset=asset;pendingUpdateTag=tag;
  openInstallPermissionSettings(UPDATE_PERMISSION);
 }
 boolean selectedBridgePro(){
  DirectBridgeProfiles.Profile profile=DirectBridgeProfiles.currentProfile(this);
  return profile!=null && UiStatus.pro(UiStatus.bridgeModel(this,profile.mac));
 }
 private void openNative(boolean wizard){
  if(directBusy())return;
  if(JointSpace.privateOnly(this) && !nativeSyncOn && selectedBridgePro()){
   new android.app.AlertDialog.Builder(this).setMessage(SetupStrings.get(this,"pro_direct"))
       .setPositiveButton(android.R.string.ok,null).show();
   return;
  }
  if(!JointSpace.privateOnly(this)){
   startActivity(new Intent(this,MainActivity.class).putExtra(MainActivity.OPEN_WIZARD,wizard));return;
  }
  try{startActivity(new Intent().setClassName("org.droidtv.alhuewizard","org.droidtv.alhuewizard.ALHueWizardActivity"));}
  catch(RuntimeException e){status.setText(Strings.get(this,"wizard_missing"));}
 }
 // This path is only reached by an explicit choice in the Air error dialog.
 // Probe without changing the saved source, the cached topology, or the Hue lights.
 private int measuredTrial;
 private boolean canTryMeasured(SyncIssue issue){
  return foreground&&!isFinishing()&&!isDestroyed()&&mainPanel.getParent()==screen&&advancedMenu==null
      &&!nativeSyncOn&&!switchingBridge&&!directBusy()&&JointSpace.useAir(this)&&UiStatus.paired(this)
      &&RootSyncService.issue()==issue&&"error".equals(RootSyncService.state());
 }
 private void tryMeasured(SyncIssue issue){
  if(probing||!canTryMeasured(issue))return;
  int ticket=++measuredTrial;
  probing=true;
  status.setText(SetupStrings.get(this,"zones_wait"));
  updateDirectStart();refreshIndicators(RootSyncService.state());
  worker.execute(()->{
   int[] valid=null;
   try{
    TvApiClient api=new TvApiClient(this);
    api.limitOperationTime(8000);
    int[] sizes=JointSpace.topology(api.getAmbilightTopology());
    JointSpace.Sample sample=JointSpace.measuredProbe(this,sizes,"measured");
    if(sample.usableForSwitch())valid=sizes;
    Diagnostics.event(issue.operation,"direct.air.measured_probe",sample.toString());
   }catch(Exception e){Diagnostics.error(issue.operation,"direct.air.measured_failed",e);}
   int[] sizes=valid;
   runOnUiThread(()->{
    if(isDestroyed()||isFinishing())return;
    probing=false;
    if(ticket!=measuredTrial||!canTryMeasured(issue)||!hasWindowFocus()){
     status.setText("");updateDirectStart();return;
    }
    if(sizes!=null){
     JointSpace.rememberSides(this,sizes);
     getSharedPreferences("direct_tuning",0).edit().putString("pixels","measured").putBoolean("use_air",false).apply();
     JointSpace.processedBlack=false;
     zoneState="zones_ready";
     refreshPositions();
     status.setText(SetupStrings.get(this,"measured_selected"));
    }else{
     status.setText(SetupStrings.get(this,"measured_kept_air"));
    }
    Diagnostics.event(issue.operation,"direct.air.measured_selected","selected="+(sizes!=null));
    updateDirectStart();refreshIndicators(RootSyncService.state());
    focusDirectStart(issue);
   });
  });
 }
 private void probeZones(){
  if(probing||directBusy())return;
  if(!UiStatus.paired(this)){openPairing();return;}
  probing=true;zoneState="zones_wait";updateDirectStart();refreshIndicators(RootSyncService.state());
  worker.execute(()->{
   boolean success=false;
   try{JointSpace.probe(this);success=true;}
   catch(Exception e){Diagnostics.error("zones","probe.failed",e);}
   boolean ok=success;
   runOnUiThread(()->{
    if(isDestroyed()||isFinishing())return;
    probing=false;refreshPositions();zoneState=ok?"zones_ready":"zones_failed";
    updateDirectStart();refreshIndicators(RootSyncService.state());
    if(advancedOptions!=null)advancedOptions.notifyDataSetChanged();
    if(wizard!=null&&wizard.active()){wizard.probed(ok);return;}
    if(!ok&&(hasWindowFocus()||(advancedMenu!=null&&advancedMenu.getWindow().getDecorView().hasWindowFocus())))new android.app.AlertDialog.Builder(this)
        .setMessage(SetupStrings.get(this,"zones_failed"))
        .setNegativeButton(Strings.get(this,"back"),null)
        .setPositiveButton(DirectText.get(this,"native_mode"),(d,w)->openNative(false)).show();
   });
  });
 }

 private void updateDirectStart(){
  start.setEnabled(DirectBridgeProfiles.currentProfile(this)!=null&&(airAvailable||"zones_ready".equals(zoneState))&&!probing&&!switchingBridge&&!directBusy()&&!nativeSyncOn);
 }

 private void refreshNativeStatus(){
  if(nativeStatusReading||isDestroyed())return;
  nativeStatusReading=true;
  int sample=nativeSample;
  nativeStatusWorker.execute(()->{
   String power="unknown";
   try{
    PhilipsStatus status=PhilipsStatus.read(this,true);
    if(status!=null)power=status.hue?"On":"Off";
    else if(UiStatus.paired(this)){
     TvApiClient api=new TvApiClient(this);
     api.limitOperationTime(2000);
     power=api.getPower();
    }
   }catch(Exception error){
    Diagnostics.event("direct","direct.help.native_state_unavailable",error.getClass().getSimpleName());
   }
   String activityState=UiStatus.nativeActiveValue();
   boolean serviceActive="true".equals(activityState);
   String observedPower=power;
   long elapsed=NativeHandoff.age(UiStatus.nativeMac(this),android.os.SystemClock.elapsedRealtime());
   boolean skipped=getSharedPreferences(NativeWarmStart.STORE,0).contains("skip_boot")
       &&NativeBootNotice.visible(this,observedPower,activityState,UiStatus.nativeMac(this));
   runOnUiThread(()->{
    nativeStatusReading=false;
    if(isDestroyed())return;
    if(sample!=nativeSample){if(foreground)refreshNativeStatus();return;}
    nativeActivity=activityState;
    nativePowerValue=observedPower;
    recentNativeStop=elapsed>=0;
    String detail="switch="+observedPower+" active="+activityState+" recent_stop="+recentNativeStop;
    if(!lastNativeStatus.equals(detail)){
     lastNativeStatus=detail;
     Diagnostics.event("direct","direct.start.gate",detail+" since_stop_ms="+elapsed);
    }
    // Keep a previously observed On state through a transient TV API failure.

    if(serviceActive||"On".equals(observedPower))nativeSyncOn=true;
    else if("Off".equals(observedPower))nativeSyncOn=false;
    String nativePower="On".equals(observedPower)||serviceActive?FeatureStrings.get(this,"state_on"):FeatureStrings.get(this,"unknown");
    nativeSummary=DirectText.get(this,"native_mode")+" · "+FeatureStrings.get(this,"switch")+": "+nativePower;
    if(skipped)nativeSummary+=" · "+SetupStrings.get(this,"native_boot_blocked");
    else if(!JointSpace.privateOnly(this)||!"unknown".equals(activityState))
     nativeSummary+=" · "+UiStatus.nativeActiveLabel(this,activityState);
    refreshIndicators(RootSyncService.state());
    updateDirectStart();
   });
  });
 }

 private void refreshProfiles(){
  bridgeProfiles.clear();
  try{bridgeProfiles.addAll(DirectBridgeProfiles.all(this));}catch(Exception error){Diagnostics.error("direct","direct.profile.load_error",error);}
  ArrayList<String> names=new ArrayList<>();
  for(DirectBridgeProfiles.Profile profile:bridgeProfiles)names.add(profile.label(this));
  bridgePicker.setAdapter(UiColors.bridgePicker(this,names));
  restoreBridgeSelection();
 }
 private void addActionRow(LinearLayout parent,Button... buttons){
  LinearLayout row=new MenuLayout(this);parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
  int gap=Math.round(4*getResources().getDisplayMetrics().density);
  for(Button button:buttons){
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);params.setMargins(gap,gap,gap,gap);row.addView(button,params);
  }
 }
 private CheckBox profileOption(SharedPreferences tuning,String key,boolean defaultValue){
  CheckBox option=new CheckBox(this);
  option.setText(DirectText.get(this,key));option.setTextColor(Color.WHITE);
  option.setChecked(tuning.getBoolean(key,defaultValue));
  MenuStyle.apply(option);
  option.setOnCheckedChangeListener((button,on)->tuning.edit().putBoolean(key,on).apply());
  return option;
 }
 private void showSourceOptions(){
  if(directBusy()){status.setText(DirectText.get(this,"busy"));return;}
  SharedPreferences tuning=getSharedPreferences("direct_tuning",0);
  LinearLayout layout=new MenuLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
  Spinner pixels=new Spinner(this);
  MenuStyle.apply(pixels);
  String[] modes={"auto","measured","processed","air","hybrid"};
  String[] labels={SetupStrings.get(this,"pixels_auto"),"JointSpace / measured","JointSpace / processed","Ambilight Air",HybridMeasured.TITLE};
  pixels.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
      airAvailable?labels:java.util.Arrays.copyOf(labels,3)));
  int savedIndex=java.util.Arrays.asList(modes).indexOf(JointSpace.selected(this));
  pixels.setSelection(JointSpace.useAir(this)?(tuning.getBoolean(HybridMeasured.KEY,false)?4:3):(savedIndex>=0&&savedIndex<3?savedIndex:0));
  layout.addView(pixels);
  TextView sourceHint=new TextView(this);
  sourceHint.setTextColor(Color.LTGRAY);
  layout.addView(sourceHint);
  TextView responseLabel=new TextView(this);
  responseLabel.setText(DirectText.get(this,"hybrid_response"));responseLabel.setTextColor(Color.WHITE);
  layout.addView(responseLabel);
  Spinner responseChoice=new Spinner(this);MenuStyle.apply(responseChoice);
  responseChoice.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,hybridResponses()));
  responseChoice.setSelection(HybridMeasured.mode(tuning));layout.addView(responseChoice);
  TextView hybridTime=new TextView(this);
  hybridTime.setTextColor(Color.WHITE);
  android.widget.SeekBar hybridSlider=new android.widget.SeekBar(this);
  hybridSlider.setMax(DirectSmoothing.MAX);hybridSlider.setKeyProgressIncrement(1);
  hybridSlider.setProgress(DirectSmoothing.load(this,"hybrid"));
  Runnable showTime=()->hybridTime.setText(DirectText.get(this,"smoothing")+" · Hybrid · "+
      String.format(java.util.Locale.getDefault(),"%.2f s",hybridSlider.getProgress()/100.0));
  showTime.run();
  hybridSlider.setContentDescription(DirectText.get(this,"smoothing")+" · Hybrid");
  hybridSlider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar bar){}
   public void onStopTrackingTouch(android.widget.SeekBar bar){}
   public void onProgressChanged(android.widget.SeekBar bar,int value,boolean user){
    showTime.run();
    if(user)tuning.edit().putInt(DirectSmoothing.key("hybrid"),value).apply();
   }
  });
  layout.addView(hybridTime);layout.addView(hybridSlider);
  CheckBox highlights=new CheckBox(this);
  highlights.setText(DirectText.get(this,"hybrid_lights")+" · Hybrid");
  highlights.setTextColor(Color.WHITE);MenuStyle.apply(highlights);
  highlights.setChecked(tuning.getBoolean(HybridMeasured.LIGHTS,true));
  highlights.setOnCheckedChangeListener((b,on)->tuning.edit().putBoolean(HybridMeasured.LIGHTS,on).apply());
  layout.addView(highlights);
  responseChoice.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(android.widget.AdapterView<?> a){}
   public void onItemSelected(android.widget.AdapterView<?> a,View child,int index,long id){
    if(index!=responseChoice.getSelectedItemPosition()||index<0||index>=HybridMeasured.LABELS.length)return;
    if(index!=HybridMeasured.mode(tuning)){
     tuning.edit().putInt(HybridMeasured.RESPONSE,index).apply();
     updateDirectStart();
    }
   }
  });
  CheckBox sleep=profileOption(tuning,AirProfiles.SLEEP,AirProfiles.DEFAULT_SLEEP);
  CheckBox lounge=profileOption(tuning,AirProfiles.LOUNGE,AirProfiles.DEFAULT_LOUNGE);
  TextView info=new TextView(this);info.setTextColor(Color.LTGRAY);
  info.setText(SetupStrings.get(this,"air_help")+"\n"+DirectText.get(this,"air_profiles_help"));
  layout.addView(sleep);layout.addView(lounge);layout.addView(info);
  CheckBox music=new CheckBox(this);
  music.setText(DirectText.get(this,"music_profile"));
  music.setTextColor(Color.WHITE);
  music.setChecked(tuning.getBoolean("music_profile",false));
  MenuStyle.apply(music);
  music.setOnCheckedChangeListener((b,on)->tuning.edit().putBoolean("music_profile",on).apply());
  layout.addView(music);
  InfoBadge.attach(music,14);
  HueLightPreview.attachHelp(music,"music_profile");
  TextView musicHint=new TextView(this);
  musicHint.setTextColor(Color.LTGRAY);
  musicHint.setText(DirectText.get(this,"calibration_help_hint"));
  layout.addView(musicHint);
  CheckBox detect=new CheckBox(this);
  if(PhilipsStatus.enabled(this)){
   detect.setText(DirectText.get(this,"music_auto"));
   detect.setChecked(DirectSmoothing.auto(this));
   detect.setEnabled(!music.isChecked());
   MenuStyle.apply(detect);layout.addView(detect);
   music.setOnCheckedChangeListener((b,on)->{
    tuning.edit().putBoolean("music_profile",on).apply();detect.setEnabled(!on);
   });
   detect.setOnCheckedChangeListener((b,on)->tuning.edit().putBoolean("music_auto",on).apply());
  }
  CheckBox blendZones=new CheckBox(this);blendZones.setText(DirectText.get(this,"blend_zones"));blendZones.setTextColor(Color.WHITE);blendZones.setChecked(tuning.getBoolean("blend_zones",true));MenuStyle.apply(blendZones);layout.addView(blendZones);
  CheckBox compensateBorders=new CheckBox(this);compensateBorders.setText(DirectText.get(this,"compensate_borders"));compensateBorders.setTextColor(Color.WHITE);compensateBorders.setChecked(tuning.getBoolean("compensate_borders",true));MenuStyle.apply(compensateBorders);layout.addView(compensateBorders);
  TextView borderHint=new TextView(this);borderHint.setText(DirectText.get(this,"border_hint"));borderHint.setTextColor(Color.LTGRAY);layout.addView(borderHint);
  TextView colorLabel=new TextView(this);colorLabel.setText(DirectText.get(this,"color_correction"));colorLabel.setTextColor(Color.WHITE);layout.addView(colorLabel);
  Spinner colorMode=new Spinner(this);MenuStyle.apply(colorMode);colorMode.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{DirectText.get(this,"color_off"),DirectText.get(this,"color_normal"),DirectText.get(this,"color_strong")}));int initialColorMode=tuning.getInt("color_mode",tuning.getBoolean("color_correction",true)?1:0);colorMode.setSelection(initialColorMode>=0&&initialColorMode<=2?initialColorMode:1);layout.addView(colorMode);
  TextView tuningHint=new TextView(this);tuningHint.setText(DirectText.get(this,"tuning_hint"));tuningHint.setTextColor(Color.LTGRAY);layout.addView(tuningHint);
  Button measured=new Button(this);MenuStyle.apply(measured);
  measured.setText(SetupStrings.get(this,"try_measured"));
  measured.setOnClickListener(v->pixels.setSelection(1));
  layout.addView(measured,2);
  Runnable showSourceOptions=()->{
   boolean useAir=pixels.getSelectedItemPosition()>=3;
   boolean hybrid=pixels.getSelectedItemPosition()==4;
   sourceHint.setVisibility(useAir&&!hybrid?View.GONE:View.VISIBLE);
   responseLabel.setVisibility(hybrid?View.VISIBLE:View.GONE);
   highlights.setVisibility(hybrid?View.VISIBLE:View.GONE);
   responseChoice.setVisibility(hybrid?View.VISIBLE:View.GONE);
   int hv=hybrid?View.VISIBLE:View.GONE;
   hybridTime.setVisibility(hv);hybridSlider.setVisibility(hv);
   music.setEnabled(!hybrid);
   detect.setEnabled(!hybrid&&!music.isChecked());
   if(hybrid)sourceHint.setText(DirectText.get(this,"hybrid_help"));
   measured.setVisibility(!useAir&&pixels.getSelectedItemPosition()!=1?View.VISIBLE:View.GONE);
   if(!useAir){
    int index=pixels.getSelectedItemPosition();
    sourceHint.setText(DirectText.get(this,index==2?"source_processed_hint":
        index==1?"source_measured_hint":"source_auto_hint")+"\n"+
        (index==2&&(JointSpace.knownBlack()||JointSpace.processedBlack)?DirectText.get(this,JointSpace.knownBlack()?"processed_unsupported":"processed_black")+"\n":"")+
        SetupStrings.colourHelp(this,airAvailable));
   }
   int airVisibility=useAir?android.view.View.VISIBLE:android.view.View.GONE;
   sleep.setVisibility(airVisibility);lounge.setVisibility(airVisibility);info.setVisibility(airVisibility);
   for(android.view.View view:new android.view.View[]{blendZones,compensateBorders,borderHint,colorLabel,colorMode,tuningHint})
    view.setVisibility(useAir&&!hybrid?android.view.View.GONE:android.view.View.VISIBLE);
  };
  showSourceOptions.run();
  pixels.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(android.widget.AdapterView<?> parent){}
   public void onItemSelected(android.widget.AdapterView<?> parent,android.view.View v,int index,long id){
    if(index!=pixels.getSelectedItemPosition()||index<0||index>=modes.length)return;
    boolean useAir=index>=3;
    if((index==4)!=tuning.getBoolean(HybridMeasured.KEY,false)||useAir!=JointSpace.useAir(RootAreasActivity.this)
        ||(!useAir&&!modes[index].equals(JointSpace.selected(RootAreasActivity.this)))){
     SharedPreferences.Editor change=tuning.edit().putBoolean("use_air",useAir).putBoolean(HybridMeasured.KEY,index==4);
     if(!useAir)change.putString("pixels",modes[index]);
     change.apply();
     JointSpace.processedBlack=false;
     if(!useAir)zoneState="zones_pending";
     updateDirectStart();
    }
    showSourceOptions.run();
   }
  });
  blendZones.setOnCheckedChangeListener((button,checked)->tuning.edit().putBoolean("blend_zones",checked).apply());
  compensateBorders.setOnCheckedChangeListener((button,checked)->tuning.edit().putBoolean("compensate_borders",checked).apply());
  colorMode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int position,long id){tuning.edit().putInt("color_mode",position).apply();}});

  ScrollView scroll=new ScrollView(this);scroll.addView(layout);
  new android.app.AlertDialog.Builder(this).setTitle(DirectText.get(this,"source_options")).setView(scroll)
      .setPositiveButton(android.R.string.ok,null)
      .setOnDismissListener(d->{if(!JointSpace.useAir(this)&&UiStatus.paired(this)&&!isFinishing()&&!isDestroyed())probeZones();}).show();
 }
 private void styleActionButtons(LinearLayout parent,Button... buttons){
  int width=standardWidth();
  int height=(int)(52*getResources().getDisplayMetrics().density);
  int gap=(int)(5*getResources().getDisplayMetrics().density);
  for(Button button:buttons){LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(width,height);params.gravity=android.view.Gravity.CENTER_HORIZONTAL;params.setMargins(0,gap,0,gap);button.setLayoutParams(params);}
 }
 private int standardWidth(){return (int)(getResources().getDisplayMetrics().widthPixels*.65f);}
 private void syncFocus(){
  if(actions==null)return;
  boolean lost=false;
  for(Button b:actions){
   if(b.hasFocus()&&!b.isEnabled())lost=true;
   if(b.isFocusable()!=b.isEnabled()){b.setFocusable(b.isEnabled());b.setFocusableInTouchMode(b.isEnabled());}
  }
  if(bridgePicker!=null&&bridgePicker.isFocusable()!=bridgePicker.isEnabled())bridgePicker.setFocusable(bridgePicker.isEnabled());
  if(mainPanel.getParent()==screen&&hasWindowFocus()&&(lost||getCurrentFocus()==null||!getCurrentFocus().isEnabled()))restoreMainFocus();
 }
 private void restoreMainFocus(){
  if(mainPanel.getParent()!=screen||actions==null)return;
  mainPanel.post(()->{
   if(mainPanel.getParent()!=screen||isDestroyed())return;
   if(advancedMenu!=null){advanced.requestFocus();return;}
   // Preserve the remote's focus even when no Hue Bridge has been configured.
   if(focusedAction>=0&&focusedAction<actions.length&&actions[focusedAction]==speakers&&speakers.requestFocus())return;
   if(DirectBridgeProfiles.currentProfile(this)==null&&bridgeSetup.isEnabled()&&bridgeSetup.requestFocus())return;
   if(focusedAction>=0&&focusedAction<actions.length&&actions[focusedAction].isEnabled()&&actions[focusedAction].requestFocus())return;
   if(stop.isEnabled()&&stop.requestFocus())return;
   if(start.isEnabled()&&start.requestFocus())return;
   for(Button b:actions)if(b.isEnabled()&&b.requestFocus())break;
  });
 }
 private void refreshIndicators(String state){
  String mac=DirectBridgeProfiles.current(this).getString("mac","");
  // A fresh installation can receive Air from an already configured TV.
  // This indicator never authorizes a session or changes the TV's configuration.
  boolean configured=getSharedPreferences("air_setup_state",0).getBoolean("configured",false)
      ||PhilipsStatus.ready(this)||RootSyncService.airEnabledInferred();
  boolean bridgePaired=DirectBridgeProfiles.currentProfile(this)!=null;
  boolean lights=false;
  try{lights=!mac.isEmpty()&&!new RootSyncPreferences(this,mac).loadConfiguration().isEmpty();}catch(Exception ignored){}
  boolean running="running".equals(state);
  boolean paired=UiStatus.paired(this);
  pairTv.setText(!paired&&PhilipsStatus.ready(this)?SetupStrings.get(this,"root_optional_pair"):
      UiColors.marks((paired?"✓ ":"✕ ")+SetupStrings.get(this,"tv_qr_pair")));
  pairTv.setEnabled(!RootSyncService.sessionActive());
  boolean airChosen=JointSpace.useAir(this);
  boolean detected=!configured&&AirSetupActivity.receiverDetected();
  String airButton=detected?"✓ "+SetupStrings.get(this,"air_detected"):(configured?"✓ ":"")+DirectText.get(this,"air_setup");
  updateSourceHelp(airAvailable&&!airChosen);
  airSettings.setText(UiColors.marks(airChosen?airButton:SetupStrings.get(this,"air_unused")));
  openLights.setEnabled(bridgePaired&&!switchingBridge&&!directBusy());
  openLights.setText(UiColors.marks((lights?"✓ ":"✕ ")+DirectText.get(this,"lights_settings")));
  start.setText(UiColors.marks((running?"✓ ":"")+DirectText.get(this,"start")));
  airSettings.setEnabled(airAvailable&&!probing&&!directBusy());
  bridgeSetup.setEnabled(!directBusy());
  bridgeSetup.setText(UiColors.marks((bridgePaired?"✓ ":"✕ ")+DirectText.get(this,"bridge_manage")));
  boolean useAir=JointSpace.useAir(this);
  if(!airAvailable){
   airSettings.setText(UiColors.marks(("zones_ready".equals(zoneState)?"✓ ":"✕ ")+SetupStrings.get(this,"zones_test")));
   airSettings.setEnabled(!probing&&!directBusy());
   pairTv.setEnabled(!probing&&!directBusy());
  }
  String sourceLabel;
  if(useAir){
   sourceLabel=getSharedPreferences("direct_tuning",0).getBoolean(HybridMeasured.KEY,false)?HybridMeasured.TITLE+" · "+hybridResponses()[HybridMeasured.mode(getSharedPreferences("direct_tuning",0))]:DirectText.get(this,"air_source");
   String error="error".equals(state)?RootSyncService.failureKey():"";
   if("air_bursts".equals(error)||"air_intermittent".equals(error)||"air_unavailable".equals(error))
    sourceLabel+=" · "+DirectText.get(this,error).split("\n")[0];
   else if(!configured&&!running&&!"starting".equals(state))
    sourceLabel+=" · "+SetupStrings.get(this,detected?"air_detected_hint":"air_required");
   if(RootSyncService.airEnabledInferred())sourceLabel+=" · ✓ "+DirectText.get(this,"air_receiving");
   else if(running||"starting".equals(state))sourceLabel+=" · "+DirectText.get(this,"air_awaiting_stream");
  }else{
   sourceLabel=airAvailable||"zones_ready".equals(zoneState)?"JointSpace / "+JointSpace.resolved(this):"JointSpace";
   if((JointSpace.knownBlack()||(running||"zones_ready".equals(zoneState))&&JointSpace.processedBlack)
       &&"processed".equals(JointSpace.resolved(this)))
    sourceLabel+=" · "+DirectText.get(this,JointSpace.knownBlack()?"processed_unsupported":"processed_black");
   if(!airAvailable)sourceLabel+=" · "+SetupStrings.get(this,zoneState);
  }
  String syncLabel=running?"✓ "+DirectText.get(this,"direct_running"):
      "waiting".equals(state)?DirectText.get(this,"resume_waiting"):
      "starting".equals(state)?DirectText.get(this,"starting"):"✕ "+DirectText.get(this,"direct_stopped");
  String summary=nativeSyncOn?nativeSummary:sourceLabel+"\n"+DirectText.get(this,"direct_status")+": "+syncLabel;
  String areaName=RootSyncService.activeAreaName();
  if(!nativeSyncOn&&running&&!areaName.isEmpty())summary+="\n"+String.format(DirectText.get(this,"active_area_summary"),areaName);
  if(footer!=null)refreshUpdateHint();
  updateLaunchNotice();
  setupStatus.setText(UiColors.marks(summary));
  if(mainPanel.getParent()==screen){
   if(!bridgePaired&&status.getText().length()==0)status.setText(DirectText.get(this,"bridge_manage"));
   if(bridgePaired&&DirectText.get(this,"bridge_manage").contentEquals(status.getText()))status.setText("");
   updateInfoLine();
  }
 }
 private void updateSourceHelp(boolean show){
  if(sourceHelpVisible==show)return;
  sourceHelpVisible=show;
  if(!show){
   airSettings.setForeground(null);
   airSettings.setOnLongClickListener(null);
   airSettings.setLongClickable(false);
   return;
  }
  InfoBadge.attach(airSettings,14);
  airSettings.setOnLongClickListener(v->{
   String path=DirectText.get(this,"advanced_settings")+" → "+DirectText.get(this,"source_options");
   new android.app.AlertDialog.Builder(this).setTitle(DirectText.get(this,"source_options"))
     .setMessage(SetupStrings.get(this,"air_unused_help")+"\n\n"+path)
     .setPositiveButton(Strings.get(this,"back"),null)
     .setOnDismissListener(dialog->v.requestFocus()).show();
   return true;
  });
 }
 private void updateInfoLine(){
  String retry=RootSyncService.retryLabel(this);
  CharSequence message=retry.isEmpty()?status.getText():retry;
  if(message.length()==0&&sourceHelpVisible&&airSettings.isEnabled()){
   mainInfo.setText("ⓘ  "+DirectText.get(this,"calibration_help_hint"));
   return;
  }
  mainInfo.setText(message.length()==0?"":DirectText.get(this,"info_prefix")+": "+message);
 }
 private String smoothTitle(){
  String profile="music".equals(editedProfile)?DirectText.get(this,"music_short"):
    "air".equals(editedProfile)?"Air":"hybrid".equals(editedProfile)?"Hybrid":editedProfile;
  return DirectText.get(this,"smoothing")+" · "+profile+": ";
 }
 private TextView gainLabel;
 private String gainSource;
 private void showLights(boolean show){
  stopUsageRefresh();
  footer.setVisibility(show?android.view.View.GONE:android.view.View.VISIBLE);
  if(show){
   status.setText("");refreshPositions();
   gainSource=DirectSmoothing.source(this);
   editedProfile=DirectSmoothing.profile(this);
   smoothingScale.invalidate();
   smoothingValue.setText(smoothTitle()+String.format(getResources().getConfiguration().locale,"%.2f s",DirectSmoothing.load(this,editedProfile)/100.0));
   gain.setProgress(DirectSmoothing.settings(this,gainSource).gain-50);
   gainLabel.setText(SetupStrings.get(this,"gain")+" · "+gainSource+": "+(gain.getProgress()+50)+" %");
   smoothing.setProgress(DirectSmoothing.load(this,editedProfile)-DirectSmoothing.MIN);
   initialArea=loadedLightArea;
   initialLights=lightState();
   stateHandler.post(pollUsage);
   mainPanel.removeView(status);status.setVisibility(android.view.View.VISIBLE);lightsPanel.addView(status);screen.removeAllViews();screen.addView(lightsPanel);lightsPanel.post(()->{if(load!=null)load.requestFocus();});}
  else {smoothingNotice.setVisibility(android.view.View.INVISIBLE);lightsPanel.removeView(status);status.setVisibility(android.view.View.GONE);mainPanel.addView(status,mainStatusIndex);screen.removeView(lightsPanel);
   if(wizard!=null&&wizard.active()){wizard.lightsClosed(wizardSaved);wizardSaved=false;return;}
   screen.addView(mainPanel);Button target=lightsEntry;mainPanel.post(()->{if(target!=null)target.requestFocus();else restoreMainFocus();});}
 }
 private String lightState(){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<lightIds.size();i++)b.append(lightIds.get(i)).append('/').append(lightChoices.get(i).isChecked()).append('/').append(positions.get(i)).append('/').append(brightness.get(i).getSelectedItemPosition()).append(';');
  return b.toString();
 }
 private void discardLights(){
  gain.setProgress(DirectSmoothing.settings(this,gainSource).gain-50);
  smoothing.setProgress(DirectSmoothing.load(this,editedProfile)-DirectSmoothing.MIN);
  showLights(false);loadAreas();
 }
 private void leaveLights(){
  if(initialLights.equals(lightState())&&initialArea.equals(loadedLightArea)&&gain.getProgress()+50==DirectSmoothing.settings(this,gainSource).gain
      &&smoothing.getProgress()+DirectSmoothing.MIN==DirectSmoothing.load(this,editedProfile)){showLights(false);return;}
  new android.app.AlertDialog.Builder(this).setMessage(SetupStrings.get(this,"dirty"))
   .setPositiveButton(DirectText.get(this,"save"),(d,w)->{if(saveSelection())showLights(false);})
   .setNegativeButton(SetupStrings.get(this,"discard"),(d,w)->discardLights())
   .setNeutralButton(Strings.get(this,"back"),null).show();
 }
 @Override public void onBackPressed(){acceptAirActivation=false;if(lightsPanel.getParent()==screen)leaveLights();else if(wizard.active())wizard.back();else ExitApp.show(this);}
 private boolean directBusy(){return RootSyncService.sessionActive()||RootSessionGate.busy()||RootRecovery.pending(this);}
 private void refreshBridgePicker(){bridgePicker.setEnabled(!switchingBridge&&!directBusy());}
 private void restoreBridgeSelection(){
  String mac=DirectBridgeProfiles.current(this).getString("mac","");
  for(int i=0;i<bridgeProfiles.size();i++)if(bridgeProfiles.get(i).mac.equals(mac)){bridgePicker.setSelection(i);return;}
 }
 private void selectBridge(DirectBridgeProfiles.Profile target){
  if(target.mac.equals(DirectBridgeProfiles.current(this).getString("mac","")))return;
  if(switchingBridge||directBusy()){restoreBridgeSelection();status.setText(DirectText.get(this,"busy"));return;}
  switchingBridge=true;bridgePicker.setEnabled(false);start.setEnabled(false);load.setEnabled(false);
  status.setText(DirectText.get(this,"bridge_checking"));
  worker.execute(()->{
   Exception problem=null;
   try{
    DirectProfileGuard.select(this::directBusy,()->{
     HueEntertainmentApi api=new HueEntertainmentApi(this,target.host,target.token);
     api.verifyBridge(target.mac);api.legacyLights();api.areas();
    },()->DirectBridgeProfiles.save(this,target));
   }catch(Exception e){problem=e;Diagnostics.error("direct_profile","direct_profile.select.failed",e);}
   final Exception result=problem;
   runOnUiThread(()->{
    if(isDestroyed())return;switchingBridge=false;refreshBridgePicker();load.setEnabled(true);
    if(result!=null){restoreBridgeSelection();status.setText(DirectText.get(this,"bridge_failed"));return;}
    areaIds.clear();areas.setAdapter(null);clearLights();
    status.setText(DirectText.get(this,"bridge_selected"));loadAreas();
   });
  });
 }
 @Override protected void onResume(){super.onResume();
  if(speakerMenu!=null)speakerMenu.resume();
  if(!initialLanguage.equals(getSharedPreferences("app_language",0).getString("language",""))){recreate();return;}
  rootFeatures.resume();
  footer.refreshDeviceDetails();
  boolean resumingUpdate=UpdateSync.onOpen(this,installedPackage);
  airAvailable=AirCapability.available(this);
  Diagnostics.event("air","air.capability","available="+airAvailable);
  if(!wizard.active()&&!resumingUpdate&&!airAvailable){
   if(!UiStatus.paired(this))zoneState="zones_pending";
   else if(!directBusy()&&!"zones_ready".equals(zoneState))probeZones();
   else if(RootSyncService.sessionActive())zoneState="zones_ready";
  }
  if(!resumingUpdate&&RootRecovery.pending(this)&&!RootSyncService.sessionActive()&&!RootSessionGate.busy()&&!showingRecovery){
   showingRecovery=true;startActivity(new Intent(this,RootRecoveryActivity.class));return;
  }
  showingRecovery=false;
  foreground=true;
  if(lightsPanel.getParent()==screen)stateHandler.post(pollUsage);
  if(!directBusy()&&bridgePicker!=null){String mac=DirectBridgeProfiles.current(this).getString("mac","");boolean changed=bridgeProfiles.isEmpty()||!bridgeProfiles.get(0).mac.equals(mac)||!bridgeProfiles.get(0).host.equals(DirectBridgeProfiles.current(this).getString("host",""));refreshProfiles();if(changed)loadAreas();}stateHandler.removeCallbacks(stateRefresh);stateHandler.post(stateRefresh);stateHandler.removeCallbacks(nativeStatusRefresh);stateHandler.post(nativeStatusRefresh);restoreMainFocus();}
 @Override public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);
  if(focused&&airActivation!=null)airActivation.onWindowFocus();
  if(focused)updateLaunchNotice();
 }
 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  wizard.save(state);
  state.putBoolean("offer_update",offerPending);
  state.putInt("focused_action",focusedAction);
  if(advancedMenu!=null&&advancedMenu.isShowing())
   state.putInt("advanced_position",Math.max(0,advancedMenu.getListView().getSelectedItemPosition()));
  state.putString("update_asset",pendingUpdateAsset);
  state.putString("update_tag",pendingUpdateTag);
 }
 @Override protected void onPause(){
  foreground=false;measuredTrial++;
  stopUsageRefresh();
  if(airActivation!=null)airActivation.onPause();
  else acceptAirActivation=false;
  stateHandler.removeCallbacks(stateRefresh);
  stateHandler.removeCallbacks(nativeStatusRefresh);
  super.onPause();
 }
 private void clearLights(){
  lightRequest++;loadedLightArea="";
  if(saveLights!=null)saveLights.setEnabled(false);
  if(lightMessage!=null)lightMessage.setText("");
  lightRows.removeAllViews();positionButtons.clear();lightChoices.clear();positions.clear();brightness.clear();lightIds.clear();
 }
 private String[] brightnessLabels(){String l=getResources().getConfiguration().locale.getLanguage();String dark="cs".equals(l)?"tmavé":"de".equals(l)?"dunkel":"fr".equals(l)?"sombre":"es".equals(l)?"oscuro":"pl".equals(l)?"ciemno":"dark";String bright="cs".equals(l)?"jasné":"de".equals(l)?"hell":"fr".equals(l)?"lumineux":"es".equals(l)?"brillante":"pl".equals(l)?"jasno":"bright";return new String[]{"1 – "+dark,"2","3","4","5","6","7","8","9","10 – "+bright};}
 private void loadLights(){
  if(switchingBridge)return;
  clearLights();
  int index=areas.getSelectedItemPosition();
  if(index<0||index>=areaIds.size())return;
  String area=areaIds.get(index);
  selectedEditorArea=area;
  int request=lightRequest;
  String operation=Diagnostics.id();
  lightMessage.setText(SetupStrings.get(this,"reading_lights"));
  SharedPreferences prefs=DirectBridgeProfiles.current(this);
  String host=prefs.getString("host",""),key=prefs.getString("token",""),previewBridge=prefs.getString("mac","");
  worker.execute(()->{
   try{
    if(UiStatus.paired(this))JointSpace.refreshSides(this);
    HueEntertainmentApi api=new HueEntertainmentApi(this,host,key);
    java.util.Set<Integer> members=api.areaLightIds(area);
    JSONObject lamps=api.legacyLights();
    for(int id:members)if(lamps.optJSONObject(Integer.toString(id))==null)
     throw new java.io.IOException("Entertainment light details unavailable");
    RootSyncPreferences store=new RootSyncPreferences(this,prefs.getString("mac",""));
    List<RootSyncCore.Lamp> saved=store.loadConfiguration(area);
    JSONObject editor=store.editorSettings(area);
    boolean hasSaved=!saved.isEmpty();
    // Native settings are optional defaults. A missing provider on an
    // older TV must not hide a valid Direct Sync area.
    if(saved.isEmpty()&&!JointSpace.privateOnly(this)&&nativeBridgeMatches(prefs.getString("mac",""))){
     try(android.database.Cursor cursor=getContentResolver().query(android.net.Uri.parse("content://org.droidtv.ambihue.provider/HueLampsInfo"),null,null,null,null)){
      if(cursor!=null)while(cursor.moveToNext()){
       int selected=cursor.getInt(cursor.getColumnIndexOrThrow("ConfigureStatus"));
       int id=cursor.getInt(cursor.getColumnIndexOrThrow("LampID"));
       int angle=cursor.getInt(cursor.getColumnIndexOrThrow("Angle"));
       int level=cursor.getInt(cursor.getColumnIndexOrThrow("Brightness"));
       if(selected==1&&angle>=1&&angle<=10&&level>=1&&level<=10)saved.add(new RootSyncCore.Lamp(id,angle-1,1,level));
      }
     }catch(RuntimeException invalidNative){
      Diagnostics.error(operation,"direct.legacy_defaults.skipped",invalidNative);
      saved.clear();
     }
    }
    ArrayList<Integer> ids=new ArrayList<>(members);
    java.util.Collections.sort(ids);
    runOnUiThread(()->{
     if(isDestroyed()||request!=lightRequest||switchingBridge)return;
     loadedLightArea=area;
     load.setText(DirectText.get(this,"load_areas"));
     android.content.SharedPreferences.Editor nameCache=getSharedPreferences("direct_tuning",0).edit();
     for(int id:ids){
      JSONObject light=lamps.optJSONObject(Integer.toString(id));
      if(light!=null)nameCache.putString("lamp_name_"+prefs.getString("mac","")+"_"+id,light.optString("name",Strings.get(this,"light",id)));
     }
     nameCache.apply();
     for(int id:ids){
      JSONObject lamp=lamps.optJSONObject(Integer.toString(id));if(lamp==null)continue;
      LinearLayout row=new MenuLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(android.view.Gravity.CENTER_VERTICAL);lightRows.addView(row,new LinearLayout.LayoutParams(-1,108));
      String name=lamp.optString("name",Strings.get(this,"light",id));
      CheckBox choice=new CheckBox(this);choice.setText(name+"  (ID "+id+")");boolean checked=!hasSaved;for(RootSyncCore.Lamp previous:saved)if(previous.id==id)checked=true;choice.setChecked(checked);MenuStyle.addLampName(row,choice);
      int angle=5,levelValue=6;
      for(RootSyncCore.Lamp previous:saved)if(previous.id==id){angle=previous.angle+1;levelValue=previous.brightness;break;}
      JSONArray remembered=editor==null?null:editor.optJSONArray(Integer.toString(id));
      if(remembered!=null){angle=Math.max(1,Math.min(10,remembered.optInt(0,angle)));levelValue=Math.max(1,Math.min(10,remembered.optInt(1,levelValue)));}
      final int positionIndex=positions.size();positions.add(angle);
      Button position=new Button(this);position.setAllCaps(false);MenuStyle.apply(position);
      positionButtons.add(position);
      position.setOnClickListener(v->PositionPicker.show(this,name,positions.get(positionIndex),JointSpace.directPositions(this),value->{positions.set(positionIndex,value);refreshPositions();}));
      choice.setOnCheckedChangeListener((v,selected)->refreshPositions());
      MenuStyle.addLampPosition(row,position);
      Spinner level=new Spinner(this);MenuStyle.apply(level);level.setContentDescription(SetupStrings.get(this,"brightness"));level.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,brightnessLabels()));level.setSelection(Math.max(0,Math.min(9,levelValue-1)));row.addView(level,new LinearLayout.LayoutParams(0,100,2));
      HueLightPreview.addButtons(row,positionIndex==0,name,level,percent->{
       if(!switchingBridge)HueLightPreview.single(this,worker,host,key,previewBridge,id,percent);
      });
      lightIds.add(id);lightChoices.add(choice);brightness.add(level);
     }
     refreshPositions();
     if(initialArea.isEmpty())initialArea=area;
     initialLights=lightState();
     Diagnostics.event(operation,"direct.lights.loaded","members="+ids.size()+" saved="+(hasSaved?saved.size():0));
    });
   }catch(Exception e){
    SyncIssue problem=new SyncIssue(operation,SyncIssue.classify(e,"area_mapping","mapping_failed"));
    Diagnostics.error(operation,"direct.lights.load."+problem.reason,e);
    runOnUiThread(()->{
     if(isDestroyed()||request!=lightRequest||switchingBridge)return;
     lightMessage.setText(problem.message(this));
     load.setText(SetupStrings.get(this,"reload_lights"));
     saveLights.setEnabled(false);
    });
   }
  });
 }
 private void previewOverall(){
  DirectBridgeProfiles.Profile profile=DirectBridgeProfiles.currentProfile(this);
  if(profile==null||switchingBridge)return;
  java.util.Map<Integer,Double> levels=new java.util.LinkedHashMap<>();
  int overall=gain.getProgress()+50;
  for(int i=0;i<lightIds.size();i++)if(lightChoices.get(i).isChecked()){
   int level=brightness.get(i).getSelectedItemPosition()+1;
   double white=Math.min(100.0,overall*.5)*level/10.0;
   levels.put(lightIds.get(i),white);
  }
  HueLightPreview.show(this,worker,profile.host,profile.token,profile.mac,levels);
 }
 private boolean nativeBridgeMatches(String mac){
  String expected=DirectBridgeProfiles.mac(mac);
  return !expected.isEmpty()&&expected.equals(UiStatus.nativeMac(this));
 }
 private void show(String text){runOnUiThread(()->{if(!isDestroyed())status.setText(text);});}
 private boolean loadingAreas;
 private String selectedEditorArea="";
 private int areasGeneration;
 private void stopUsageRefresh(){
  ++usageGeneration;
  stateHandler.removeCallbacks(pollUsage);
 }
 private void scheduleUsageRefresh(){
  stateHandler.removeCallbacks(pollUsage);
  if(foreground&&lightsPanel.getParent()==screen)stateHandler.postDelayed(pollUsage,10000);
 }
 // Re-read only occupancy. Reloading the editor would discard unsaved light choices.
 private void refreshUsage(){
  if(!foreground||lightsPanel.getParent()!=screen||loadingAreas||switchingBridge||areaIds.isEmpty())return;
  int ticket=++usageGeneration;
  SharedPreferences prefs=DirectBridgeProfiles.current(this);
  String mac=prefs.getString("mac",""),host=prefs.getString("host",""),key=prefs.getString("token","");
  worker.execute(()->{
   if(ticket!=usageGeneration)return;
   AreaUsage result;
   try{
    HueEntertainmentApi api=new HueEntertainmentApi(this,host,key);
    api.verifyBridge(mac);
    result=api.usage(api.areas());
   }catch(Exception unavailable){result=new AreaUsage();}
   AreaUsage snapshot=result;
   runOnUiThread(()->{
    if(ticket!=usageGeneration||isDestroyed()||!foreground||lightsPanel.getParent()!=screen)return;
    SharedPreferences current=DirectBridgeProfiles.current(this);
    if(!mac.equals(current.getString("mac",""))||!host.equals(current.getString("host","")))return;
    updateUsage(snapshot);
    scheduleUsageRefresh();
   });
  });
 }
 private void updateUsage(AreaUsage snapshot){
  boolean changed=false;
  for(int i=0;i<areaIds.size();i++){
   String label=areaNames.get(i)+" ("+DirectText.get(this,snapshot.get(areaIds.get(i)).key)+")";
   if(!label.equals(areaLabels.set(i,label)))changed=true;
  }
  if(changed&&areaAdapter!=null)areaAdapter.notifyDataSetChanged();
 }
 private void loadAreas(){loadAreas(false);}
 private void loadAreas(boolean explicitReload){
  if(switchingBridge)return;
  stopUsageRefresh();
  areaAdapter=null;
  int generation=++areasGeneration;
  String requestedArea=explicitReload?selectedEditorArea:"";
  selectedEditorArea="";
  loadingAreas=true;
  clearLights();areaIds.clear();areas.setAdapter(null);
  lightMessage.setText(SetupStrings.get(this,"reading_lights"));
  SharedPreferences prefs=DirectBridgeProfiles.current(this);
  String host=prefs.getString("host",""),key=prefs.getString("token",""),mac=prefs.getString("mac","");
  if(host.isEmpty()||key.isEmpty()||mac.isEmpty()){
   loadingAreas=false;
   lightMessage.setText(DirectText.get(this,"bridge_manage"));
   if(status.getText().length()==0)status.setText(DirectText.get(this,"bridge_manage"));
   return;
  }
  worker.execute(()->{
   String stage="bridge_check_failed";
   try{
    HueEntertainmentApi api=new HueEntertainmentApi(this,host,key);
    boolean labelChanged=DirectBridgeProfiles.cacheIdentity(this,mac,api.verifyBridge(mac));
    stage="area_read_failed";
    JSONArray data=api.areas();
    AreaUsage usage=api.usage(data);
    ArrayList<String> ids=new ArrayList<>(),names=new ArrayList<>();
    for(int i=0;i<data.length();i++){
     JSONObject area=data.getJSONObject(i);
     ids.add(area.getString("id"));
     JSONObject metadata=area.optJSONObject("metadata");
     names.add(metadata==null?"?":metadata.optString("name","?"));
    }
    runOnUiThread(()->{
     if(generation!=areasGeneration||isDestroyed())return;
     if(!mac.equals(DirectBridgeProfiles.current(this).getString("mac","")))return;
     if(labelChanged&&!directBusy())refreshProfiles();
     areaIds.clear();areaIds.addAll(ids);
     int index=0;
     try{index=Math.max(0,ids.indexOf(new RootSyncPreferences(this,mac).loadArea()));}catch(Exception ignored){}
     if(ids.contains(requestedArea))index=ids.indexOf(requestedArea);
     areaNames.clear();areaNames.addAll(names);
     areaLabels.clear();areaLabels.addAll(names);
     updateUsage(usage);
     areaAdapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,areaLabels){
      @Override public View getView(int pos,View recycled,android.view.ViewGroup parent){
       TextView v=(TextView)super.getView(pos,recycled,parent);
       v.setSingleLine(false);v.setMaxLines(2);v.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
       v.setAutoSizeTextTypeUniformWithConfiguration(11,16,1,android.util.TypedValue.COMPLEX_UNIT_SP);
       return v;
      }
     };
     areas.setAdapter(areaAdapter);
     if(!ids.isEmpty())areas.setSelection(index);
     loadingAreas=false;
     scheduleUsageRefresh();
     if(names.isEmpty())lightMessage.setText(DirectText.get(this,"no_areas"));
     status.setText("");
    });
   }catch(Exception e){
    String failure=stage;
    String id=Diagnostics.id();
    Diagnostics.error(id,"direct.areas.load."+failure,e);
    String message=new SyncIssue(id,SyncIssue.classify(e,"areas",failure)).message(this);
    runOnUiThread(()->{
     if(generation!=areasGeneration||isDestroyed()||!mac.equals(DirectBridgeProfiles.current(this).getString("mac","")))return;
     lightMessage.setText(message);
     loadingAreas=false;
    });
   }
  });
 }
 private boolean refreshPositions(){
  JointSpace.Positions available=JointSpace.directPositions(this);
  String[] names=SetupStrings.positions(this,available.virtualBottom,available.airBottom);
  boolean valid=true;
  for(int i=0;i<positionButtons.size();i++){
   int pos=positions.get(i)-1;boolean bad=lightChoices.get(i).isChecked()&&!available.allows(pos);
   positionButtons.get(i).setText((bad?"⚠ ":"")+SetupStrings.get(this,"position")+": "+names[pos]);
   if(bad)valid=false;
  }
  String warning=SetupStrings.get(this,"no_side");
  if(saveLights!=null&&!loadedLightArea.isEmpty()){
   int count=0;
   for(CheckBox box:lightChoices)if(box.isChecked())count++;
   saveLights.setEnabled(valid&&count>0&&count<=10&&!directBusy()&&!switchingBridge);
   lightMessage.setText(!valid?warning:count==0?SetupStrings.get(this,"choose"):
       SetupStrings.get(this,"selected_count")+" "+count+" / "+lightChoices.size());
  }
  if(!valid)status.setText(warning);else if(warning.contentEquals(status.getText()))status.setText("");
  return valid;
 }
 private boolean saveSelection(){
  if(!refreshPositions())return false;
  if(switchingBridge||directBusy()){status.setText(DirectText.get(this,"busy"));return false;}
  if(areas.getSelectedItemPosition()<0||areas.getSelectedItemPosition()>=areaIds.size()){status.setText(DirectText.get(this,"area"));return false;}
  final String area=areaIds.get(areas.getSelectedItemPosition());
  if(!area.equals(loadedLightArea)){status.setText(DirectText.get(this,"lights"));return false;}
  final List<RootSyncCore.Lamp> lamps=new ArrayList<>();
  for(int i=0;i<lightChoices.size();i++)if(lightChoices.get(i).isChecked())
   lamps.add(new RootSyncCore.Lamp(lightIds.get(i),positions.get(i)-1,1,brightness.get(i).getSelectedItemPosition()+1));
  if(lamps.isEmpty()||lamps.size()>10){status.setText(DirectText.get(this,"lights"));return false;}
  SharedPreferences prefs=DirectBridgeProfiles.current(this);
  final String host=prefs.getString("host",""),key=prefs.getString("token",""),client=prefs.getString("clientkey",""),bridge=prefs.getString("mac","");
  if(RootRecovery.pending(this)){startActivity(new android.content.Intent(this,RootRecoveryActivity.class));return false;}
  try{
   JSONObject editor=new JSONObject();
   for(int i=0;i<lightIds.size();i++)editor.put(lightIds.get(i).toString(),new JSONArray().put(positions.get(i)).put(brightness.get(i).getSelectedItemPosition()+1));
   new RootSyncPreferences(this,bridge).saveConfiguration(lamps,area,editor);if(!getSharedPreferences("direct_tuning",0).edit().putInt(SyncProfile.key(gainSource,"gain"),gain.getProgress()+50).putInt(DirectSmoothing.key(editedProfile),smoothing.getProgress()+DirectSmoothing.MIN).commit())throw new java.io.IOException("Smoothing setting was not saved");}catch(Exception e){Diagnostics.error("direct","direct.configuration.save.error",e);status.setText(DirectText.get(this,"save_failed"));return false;}
  if(wizard.active())wizardSaved=true;
  if(lamps.size()<lightIds.size()){
   String counts=String.format(SetupStrings.get(this,"subset_count"),lamps.size(),lightIds.size());
   new android.app.AlertDialog.Builder(this).setMessage(counts+"\n\n"+SetupStrings.get(this,"area_help"))
       .setPositiveButton(android.R.string.ok,null).show();
  }
  return true;
 }
 private void showMissingDirectConfiguration(){
  new android.app.AlertDialog.Builder(this)
      .setMessage(DirectText.get(this,"direct_config_required"))
      .setNegativeButton(Strings.get(this,"back"),null)
      .setPositiveButton(DirectText.get(this,"lights_settings"),(dialog,which)->{
       lightsEntry=start;
       showLights(true);
      }).show();
 }
 private void pairTv(){
  if(RootSyncService.sessionActive())return;
  if(UiStatus.paired(this)){
   new android.app.AlertDialog.Builder(this).setMessage(SetupStrings.get(this,"tv_qr_again"))
       .setNegativeButton(Strings.get(this,"cancel"),null)
       .setPositiveButton(android.R.string.ok,(d,w)->openPairing()).show();
  }else openPairing();
 }
 private void openPairing(){
  startActivityForResult(new android.content.Intent(this,QrPairingActivity.class),PAIR_TV);
 }
 @Override protected void onActivityResult(int request,int result,android.content.Intent data){
  super.onActivityResult(request,result,data);
  if(wizard!=null&&wizard.result(request,result,data))return;
  if(request==SETUP_AIR){if(result==RESULT_OK)show(DirectText.get(this,"air_setup_complete"));return;}
  if(request==MANAGE_INSTALL_PERMISSION){AppUpdates.showOptions(this,true);return;}
  if(request==UPDATE_PERMISSION){
   String asset=pendingUpdateAsset,tag=pendingUpdateTag;
   pendingUpdateAsset=null;pendingUpdateTag=null;
   if(asset!=null&&tag!=null&&getPackageManager().canRequestPackageInstalls())AppUpdates.install(this,asset,tag);
   return;
  }
  if(request==411&&result==RESULT_OK){
   getSharedPreferences("zone_probe",0).edit().clear().apply();
   Diagnostics.event("backup","backup.ui.reload","refresh=true");
   recreate();return;
  }
  if(request!=PAIR_TV)return;
  if(result==RESULT_OK){zoneState="zones_pending";getSharedPreferences("zone_probe",0).edit().clear().apply();}
  String message=data==null?null:data.getStringExtra("message");
  status.setText(SetupStrings.get(this,message==null?"tv_qr_cancelled":message));
  refreshIndicators(RootSyncService.state());
 }
 private void startSession(){startSession("");}
 private boolean startSession(String consent){
  if(!airAvailable&&!"zones_ready".equals(zoneState)){probeZones();return false;}
  if(nativeSyncOn)return false;
  if(RootSyncService.sessionActive()){status.setText(DirectText.get(this,"busy"));return false;}
  if(!UiStatus.paired(this)&&!PhilipsStatus.ready(this)){
   new android.app.AlertDialog.Builder(this).setMessage(DirectText.get(this,"tv_pair_required"))
       .setNegativeButton(Strings.get(this,"cancel"),null)
       .setPositiveButton(SetupStrings.get(this,"tv_qr_pair"),(d,w)->openPairing()).show();
   return false;
  }
  if(RootRecovery.pending(this)){startActivity(new android.content.Intent(this,RootRecoveryActivity.class));return false;}
  if(directBusy()){status.setText(DirectText.get(this,"busy"));return false;}
  SharedPreferences selected=DirectBridgeProfiles.current(this);
  String bridge=selected.getString("mac","");
  if(DirectBridgeProfiles.currentProfile(this)==null){status.setText(DirectText.get(this,"bridge_failed"));return false;}
  try{
   RootSyncPreferences saved=new RootSyncPreferences(this,bridge);
   String area=saved.loadArea();
   List<RootSyncCore.Lamp> lamps=saved.loadConfiguration(area);
   if(lamps.isEmpty()){showMissingDirectConfiguration();return false;}
   JointSpace.Positions available=JointSpace.directPositions(this);
   for(RootSyncCore.Lamp lamp:lamps)if(!available.allows(lamp.angle)){
    status.setText(SetupStrings.get(this,"no_side"));lightsEntry=start;showLights(true);refreshPositions();return false;
   }
   Diagnostics.event("direct","direct.start.saved_configuration","bridge="+bridge+" area="+area);
  }catch(Exception e){Diagnostics.error("direct","direct.start.configuration.error",e);showMissingDirectConfiguration();return false;}
  android.content.Intent startRequest=new android.content.Intent(this,RootSyncService.class).setAction(RootSyncService.START);
  startRequest.putExtra("consent",consent);
  acceptAirActivation=JointSpace.useAir(this)
      &&getSharedPreferences("air_setup_state",0).getBoolean("configured",false);
  if(acceptAirActivation)startRequest.putExtra(RootSyncService.AIR_ACTIVATION,new ResultReceiver(stateHandler){
   @Override protected void onReceiveResult(int code,Bundle data){
    ResultReceiver reply=data.getParcelable(AirWizardActivation.REPLY);
    if(acceptAirActivation&&airActivation==null&&"starting".equals(RootSyncService.state())){
     airActivation=AirWizardActivation.start(RootAreasActivity.this,()->airActivation=null);
    }
    acceptAirActivation=false;
    if(reply!=null)reply.send(airActivation!=null?1:0,null);
   }
  });
  startForegroundService(startRequest);
  start.setEnabled(false);airSettings.setEnabled(false);stop.setEnabled(true);stop.requestFocus();
  openLights.setEnabled(false);
  bridgePicker.setEnabled(false);
  status.setText(DirectText.get(this,"starting"));
  return true;
 }
 @Override protected void onDestroy(){
  stopUsageRefresh();
  if(speakerMenu!=null)speakerMenu.close();
  if(advancedMenu!=null){advancedMenu.setOnDismissListener(null);advancedMenu.dismiss();advancedMenu=null;advancedOptions=null;}
  if(rootFeatures!=null)rootFeatures.close();
  acceptAirActivation=false;
  if(airActivation!=null)airActivation.close();
  stateHandler.removeCallbacks(stateRefresh);
  stateHandler.removeCallbacks(nativeStatusRefresh);
  nativeStatusWorker.shutdown();
  worker.shutdown();
  super.onDestroy();
 }
 private String[] hybridResponses(){return new String[]{DirectText.get(this,"color_off"),DirectText.get(this,"rgb_standard"),DirectText.get(this,"hybrid_fast")};}
}
