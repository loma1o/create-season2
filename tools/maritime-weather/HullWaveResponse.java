package friends.maritime;

import net.antopfr.advancedweather.weather.WeatherTypes;

public interface HullWaveResponse {
    double friends$hullGain();

    static double rainLimit(WeatherTypes weather) {
        return switch (weather) {
            case LIGHT_RAIN -> 0.55;
            case HEAVY_RAIN -> 0.70;
            default -> 1.0;
        };
    }

    static double gain(double weatherRatio) {
        double t = Math.clamp((weatherRatio - 0.08) / (0.33 - 0.08), 0.0, 1.0);
        return 0.20 + 0.80 * t * t * (3.0 - 2.0 * t);
    }
}
