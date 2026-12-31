package local.tv.hue;

/** Bounded lead on Air colours only.
 * One instance per session. Feed one final RGB16 triplet per light in order.
 * Do not predict measured samples. Guard a neutral dip during a rising handoff.
 */
final class AirLead {
    private final int[] previous, output, slope;
    private final long[] lastMotion,brakeUntil;
    // Counts of guarded lamp-frames, not visible flashes.
    int brakes, chromaGuards, greyGuards;
    private final long[] holdUntil;
    private final double strength;
    private long last, neutralExitUntil;
    private boolean started, fromMeasured;

    AirLead(int lights, double strength) {
        this.strength = strength;
        previous = new int[lights * 3];
        output = new int[lights * 3];
        holdUntil = new long[lights];
        slope=new int[lights];lastMotion=new long[lights];brakeUntil=new long[lights];
    }
    void reset() {started = false;}
    void apply(long us, boolean measured, int[][] pixels) {
        apply(us,measured,false,pixels);
    }
    void apply(long us, boolean measured, boolean risingBlend, int[][] pixels) {
        long dt = us - last;
        boolean reset = !started || dt < 20000 || dt > 80000;
        if(reset) neutralExitUntil=0;
        else if(fromMeasured && !measured) neutralExitUntil=us+500000;
        for (int i=0; i<pixels.length; i++) {
            int k=3*i;
            int[] p=pixels[i];
            int hi=Math.max(p[0],Math.max(p[1],p[2]));
            int oldHi=Math.max(previous[k],Math.max(previous[k+1],previous[k+2]));
            if(reset||hi==0||measured||fromMeasured){
                slope[i]=0;lastMotion[i]=brakeUntil[i]=0;
            }
            if (reset || hi==0 || (measured && !risingBlend)) {
                holdUntil[i]=0;
                for(int c=0;c<3;c++) previous[k+c]=output[k+c]=p[c];
                continue;
            }
            // Prevent a brief return to the near-neutral Air floor when leaving shadows.
            int lo=Math.min(p[0],Math.min(p[1],p[2]));
            if (fromMeasured && holdUntil[i]==0 && oldHi>1536 && hi<oldHi && hi-lo<=Math.max(48,hi/10)) holdUntil[i]=us+75000;
            if (us<holdUntil[i] && hi<oldHi && hi-lo<=Math.max(48,hi/10)) {
                for(int c=0;c<3;c++) p[c]=output[k+c];
                continue;
            }
            // The difference between profiles (or across a held frame) is
            // not a velocity. Start prediction with two actual Air samples.
            boolean restart=fromMeasured||holdUntil[i]!=0;
            holdUntil[i]=0;
            if(measured||restart) {
                for(int c=0;c<3;c++) previous[k+c]=output[k+c]=p[c];
                continue;
            }
            // Predict the peak only. Extrapolating R, G and B independently
            // can invent orange and purple on a green-to-grey cut.
            int step=hi-oldHi;
            int speed=Math.abs(step);
            double gain=strength * Math.min(1,40000.0/dt)
                * Math.min(1, Math.max(0,(speed-1024)/3072.0))
                * Math.min(1, Math.max(0,(32768-speed)/12288.0));
            // A recent change of direction is a poor predictor of the
            // next frame. Pass real movement through, without a delayed
            // echo from the preceding extrapolation. Ignore small noise.
            if(speed>=1024){
                if(us-lastMotion[i]<=120000 && ((step>0&&slope[i]<0)||(step<0&&slope[i]>0))){
                    brakeUntil[i]=us+120000;
                    brakes++;
                }
                lastMotion[i]=us;slope[i]=step;
            }
            if(us<brakeUntil[i]){
                for(int c=0;c<3;c++) previous[k+c]=output[k+c]=p[c];
                continue;
            }
            int oldLo=Math.min(previous[k],Math.min(previous[k+1],previous[k+2]));
            int lastPeak=Math.max(output[k],Math.max(output[k+1],output[k+2]));
            double chroma=0, mix=0;
            if(oldHi>0){
                double ratio=(double)hi/oldHi;
                boolean sharedPeak=false;
                for(int c=0;c<3;c++){
                    chroma=Math.max(chroma,Math.abs(p[c]-previous[k+c]*ratio));
                    if(p[c]==hi && previous[k+c]==oldHi)sharedPeak=true;
                }
                chroma/=hi;
                // Colour changes are poor evidence of a brightness trend.
                // Keep the new peak, ease only related saturated tones for
                // one tick. Never trail an old colour into grey or black.
                if(chroma>.02){
                    chromaGuards++;
                    gain*=Math.max(0,(.08-chroma)/.06);
                    if(sharedPeak && hi>=4096 && oldHi>=4096 &&
                       lo*5<hi*4 && oldLo*5<oldHi*4 &&
                       hi<=oldHi*2 && oldHi<=hi*2)
                        mix=.2*Math.min(1,(chroma-.02)/.06);
                }
            }
            boolean grey=lo*5>=hi*4;
            int offset=(int)Math.round(Math.max(-Math.min(21845,hi*.5),Math.min(21845,step*gain)));
            // A grey Air ramp can slow abruptly just before the Measured
            // highlight adjustment. Cap its lead, including warm greys.
            // Retain full response when the input starts at true zero.
            if(grey && oldHi>0 && step>0){
                int limit=us<neutralExitUntil?768:1536;
                if(offset>limit){offset=limit;greyGuards++;}
            }
            int target=Math.min(65535,hi+offset);
            if(chroma<=.02){
                // If the ramp slows, let the input catch up. Clear the
                // lead on a plateau rather than retaining stale colour.
                if(step>0 && target<lastPeak)
                    target=grey?lastPeak:hi+(int)Math.round((lastPeak-hi)*.88);
                if(step<0 && target>lastPeak)
                    target=hi+(int)Math.round((lastPeak-hi)*.88);
                if(step==0 && Math.abs(lastPeak-hi)>800)
                    target=hi+(int)Math.round((lastPeak-hi)*.45);
            }
            double currentShare=(1-mix)*target/hi;
            double priorShare=mix==0?0:mix*target/oldHi;
            for(int c=0;c<3;c++){
                int x=p[c];
                int y=(int)Math.round(x*currentShare+previous[k+c]*priorShare);
                previous[k+c]=x;
                output[k+c]=p[c]=y;
            }
        }
        last=us;
        started=true;
        fromMeasured=measured;
    }
}
