package friends.maritime;

import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

@Mod("friends_maritime_weather")
public final class MaritimeWeather {
    public MaritimeWeather(net.neoforged.fml.ModContainer container,net.neoforged.bus.api.IEventBus bus) {
        FishingDisplay.register(bus);
        bus.addListener(InstrumentLink::register);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, SeaVisualConfig.SPEC,
                "friends-maritime-weather-client.toml");
        // COMMON configs load after mod construction. Preserve local tuning in existing profiles.
        applyClimate(FMLPaths.CONFIGDIR.get().resolve("coldsweat"));
    }

    static void applyClimate(Path folder) {
        Path rainMarker = folder.resolve(".friends-season2-rain-v1");
        Path warmthMarker = folder.resolve(".friends-season2-climate-v3");
        Path thermostatMarker = folder.resolve(".friends-season2-thermostat-v1");
        boolean rainPending = !Files.exists(rainMarker);
        boolean warmthPending = !Files.exists(warmthMarker);
        boolean thermostatPending = !Files.exists(thermostatMarker);
        if (!rainPending && !warmthPending && !thermostatPending) return;
        try {
            Files.createDirectories(folder);
            Path file = folder.resolve("world.toml");
            var config = new TomlParser().parse(Files.exists(file) ? Files.readString(file) : "");
            record Setting(String name, double stock, double season) {}
            boolean changed = false;
            // Migrate once. Administrators may return either block to redstone control later.
            if (thermostatPending) for (String source : List.of("Hearth","Boiler")) {
                var key = List.of("Thermal Sources",source,"Automatic "+source);
                Object value = config.get(key);
                if (value == null || Boolean.FALSE.equals(value)) {
                    config.set(key, true);
                    changed = true;
                }
            }
            if (rainPending) for (var setting : List.of(new Setting("Dryoff Speed", 0.0015, 0.003),
                                       new Setting("Rain Soak Speed", 0.0125, 0.00625),
                                       new Setting("Max Rain Soak", 0.2, 0.15))) {
                var key = List.of("Blocks", setting.name());
                Object value = config.get(key);
                if (value == null || value instanceof Number number && number.doubleValue() == setting.stock()) {
                    config.set(key, setting.season());
                    changed = true;
                }
            }
            if (warmthPending) {
                boolean previousClimate = Files.exists(folder.resolve(".friends-season2-climate-v2"));
                boolean trial = Files.exists(folder.resolve(".friends-season2-warmth-v1"));
                // Cold Sweat interpolates between the three phases and the next season. 1 MC = 25 C.
                if (!previousClimate) {
                    changed |= setSeason(config, "Summer", trial ? List.of(0.55, 0.75, 0.55) : List.of(0.4, 0.6, 0.4),
                            List.of(0.24, 0.28, 0.24));
                    changed |= setSeason(config, "Autumn", List.of(0.2, 0.0, -0.2), List.of(0.12, -0.04, -0.32));
                }
                var spring = trial ? List.of(-0.10, 0.18, 0.36) : List.of(-0.2, 0.0, 0.2);
                // Late winter interpolates toward the first spring value.
                changed |= setSeason(config, "Spring", previousClimate ? List.of(-0.28, 0.0, 0.08) : spring,
                        List.of(-0.84, 0.0, 0.08));
                changed |= setSeason(config, "Winter",
                        previousClimate ? List.of(-0.60, -0.72, -0.60) : List.of(-0.4, -0.6, -0.4),
                        List.of(-0.88, -0.92, -0.88));
            }
            if (changed) {
                Path tmp = Files.createTempFile(folder, "friends-rain-", ".tmp");
                try {
                    Files.writeString(tmp, new TomlWriter().writeToString(config));
                    try {
                        Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException e) {
                        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                    }
                } finally {
                    Files.deleteIfExists(tmp);
                }
            }
            if (rainPending) Files.writeString(rainMarker, "1\n");
            if (warmthPending) Files.writeString(warmthMarker, "1\n");
            if (thermostatPending) Files.writeString(thermostatMarker, "1\n");
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().warn("Could not apply the season's Cold Sweat settings", e);
        }
    }

    private static boolean setSeason(com.electronwill.nightconfig.core.Config config, String season,
                                     List<Double> stock, List<Double> offsets) {
        var key = List.of("Compatibility", "Seasons", season);
        Object value = config.get(key);
        if (value != null && (!(value instanceof List<?> parts) || parts.size() != stock.size()
                || !parts.stream().allMatch(Number.class::isInstance)
                || !parts.stream().map(part -> ((Number) part).doubleValue()).toList().equals(stock))) return false;
        config.set(key, offsets);
        return true;
    }
}
