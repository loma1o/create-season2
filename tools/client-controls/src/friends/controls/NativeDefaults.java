package friends.controls;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A snapshot of actual registered mappings; the historical layout table is not a source of defaults. */
final class NativeDefaults {
    record Binding(String id, String declared, String serialized, String category, String context) {}
    record Plan(Map<String, String> bindings, Set<String> divergentIds, String manifest) {}

    private NativeDefaults() {}

    static Plan plan(List<Binding> nativeBindings) {
        var bindings = new LinkedHashMap<String, String>();
        var divergent = new LinkedHashSet<String>();
        var manifest = new StringBuilder("id\tdefault\tcategory\tcontext\tserialized\n");
        for (Binding b : nativeBindings) {
            String prior = bindings.put(b.id(), b.serialized());
            if (prior != null && !prior.equals(b.serialized())) divergent.add(b.id());
            manifest.append(tsv(b.id())).append('\t').append(tsv(b.declared())).append('\t')
                    .append(tsv(b.category())).append('\t').append(tsv(b.context())).append('\t')
                    .append(tsv(b.serialized())).append('\n');
        }
        return new Plan(Collections.unmodifiableMap(bindings), Collections.unmodifiableSet(divergent), manifest.toString());
    }

    private static String tsv(String value) {
        return value.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "\\r").replace("\n", "\\n");
    }
}
