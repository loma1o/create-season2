package friends.maritime;

import net.antopfr.advancedweather.weather.WeatherTypes;

public final class SnowAccumulation {
    public static boolean falling(WeatherTypes weather) {
        return weather == WeatherTypes.SNOW || weather == WeatherTypes.BLIZZARD;
    }

    /** Existing cover persists in clear weather; only active snowfall can add grains. */
    public static double next(double previous, int requested, int seasonalLimit, long elapsed, boolean falling) {
        int fresh = falling ? requested : 0;
        return Math.min(seasonalLimit,
                Math.max(previous, Math.min(fresh, previous + Math.clamp(elapsed, 0, 40) / 10.0)));
    }
}
