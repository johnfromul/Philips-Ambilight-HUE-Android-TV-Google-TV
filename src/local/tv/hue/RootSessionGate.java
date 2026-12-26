package local.tv.hue;

/** Serializes root sync and recovery within the app process. */
final class RootSessionGate {
 private static Object owner;
 private static long epoch;
 static synchronized long epoch(){return epoch;}
 static synchronized boolean idleSince(long expected){return owner==null&&epoch==expected;}
 static synchronized void claim(Object token){if(token==null||owner!=null)throw new IllegalStateException("Root session is busy");owner=token;epoch++;}
 static synchronized void release(Object token){if(owner==token)owner=null;}
 static synchronized boolean busy(){return owner!=null;}
}
