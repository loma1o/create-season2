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
    public MaritimeWeather(net.neoforged.fml.ModContainer container, net.neoforged.bus.api.IEventBus modBus) {
        SnowAttachments.TYPES.register(modBus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, SeaVisualConfig.SPEC,
                "friends-maritime-weather-client.toml");
        // COMMON configs load after mod construction. Preserve local tuning in existing profiles.
        Path folder = FMLPaths.CONFIGDIR.get().resolve("coldsweat");
        Path marker = folder.resolve(".friends-season2-rain-v1");
        if (Files.exists(marker)) return;
        try {
            Files.createDirectories(folder);
            Path file = folder.resolve("world.toml");
            var config = new TomlParser().parse(Files.exists(file) ? Files.readString(file) : "");
            record Setting(String name, double stock, double season) {}
            boolean changed = false;
            for (var setting : List.of(new Setting("Dryoff Speed", 0.0015, 0.003),
                                       new Setting("Rain Soak Speed", 0.0125, 0.00625),
                                       new Setting("Max Rain Soak", 0.2, 0.15))) {
                var key = List.of("Blocks", setting.name());
                Object value = config.get(key);
                if (value == null || value instanceof Number number && number.doubleValue() == setting.stock()) {
                    config.set(key, setting.season());
                    changed = true;
                }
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
            Files.writeString(marker, "1\n");
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().warn("Could not apply the season's Cold Sweat rain settings", e);
        }
    }
}
