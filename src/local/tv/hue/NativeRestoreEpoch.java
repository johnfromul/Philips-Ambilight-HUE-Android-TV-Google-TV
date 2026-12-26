package local.tv.hue;

/** HueEpoch includes the Android property serial, not just the current boolean.
 * A later false -> true has a different serial even while our process was asleep. */
final class NativeRestoreEpoch {
 private NativeRestoreEpoch(){}
 static boolean active(long sample){return sample>0&&(sample&3L)==1L;}
 static String skipReason(long saved,long beforeStop){
  if(!active(saved))return "session_unconfirmed";
  if(!active(beforeStop))return "session_inactive_or_unknown";
  return saved==beforeStop?null:"session_changed";
 }
}
