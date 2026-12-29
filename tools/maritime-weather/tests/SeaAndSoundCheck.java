import friends.maritime.WeatherSwell;
import friends.maritime.SeaEnvelope;
import friends.maritime.RangeFade;
import java.util.Arrays;

public final class SeaAndSoundCheck {
    private static void require(boolean passed) {
        if (!passed) throw new AssertionError();
    }
    public static void main(String[] args) {
        SeaEnvelope env = new SeaEnvelope();
        // Full storm, wind shadow and tide changes in a single frame.
        for(int fps : new int[]{15,30,60,144,240}) {
            env.reset();
            env.begin(0, .35, 1);
            require(env.amplitude(0,2.1)==2.1f);
            float height=2.1f;
            for (int i=1;i<=fps*24;i++) {
                float last=env.tide();
                env.begin((double)i/fps, -.4, 1.0/3);
                require(Math.abs(last-env.tide()) <= .09/fps+1e-6);
                float next=env.amplitude(0, .1);
                require(next<=height+1e-6 && height-next <=.30/fps+1e-6);
                height=next;
                env.begin((double)i/fps, .40, 1);
                require(next==env.amplitude(0, 3));
            }
            require(Math.abs(env.amplitude(0,.1)-.1)<1e-4);
            require(Math.abs(env.tide()+.4)<1e-4 && Math.abs(env.region()-1.0/3)<1e-4);
        }
        // The extra swell groups are now opt-in. Test them independently of the shipped profile.
        double[] gains = new double[172800];
        int raised = 0;
        for (int i=0; i<gains.length; i++) {
            double gain = WeatherSwell.group(i, .5);
            require(WeatherSwell.group(i,0) == 1);
            require(gain >= .919999 && gain <= 1.28);
            require(Math.abs(WeatherSwell.group(i+.05,.5)-gain) < .004);
            gains[i] = gain;
            if (gain > 1.10) raised++;
        }
        Arrays.sort(gains);
        require(gains[gains.length/2] < .95);
        require(gains[gains.length*99/100] > 1.13);
        require(raised>1000 && raised<12000);
        for (double end : new double[]{96,112,144,191,192,256,384,511,512,1024}) {
            double limit=Math.min(end,512), prev=1;
            for (double d=0; d<=1025; d+=.125) {
                double now=RangeFade.gain(d,end);
                require(0<=now && now<=prev);
                if (d<=limit*.75) require(now==1);
                if (d>=limit) require(now==0);
                prev=now;
            }
            require(RangeFade.gain(limit-.01,end)<1e-6);
        }
        for (double range : new double[]{48,64,96,128,320,512,1024}) {
            double end = Math.min(128, range);
            require(RangeFade.aircraft(0,range)==.62);
            require(RangeFade.aircraft(end*.875,range)==.31);
            require(RangeFade.aircraft(end-.001,range)<1e-6);
            require(RangeFade.aircraft(end,range)==0 && RangeFade.aircraft(129,range)==0);
        }
        require(RangeFade.aircraft(Double.NaN,128)==0);
        require(RangeFade.gain(448,512)==.5);
        require(RangeFade.gain(500,512)<.025);
        require(RangeFade.gain(511,512)<.0002);
        require(RangeFade.gain(Double.NaN,512)==0);
        require(RangeFade.gain(15,0)==0);
        System.out.printf(java.util.Locale.ROOT,
            "PASS smoothed changes at 15-240 FPS. Optional swell median %.4f, p99 %.4f, max %.4f, above 110%% %.2f%%. Audio monotonic to 512 or below.%n",
            gains[gains.length/2],gains[gains.length*99/100],gains[gains.length-1],100.0*raised/gains.length);
    }
}
