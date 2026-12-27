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

    public enum Installation { NEW, V1, V2 }
    public record Rule(String group, String scope, String id, String original, String target, String previous) {
        boolean revised() { return !previous.equals(target); }
    }
    public record Binding(String id, String builtin, String current, boolean saved) {}
    public record Decision(Map<String, String> defaults, Map<String, String> changes,
                           List<String> blocked, List<String> unexpected) {}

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
                if (columns.length != 5 && columns.length != 6) throw new IOException("Invalid control row " + line);
                var rule = new Rule(columns[0], columns[1], columns[2], expand(columns[3]),
                        expand(columns[4]), expand(columns[columns.length - 1]));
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

    private static String base(String key) {
        int suffix = key.indexOf(':');
        return suffix < 0 ? key : key.substring(0, suffix);
    }

    public Decision decide(List<Binding> bindings, Installation installation) {
        Map<String, String> defaults = new LinkedHashMap<>();
        Map<String, String> changes = new LinkedHashMap<>();
        List<String> blocked = new ArrayList<>();
        List<String> unexpected = new ArrayList<>();
        Set<String> occupied = new HashSet<>();
        Set<String> preserved = new HashSet<>();
        Set<String> seen = new HashSet<>();
        Set<String> duplicate = new HashSet<>();
        for (Binding b : bindings) {
            if (!seen.add(b.id())) duplicate.add(b.id());
        }
        // Decide from the original registry snapshot, never from intermediate remaps.
        // An unknown key handler can read raw GLFW codes and ignore NeoForge modifiers.
        for (Binding b : bindings) {
            Rule r = rules.get(b.id());
            boolean known = r != null && !duplicate.contains(b.id())
                    && (b.builtin().equals(r.original()) || b.builtin().equals(r.target()));
            if (known) {
                defaults.put(b.id(), r.target());
            } else if (r != null) {
                unexpected.add(b.id());
            }
            // Only a binding still at its exact old pack default may move on upgrade.
            // Returning to a mod's upstream default by hand counts as a personal choice.
            boolean personal = !known || switch (b.saved() ? installation : Installation.NEW) {
                case NEW -> !b.current().equals(r.original());
                case V1 -> !r.revised() || !b.current().equals(r.previous());
                case V2 -> true;
            };
            if (personal) {
                preserved.add(b.id());
                // A user who already chose the new key keeps it, including its paired Alt action.
                if (!NONE.equals(b.current()) && (!known || !b.current().equals(r.target()))) {
                    occupied.add(base(b.current()));
                }
            }
        }
        for (Binding b : bindings) {
            if (preserved.contains(b.id())) continue;
            Rule r = rules.get(b.id());
            String next = r.target();
            // A physical key may be polled even if its NeoForge shortcut has a modifier.
            if (!NONE.equals(next) && occupied.contains(base(next))
                    && !r.group().equals("Vanilla") && (r.scope().equals("world") || r.revised())) {
                blocked.add(b.id());
                // Keep a working v1 shortcut when someone already uses the new key.
                if (installation == Installation.V1 && b.saved()) continue;
                next = NONE;
            }
            if (!next.equals(b.current())) changes.put(b.id(), next);
        }
        return new Decision(defaults, changes, blocked, unexpected);
    }
}
