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

/** Per-source controls. No changes to the bridge, TV or lamp calibration. */
final class RgbSettings {
 private static final String[] SOURCES={"air","measured","processed"};
 private static final String[] TITLES={"Ambilight Air","JointSpace Measured","JointSpace Processed"};
 private static final String[] KEYS={"gain","gamma","saturation","threshold"};
 private static final String[] LABELS={"gain","rgb_gamma","rgb_sat","rgb_black"};
 private static String text(Context c,String key){return DirectText.get(c,key);}
 private static final int[] DEFAULTS={100,100,100,0};
 private static final int[] MIN={50,50,0,0},MAX={200,150,150,50};

 static void show(Context activity,boolean airAvailable){
  int first=airAvailable?0:1;
  String[] choices=new String[TITLES.length-first+1];
  System.arraycopy(TITLES,first,choices,0,choices.length-1);
  choices[choices.length-1]=text(activity,"rgb_last");
  new AlertDialog.Builder(activity).setTitle(text(activity,"rgb_menu"))
    .setItems(choices,(dialog,position)->{
     int index=first+position;
     if(index<SOURCES.length)edit(activity,index);
     else {
      String sample=RgbTrace.snapshot(key->text(activity,key));
      new AlertDialog.Builder(activity).setTitle(text(activity,"rgb_output"))
        .setMessage(sample.isEmpty()?text(activity,"rgb_empty"):sample)
        .setPositiveButton(android.R.string.ok,null).show();
     }
    }).setNegativeButton(android.R.string.cancel,null).show();
 }
 private static String label(String title,String standard,int field,int value){
  String unit=field==1?String.format(Locale.US,"%.2f",value/100.0):
     field==3?(value==0?standard:String.format(Locale.US,"%.1f%%",value/10.0)):value+"%";
  return title+"   "+unit;
 }
 private static SeekBar slider(Context activity,LinearLayout box,int field,int value){
  String title=field==0?SetupStrings.get(activity,"gain"):text(activity,LABELS[field]);
  String standard=text(activity,"rgb_standard");
  TextView text=new TextView(box.getContext());
  text.setTextSize(17);
  box.addView(text);
  SeekBar bar=new SeekBar(box.getContext());
  bar.setFocusable(true);
  bar.setMax(MAX[field]-MIN[field]);
  bar.setKeyProgressIncrement(1);
  bar.setProgress(value-MIN[field]);
  text.setText(label(title,standard,field,value));
  bar.setContentDescription(title);
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int progress,boolean user){text.setText(label(title,standard,field,MIN[field]+progress));}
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
  hint.setText(text(activity,"rgb_help"));
  box.addView(hint);
  boolean air="air".equals(name);
  android.widget.CheckBox compression=new android.widget.CheckBox(theme);
  compression.setText(text(activity,"air_compress")+" · Air & Hybrid");
  compression.setChecked(profile.compression);
  int[] mode={profile.airCorrection};
  Button correction=new Button(theme);
  Runnable refresh=()->correction.setText(text(activity,"air_correct_title")+" · "+text(activity,mode[0]==0?"color_off":mode[0]==1?"color_normal":"color_strong"));
  if(air){
   refresh.run();
   correction.setAllCaps(false);
   correction.setOnClickListener(v->new AlertDialog.Builder(activity)
     .setTitle(text(activity,"air_correct_title"))
     .setSingleChoiceItems(new String[]{text(activity,"color_off")+" · "+text(activity,"air_orig"),
         text(activity,"color_normal")+" · "+text(activity,"air_gentle"),
         text(activity,"color_strong")+" · "+text(activity,"air_warm")},mode[0],
       (d,which)->{mode[0]=which;refresh.run();d.dismiss();})
     .setNegativeButton(android.R.string.cancel,null).show());
   box.addView(correction,new LinearLayout.LayoutParams(-1,-2));
   box.addView(compression,new LinearLayout.LayoutParams(-1,-2));
   TextView help=new TextView(theme);
   help.setText(text(activity,"air_compress_help"));
   box.addView(help);
  }
  SeekBar[] bars=new SeekBar[values.length];
  for(int i=0;i<bars.length;i++)bars[i]=slider(activity,box,i,values[i]);
  AlertDialog dialog=builder.setTitle(TITLES[index]).setView(scroll)
    .setPositiveButton(text(activity,"rgb_save"),(d,w)->{
     SharedPreferences.Editor prefs=activity.getSharedPreferences("direct_tuning",0).edit();
     for(int i=0;i<bars.length;i++)prefs.putInt(SyncProfile.key(name,KEYS[i]),MIN[i]+bars[i].getProgress());
     if(air)prefs.putInt(SyncProfile.key(name,"correction"),mode[0])
       .putInt(SyncProfile.key(name,"compression"),compression.isChecked()?1:0);
     prefs.apply();
     Toast.makeText(activity,text(activity,"rgb_saved")+" · "+TITLES[index],Toast.LENGTH_SHORT).show();
    }).setNegativeButton(android.R.string.cancel,null).setNeutralButton(text(activity,"rgb_defaults"),null).show();
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
   for(int i=0;i<bars.length;i++)bars[i].setProgress(DEFAULTS[i]-MIN[i]);
   if(air){compression.setChecked(false);mode[0]=AirColorCorrection.OFF;refresh.run();correction.requestFocus();}
   else bars[0].requestFocus();
  });
  if(air)correction.requestFocus();else bars[0].requestFocus();
 }
}
