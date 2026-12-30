package friends.controls;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

public final class LayoutCheck {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static KeyMapping key(String id, String input) {
        String[] parts = input.split(":");
        return new KeyMapping(id, KeyConflictContext.IN_GAME, parts.length == 2 ? KeyModifier.valueOf(parts[1]) : KeyModifier.NONE,
                InputConstants.getKey(parts[0]), "test.layout");
    }

    public static void main(String[] args) throws Exception {
        Path game = Files.createDirectories(Path.of(args[0]));
        var mappings = new ArrayList<KeyMapping>();
        var nativeRows = new ArrayList<LayoutMigration.Binding>();
        for (String line : Files.readAllLines(Path.of(args[1]))) {
            if (line.startsWith("id\t") || line.isBlank()) continue;
            String[] parts = line.split("\t", -1);
            String id = parts[0], nativeKey = parts[1];
            mappings.add(key(id, nativeKey));
            nativeRows.add(new LayoutMigration.Binding(id, nativeKey, nativeKey));
        }
        var all = mappings.toArray(KeyMapping[]::new);
        var rules = LayoutMigration.rules();
        var plan = LayoutMigration.plan(rules, nativeRows);
        check(all.length == 456, "Pinned native fixture count");
        check(plan.changed().size() == rules.size(), "All reviewed native mappings eligible: " + plan.report());
        check(plan.changed().values().stream().noneMatch(v -> v.contains("unknown")), "No unbinding");
        check(plan.changed().keySet().stream().noneMatch(id -> id.startsWith("key.hotbar") || id.startsWith("key.let_it_walk") || id.startsWith("key.bookofdragons") || id.startsWith("key.personality")), "Preserve vanilla, pilot, dragon, posture mappings");
        var options = game.resolve("options.txt");
        StringBuilder saved = new StringBuilder("gamma:0.73\r\nunknownModOption:yes\r\n");
        for (var b : nativeRows) saved.append("key_").append(b.id()).append(':').append(b.current()).append("\r\n");
        saved.append("key_test.typewriter.capture:key.keyboard.k\r\n");
        Files.writeString(options, saved);
        var files = new ControlFiles(options);
        Files.createDirectories(files.folder());
        Files.writeString(files.folder().resolve("controls-v4.applied"), "native-defaults-v4\n");
        var customized = allMap(all, "key.appleseed.diet");
        customized.setKeyModifierAndCode(KeyModifier.ALT, InputConstants.getKey("key.keyboard.f10"));
        var occupied = allMap(all, "key.jade.config");
        occupied.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.getKey("key.keyboard.f6"));
        String initial = saved.toString().replace("key_key.appleseed.diet:key.keyboard.b", "key_key.appleseed.diet:key.keyboard.f10:ALT")
                .replace("key_key.jade.config:key.keyboard.keypad.0", "key_key.jade.config:key.keyboard.f6");
        Files.writeString(options, initial);
        LayoutMigration.install(options, all);
        check(files.layoutApplied(), "One-time V5 marker");
        String actual = Files.readString(options);
        var changed = new java.util.HashMap<>(plan.changed());
        changed.remove("key.appleseed.diet");
        changed.remove("key.curios.open.desc");
        check(actual.equals(ControlFiles.rewrite(initial, changed)), "Exactly eligible assignments changed; unrelated lines and typewriter untouched");
        check(Files.readString(files.folder().resolve("controls-v5.before.txt")).equals(ControlFiles.keyLines(initial)), "Backup");
        check(Files.readString(files.folder().resolve("controls-v5.layout.tsv")).contains("occupied-preserved"), "Blocked custom target logged");
        check(customized.getKeyModifier() == KeyModifier.ALT, "Custom binding retained");
        LayoutMigration.install(options, all);
        check(Files.readString(options).equals(actual), "No repeated migration");
        System.out.println("PASS " + all.length + " mappings, " + rules.size() + " reviewed, " + changed.size() + " applied, custom/occupied/typewriter preserved, no unbindings");
    }

    private static KeyMapping allMap(KeyMapping[] mappings, String id) {
        for (var mapping : mappings) if (mapping.getName().equals(id)) return mapping;
        throw new AssertionError(id);
    }
}
