package local.tv.hue;
import java.io.*;
import java.lang.reflect.*;
import java.security.MessageDigest;
import java.util.Arrays;

/** Standalone OLED909 3000669 diagnostic. No vendor JNI and no write operations. */
public final class PhilipsRead {
    private static final String IFACE="vendor.tpv.tpvsettingsmanager@1.0::ITPVSettingsManagerService";
    private static final String ABI_HASH="9f58ff5cc71a7dd447b2441a95749d450b09f933b172075f8ef603d4f3ce7a2d";
    private static final int GET_CONFIG_INT=2; // confirmed in both proxy and server on this build
    enum Key {
        CONFIG(577,24585), AIR(575,24586), HUE(120,16385), STYLE(688,16398),
        SUBMODE(689,16400), EXTERNAL(699,16391), HALO(695,16392), AI(1433,16424), MUSIC(1464,16450),
        IMMERSION(122,16384);
        final int tv,acfg;
        Key(int tv,int acfg){this.tv=tv;this.acfg=acfg;}
    }
    // Keep diagnostics independent of the live polling protocol.
    static Key[] statusKeys(){
        return new Key[]{Key.CONFIG,Key.AIR,Key.HUE,Key.STYLE,Key.SUBMODE,Key.EXTERNAL,Key.HALO,Key.AI,Key.MUSIC};
    }
    interface Reader {
        long read(Key key)throws Exception;
        default int currentMode(){return -1;}
    }
    static void validate(Key key,int status,long value)throws IOException {
        if(key==Key.IMMERSION&&value>10)throw new IOException("invalid immersion");
        if(status!=0)throw new IOException("status="+status);
        if(value<0||value>Integer.MAX_VALUE)throw new IOException("range");
        if((key==Key.AIR||key==Key.CONFIG||key==Key.HUE||key==Key.EXTERNAL)&&value>1)
            throw new IOException("invalid boolean");
    }
    static String snapshot(Reader reader,Key[] keys)throws Exception {
        long[] values=new long[keys.length];
        long[] us=new long[3];
        for(int pass=0;pass<3;pass++){
            long start=System.nanoTime();
            for(int i=0;i<keys.length;i++){
                long v=reader.read(keys[i]);
                validate(keys[i],0,v);
                if(pass>0&&v!=values[i])throw new IOException("unstable");
                values[i]=v;
            }
            us[pass]=(System.nanoTime()-start)/1000;
        }
        StringBuilder s=new StringBuilder("OK");
        for(int i=0;i<keys.length;i++)s.append(" ").append(keys[i].tv).append("=").append(values[i]);
        // The saved manual submode is stale while AI controls the LEDs.
        for(int i=0;i<keys.length;i++)if(keys[i]==Key.AI&&values[i]==1){
            int mode=reader.currentMode();
            if(mode>=0)s.append(" mode=").append(mode);
        }
        return s+" batch_us="+Arrays.toString(us);
    }
    private static String property(String name)throws Exception {
        return (String)Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,name);
    }
    private static void verifyDevice()throws Exception{
        if(!"3000669".equals(property("ro.build.version.incremental"))||
            !"65OLED909/12".equals(property("persist.sys.set_type"))||
            !"1".equals(property("sys.boot_completed")))throw new IOException("unknown TV or build");
        MessageDigest d=MessageDigest.getInstance("SHA-256");
        try(InputStream f=new FileInputStream("/system_ext/lib/vendor.tpv.tpvsettingsmanager@1.0.so")){
            byte[] buf=new byte[4096];int n;
            while((n=f.read(buf))>0)d.update(buf,0,n);
        }
        if(!ABI_HASH.equals(new java.math.BigInteger(1,d.digest()).toString(16)))throw new IOException("ABI mismatch");
    }
    static final class Settings implements Reader {
        final Class<?> parcel=Class.forName("android.os.HwParcel");
        final Class<?> binder=Class.forName("android.os.IHwBinder");
        final Constructor<?> create=parcel.getConstructor();
        final Method token=parcel.getMethod("writeInterfaceToken",String.class),
            index=parcel.getMethod("writeInt32",int.class),
            call=binder.getMethod("transact",int.class,parcel,parcel,int.class),
            verify=parcel.getMethod("verifySuccess"),readStatus=parcel.getMethod("readInt32"),
            readValue=parcel.getMethod("readInt64"),release=parcel.getMethod("release");
        final Object service;
        Settings()throws Exception{
            service=Class.forName("android.os.HwBinder").getMethod("getService",String.class,String.class,boolean.class)
                .invoke(null,IFACE,"default",false);
            if(!binder.isInstance(service))throw new IOException("service unavailable");
        }
        // OLED909 build 3000669 only. The optional HAL status must never
        // invalidate the independently checked native Hue switch.
        @Override public int currentMode(){
            final String iface="vendor.tpv.ambilightmanager.amb@1.0::IHAmbilightManager";
            try{
                Object hal=Class.forName("android.os.HwBinder").getMethod("getService",String.class,String.class,boolean.class)
                        .invoke(null,iface,"default",false);
                if(!binder.isInstance(hal))return -1;
                Object req=create.newInstance();
                try{
                    Object reply=create.newInstance();
                    try{
                        token.invoke(req,iface);
                        index.invoke(req,4); // AMBILIGHT_SETTING_MODE
                        call.invoke(hal,60,req,reply,0); // getConfigValue
                        verify.invoke(reply);
                        if((Integer)readStatus.invoke(reply)!=0)return -1;
                        int mode=(Integer)readStatus.invoke(reply);
                        return mode>=0&&mode<255?mode:-1;
                    }finally{release.invoke(reply);}
                }finally{release.invoke(req);}
            }catch(Exception unavailable){return -1;}
        }
        public long read(Key key)throws Exception{
            Object in=create.newInstance();
            try{
                Object out=create.newInstance();
                try{
                    token.invoke(in,IFACE);
                    index.invoke(in,key.acfg);
                    call.invoke(service,GET_CONFIG_INT,in,out,0);
                    verify.invoke(out);
                    int status=(Integer)readStatus.invoke(out);
                    if(status!=0)throw new IOException("status="+status);
                    long value=(Long)readValue.invoke(out);
                    validate(key,status,value);
                    return value;
                }finally{release.invoke(out);}
            }finally{release.invoke(in);}
        }
    }
    // Private parent pipes only. One fixed byte requests a fresh, validated snapshot.
    static void serve(Reader reader,InputStream input,PrintStream output)throws Exception{
        Key[] keys=statusKeys();
        for(int request;(request=input.read())!=-1;){
            if(request!='S')throw new IOException("invalid request");
            deadline=System.nanoTime()+5_000_000_000L;
            output.println(snapshot(reader,keys));
            armWatchdog();
            output.flush();
            if(output.checkError())throw new IOException("output closed");
        }
    }
    private static volatile long deadline;
    private static void armWatchdog(){
        deadline=System.nanoTime()+12_000_000_000L;
    }
    private static void watchSession(){
        armWatchdog();
        Thread watchdog=new Thread(()->{
            try{
                for(;;){
                    long left=deadline-System.nanoTime();
                    if(left<=0)break;
                    Thread.sleep(Math.min(1000,Math.max(1,left/1_000_000)));
                }
            }catch(InterruptedException ignored){}
            Runtime.getRuntime().halt(5);
        },"philips-expiry");
        watchdog.setDaemon(true);
        watchdog.start();
    }
    static int run(String[] args) {
        String stage="arguments";
        try {
            if(args.length!=1)throw new IllegalArgumentException();
            Key[] keys;
            switch(args[0]){
                case "immersion":keys=new Key[]{Key.IMMERSION};break;
                case "control":keys=new Key[]{Key.CONFIG}; break;
                case "air":keys=new Key[]{Key.CONFIG,Key.AIR};break;
                case "session":
                case "status":keys=statusKeys();break;
                default:throw new IllegalArgumentException();
            }
            if("session".equals(args[0]))watchSession();
            stage="device";verifyDevice();
            stage="connect";Reader reader=new Settings();
            stage="read";
            if("session".equals(args[0])){
                serve(reader,System.in,System.out);
                return 0;
            }
            String result=snapshot(reader,keys);
            System.out.println(result);
            return 0;
        }catch(Throwable failure){
            while(failure instanceof InvocationTargetException&&failure.getCause()!=null) failure=failure.getCause();
            System.err.println("UNAVAILABLE "+stage+" "+failure.getClass().getName()+
                (failure instanceof IOException?" "+failure.getMessage():""));
            return 2;
        }
    }
    public static void main(String[] args){
        try {
            Thread.setDefaultUncaughtExceptionHandler((thread,error)->Runtime.getRuntime().halt(3));
            System.exit(run(args));
        }catch(Throwable fatal){Runtime.getRuntime().halt(4);}
    }
}
