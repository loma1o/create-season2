package friends.maritime;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.ZipInputStream;

/** Resource fallback for Power Grid 0.6.2. The mod owns extraction, loading and its CPU check. */
public final class PowerGridNative {
    private static final String WINDOWS = "native/windows/libpowergridNative7.dll";
    private static final String DLL_SHA256 = "3150ba018b68ef173332a31b041b25cd8c6501394c4e9222aaa4c3ac9eeb16f4";
    private static final String MOD_SHA256 = "e40d67a874431925d502af88e85064883c67936cfd689033d7df560cffcf19e7";
    // Original 0.6.1 mod archive, also used by the Linux server. NativeMNA is byte-identical.
    private static final String ARCHIVE_SHA512 =
        "d5d7075b1977b449f196468963cdf24910844823ea0c67d7a3698ac4702e3999" +
        "78337b38aaf60b6cf7ebb089f712cb8b2dc0c2920e6bf39273bae608de5c13c4";

    private PowerGridNative() {}

    public static InputStream fallback(Path game, String name) {
        if (!WINDOWS.equals(name) || !System.getProperty("os.name", "").startsWith("Windows")) return null;
        String arch = System.getProperty("os.arch", "");
        if (!"amd64".equalsIgnoreCase(arch) && !"x86_64".equalsIgnoreCase(arch)) return null;
        try {
            Path mod = game.resolve("mods/powergrid-mc1.21.1-0.6.2.jar");
            Path archive = game.resolve("config/friends/powergrid-native7.bin");
            if (verified(mod, 5738480, MOD_SHA256) == null) return null;
            byte[] data = verified(archive, 7965088, ARCHIVE_SHA512);
            if (data == null) return null;
            try (var zip = new ZipInputStream(new ByteArrayInputStream(data))) {
                for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                    if (!WINDOWS.equals(entry.getName())) continue;
                    byte[] library = zip.readNBytes(3727562 + 1);
                    if (library.length == 3727562 && matches(library, DLL_SHA256))
                        return new ByteArrayInputStream(library);
                    return null;
                }
            }
        } catch (IOException | NoSuchAlgorithmException | SecurityException ignored) {
            // The original caller reports the missing library and retains the Java solver.
        }
        return null;
    }

    private static byte[] verified(Path path, int size, String digest) throws IOException, NoSuchAlgorithmException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) != size) return null;
        try (InputStream stream = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            byte[] data = stream.readNBytes(size + 1);
            return data.length == size && matches(data, digest) ? data : null;
        }
    }

    private static boolean matches(byte[] bytes, String digest) throws NoSuchAlgorithmException {
        String algorithm = digest.length() == 64 ? "SHA-256" : "SHA-512";
        return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(bytes)).equals(digest);
    }
}
