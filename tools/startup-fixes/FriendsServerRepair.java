import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import jdk.internal.org.objectweb.asm.*;

/** Pinned local repairs, run AFTER packwiz and BEFORE the dedicated JVM.
 * Does not start Minecraft, edit worlds, fetch files, or redistribute mod JARs.
 */
public final class FriendsServerRepair {
    private static final String VERSION = "1.1.0";
    private static final String BCLIB = "org/betterx/bclib/api/v2/datafixer/DataFixerAPI.class";
    private static final String FIX_DESC = "(Ljava/io/File;Ljava/lang/String;ZLjava/util/function/Consumer;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;)Z";

    private static byte[] resource(String name) throws IOException {
        try (InputStream input = FriendsServerRepair.class.getResourceAsStream("/" + name)) {
            if (input == null) throw new IOException("Missing repair resource: " + name);
            return input.readAllBytes();
        }
    }
    private static String sha(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    private record Replacement(String target, byte[] bytes) {}
    private record Patch(String sourceHash, String mode, List<Replacement> replacements, String fingerprint) {}

    // Keep the identity independent of other JARs and of this entry's position.
    // Bump the relevant mode revision when changing a code-only transformation.
    private static Patch readPatch(Properties plan, int index) throws Exception {
        String prefix = "patch." + index + ".";
        String sourceHash = plan.getProperty(prefix + "sha256");
        String mode = plan.getProperty(prefix + "mode", "");
        List<Replacement> replacements = new ArrayList<>();
        ByteArrayOutputStream identity = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(identity)) {
            out.writeUTF(sourceHash);
            out.writeUTF(mode);
            out.writeInt(switch (mode) { case "bclib", "cloud" -> 1; default -> 0; });
            int count = Integer.parseInt(plan.getProperty(prefix + "count", "0"));
            for (int n = 0; n < count; n++) {
                String target = plan.getProperty(prefix + "replace." + n);
                byte[] bytes = resource("replacement/" + index + "/" + n);
                replacements.add(new Replacement(target, bytes));
                out.writeUTF(target);
                out.writeUTF(sha(bytes));
            }
        }
        return new Patch(sourceHash, mode, replacements, sha(identity.toByteArray()));
    }

    private static IOException unexpectedJar(String name) {
        return new IOException("Unexpected JAR version/local edits; not modified: " + name);
    }
    private static Map<String, byte[]> unzip(byte[] bytes) throws IOException {
        Map<String, byte[]> entries = new TreeMap<>();
        try (ZipInputStream input = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (ZipEntry entry; (entry = input.getNextEntry()) != null;) {
                if (!entry.isDirectory()) {
                    if (entries.put(entry.getName(), input.readAllBytes()) != null)
                        throw new IOException("Duplicate ZIP entry: " + entry.getName());
                }
            }
        }
        return entries;
    }
    private static byte[] zip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream output = new ZipOutputStream(bytes)) {
            output.setLevel(9);
            for (var entry : entries.entrySet()) {
                ZipEntry item = new ZipEntry(entry.getKey());
                item.setTime(1577836800000L);
                output.putNextEntry(item);
                output.write(entry.getValue());
                output.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
    private static void replace(Map<String, byte[]> entries, String name, byte[] replacement) throws IOException {
        String[] parts = name.split("!", 2);
        if (!entries.containsKey(parts[0])) throw new IOException("Expected entry not found: " + name);
        if (parts.length == 1) entries.put(name, replacement);
        else {
            Map<String, byte[]> nested = unzip(entries.get(parts[0]));
            replace(nested, parts[1], replacement);
            entries.put(parts[0], zip(nested));
        }
    }
    static byte[] guardNewWorld(byte[] original) throws IOException {
        ClassReader reader = new ClassReader(original);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        int[] changed = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM8, writer) {
            @Override public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("fixData") || !descriptor.equals(FIX_DESC)) return visitor;
                if ((access & Opcodes.ACC_STATIC) == 0) throw new IllegalStateException("Unexpected BCLib method");
                changed[0]++;
                return new MethodVisitor(Opcodes.ASM8, visitor) {
                    @Override public void visitCode() {
                        super.visitCode();
                        Label existingWorld = new Label();
                        visitTypeInsn(Opcodes.NEW, "java/io/File");
                        visitInsn(Opcodes.DUP);
                        visitVarInsn(Opcodes.ALOAD, 0);
                        visitLdcInsn("level.dat");
                        visitMethodInsn(Opcodes.INVOKESPECIAL, "java/io/File", "<init>", "(Ljava/io/File;Ljava/lang/String;)V", false);
                        visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/io/File", "isFile", "()Z", false);
                        visitJumpInsn(Opcodes.IFNE, existingWorld);
                        // false is the original 'no migration needed' return.
                        visitInsn(Opcodes.ICONST_0);
                        visitInsn(Opcodes.IRETURN);
                        visitLabel(existingWorld);
                        visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                    }
                };
            }
        }, 0);
        if (changed[0] != 1) throw new IOException("Pinned BCLib guard target count: " + changed[0]);
        return writer.toByteArray();
    }
    private static void atomicWrite(Path path, byte[] value) throws IOException {
        Path temp = Files.createTempFile(path.getParent(), ".friends-repair-", ".tmp");
        try {
            Files.write(temp, value);
            if (Files.exists(path) && Files.getFileStore(path).supportsFileAttributeView("posix"))
                Files.setPosixFilePermissions(temp, Files.getPosixFilePermissions(path));
            try { Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
    private static void checkWorldStopped(Path data) throws Exception {
        Properties properties = new Properties();
        Path file = data.resolve("server.properties");
        if (Files.exists(file)) try (InputStream input = Files.newInputStream(file)) { properties.load(input); }
        Path world = data.resolve(properties.getProperty("level-name", "world")).normalize();
        if (!world.startsWith(data) || world.equals(data)) throw new IOException("World path outside data folder");
        Path session = world.resolve("session.lock");
        if (Files.isRegularFile(session)) {
            try (FileChannel channel = FileChannel.open(session, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
                try (FileLock lock = channel.tryLock()) {
                    if (lock == null) throw new IOException("World is running; stop the server first");
                }
            }
        }
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: java --add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED -jar server-startup-fixes.jar /data");
        Path data = Path.of(args[0]).toAbsolutePath().normalize();
        Path mods = data.resolve("mods");
        if (!Files.isDirectory(mods)) throw new IOException("No mods folder under " + data);
        Path repair = data.resolve(".friends-startup-repair");
        Files.createDirectories(repair);
        try (FileChannel channel = FileChannel.open(repair.resolve("repair.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock lock = channel.tryLock()) {
            if (lock == null) throw new IOException("Another repair is active");
            checkWorldStopped(data);
            byte[] rawPlan = resource("plan.properties");
            Properties plan = new Properties();
            plan.load(new ByteArrayInputStream(rawPlan));
            Properties state = new Properties();
            Path statePath = repair.resolve("applied.properties");
            if (Files.exists(statePath)) try (InputStream input = Files.newInputStream(statePath)) { state.load(input); }
            int count = Integer.parseInt(plan.getProperty("count"));
            for (int i = 0; i < count; i++) {
                String prefix = "patch." + i + ".";
                String name = plan.getProperty(prefix + "file");
                if (!Path.of(name).getFileName().toString().equals(name)) throw new IOException("Invalid JAR basename");
                Path path = mods.resolve(name);
                if (!Files.exists(path)) { System.out.println("[Friends repair] Not installed, skipped: " + name); continue; }
                Patch patch = readPatch(plan, i);
                byte[] installed = Files.readAllBytes(path);
                String installedHash = sha(installed);
                String previousPlan = state.getProperty(name + ".plan");
                boolean recorded = previousPlan != null && installedHash.equals(state.getProperty(name + ".patched"));
                if (recorded && patch.fingerprint().equals(previousPlan)) {
                    System.out.println("[Friends repair] Already verified: " + name);
                    continue;
                }
                // Older releases stored a single plan hash for every mod. Rebuild
                // from the pinned original, never by patching a patched file.
                Path backup = repair.resolve(patch.sourceHash() + ".jar");
                boolean pristine = installedHash.equals(patch.sourceHash());
                byte[] original = installed;
                if (!pristine) {
                    if (!Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS)) throw unexpectedJar(name);
                    original = Files.readAllBytes(backup);
                    if (!sha(original).equals(patch.sourceHash())) throw new IOException("Backup hash mismatch: " + name);
                }
                Map<String, byte[]> entries = unzip(original);
                if (entries.keySet().stream().anyMatch(k -> k.startsWith("META-INF/") && k.matches(".*\\.(SF|RSA|DSA)")))
                    throw new IOException("Signed JAR needs separate review: " + name);
                for (Replacement replacement : patch.replacements())
                    replace(entries, replacement.target(), replacement.bytes());
                String mode = patch.mode();
                if (mode.equals("bclib")) {
                    entries.put(BCLIB, guardNewWorld(entries.get(BCLIB)));
                } else if (mode.equals("cloud")) {
                    String key = "cloudworks/recipe_parser/templates/";
                    String template = new String(entries.get(key + "minecraft_crafting_shaped.rpml"), StandardCharsets.UTF_8);
                    if (!template.contains("minecraft:crafting_shaped")) throw new IOException("Unexpected CloudWorks template");
                    entries.put(key + "avaritia_no_consume_catalyst_shaped.rpml", template.replace("minecraft:crafting_shaped", "avaritia:no_consume_catalyst_shaped").getBytes(StandardCharsets.UTF_8));
                }
                byte[] changed = zip(entries);
                String changedHash = sha(changed);
                boolean sameOutput = installedHash.equals(changedHash);
                // An interrupted state write is recoverable only when the file
                // exactly matches the result rebuilt from the verified backup.
                if (!pristine && !recorded && !sameOutput) throw unexpectedJar(name);
                if (pristine) {
                    if (!Files.exists(backup)) atomicWrite(backup, original);
                    if (!Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS) ||
                            !sha(Files.readAllBytes(backup)).equals(patch.sourceHash()))
                        throw new IOException("Backup hash mismatch: " + name);
                }
                if (!sameOutput) atomicWrite(path, changed);
                state.setProperty(name + ".patched", changedHash);
                state.setProperty(name + ".plan", patch.fingerprint());
                ByteArrayOutputStream stateBytes = new ByteArrayOutputStream();
                state.store(stateBytes, "Friends server repair " + VERSION + "; original JAR backups are SHA256 named");
                atomicWrite(statePath, stateBytes.toByteArray());
                String action = pristine ? "Repaired and backed up: " :
                        sameOutput ? "Revalidated existing repair: " : "Updated from verified backup: ";
                System.out.println("[Friends repair] " + action + name);
            }
            System.out.println("[Friends repair] Completed; Minecraft has NOT been started by this tool.");
        }
    }
}
