package local.tv.hue;

import android.content.Context;
import android.content.SharedPreferences;

final class DirectSmoothing {
 static final int MIN=0,MAX=200;
 private DirectSmoothing(){}
 static int gain(Context c){return Math.max(50,Math.min(200,prefs(c).getInt("source_gain",100)));}
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("direct_tuning",0);}
 static String source(Context c){return JointSpace.useAir(c)?"air":JointSpace.resolved(c);}
 static int standard(String source){
  switch(source){case "air":return 55;case "measured":return 75;case "music":return 20;default:return 70;}
 }
 static String key(String source){return "smooth_cs_"+source;}
 static void migrate(Context c){
  SharedPreferences p=prefs(c);
  if(!p.contains("smoothing_centiseconds")||p.contains("smooth_v2"))return;
  String k=key(source(c));
  int old=clamp(p.getInt("smoothing_centiseconds",70));
  SharedPreferences.Editor e=p.edit();
  // Older builds saved 70 even when only a lamp position changed.
  if(old!=70&&!p.contains(k))e.putInt(k,old);
  e.putBoolean("smooth_v2",true).apply();
 }
 static int clamp(int value){return Math.max(MIN,Math.min(MAX,value));}
 static int load(Context c,String name){return clamp(prefs(c).getInt(key(name),standard(name)));}
 static boolean manual(Context c){return prefs(c).getBoolean("music_profile",false);}
 static boolean auto(Context c){return PhilipsStatus.enabled(c)&&prefs(c).getBoolean("music_auto",true);}
 static boolean music(Context c){return manual(c)||auto(c)&&PhilipsStatus.musicActive();}
 static String profile(Context c){return music(c)?"music":source(c);}
 static DirectColorSmoother create(Context c){
  migrate(c);
  String name=source(c);
  boolean force=manual(c),detect=auto(c);
  int gain=gain(c),normal=load(c,name),audio=load(c,"music");
  Diagnostics.event("direct","direct.response","source="+name+" smoothing_cs="+normal+" music_cs="+audio+" adaptive="+music(c)+" gain_percent="+gain);
  DirectColorSmoother filter=new DirectColorSmoother(normal/100.0,gain,false);
  filter.musicMode(audio/100.0,()->force||detect&&PhilipsStatus.musicActive());
  return filter;
 }
}
