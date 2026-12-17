import friends.maritime.WeatherClock;
import friends.maritime.SeaShaderSource;
import java.util.zip.ZipFile;
import java.nio.charset.StandardCharsets;

public class WeatherClockCheck {
    public static void main(String[] args) throws Exception {
        Object world = new Object();
        WeatherClock.frame(world, 0, false, 10);
        WeatherClock.frame(world, 5000000000L, false, 15);
        if (WeatherClock.seconds() > 10.110001 || Math.abs(WeatherClock.cloudSeconds() - .1) > 1e-8)
            throw new AssertionError("stall");
        for (int i = 1; i <= 8000; i++) {
            double before = WeatherClock.seconds();
            double cloudsBefore = WeatherClock.cloudSeconds();
            WeatherClock.frame(world, 5000000000L + i * 10000000L, false, i < 100 ? 1 : 15 + i * .01);
            double delta = WeatherClock.seconds() - before;
            if (delta < .008999 || delta > .011001) throw new AssertionError("wave overspeed");
            if (Math.abs(WeatherClock.cloudSeconds() - cloudsBefore - .01) > 1e-8)
                throw new AssertionError("world time jumps changed cloud motion");
        }
        double t = WeatherClock.seconds(), clouds = WeatherClock.cloudSeconds();
        if (Math.abs(t - 95) > .001) throw new AssertionError("wave resync");
        WeatherClock.frame(world, 86000000000L, true, 96);
        WeatherClock.frame(world, 88000000000L, false, 96);
        if (t != WeatherClock.seconds() || clouds != WeatherClock.cloudSeconds()) throw new AssertionError("pause");
        WeatherClock.frame(new Object(), 89000000000L, false, 200);
        if (WeatherClock.seconds() != 200 || WeatherClock.cloudSeconds() != 0) throw new AssertionError("world");
        try (ZipFile zip = new ZipFile(args[0])) {
            for (String file : new String[]{"atmospherics/clouds/cloudCoord", "atmospherics/clouds/unboundClouds", "lighting/cloudShadows", "common"}) {
                String s = new String(zip.getInputStream(zip.getEntry("shaders/lib/" + file + ".glsl")).readAllBytes(), StandardCharsets.UTF_8);
                String patched = file.equals("common") ? SeaShaderSource.patchClouds(s) : SeaShaderSource.patchWind(s);
                if (!patched.contains("FRIENDS_CLOUD_CLOCK") || !SeaShaderSource.patchWind(s+" ").equals(s+" "))
                    throw new AssertionError(file);
            }
        }
        System.out.println("PASS: independent cloud motion, wave resync, pause, level change and shader sources");
    }
}