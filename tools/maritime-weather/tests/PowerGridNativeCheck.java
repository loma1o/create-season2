package friends.maritime;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.ZipFile;

/** Read-only check against an installed client. Never extracts or executes native code. */
public final class PowerGridNativeCheck {
    private static final String DLL = "native/windows/libpowergridNative7.dll";
    private static final String BRIDGE = "org/patryk3211/powergrid/electricity/sim/solver/NativeMNA.class";

    public static void main(String[] args) throws Exception {
        Path game = Path.of(args[0]);
        if (PowerGridNative.fallback(game, "native/linux/libpowergridNative7.so") != null
                || PowerGridNative.fallback(game, "native/windows/other.dll") != null)
            throw new AssertionError("Unexpected fallback for a different platform or name");

        try (var mod = new ZipFile(game.resolve("mods/powergrid-mc1.21.1-0.6.2.jar").toFile());
             var source = new ZipFile(game.resolve("config/friends/powergrid-native7.bin").toFile())) {
            if (mod.getEntry(DLL) != null) throw new AssertionError("Recheck need for fallback");
            if (!Arrays.equals(mod.getInputStream(mod.getEntry(BRIDGE)).readAllBytes(),
                    source.getInputStream(source.getEntry(BRIDGE)).readAllBytes()))
                throw new AssertionError("NativeMNA differs between versions");
            try (var result = PowerGridNative.fallback(game, DLL)) {
                String arch = System.getProperty("os.arch");
                boolean supported = System.getProperty("os.name").startsWith("Windows")
                        && ("amd64".equalsIgnoreCase(arch) || "x86_64".equalsIgnoreCase(arch));
                if (supported != (result != null)) throw new AssertionError("Unexpected platform or hash check");
                if (supported && !Arrays.equals(result.readAllBytes(), source.getInputStream(source.getEntry(DLL)).readAllBytes()))
                    throw new AssertionError("Library bytes changed");
            }
        }
        System.out.println("PowerGrid resource and platform checks passed");
    }
}
