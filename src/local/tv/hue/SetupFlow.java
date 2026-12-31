package local.tv.hue;

/** Presentation and navigation only. A saved step never authorizes a hardware operation. */
final class SetupFlow {
 enum Step { WELCOME, RESUME, MODE, NATIVE_TV, NATIVE, NATIVE_LIGHTS, NATIVE_CHECK, BRIDGE, TV, SOURCE, AIR, LIGHTS, START, VERIFY }
 // A running session or pending recovery takes precedence over a background check.
 static String manualBlock(boolean blocked, boolean switchingBridge, boolean probing) {
  if (blocked) return "busy";
  if (switchingBridge) return "wizard_switching";
  if (probing) return "wizard_probing";
  return null;
 }

 // Count setup phases, keeping related subpages on the same number.
 static int phase(Step step) {
  if (step == null) return 0;
  switch (step) {
   case WELCOME: case MODE: case RESUME: return 1;
   case BRIDGE: case NATIVE_TV: return 2;
   case TV: case SOURCE: case AIR: case NATIVE: return 3;
   case LIGHTS: case NATIVE_LIGHTS: return 4;
   case START: case VERIFY: case NATIVE_CHECK: return 5;
   default: throw new AssertionError(step);
  }
 }

 // Older discovery cache entries only contain the full display string.
 static String bridgeLabel(boolean guided, String label, String host, String stored) {
  if (!guided) return label;
  String suffix = " · " + host;
  String name = label.endsWith(suffix) ? label.substring(0,label.length()-suffix.length()) : label;
  name = name.replaceFirst(" · (Bridge ID: |MAC: ).*$", "");
  String marker = " · " + stored;
  if (name.endsWith(marker)) name = name.substring(0,name.length()-marker.length());
  name = name.replaceFirst("(?i) · BSB[0-9]+$", "").trim();
  if (name.isEmpty() || name.equals(host)) name = "Hue Bridge";
  return name + suffix;
 }

 static Step entry(boolean normalLaunch, boolean recovery, boolean configured,
                   boolean dismissed, Step pending) {
  if (!normalLaunch || recovery || dismissed) return null;
  if (pending != null) return Step.RESUME;
  return configured ? null : Step.WELCOME;
 }

 static Step resume(Step step, boolean bridge, boolean tv, boolean air,
                    boolean airSet, boolean lamps, boolean streaming) {
  if (streaming) return Step.VERIFY;
  if (step == Step.MODE || step == Step.NATIVE_TV || step == Step.NATIVE || step == Step.NATIVE_CHECK) return step;
  if (!bridge || step.ordinal() <= Step.BRIDGE.ordinal()) return Step.BRIDGE;
  if (!tv || step == Step.TV) return Step.TV;
  if (step == Step.SOURCE || (step == Step.AIR && !air)) return Step.SOURCE;
  if (air && (!airSet || step == Step.AIR)) return Step.AIR;
  if (!lamps || step == Step.LIGHTS) return Step.LIGHTS;
  return Step.START;
 }

 static Step back(Step step, boolean air) {
  switch (step) {
   case BRIDGE: case NATIVE: case NATIVE_TV: return Step.MODE;
   case NATIVE_CHECK: return Step.NATIVE;
   case TV: return Step.BRIDGE;
   case SOURCE: return Step.TV;
   case AIR: return Step.SOURCE;
   case LIGHTS: return air ? Step.AIR : Step.SOURCE;
   case START: return Step.LIGHTS;
   case VERIFY: return Step.START;
   default: return Step.WELCOME;
  }
 }

 enum NativeResult { ACTIVE, VISUAL, UNKNOWN }
 static NativeResult nativeResult(boolean originalWizard, boolean switchOnly, String power, String activity) {
  if ("Off".equals(power) || "false".equals(activity)) return NativeResult.UNKNOWN;
  if ("true".equals(activity) && (originalWizard || "On".equals(power))) return NativeResult.ACTIVE;
  if ("unknown".equals(activity) && (originalWizard || switchOnly && "On".equals(power))) return NativeResult.VISUAL;
  return NativeResult.UNKNOWN;
 }

 static boolean verified(boolean owned, boolean freshDelivery, boolean air, boolean receiving) {
  return owned && freshDelivery && (!air || receiving);
 }
 private SetupFlow() {}
}
