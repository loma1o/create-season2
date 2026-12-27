package friends.client.preferences;

import java.nio.file.Files;
import java.nio.file.Path;

public final class DhSchemaCheck {
    private static void verify(String original, String expected) {
        String actual = ClientPreferences.upgradeDhSchema(original);
        if (!expected.equals(actual) || !actual.equals(ClientPreferences.upgradeDhSchema(actual))) {
            throw new AssertionError("Unexpected DH settings rewrite");
        }
    }

    public static void main(String[] args) throws Exception {
        String radius = "[client.advanced.graphics.quality]\r\nlodChunkRenderDistanceRadius = 160\r\n";
        verify("# Mine\r\n_version = 5  # old\r\n" + radius, "# Mine\r\n_version = 6  # old\r\n" + radius);
        verify(radius, radius);
        verify("[other]\n_version = 5", "[other]\n_version = 5");
        for (int version : new int[]{3, 4, 6, 7, 50}) {
            String text = "_version = " + version + "\n" + radius;
            verify(text, text);
        }
        for (String file : args) {
            String v5 = Files.readString(Path.of(file));
            if (!v5.startsWith("_version = 5")) throw new AssertionError("Expected v5 input");
            verify(v5, v5.replaceFirst("_version = 5", "_version = 6"));
        }
        System.out.println("DH 3.3.3 -> 3.5.0 retained all previous settings and comments.");
    }
}
