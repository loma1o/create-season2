package friends.russian;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;

import java.util.HashMap;
import java.util.Map;

/** Resolve exact, pinned screen labels lazily. Cached components can follow the language switch
 * even if their owner created them before the first resource reload. */
public final class ScreenText {
    private static final Map<Integer, Label> LABELS = load();

    private ScreenText() {}

    private static Map<Integer, Label> load() {
        var labels = new HashMap<Integer, Label>();
        Tables.read("screens").forEach((digest, key) -> {
            int id = Integer.parseUnsignedInt(key.substring(key.lastIndexOf('.') + 1), 16);
            labels.put(id, new Label(digest, key));
        });
        return Map.copyOf(labels);
    }

    private static final class Label {
        private final String digest;
        private final String key;
        private volatile String verified;

        Label(String digest, String key) {
            this.digest = digest;
            this.key = key;
        }

        boolean matches(String text) {
            // String.hashCode is just a cheap prefilter. Remember only a known constant.
            String cached = verified;
            if (cached != null) return cached.equals(text);
            if (!digest.equals(Tables.hash(text))) return false;
            verified = text;
            return true;
        }
    }

    public static MutableComponent label(MutableComponent original) {
        if (!(original.getContents() instanceof PlainTextContents plain)
                || !original.getSiblings().isEmpty() || original.getStyle().getInsertion() != null) return original;
        String text = plain.text();
        Label label = LABELS.get(text.hashCode());
        if (label == null || !label.matches(text)) return original;
        return Component.translatableWithFallback(label.key, text).setStyle(original.getStyle());
    }
}
