package friends.controls;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

record ControlFiles(Path options, Path folder) {
    ControlFiles(Path options) {
        this(options, options.toAbsolutePath().getParent().resolve("config/create_friends"));
    }

    private Path marker() {
        return folder.resolve("controls-v3.applied");
    }

    ControlProfile.Installation installation() {
        if (Files.isRegularFile(marker())) return ControlProfile.Installation.V3;
        if (Files.isRegularFile(folder.resolve("controls-v2.applied"))) return ControlProfile.Installation.V2;
        if (Files.isRegularFile(folder.resolve("controls-v1.applied"))) return ControlProfile.Installation.V1;
        return ControlProfile.Installation.NEW;
    }

    Map<String, String> savedKeys(Set<String> ids) throws IOException {
        Map<String, String> saved = new HashMap<>();
        if (Files.notExists(options)) return saved;
        try (var reader = Files.newBufferedReader(options)) {
            for (String line; (line = reader.readLine()) != null;) {
                if (!line.startsWith("key_")) continue;
                int colon = line.indexOf(':');
                if (colon < 5) continue;
                String id = line.substring(4, colon);
                if (ids.contains(id)) saved.put(id, line.substring(colon + 1));
            }
        }
        return saved;
    }

    void backup(Map<String, String> saved, Set<String> changed) throws IOException {
        var lines = new ArrayList<String>();
        for (String id : changed) {
            if (saved.containsKey(id)) lines.add("key_" + id + ":" + saved.get(id));
        }
        if (lines.isEmpty()) return;
        Files.createDirectories(folder);
        try {
            Files.write(folder.resolve("controls-v3.before.txt"), lines, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException ignored) {
            // Keep the first snapshot if the game exited before saving options.
        }
    }

    boolean markIfSaved(Map<String, String> expected) throws IOException {
        if (expected.isEmpty() || !savedKeys(expected.keySet()).equals(expected)) return false;
        Files.createDirectories(folder);
        Files.writeString(marker(), "applied\n");
        return true;
    }
}
