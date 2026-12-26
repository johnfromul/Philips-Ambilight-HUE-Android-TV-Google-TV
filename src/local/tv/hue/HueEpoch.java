package local.tv.hue;

/** Packed per-property serial plus state. No global serial and no background polling. */
final class HueEpoch {
 private static final boolean available;
 static {
  boolean loaded=false;
  try { System.loadLibrary("hueepoch"); loaded=true; }
  catch(LinkageError|SecurityException ignored){}
  available=loaded;
 }
 private HueEpoch(){}
 private static native long sample(int index);
 private static long read(int index){
  if(!available)return 0;
  try{return sample(index);}catch(LinkageError ignored){return 0;}
 }
 static boolean readable(){return available;}
 static long service(){return read(0);}
 static long wizard(){return read(1);}
 static long active(){return read(2);}
}
