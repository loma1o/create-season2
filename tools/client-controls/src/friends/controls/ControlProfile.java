package friends.controls;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pure decision logic. No dependency on a running game or on optional mods. */
public final class ControlProfile {
    public static final String NONE = "key.keyboard.unknown";

    public enum Installation { NEW, V1, V2, V3 }
    public record Rule(String group, String scope, String id, String original, String target, String v2, String previous) {}
    public record Binding(String id, String builtin, String current, boolean saved) {}
    public record Decision(Map<String, String> defaults, Map<String, String> changes,
                           List<String> unexpected) {}

    private final Map<String, Rule> rules;

    private ControlProfile(Map<String, Rule> rules) {
        this.rules = Map.copyOf(rules);
    }

    private static String expand(String shortName) throws IOException {
        if (shortName.equals("-")) return NONE;
        if (!shortName.matches("[a-z0-9.]+(:(ALT|CONTROL|SHIFT))?")) {
            throw new IOException("Invalid key " + shortName);
        }
        return (shortName.startsWith("mouse.") ? "key." : "key.keyboard.") + shortName;
    }

    public static ControlProfile load() throws IOException {
        InputStream resource = ControlProfile.class.getResourceAsStream("profile.tsv");
        if (resource == null) throw new IOException("Missing profile.tsv");
        Map<String, Rule> rules = new LinkedHashMap<>();
        Map<String, String> unique = new HashMap<>();
        try (var reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] columns = line.split("\t", -1);
                if (columns.length != 7) throw new IOException("Invalid control row " + line);
                var rule = new Rule(columns[0], columns[1], columns[2], expand(columns[3]),
                        expand(columns[4]), expand(columns[5]), expand(columns[6]));
                if (!Set.of("world", "pilot", "screen", "context").contains(rule.scope())
                        || rules.putIfAbsent(rule.id(), rule) != null) {
                    throw new IOException("Invalid or duplicate action " + rule.id());
                }
                if ((rule.scope().equals("world") || rule.scope().equals("pilot")) && !NONE.equals(rule.target())) {
                    String previous = unique.putIfAbsent(rule.scope() + "/" + rule.target(), rule.id());
                    if (previous != null) throw new IOException("Duplicate shortcut " + previous + " / " + rule.id());
                }
            }
        }
        if (rules.isEmpty()) throw new IOException("Empty control profile");
        return new ControlProfile(rules);
    }

    Map<String, Rule> rules() {
        return rules;
    }

    public Decision decide(List<Binding> bindings, Installation installation) {
        Map<String, String> defaults = new LinkedHashMap<>();
        Map<String, String> changes = new LinkedHashMap<>();
        List<String> unexpected = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Set<String> duplicate = new HashSet<>();
        for (Binding b : bindings) {
            if (!seen.add(b.id())) duplicate.add(b.id());
        }
        // A shared physical key does not imply a shared action. The native handlers
        // check the held item, screen or vehicle. Never turn a collision into NONE.
        for (Binding b : bindings) {
            Rule r = rules.get(b.id());
            if (r == null) continue;
            if (duplicate.contains(b.id()) || !(b.builtin().equals(r.original())
                    || b.builtin().equals(r.target()) || b.builtin().equals(r.v2()))) {
                unexpected.add(b.id());
                continue;
            }
            defaults.put(b.id(), r.target());
            if (b.current().equals(r.target())) continue;
            Installation from = b.saved() ? installation : Installation.NEW;
            // Earlier versions cleared bindings if *any* other mod shared their
            // physical key. Repair these empty slots on migration only.
            boolean automatic = switch (from) {
                case NEW -> b.current().equals(r.original());
                case V1 -> b.current().equals(r.previous()) || b.current().equals(NONE);
                case V2 -> b.current().equals(r.v2()) || b.current().equals(NONE);
                case V3 -> false;
            };
            if (automatic) changes.put(b.id(), r.target());
        }
        return new Decision(defaults, changes, unexpected);
    }
}
