package friends.controls;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

record ControlFiles(Path options, Path folder) {
    private static final String APPLIED = "native-defaults-v4\n";

    ControlFiles(Path options) {
        this(options.toAbsolutePath(), options.toAbsolutePath().getParent().resolve("config/create_friends"));
    }

    record Snapshot(boolean exists, String content) {}
    private record Line(String text, String separator) {
        String id() {
            int colon = text.indexOf(':');
            return text.startsWith("key_") && colon >= 5 ? text.substring(4, colon) : null;
        }
    }

    private Path marker() { return folder.resolve("controls-v4.applied"); }
    private Path backup() { return folder.resolve("controls-v4.before.txt"); }
    private Path defaults() { return folder.resolve("controls-v4.defaults.tsv"); }

    boolean applied() throws IOException {
        if (Files.notExists(marker())) return false;
        if (!Files.isRegularFile(marker()) || !APPLIED.equals(Files.readString(marker()))) {
            throw new IOException("Unrecognized controls-v4 marker; refusing to reset custom controls");
        }
        return true;
    }

    Snapshot snapshot() throws IOException {
        if (Files.isSymbolicLink(options)) throw new IOException("options.txt is a symbolic link; refusing to replace it");
        if (Files.notExists(options)) return new Snapshot(false, "");
        return new Snapshot(true, Files.readString(options));
    }

    private static List<Line> lines(String content) {
        var lines = new ArrayList<Line>();
        for (int start = 0; start < content.length();) {
            int end = start;
            while (end < content.length() && content.charAt(end) != '\r' && content.charAt(end) != '\n') end++;
            int next = end;
            if (next < content.length()) {
                next++;
                if (content.charAt(end) == '\r' && next < content.length() && content.charAt(next) == '\n') next++;
            }
            lines.add(new Line(content.substring(start, end), content.substring(end, next)));
            start = next;
        }
        return lines;
    }

    static Map<String, String> savedKeys(String content, Set<String> ids) {
        var saved = new HashMap<String, String>();
        for (Line line : lines(content)) {
            String id = line.id();
            if (id != null && ids.contains(id)) saved.put(id, line.text().substring(5 + id.length()));
        }
        return saved;
    }

    static String keyLines(String content) {
        var result = new StringBuilder();
        for (Line line : lines(content)) {
            if (line.text().startsWith("key_")) result.append(line.text()).append(line.separator());
        }
        return result.toString();
    }

    static String rewrite(String original, Map<String, String> expected) {
        var out = new StringBuilder(original.length());
        var missing = new LinkedHashSet<>(expected.keySet());
        String separator = "\n";
        boolean sawSeparator = false;
        boolean terminated = true;
        for (Line line : lines(original)) {
            if (!sawSeparator && !line.separator().isEmpty()) {
                separator = line.separator();
                sawSeparator = true;
            }
            String id = line.id();
            if (id != null && expected.containsKey(id)) {
                out.append("key_").append(id).append(':').append(expected.get(id));
                missing.remove(id);
            } else {
                out.append(line.text());
            }
            out.append(line.separator());
            terminated = !line.separator().isEmpty();
        }
        if (!missing.isEmpty() && !terminated) out.append(separator);
        for (String id : missing) out.append("key_").append(id).append(':').append(expected.get(id)).append(separator);
        return out.toString();
    }

    void prepare(Snapshot before, String manifest) throws IOException {
        Files.createDirectories(folder);
        writeFirst(backup(), keyLines(before.content()));
        writeFirst(defaults(), manifest);
    }

    private static void writeFirst(Path path, String content) throws IOException {
        if (Files.exists(path)) {
            if (!Files.isRegularFile(path)) throw new IOException("Not a regular migration snapshot: " + path.getFileName());
            return;
        }
        atomicWrite(path, content, false);
    }

    private static void atomicWrite(Path path, String content, boolean replace) throws IOException {
        Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), ".friends-controls-", ".tmp");
        try {
            Files.writeString(temp, content);
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE)) { channel.force(true); }
            if (replace) {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    void resetExisting(Snapshot before, Map<String, String> expected) throws IOException {
        if (applied()) return;
        if (!before.exists() || expected.isEmpty() || !snapshot().equals(before)) {
            throw new IOException("Options changed during controls reset; not overwriting them");
        }
        String next = rewrite(before.content(), expected);
        boolean replaced = false;
        try {
            if (!next.equals(before.content())) {
                atomicWrite(options, next, true);
                replaced = true;
            }
            if (!Files.readString(options).equals(next) || !markIfSaved(expected)) {
                throw new IOException("Could not verify the native controls saved to options.txt");
            }
        } catch (IOException | RuntimeException error) {
            // Restore the original image only if no other process has changed it.
            if (replaced) {
                try {
                    if (Files.readString(options).equals(next)) atomicWrite(options, before.content(), true);
                } catch (IOException | RuntimeException restoreError) {
                    error.addSuppressed(restoreError);
                }
            }
            throw error;
        }
    }

    boolean markIfSaved(Map<String, String> expected) throws IOException {
        if (expected.isEmpty() || !Files.isRegularFile(options)
                || !savedKeys(Files.readString(options), expected.keySet()).equals(expected)) return false;
        Files.createDirectories(folder);
        if (!applied()) atomicWrite(marker(), APPLIED, false);
        return applied();
    }

    boolean layoutApplied() throws IOException {
        Path marker = folder.resolve("controls-v5.applied");
        if (Files.notExists(marker)) return false;
        if (!Files.isRegularFile(marker) || !Files.readString(marker).equals("context-layout-v5\n"))
            throw new IOException("Unrecognized controls-v5 marker");
        return true;
    }

    void applyLayout(Snapshot before, Map<String, String> changed, String report) throws IOException {
        if (layoutApplied()) return;
        if (!before.exists() || !snapshot().equals(before)) throw new IOException("Options changed during layout migration");
        Files.createDirectories(folder);
        writeFirst(folder.resolve("controls-v5.before.txt"), keyLines(before.content()));
        String next = rewrite(before.content(), changed);
        boolean replaced = false;
        try {
            if (!next.equals(before.content())) {
                atomicWrite(options, next, true);
                replaced = true;
            }
            if (!Files.readString(options).equals(next)
                    || !savedKeys(next, changed.keySet()).equals(changed)) throw new IOException("Unable to verify context layout");
            atomicWrite(folder.resolve("controls-v5.layout.tsv"), report, true);
            atomicWrite(folder.resolve("controls-v5.applied"), "context-layout-v5\n", false);
        } catch (IOException | RuntimeException error) {
            if (replaced) {
                try { if (Files.readString(options).equals(next)) atomicWrite(options, before.content(), true); }
                catch (IOException | RuntimeException restoreError) { error.addSuppressed(restoreError); }
            }
            throw error;
        }
    }
}
