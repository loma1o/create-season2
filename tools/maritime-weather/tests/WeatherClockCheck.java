import friends.maritime.WeatherClock;
import friends.maritime.SeaShaderSource;
import java.util.zip.ZipFile;
import java.nio.charset.StandardCharsets;

public class WeatherClockCheck {
    public static void main(String[] args) throws Exception {
        Object world = new Object();
        WeatherClock.frame(world, 0, false, 10, 0, 0, 2, 0);
        WeatherClock.frame(world, 5000000000L, false, 15, 100, -100, 2, 0);
        if (WeatherClock.seconds() > 10.110001 || Math.hypot(WeatherClock.driftX(), WeatherClock.driftZ()) > 3.201)
            throw new AssertionError("stall");
        for (int i = 1; i <= 8000; i++) {
            double before = WeatherClock.seconds();
            WeatherClock.frame(world, 5000000000L + i * 10000000L, false, i < 100 ? 1 : 15 + i * .01, 100, -100, 2, 0);
            double delta = WeatherClock.seconds() - before;
            if (delta < .008999 || delta > .011001) throw new AssertionError("overspeed");
        }
        double t = WeatherClock.seconds();
        if (Math.abs(t - 95) > .001) throw new AssertionError("resync");
        WeatherClock.frame(world, 86000000000L, true, 96, 0, 0, 2, 0);
        WeatherClock.frame(world, 88000000000L, false, 96, 0, 0, 2, 0);
        if (t != WeatherClock.seconds()) throw new AssertionError("pause");
        WeatherClock.frame(new Object(), 89000000000L, false, 1, 2, 3, 2, 0);
        if (WeatherClock.seconds() != 1 || WeatherClock.driftZ() != 3) throw new AssertionError("world");
        // Replay 20 seconds of alternating stale and future positions, including AW hard resets.
        WeatherClock.frame(world, 89000000000L, false, 1, 2, 3, 2, 0);
        for (int i = 1; i <= 2000; i++) {
            double prev = WeatherClock.driftX();
            WeatherClock.frame(world, 89000000000L + i * 10000000L, false, 1 + .01 * i,
                (i / 50) % 2 == 0 ? -200 : 200, 3, 2, 0);
            {
                double step = WeatherClock.driftX() - prev;
                if (!(step >= .016999 && step <= .023001)) throw new AssertionError("wind recoil");
            }
        }
        Object transition = new Object();
        WeatherClock.frame(transition, 0, false, 1, 0, 0, 2, 0);
        WeatherClock.frame(transition, 16000000, false, 1.016, 200, 200, -8, 0);
        if(WeatherClock.driftX() <= 0 || WeatherClock.driftX() >= .045)
            throw new AssertionError("immediate cloud reversal or jump");
        for(int i=2;i<1000;i++)
            WeatherClock.frame(transition, 16000000L*i, false, 1+.016*i, 200, 200, -8, 0);
        if(WeatherClock.driftX() >= 0)throw new AssertionError("wind never reversed");
        try (ZipFile zip = new ZipFile(args[0])) {
            for (String file : new String[]{"atmospherics/clouds/cloudCoord", "atmospherics/clouds/unboundClouds", "lighting/cloudShadows", "common"}) {
                String s = new String(zip.getInputStream(zip.getEntry("shaders/lib/" + file + ".glsl")).readAllBytes(), StandardCharsets.UTF_8);
                String patched = file.equals("common") ? SeaShaderSource.patchClouds(s) : SeaShaderSource.patchWind(s);
                if (!patched.contains("FRIENDS_CLOUD_CLOCK") || !SeaShaderSource.patchWind(s+" ").equals(s+" "))
                    throw new AssertionError(file);
            }
        }
        System.out.println("PASS: wind recoil, stall, reverse correction, resync, pause, level change, cloud sources");
    }
}