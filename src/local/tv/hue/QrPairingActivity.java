package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.ResultReceiver;
import android.widget.TextView;

public final class QrPairingActivity extends Activity {
 private static final int CAPTURE_CONSENT=1;
 private static final int PHILIPS_QR=2;
 private static final ComponentName QR=new ComponentName("org.droidtv.xtv","org.droidtv.xtv.QrCodeActivity");
 static boolean hasQr(Context c){
  try{
   android.content.pm.ActivityInfo a=c.getPackageManager().getActivityInfo(QR,0);
   return a.enabled&&a.applicationInfo.enabled&&a.exported&&
       (a.permission==null||c.checkSelfPermission(a.permission)==android.content.pm.PackageManager.PERMISSION_GRANTED);
  }catch(android.content.pm.PackageManager.NameNotFoundException|SecurityException e){return false;}
 }
 private boolean finished,serviceStarted;
 private TextView message;

 @Override protected void attachBaseContext(Context base){super.attachBaseContext(AppLanguage.wrap(base));}

 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  message=new TextView(this);
  message.setTextSize(22);message.setPadding(48,32,48,32);
  message.setText(SetupStrings.get(this,"tv_qr_wait"));
  setContentView(message);
  if(state!=null){
   finish();
   return;
  }
  if(!hasQr(this)){
   showPinOptions(null);
   return;
  }
  AlertDialog dialog=new AlertDialog.Builder(this).setMessage(SetupStrings.get(this,"tv_qr_consent"))
      .setPositiveButton(android.R.string.ok,(d,w)->requestConsent())
      .setNegativeButton(Strings.get(this,"cancel"),(d,w)->finish())
      .setOnCancelListener(d->finish()).show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus();
 }

 private PcPinInput pc;
 private AlertDialog pinDialog;
 private final Handler pinTimer=new Handler(android.os.Looper.getMainLooper());
 private void showPinOptions(String failure){
  if(isFinishing()||isDestroyed())return;
  boolean preferPc=TvFeedback.preferPc(MainMenuFooter.firmware(),failure);
  String help=SetupStrings.get(this,preferPc?"pin_pc_first":"pin_help");
  if(failure!=null)help=SetupStrings.get(this,failure)+"\n\n"+help;
  message.setText(SetupStrings.get(this,"tv_qr_pair"));
  pinDialog=new AlertDialog.Builder(this).setTitle(SetupStrings.get(this,"tv_qr_pair"))
      .setMessage(help)
      .setPositiveButton(failure==null?"TV":SetupStrings.get(this,"pin_retry_tv"),(d,w)->requestPin(false))
      .setNeutralButton(SetupStrings.get(this,"pin_pc_guide"),(d,w)->showPcGuide(failure,true))
      .setNegativeButton(Strings.get(this,"cancel"),(d,w)->complete(false,failure))
      .setOnCancelListener(d->complete(false,failure)).show();
  pinDialog.getButton(preferPc?AlertDialog.BUTTON_NEUTRAL:AlertDialog.BUTTON_POSITIVE).requestFocus();
 }

 private void showPcGuide(String previousFailure,boolean windows){
  // Reading either guide or switching between them never requests a Philips PIN.
  pinDialog=new AlertDialog.Builder(this).setTitle(windows?"Windows · PowerShell":"Mac / PC · Python 3 · ADB")
      .setMessage(windows?SetupStrings.powerShellGuide(this):SetupStrings.get(this,"pin_pc_steps"))
      .setNeutralButton(windows?"Mac / PC · Python 3":"Windows · PowerShell",(d,w)->showPcGuide(previousFailure,!windows))
      .setPositiveButton(SetupStrings.get(this,"pin_start"),(d,w)->requestPin(true))
      .setNegativeButton(Strings.get(this,"back"),(d,w)->showPinOptions(previousFailure))
      .setOnCancelListener(d->showPinOptions(previousFailure)).show();
  pinDialog.getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels*.90f),
      android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
  pinDialog.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus();
 }

 private void requestPin(boolean computer){
  message.setText(SetupStrings.get(this,"tv_qr_wait"));
  Diagnostics.event("pairing","pin.request.start",computer?"input=pc":"input=tv");
  new Thread(()->{
   try{
    AppPairing.Challenge challenge=AppPairing.requestPin();
    Diagnostics.event("pairing","pin.request.ok","");
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     if(computer){
      message.setText(SetupStrings.get(this,"pin_pc"));
      pc=new PcPinInput(pin->{
       pc=null;
       if(isFinishing()||isDestroyed())return;
       if(pin==null){inputExpired("pc");return;}
       grant(challenge,pin);
      });
     }else showTvEntry(challenge);
    });
   }catch(Exception error){pinFailure("request",error);}
  },"RequestTvPin").start();
 }

 private void inputExpired(String source){
  Diagnostics.event("pairing","pin.input.expired","input="+source);
  showPinOptions("pin_timeout");
 }

 private void showTvEntry(AppPairing.Challenge challenge){
  android.widget.EditText entry=new android.widget.EditText(this);
  entry.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
  entry.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
  entry.setSaveEnabled(false);
  entry.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
  AlertDialog dialog=new AlertDialog.Builder(this).setMessage(SetupStrings.get(this,"pin_prompt")).setView(entry)
      .setNegativeButton(Strings.get(this,"cancel"),(d,w)->finish()).setOnCancelListener(d->finish()).show();
  pinDialog=dialog;
  long deadline=android.os.SystemClock.elapsedRealtime()+PcPinInput.TIMEOUT_MS;
  Runnable expire=()->{
   if(!dialog.isShowing()||isFinishing()||isDestroyed())return;
   dialog.dismiss();
   inputExpired("tv");
  };
  dialog.setOnDismissListener(d->{pinTimer.removeCallbacks(expire);entry.setText("");});
  pinTimer.postDelayed(expire,PcPinInput.TIMEOUT_MS);
  entry.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(android.text.Editable s){
    if(s.length()!=4)return;
    String pin=s.toString();
    if(!pin.matches("[0-9]{4}")){s.clear();return;}
    // Do not wait for a separate OK press while the Philips prompt is still open.
    pinTimer.post(()->{
     if(!dialog.isShowing()||isFinishing()||isDestroyed()||!pin.contentEquals(entry.getText()))return;
     if(android.os.SystemClock.elapsedRealtime()>=deadline){expire.run();return;}
     dialog.dismiss();
     grant(challenge,pin);
    });
   }
  });
  // Remote digit keys can arrive at the dialog rather than the IME. Only handle
  // events delivered to our own focused field. Never read keys from the Philips window.
  dialog.setOnKeyListener((d,key,event)->{
   if(!entry.hasFocus()||event.getAction()!=android.view.KeyEvent.ACTION_DOWN)return false;
   int digit=key-android.view.KeyEvent.KEYCODE_0;
   if(digit<0||digit>9)digit=key-android.view.KeyEvent.KEYCODE_NUMPAD_0;
   if(digit<0||digit>9)return false;
   if(event.getRepeatCount()==0)entry.getText().replace(
       Math.max(0,Math.min(entry.getSelectionStart(),entry.getSelectionEnd())),
       Math.max(0,Math.max(entry.getSelectionStart(),entry.getSelectionEnd())),String.valueOf(digit));
   return true;
  });
  entry.requestFocus();
  dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
 }

 private void grant(AppPairing.Challenge challenge,String pin){
  message.setText(SetupStrings.get(this,"tv_qr_wait"));
  new Thread(()->{
   try{
    challenge.grant(getApplicationContext(),pin);
    Diagnostics.event("pairing","pin.verified","");
    runOnUiThread(()->{if(!isDestroyed())complete(true,"tv_qr_success");});
   }catch(Exception error){pinFailure("grant",error);}
  },"GrantTvPin").start();
 }
 private void pinFailure(String step,Exception error){
  // Never log the PIN, credentials, or server response.
  Diagnostics.event("pairing","pin."+step+".failed",error.getClass().getSimpleName());
  String reason=error instanceof AppPairing.PinFailure?((AppPairing.PinFailure)error).stage:"pin_failed";
  Diagnostics.event("pairing","pin.stage.failed",reason);
  runOnUiThread(()->showPinOptions(reason));
 }

 private void requestConsent(){
  try{
   MediaProjectionManager manager=getSystemService(MediaProjectionManager.class);
   startActivityForResult(manager.createScreenCaptureIntent(),CAPTURE_CONSENT);
  }catch(RuntimeException error){fail(error);}
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=CAPTURE_CONSENT)return;
  if(result!=RESULT_OK||data==null){complete(false,"tv_qr_cancelled");return;}
  ResultReceiver receiver=new ResultReceiver(new Handler(getMainLooper())){
   @Override protected void onReceiveResult(int code,Bundle ignored){
    if(isFinishing()||isDestroyed())return;
    if(code==QrPairingService.READY){
     try{startActivityForResult(new Intent("org.droidtv.action.PTA_QRCODE").setComponent(QR),PHILIPS_QR);}
     catch(RuntimeException error){fail(error);}
    }else complete(code==QrPairingService.SUCCESS,
        code==QrPairingService.SUCCESS?"tv_qr_success":"tv_qr_failed");
   }
  };
  try{
   startForegroundService(new Intent(this,QrPairingService.class)
       .putExtra(QrPairingService.CONSENT,data).putExtra(QrPairingService.RESULT,receiver));
   serviceStarted=true;
  }catch(RuntimeException error){fail(error);}
 }

 private void fail(RuntimeException error){
  Diagnostics.error("pairing","pair.qr.activity.error",error);
  complete(false,"tv_qr_unavailable");
 }

 private void complete(boolean success,String message){
  if(finished)return;
  finished=true;
  // QR pairing does not own the optional Air accessibility service.
  finishActivity(PHILIPS_QR);
  setResult(success?RESULT_OK:RESULT_CANCELED,new Intent().putExtra("message",message));
  finish();
 }

 @Override protected void onDestroy(){
  pinTimer.removeCallbacksAndMessages(null);
  if(pinDialog!=null)pinDialog.dismiss();
  if(pc!=null)pc.cancel();
  if(serviceStarted)stopService(new Intent(this,QrPairingService.class));
  super.onDestroy();
 }
}
