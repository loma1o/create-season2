import friends.maritime.WeatherSwell;
import friends.maritime.RangeFade;
import java.util.Arrays;

public final class SeaAndSoundCheck {
    private static void require(boolean passed) {
        if (!passed) throw new AssertionError();
    }
    public static void main(String[] args) {
        // Several day and lunar cycles. Check the coefficient, not absolute
        // sea state (also affected by fetch, weather, tides and steepness).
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
        require(RangeFade.gain(448,512)==.5);
        require(RangeFade.gain(500,512)<.025);
        require(RangeFade.gain(511,512)<.0002);
        require(RangeFade.gain(Double.NaN,512)==0);
        require(RangeFade.gain(15,0)==0);
        System.out.printf(java.util.Locale.ROOT,
            "PASS waves median %.4f, p99 %.4f, max %.4f, above 110%% %.2f%%. Audio monotonic to 512 or below.%n",
            gains[gains.length/2],gains[gains.length*99/100],gains[gains.length-1],100.0*raised/gains.length);
    }
}
