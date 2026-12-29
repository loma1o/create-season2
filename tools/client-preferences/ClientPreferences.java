package friends.client.preferences;

import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.BuiltInLanguageLoader;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;

/** Applies pack defaults during FML language discovery, before mod configuration is loaded. */
public final class ClientPreferences extends BuiltInLanguageLoader {
    public ClientPreferences() {
        if (FMLEnvironment.dist.isClient()) {
            Path game = FMLPaths.GAMEDIR.get();
            migrate(game, "wover/client.json", "betterx", ClientPreferences::betterX);
            migrate(game, "fancymenu/options.txt", "fancymenu", ClientPreferences::fancyMenu);
            migrate(game, "coldsweat/client.toml", "coldsweat", ClientPreferences::coldSweat);
            migrate(game, "coldsweat/client.toml", "coldsweat-water-particles", ClientPreferences::disableWaterParticles);
            migrate(game, "coldsweat/client.toml", "coldsweat-heat-sway", ClientPreferences::disableHeatSway);
            migrate(game, "coldsweat/client.toml", "coldsweat-heat-visuals", ClientPreferences::restoreHeatVisuals);
            migrate(game, "DistantHorizons.toml", "dh-3.5-schema", ClientPreferences::upgradeDhSchema);
            migrate(game, "DistantHorizons.toml", "dh-chat-warnings", ClientPreferences::distantHorizons);
            migrate(game, "DistantHorizons.toml", "dh-single-cloud-layer",
                    text -> disableTomlSetting(text, "client.advanced.graphics.genericRendering.enableMultiLayerClouds"));
            migrate(game, "DistantHorizons.toml", "dh-lod-ssao",
                    text -> disableTomlSetting(text, "client.advanced.graphics.enableSsao"));
            // New profiles already get the same defaults from the Xaero builders.
            // Import only the old stock choices; never seed a partial Xaero file.
            String radar = "xaero/minimap/default_radar_categories_client.json";
            String zoom = "xaero/minimap/profiles/default.cfg";
            if (Files.isRegularFile(game.resolve("config").resolve(zoom)))
                migrate(game, zoom, "xaero-zoom-2", ClientPreferences::minimapZoom);
            if (Files.isRegularFile(game.resolve("config").resolve(radar)))
                migrate(game, radar, "xaero-radar-dots", ClientPreferences::minimapDots);
            migrate(game, "create_submarine-vortex.toml", "vortex-water", ClientPreferences::vortexWater);
            migrate(game, "create-client.toml", "create-factory-detail", ClientPreferences::factoryDetail);
            migrate(game, "terralith.json", "terralith-intro", ClientPreferences::terralith);
            migrate(game, "iris.properties", "complementary-r5.10", ClientPreferences::selectTestShader);
            migrate(game, "vista-client.toml", "vista-optional-video", text -> vistaVideo(game, text));
            migrate(game, "create_avionics-client.toml", "avionics-update-chat",
                    text -> disableTomlSetting(text, "announceUpdates"));
            migrate(game, "coedeposits-common.toml", "deposit-discovery-chat",
                    text -> disableTomlSetting(text, "discovery_chat"));
        }
    }

    private static void migrate(Path game, String relative, String id, UnaryOperator<String> edit) {
        Path target = game.resolve("config").resolve(relative);
        Path marker = game.resolve("config/create_friends/client-preferences-v1").resolve(id);
        if (Files.exists(marker)) return;
        try {
            boolean exists = Files.exists(target);
            Path source = exists ? target : game.resolve("configureddefaults/config").resolve(relative);
            String original = Files.readString(source);
            String updated = edit.apply(original);
            if (!exists || !original.equals(updated)) replace(target, updated);
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, "applied\n", StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        } catch (IOException | RuntimeException error) {
            System.getLogger("Create Friends").log(System.Logger.Level.WARNING,
                    "Could not migrate " + relative + ". Will retry at the next launch.", error);
        }
    }

    private static void replace(Path target, String content) throws IOException {
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), ".create-friends-", ".tmp");
        try {
            Files.writeString(temporary, content);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static String vortexWater(String text) {
        // Only migrate stock values once. Keep custom lights, resolution, caustics
        // and all per-user settings outside the three expensive defaults.
        var cfg = new TomlParser().parse(text);
        boolean changed = false;
        if ("FULL".equals(cfg.get("lights.lightResolution"))) {
            cfg.set("lights.lightResolution", "HALF");
            changed = true;
        }
        if ("ALL_RAYS".equals(cfg.get("styles.waterStyle"))) {
            cfg.set("styles.waterStyle", "NONE");
            changed = true;
        }
        if ("PLANKTON".equals(cfg.get("styles.motesStyle"))) {
            cfg.set("styles.motesStyle", "NONE");
            changed = true;
        }
        return changed ? new TomlWriter().writeToString(cfg) : text;
    }

    static String minimapZoom(String text) {
        if (Pattern.compile("(?m)^\\h*minimap_further_zoomout\\h*=\\h*true\\b").matcher(text).find()) return text;
        return text.replaceFirst("(?m)^(?<prefix>\\h*minimap_zoom\\h*=\\h*)1(?=\\h*(?:#.*)?$)", "${prefix}2");
    }

    static String minimapDots(String text) {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        JsonObject settings = root.getAsJsonObject("settingOverrides");
        // "Icons with Tab" falls back to names for unsupported modded entities.
        // Leave explicit icon mode, tracked players and all category overrides intact.
        if (settings == null || !settings.has("icons") || settings.get("icons").getAsDouble() != 1
                || !settings.has("names") || settings.get("names").getAsDouble() != 0) return text;
        settings.addProperty("icons", 0.0);
        settings.addProperty("displayNameWhenIconFails", false);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root) + "\n";
    }

    private static String selectTestShader(String text) {
        String pack = "ComplementaryReimagined_r5.10.zip";
        Properties settings = new Properties();
        try {
            settings.load(new StringReader(text));
            if (pack.equals(settings.getProperty("shaderPack")) && "true".equals(settings.getProperty("enableShaders"))) {
                return text;
            }
            settings.setProperty("shaderPack", pack);
            settings.setProperty("enableShaders", "true");
            var output = new ByteArrayOutputStream();
            settings.store(output, null);
            return output.toString(StandardCharsets.ISO_8859_1);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static String vistaVideo(Path game, String text) {
        var config = new TomlParser().parse(text);
        String key = "wave_gate.ffmpeg_enabled";
        if (Boolean.FALSE.equals(config.get(key))) return text;

        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String suffix = os.startsWith("windows") ? ".exe" : "";
        Path managed = game.resolve("vista_ffmpeg_bin");
        if (Files.isRegularFile(managed.resolve("ffmpeg" + suffix))
                && Files.isRegularFile(managed.resolve("ffprobe" + suffix))) return text;

        List<String> dirs = new ArrayList<>();
        String path = System.getenv("PATH");
        if (path != null) dirs.addAll(Arrays.asList(path.split(Pattern.quote(File.pathSeparator))));
        if (os.startsWith("mac") || os.startsWith("darwin")) dirs.addAll(List.of("/opt/homebrew/bin", "/usr/local/bin"));
        if (hasExecutable(dirs, "ffmpeg" + suffix) && hasExecutable(dirs, "ffprobe" + suffix)) return text;

        config.set(key, false);
        return new TomlWriter().writeToString(config);
    }

    private static boolean hasExecutable(List<String> directories, String executable) {
        for (String directory : directories) {
            if (directory.isBlank()) continue;
            try {
                Path candidate = Path.of(directory).resolve(executable);
                if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) return true;
            } catch (java.nio.file.InvalidPathException ignored) {
                // Vista skips malformed PATH entries when looking for its external video tools.
            }
        }
        return false;
    }

    private static String factoryDetail(String text) {
        var config = new TomlParser().parse(text);
        boolean changed=false;
        for (String key : List.of("client.fanParticleDensity", "client.filterItemRenderDistance")) {
            boolean fan=key.endsWith("Density");
            Object value=config.get(key);
            if(value==null || (value instanceof Number n && n.doubleValue()==(fan?0.5:10.0))){
                config.set(key,fan?0.30:8.0);
                changed=true;
            }
        }
        return changed?new TomlWriter().writeToString(config):text;
    }

    private static String disableTomlSetting(String text, String key) {
        var config = new TomlParser().parse(text);
        if (Boolean.FALSE.equals(config.get(key))) return text;
        config.set(key, false);
        return new TomlWriter().writeToString(config);
    }

    private static String betterX(String text) {
        JsonObject config = JsonParser.parseString(text).getAsJsonObject();
        JsonObject original = config.deepCopy();
        group(config, "internal").addProperty("did_present_welcome_screen", true);
        JsonObject general = group(config, "general");
        general.addProperty("check_for_new_versions", false);
        general.addProperty("force_betterx_world_type", false);
        general.addProperty("prefere_modrinth", false);
        group(config, "loading").addProperty("disable_experimental_warning", false);
        return original.equals(config) ? text : new GsonBuilder().setPrettyPrinting().create().toJson(config) + "\n";
    }

    private static JsonObject group(JsonObject root, String name) {
        if (!root.has(name)) root.add(name, new JsonObject());
        return root.getAsJsonObject(name);
    }

    private static String fancyMenu(String text) {
        return disableFancyOption(disableFancyOption(text, "tutorial", "show_welcome_screen"),
                "customization", "show_customization_overlay");
    }

    private static String disableFancyOption(String text, String section, String key) {
        String newline = text.contains("\r\n") ? "\r\n" : "\n";
        Matcher setting = Pattern.compile("(?m)^([ \\t]*B:" + Pattern.quote(key)
                + "[ \\t]*=[ \\t]*')(?i:true|false)('[ \\t]*;)").matcher(text);
        if (setting.find()) return setting.replaceAll("$1false$2");
        String header = "##[" + section + "]";
        String line = "B:" + key + " = 'false';";
        Matcher group = Pattern.compile("(?m)^" + Pattern.quote(header) + "[ \\t]*$").matcher(text);
        if (group.find()) return group.replaceFirst(Matcher.quoteReplacement(header + newline + line));
        return text + newline + header + newline + line + newline;
    }

    private static String restoreHeatVisuals(String text) {
        var config = new TomlParser().parse(text);
        config.set("Accessibility.Distortion Effects", true);
        for (String key : List.of("Accessibility.Heatstroke Border Opacity", "Accessibility.Heatstroke Blur Strength")) {
            if (!(config.get(key) instanceof Number value) || value.doubleValue() == 0.0) config.set(key, 1.0);
        }
        config.set("Accessibility.Heatstroke Sway Amount", 0.0);
        return new TomlWriter().writeToString(config);
    }

    private static String disableHeatSway(String text) {
        var config = new TomlParser().parse(text);
        String key = "Accessibility.Heatstroke Sway Amount";
        if (config.get(key) instanceof Number n && n.doubleValue() == 0.0) return text;
        config.set(key, 0.0);
        return new TomlWriter().writeToString(config);
    }

    private static String coldSweat(String text) {
        var config = new TomlParser().parse(text);
        String key = "Preferences.Show Water Effect";
        Number mode = config.getOrElse(key, 3);
        // 0=off, 1=particles, 2=screen, 3=both. Keep the player's particle choice.
        int water = mode.intValue() & 1;
        if (Boolean.TRUE.equals(config.get("Preferences.Celsius"))
                && config.contains(key) && mode.intValue() == water) return text;
        config.set("Preferences.Celsius", true);
        config.set(key, water);
        return new TomlWriter().writeToString(config);
    }

    private static String disableWaterParticles(String text) {
        var config = new TomlParser().parse(text);
        String key = "Preferences.Show Water Effect";
        Number mode = config.getOrElse(key, 3);
        // The player may have enabled the on-screen effect since the previous migration.
        int screenEffect = mode.intValue() & 2;
        if (config.contains(key) && mode.intValue() == screenEffect) return text;
        config.set(key, screenEffect);
        return new TomlWriter().writeToString(config);
    }

    // DH 3.5 adds five optional settings but discards a 3.3.3 config wholesale.
    // The pinned pair retains every v5 path and type. Change just the root
    // marker, leaving render distance, server ID and manual tweaks untouched.
    static String upgradeDhSchema(String text) {
        var old = new TomlParser().parse(text);
        if (!(old.get("_version") instanceof Number v) || v.intValue() != 5) return text;
        Matcher header = Pattern.compile("(?m)^\\h*_version\\h*=\\h*5(?=\\h*(?:#.*)?$)").matcher(text);
        if (!header.find()) return text;
        String out = text.substring(0, header.end() - 1) + '6' + text.substring(header.end());
        var check = new TomlParser().parse(out);
        return Integer.valueOf(6).equals(check.get("_version")) ? out : text;
    }

    private static String distantHorizons(String text) {
        var config = new TomlParser().parse(text);
        boolean changed = false;
        for (String warning : new String[] {
                "showLowMemoryWarningOnStartup", "showPoolInsufficientMemoryWarning",
                "showHighVanillaRenderDistanceWarning", "showReplayWarningOnStartup",
                "showUpdateQueueOverloadedChatWarning", "showSlowWorldGenSettingWarnings",
                "showModCompatibilityWarningsOnStartup", "showGarbageCollectorWarning",
                "showExplicitGcDisabledWarning"
        }) {
            String key = "common.logging.warning." + warning;
            if (!Boolean.FALSE.equals(config.get(key))) {
                config.set(key, false);
                changed = true;
            }
        }
        return changed ? new TomlWriter().writeToString(config) : text;
    }

    private static String terralith(String text) {
        JsonObject config = JsonParser.parseString(text).getAsJsonObject();
        JsonObject modules = group(config, "modules");
        if (modules.has("intro_message") && !modules.get("intro_message").getAsBoolean()) return text;
        modules.addProperty("intro_message", false);
        return new GsonBuilder().setPrettyPrinting().create().toJson(config) + "\n";
    }

    @Override public String name() { return "Create Friends client preferences"; }

    @Override public ModContainer loadMod(IModInfo info, ModFileScanData scanData, ModuleLayer layer) {
        return null; // No mods use this service as their language provider.
    }
}
