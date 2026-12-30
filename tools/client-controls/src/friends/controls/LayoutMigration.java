package friends.controls;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;

final class LayoutMigration {
    private static final System.Logger LOG = System.getLogger("Create Friends Controls");
    record Rule(String id, String nativeKey, String target, Set<String> allowed) {}
    record Binding(String id, String nativeKey, String current) {}
    record Plan(Map<String, String> changed, String report) {}

    private LayoutMigration() {}

    static List<Rule> rules() throws IOException {
        var stream = LayoutMigration.class.getResourceAsStream("/friends/controls/layout-v5.tsv");
        if (stream == null) throw new IOException("Missing context layout");
        var rows = new ArrayList<Rule>();
        var ids = new java.util.HashSet<String>();
        var targets = new java.util.HashSet<String>();
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split("\t", -1);
                if (fields.length < 3 || fields.length > 4 || !ids.add(fields[0]) || !targets.add(fields[2])
                        || fields[2].contains("unknown") || fields[1].equals(fields[2])) throw new IOException("Invalid layout: " + line);
                Set<String> allowed = fields.length == 4 && !fields[3].isBlank() ? Set.of(fields[3].split(",")) : Set.of();
                rows.add(new Rule(fields[0], fields[1], fields[2], allowed));
            }
        }
        return List.copyOf(rows);
    }

    static Plan plan(List<Rule> rules, List<Binding> bindings) {
        var byId = new HashMap<String, List<Binding>>();
        for (var b : bindings) byId.computeIfAbsent(b.id(), k -> new ArrayList<>()).add(b);
        var changed = new LinkedHashMap<String, String>();
        var report = new StringBuilder("id\tnative\tbefore\ttarget\tresult\n");
        for (var rule : rules) {
            var matches = byId.getOrDefault(rule.id(), List.of());
            String result;
            String before = matches.size() == 1 ? matches.getFirst().current() : "";
            if (matches.size() != 1) result = "missing-or-duplicate";
            else if (!matches.getFirst().nativeKey().equals(rule.nativeKey())) result = "upstream-changed";
            else if (!before.equals(rule.nativeKey())) result = "personal-binding-preserved";
            else {
                boolean occupied = bindings.stream().anyMatch(b -> !b.id().equals(rule.id()) && b.current().equals(rule.target())
                        && !(rule.allowed().contains(b.id()) && b.nativeKey().equals(b.current())));
                if (occupied) result = "occupied-preserved";
                else {
                    changed.put(rule.id(), rule.target());
                    result = "changed";
                }
            }
            report.append(rule.id()).append('\t').append(rule.nativeKey()).append('\t').append(before)
                    .append('\t').append(rule.target()).append('\t').append(result).append('\n');
        }
        return new Plan(Map.copyOf(changed), report.toString());
    }

    private static String text(InputConstants.Key key, KeyModifier modifier) {
        return key.getName() + (modifier == KeyModifier.NONE || modifier.matches(key) ? "" : ":" + modifier.name());
    }

    private static void set(KeyMapping mapping, String value) {
        String[] parts = value.split(":", -1);
        mapping.setKeyModifierAndCode(parts.length == 2 ? KeyModifier.valueOf(parts[1]) : KeyModifier.NONE, InputConstants.getKey(parts[0]));
    }

    static void install(Path options, KeyMapping[] keys) {
        var before = new LinkedHashMap<KeyMapping, String>();
        try {
            var files = new ControlFiles(options);
            if (keys.length == 0 || !files.applied() || files.layoutApplied()) return;
            var snapshot = files.snapshot();
            if (!snapshot.exists()) return;
            var rows = new ArrayList<Binding>();
            for (var mapping : keys) rows.add(new Binding(mapping.getName(), text(mapping.getDefaultKey(), mapping.getDefaultKeyModifier()),
                    text(mapping.getKey(), mapping.getKeyModifier())));
            var plan = plan(rules(), rows);
            for (var mapping : keys) {
                String desired = plan.changed().get(mapping.getName());
                if (desired == null) continue;
                before.put(mapping, text(mapping.getKey(), mapping.getKeyModifier()));
                set(mapping, desired);
                if (!text(mapping.getKey(), mapping.getKeyModifier()).equals(desired)) throw new IOException("Binding rejected: " + mapping.getName());
            }
            KeyMapping.resetMapping();
            files.applyLayout(snapshot, plan.changed(), plan.report());
            LOG.log(System.Logger.Level.INFO, "Context layout V5: {0} native bindings changed; other bindings kept", before.size());
        } catch (IOException | RuntimeException error) {
            try {
                before.forEach(LayoutMigration::set);
                KeyMapping.resetMapping();
            } catch (RuntimeException restore) { error.addSuppressed(restore); }
            LOG.log(System.Logger.Level.WARNING, "Could not apply context layout V5", error);
        }
    }
}
