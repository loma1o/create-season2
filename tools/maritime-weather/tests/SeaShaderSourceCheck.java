import friends.maritime.SeaShaderSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

/** Exercises the shipped patcher against the pinned external shader, without launching Minecraft. */
public class SeaShaderSourceCheck {
    public static void main(String[] args) throws Exception {
        try (var zip = new ZipFile(args[0])) {
            String original = new String(zip.getInputStream(zip.getEntry("shaders/program/gbuffers_water.glsl"))
                    .readAllBytes(), StandardCharsets.UTF_8);
            String patched = SeaShaderSource.patch(original);
            if (!SeaShaderSource.supported || patched.equals(original)) throw new AssertionError("No patch");
            for (String marker : new String[]{"bool friendsMoved = mat == 32000", "if (!friendsMoved)",
                    "in vec4 friendsSeaSurface;", "out vec4 friendsSeaSurface;", "normalM = friendsTiltNormal",
                    "crestFoam = friendsSeaSurface.z", "friendsSeaSurface = vec4(0.0);"}) {
                if (!patched.contains(marker)) throw new AssertionError("Missing " + marker);
            }
            String other = original + "\n// unrecognized version\n";
            if (!SeaShaderSource.patch(other).equals(other) || SeaShaderSource.supported)
                throw new AssertionError("Modified unsupported shader");
            if (!SeaShaderSource.patch(original).equals(patched) || !SeaShaderSource.supported)
                throw new AssertionError("Reload did not restore supported source");
            if (args.length > 1) Files.writeString(Path.of(args[1]), patched);
            System.out.println("PASS: shipped shader patch, rejection of changed source, reload; no game started");
        }
    }
}
