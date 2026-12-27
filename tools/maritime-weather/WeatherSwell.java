package friends.maritime;

import net.antopfr.advancedweather.weather.WeatherTypes;

public final class WeatherSwell {
    /** Same three periods and phases as Sable Waves 3. Only aligned positive
     *  groups build a pronounced crest. Depth zero recovers the original sea. */
    public static double group(double seconds, double depth) {
        double packet = 0.45 * Math.sin(seconds * 0.1337)
                      + 0.33 * Math.sin(seconds * 0.0757 + 1.7)
                      + 0.22 * Math.sin(seconds * 0.048 + 4.1);
        double crest = Math.max(0.0, packet);
        return 1.0 + Math.clamp(depth, 0.0, 1.0) * (0.72 * crest * crest - 0.16);
    }

    public static double ratio(WeatherTypes weather) {
        return switch (weather) {
            case SUNNY, DENSE_FOG -> 0.06;
            case CLEAR, FOG -> 0.08;
            case MIST -> 0.10;
            case CLOUDY -> 0.14;
            case OVERCAST, SNOW -> 0.20;
            case DRIZZLE -> 0.23;
            case LIGHT_RAIN -> 0.33;
            case FREEZING_RAIN -> 0.40;
            case HEAVY_RAIN -> 0.58;
            case HAIL -> 0.62;
            case WINDY, SANDSTORM -> 0.68;
            case BLIZZARD -> 0.82;
            case THUNDERSTORM -> 1.0;
            default -> 0.0; // Called only for the Overworld.
        };
    }

    public static double amplitude(double raw, double reference, double k, double ratio,
                                   double thunder, double exposure, boolean shortWave) {
        double storm = Math.min(raw * 2.05, 0.55 / k);
        if (thunder == 1.0 || raw <= 0.0) return storm;
        double full = Math.min(2.05 * Math.min(reference, 0.35 / k), 0.55 / k);
        // Keep local wind variation while bounding the weather-specific surface and hull response.
        double strength = ratio * (0.8 + 0.2 * Math.min(1.0, raw / Math.max(reference, 1e-9)));
        if (shortWave) strength *= ratio;
        double target = full * strength * Math.sqrt(exposure);
        return target + (storm - target) * thunder;
    }
}
