package local.tv.hue;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/** Test57r controls. No changes to the bridge, TV or lamp calibration. */
final class RgbSettings {
 private static final String[] SOURCES={"air","measured","processed"};
 private static final String[] TITLES={"Ambilight Air","JointSpace Measured","JointSpace Processed","Latest RGB sample"};
 private static final String[] KEYS={"gain","gamma","saturation","threshold"};
 private static final String[] LABELS={"Overall brightness","Gamma","Saturation","Black threshold"};
 private static final int[] DEFAULTS={100,100,100,0};
 private static final int[] MIN={50,50,0,0},MAX={200,150,150,50};

 static void show(Context activity){
  boolean air=AirCapability.available(activity);
  int first=air?0:1;
  new AlertDialog.Builder(activity).setTitle(air?"Direct Sync · RGB (Hybrid 164)":"Direct Sync · RGB (JointSpace)")
    .setItems(java.util.Arrays.copyOfRange(TITLES,first,TITLES.length),(dialog,row)->{
     int index=first+row;
     if(index<SOURCES.length)edit(activity,index);
     else {
      String sample=RgbTrace.lastSnapshot;
      new AlertDialog.Builder(activity).setTitle("Mapped → Hue output (RGB16)")
        .setMessage(sample.isEmpty()?"Start Direct Sync to capture a sample.":sample)
        .setPositiveButton(android.R.string.ok,null).show();
     }
    }).setNegativeButton(android.R.string.cancel,null).show();
 }
 private static String label(int field,int value){
  String unit=field==1?String.format(Locale.US,"%.2f",value/100.0):
     field==3?(value==0?"Standard":String.format(Locale.US,"%.1f%%",value/10.0)):value+"%";
  return LABELS[field]+"   "+unit;
 }
 private static SeekBar slider(LinearLayout box,int field,int value){
  TextView text=new TextView(box.getContext());
  text.setTextSize(17);
  box.addView(text);
  SeekBar bar=new SeekBar(box.getContext());
  bar.setFocusable(true);
  bar.setMax(MAX[field]-MIN[field]);
  bar.setKeyProgressIncrement(1);
  bar.setProgress(value-MIN[field]);
  text.setText(label(field,value));
  bar.setContentDescription(LABELS[field]);
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int progress,boolean user){text.setText(label(field,MIN[field]+progress));}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  box.addView(bar,new LinearLayout.LayoutParams(-1,-2));
  return bar;
 }
 private static void edit(Context activity,int index){
  String name=SOURCES[index];
  SyncProfile profile=DirectSmoothing.settings(activity,name);
  int[] values={profile.gain,profile.gamma,profile.saturation,profile.threshold};
  AlertDialog.Builder builder=new AlertDialog.Builder(activity);
  Context theme=builder.getContext();
  ScrollView scroll=new ScrollView(theme);
  LinearLayout box=new LinearLayout(theme);
  box.setOrientation(LinearLayout.VERTICAL);
  int pad=Math.round(20*theme.getResources().getDisplayMetrics().density);
  box.setPadding(pad,pad/2,pad,pad/2);
  scroll.addView(box);
  TextView hint=new TextView(theme);
  hint.setText("Applies next time you start this source. Lower gamma brightens shadows. For true black, set Minimum brightness on black to 0% in Advanced settings.");
  box.addView(hint);
  boolean air="air".equals(name);
  android.widget.CheckBox compression=new android.widget.CheckBox(theme);
  compression.setText("Highlight compression · Air & Hybrid");
  compression.setChecked(profile.compression);
  int[] mode={profile.airCorrection};
  Button correction=new Button(theme);
  Runnable refresh=()->correction.setText("Air color correction · "+AirColorCorrection.label(mode[0]));
  if(air){
   refresh.run();
   correction.setAllCaps(false);
   correction.setOnClickListener(v->new AlertDialog.Builder(activity)
     .setTitle("Air color correction")
     .setSingleChoiceItems(new String[]{"Off · original colors","Standard · gentle correction","Strong · may fade warm colors"},mode[0],
       (d,which)->{mode[0]=which;refresh.run();d.dismiss();})
     .setNegativeButton(android.R.string.cancel,null).show());
   box.addView(correction,new LinearLayout.LayoutParams(-1,-2));
   box.addView(compression,new LinearLayout.LayoutParams(-1,-2));
   TextView help=new TextView(theme);
   help.setText("Above 100% brightness, preserve detail in bright greys. Hybrid also has a separate Measured highlights switch. Restart Direct Sync after saving.");
   box.addView(help);
  }
  SeekBar[] bars=new SeekBar[values.length];
  for(int i=0;i<bars.length;i++)bars[i]=slider(box,i,values[i]);
  AlertDialog dialog=builder.setTitle(TITLES[index]).setView(scroll)
    .setPositiveButton("Save",(d,w)->{
     SharedPreferences.Editor prefs=activity.getSharedPreferences("direct_tuning",0).edit();
     for(int i=0;i<bars.length;i++)prefs.putInt(SyncProfile.key(name,KEYS[i]),MIN[i]+bars[i].getProgress());
     if(air)prefs.putInt(SyncProfile.key(name,"correction"),mode[0])
       .putInt(SyncProfile.key(name,"compression"),compression.isChecked()?1:0);
     prefs.apply();
     Toast.makeText(activity,"Saved for the next "+TITLES[index]+" session",Toast.LENGTH_SHORT).show();
    }).setNegativeButton(android.R.string.cancel,null).setNeutralButton("Defaults",null).show();
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
   for(int i=0;i<bars.length;i++)bars[i].setProgress(DEFAULTS[i]-MIN[i]);
   if(air){compression.setChecked(false);mode[0]=AirColorCorrection.OFF;refresh.run();correction.requestFocus();}
   else bars[0].requestFocus();
  });
  if(air)correction.requestFocus();else bars[0].requestFocus();
 }
}
