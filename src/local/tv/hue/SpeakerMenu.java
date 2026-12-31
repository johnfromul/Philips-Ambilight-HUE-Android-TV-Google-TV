package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Resources;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import java.util.function.BooleanSupplier;

/** One visit to the physical speaker settings. No receiver, Bridge or saved preference. */
final class SpeakerMenu {
 static final String TITLE="Philips Wireless Home Speakers";
 static final String MODELS="Philips TAW6205/10 (W6205)  ·  Philips TAW6505/10 (W6505)  ·  Philips Fidelio TAFS1/10 (FS1)";
 private final Activity host;
 private final BooleanSupplier pairing;
 private final Runnable refresh=this::refreshHelper;
 private AlertDialog menu,helper;
 private AirWizardRemote remote;
 private boolean requestedEnable;

 SpeakerMenu(Activity host,BooleanSupplier pairing){
  this.host=host;
  this.pairing=pairing;
 }

 void show(){display(SpeakerSettings.check(host,pairing.getAsBoolean()));}

 private String text(String key){return FeatureStrings.get(host,"speakers_"+key);}

 private static void appendWarning(SpannableStringBuilder message,String warning){
  message.append("\n\n");
  message.append(warning,new ForegroundColorSpan(UiColors.YELLOW),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
 }

 private void display(SpeakerSettings.Result result){
  Diagnostics.event("speakers","speakers.menu","result="+result);
  if(result==SpeakerSettings.Result.OPENED||host.isFinishing()||host.isDestroyed())return;
  boolean ready=result==SpeakerSettings.Result.READY;
  AlertDialog.Builder builder=new AlertDialog.Builder(host).setTitle(TITLE);
  String back=Strings.get(host,"back");
  if(result==SpeakerSettings.Result.BUSY){
   builder.setMessage(text("busy"));
  }else{
   SpannableStringBuilder message=new SpannableStringBuilder(text("intro"));
   message.append("\n").append(MODELS);
   message.append("\n\n").append(text("menu"));
   if(ready)message.append(" ").append(String.format(text("shortcut"),text("open")));
   else appendWarning(message,text("missing"));
   message.append("\n\n").append(text("pair"));
   appendWarning(message,text("wifi"));
   builder.setView(HelpPanel.body(host,message,HelpLink.PHILIPS));
  }
  if(ready){
   builder.setNeutralButton(back,null)
       .setNegativeButton(text("assist"),(d,w)->showHelper())
       .setPositiveButton(text("open"),(d,w)->open(false));
  }else builder.setPositiveButton(back,null);
  menu=builder.show();
  style(menu);
 }

 private void showHelper(){
  helper=new AlertDialog.Builder(host).setTitle(text("assist")).setMessage(text("help"))
      .setNegativeButton(Strings.get(host,"back"),(d,w)->cancelHelper())
      .setOnCancelListener(d->cancelHelper())
      .setPositiveButton(text("access"),null).show();
  // Keep the dialog while Android asks the user to enable the service. Returning
  // from settings must never automatically start the remote or the TV wizard.
  helper.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   if(PairingAccessibility.ready()){open(true);return;}
   try{
    host.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    requestedEnable=true;
   }catch(ActivityNotFoundException|SecurityException e){
    helper.setMessage(text("no_access"));
    helper.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
   }
  });
  PairingAccessibility.setReadinessListener(refresh);
  refreshHelper();
  style(helper);
 }

 static String enableInstructions(Activity activity){
  Resources system=activity.getApplicationContext().getResources();
  int id=system.getIdentifier("pairing_accessibility_label","string",activity.getPackageName());
  String appName=id==0?"Ambilight Air":activity.getString(id);
  String systemName=id==0?appName:system.getString(id);
  String message=String.format(FeatureStrings.get(activity,"speakers_enable"),appName);
  return appName.equals(systemName)?message:message+"\n"+String.format(SetupStrings.get(activity,"service_tv_label"),systemName);
 }

 private void refreshHelper(){
  if(helper==null||!helper.isShowing())return;
  boolean ready=PairingAccessibility.ready();
  String instructions=ready?text(requestedEnable?"temporary":"enabled"):enableInstructions(host);
  helper.setMessage(text("help")+"\n\n"+instructions);
  helper.getButton(AlertDialog.BUTTON_POSITIVE).setText(text(ready?"assisted_open":"access"));
 }

 private void open(boolean assisted){
  // The Philips wizard can take control away from a running native Hue session.
  // Leave the information page readable, and recheck even after Accessibility setup.
  if("true".equals(UiStatus.nativeActiveValue())){
   if(assisted)endHelper();
   Diagnostics.event("speakers","speakers.open","result=native_active");
   menu=new AlertDialog.Builder(host).setTitle(TITLE).setMessage(text("native"))
       .setPositiveButton(Strings.get(host,"back"),null).show();
   style(menu);
   return;
  }
  if(assisted){
   if(!PairingAccessibility.ready()){refreshHelper();return;}
   SpeakerSettings.Result check=SpeakerSettings.check(host,pairing.getAsBoolean());
   if(check!=SpeakerSettings.Result.READY){endHelper();display(check);return;}
   remote=PairingAccessibility.startSpeakerRemote(requestedEnable);
   if(remote==null){endHelper();display(SpeakerSettings.Result.BUSY);return;}
   requestedEnable=false; // The remote now owns cleanup, including on Home and timeout.
   endHelper();
  }
  SpeakerSettings.Result result=SpeakerSettings.open(host,pairing.getAsBoolean());
  if(result!=SpeakerSettings.Result.OPENED)stopRemote();
  Diagnostics.event("speakers","speakers.open","assisted="+assisted+" result="+result);
  display(result);
 }

 private void endHelper(){
  if(helper==null)return;
  PairingAccessibility.removeReadinessListener(refresh);
  helper.dismiss();helper=null;
  if(requestedEnable)PairingAccessibility.disableAfterPairing();
  requestedEnable=false;
 }

 private void cancelHelper(){endHelper();show();}

 private void stopRemote(){
  if(remote!=null){remote.close();remote=null;}
 }

 void resume(){stopRemote();refreshHelper();}

 void close(){
  stopRemote();
  endHelper();
  if(menu!=null){menu.dismiss();menu=null;}
 }

 private void style(AlertDialog dialog){
  dialog.getWindow().setLayout((int)(host.getResources().getDisplayMetrics().widthPixels*(dialog==menu?.90f:.74f)),
      ViewGroup.LayoutParams.WRAP_CONTENT);
  int gap=Math.round(8*host.getResources().getDisplayMetrics().density);
  View body=dialog.findViewById(android.R.id.message);
  if(body!=null)body.setPadding(body.getPaddingLeft(),body.getPaddingTop(),body.getPaddingRight(),2*gap);
  for(int id:new int[]{AlertDialog.BUTTON_NEUTRAL,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE}){
   Button button=dialog.getButton(id);
   if(button==null||button.getVisibility()!=View.VISIBLE)continue;
   button.setAllCaps(false);MenuStyle.apply(button);button.setTextColor(android.graphics.Color.WHITE);
   if(id!=AlertDialog.BUTTON_POSITIVE&&button.getLayoutParams() instanceof ViewGroup.MarginLayoutParams){
    ViewGroup.MarginLayoutParams params=(ViewGroup.MarginLayoutParams)button.getLayoutParams();
    params.setMarginEnd(gap);button.setLayoutParams(params);
   }
  }
  Button focus=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
  focus.setFocusableInTouchMode(true);
  focus.post(()->{if(dialog.isShowing())focus.requestFocus();});
 }
}
