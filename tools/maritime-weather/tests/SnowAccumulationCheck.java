import friends.maritime.SnowAccumulation;
import net.antopfr.advancedweather.weather.WeatherTypes;

public class SnowAccumulationCheck {
    private static int cases;
    private static void equal(double actual, double expected, String description) {
        if (Math.abs(actual-expected)>1e-8) throw new AssertionError(description+": "+actual);
        cases++;
    }
    public static void main(String[] args) {
        for (var weather : WeatherTypes.values()) {
            boolean falling=SnowAccumulation.falling(weather);
            boolean expected=weather==WeatherTypes.SNOW || weather==WeatherTypes.BLIZZARD;
            equal(SnowAccumulation.next(0,31,31,40,falling), expected?4:0,"clean hull in "+weather);
            equal(SnowAccumulation.next(8,31,31,40,falling), expected?12:8,"existing snow in "+weather);
        }
        equal(SnowAccumulation.next(8,0,31,40,true),8,"shelter stops new snow");
        equal(SnowAccumulation.next(8,31,3,40,false),3,"seasonal thaw while clear");
        equal(SnowAccumulation.next(8,31,0,40,false),0,"complete thaw");
        equal(SnowAccumulation.next(8,31,31,0,true),8,"same tick");
        equal(SnowAccumulation.next(8,31,31,-1,true),8,"clock rewind");
        equal(SnowAccumulation.next(8,31,31,1000,true),12,"bounded rescan growth");
        double density=0;
        for (int tick=0;tick<600;tick+=12) density=SnowAccumulation.next(density,31,31,12,false);
        equal(density,0,"repeated clear scans with old ground snow and wind");
        density=SnowAccumulation.next(density,31,31,40,true);
        for (int tick=0;tick<600;tick+=12) density=SnowAccumulation.next(density,31,31,12,false);
        equal(density,4,"clear preserves snowfall history without adding");
        System.out.println("PASS: "+cases+" accumulation cases with shipped helper; no game/world");
    }
}
