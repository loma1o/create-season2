package friends.prism;

import io.github.zekerzhayard.forgewrapper.installer.detector.IFileDetector;
import java.io.*;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.HashMap;
import java.util.HexFormat;

/** Prism's local files are flat. Give only this instance a Maven layout for NeoForge. */
public final class FriendsLibraries implements IFileDetector {
    private static final String VERSION = "21.1.268";
    private static final String MC = "1.21.1";
    private static final String INSTALLER = "neoforge-" + VERSION + "-installer.jar";
    private static final String FORM_INPUT = "neoform-1.21.1-20240808.144430.zip";
    private static final String MAPPINGS = "FriendsMappings-1.21.1.zip";
    private final Path local;
    private final Path minecraft;

    public FriendsLibraries() {
        try {
            local = jar(FriendsLibraries.class).getParent();
            Path shared = jar(IFileDetector.class);
            while (shared != null && !shared.endsWith("libraries")) shared = shared.getParent();
            if (shared == null || !local.endsWith("libraries") || Files.isSameFile(local, shared)
                    || !Files.isRegularFile(local.resolveSibling("patches/net.neoforged.json"))) {
                throw new IOException("Expected separate Prism instance and shared libraries");
            }
            minecraft = shared.resolve("com/mojang/minecraft/" + MC + "/minecraft-" + MC + "-client.jar");
            if (!Files.isRegularFile(minecraft)) throw new IOException("Missing Prism Minecraft client " + MC);
            prepare(shared);
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException("Create Friends could not prepare NeoForge " + VERSION, e);
        }
    }

    private static Path jar(Class<?> c) throws URISyntaxException, IOException {
        return Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static String sha256(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            new DigestInputStream(input, digest).transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private static boolean verified(Path file, String hash) throws IOException {
        return Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) && sha256(file).equals(hash);
    }

    private void prepare(Path shared) throws IOException {
        int copied = 0;
        try (var in = new BufferedReader(new InputStreamReader(
                FriendsLibraries.class.getResourceAsStream("files.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null;) {
                String[] row = line.split("\t");
                String hash = row[1];
                Path rel = Path.of(row[2]);
                if (rel.isAbsolute() || !rel.normalize().equals(rel) || rel.startsWith("..")) {
                    throw new IOException("Invalid library path " + rel);
                }
                // NeoForge's MCP_DATA step expects a ZIP at its fixed path. Use the
                // separately licensed source table only inside this instance.
                Path src = switch (row[0]) {
                    case "local" -> local.resolve(rel.getFileName());
                    case "prism" -> shared.resolve(rel);
                    case "mappings" -> {
                        if (!rel.endsWith(FORM_INPUT)) throw new IOException("Unexpected mapping target " + rel);
                        yield local.resolveSibling("third-party").resolve(MAPPINGS);
                    }
                    default -> throw new IOException("Unknown source " + rel);
                };
                if (!verified(src, hash)) {
                    String source = row[0].equals("prism") ? "Prism" : "bundled";
                    throw new IOException("Missing or corrupt " + source + " library " + src.getFileName());
                }
                if (rel.endsWith(INSTALLER)) continue;
                Path dest = local.resolve(rel);
                // Reject links in the writable path, including Windows junctions.
                Path dir = local;
                for (Path part : rel.getParent()) {
                    dir = dir.resolve(part);
                    if (!Files.exists(dir, LinkOption.NOFOLLOW_LINKS)) Files.createDirectory(dir);
                    if (!dir.toRealPath().equals(dir)) throw new IOException("Unexpected linked directory " + dir);
                }
                if (verified(dest, hash)) continue;
                Path tmp = Files.createTempFile(dir, ".cf-", ".tmp");
                try {
                    Files.copy(src, tmp, StandardCopyOption.REPLACE_EXISTING);
                    if (!verified(tmp, hash)) throw new IOException("Copy failed for " + rel);
                    Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
                    copied++;
                } finally {
                    Files.deleteIfExists(tmp);
                }
            }
        }
        System.out.println("[Create Friends] Verified local NeoForge " + VERSION + ", prepared " + copied + " files.");
    }

    @Override public String name() { return "Create Friends"; }
    @Override public boolean enabled(HashMap<String, IFileDetector> others) {
        return others.isEmpty() || (others.size() == 1 && others.containsKey("MultiMC"));
    }
    @Override public Path getLibraryDir() { return local; }
    @Override public Path getInstallerJar(String group, String artifact, String version) {
        if (!"net.neoforged".equals(group) || !"neoforge".equals(artifact) || !VERSION.equals(version)) {
            throw new IllegalArgumentException("Expected NeoForge " + VERSION);
        }
        return local.resolve(INSTALLER);
    }
    @Override public Path getMinecraftJar(String version) {
        if (!MC.equals(version)) throw new IllegalArgumentException("Expected Minecraft " + MC);
        return minecraft;
    }
}
