package local.tv.hue;

import android.content.Context;

final class LegacySyncGuard {
 static final String PREFS="legacy_sync";
 private static final String AUTO="unverified_auto";
 private LegacySyncGuard(){}
 static boolean allowed(Context context){return context.getSharedPreferences(PREFS,0).getBoolean(AUTO,false);}
 static boolean setAllowed(Context context,boolean allowed){
  return context.getSharedPreferences(PREFS,0).edit().putBoolean(AUTO,allowed).commit();
 }
 static boolean resume(boolean legacy,boolean allowed,boolean requested){
  return requested&&(!legacy||allowed);
 }
}
