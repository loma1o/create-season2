package friends.client.preferences;

import com.electronwill.nightconfig.toml.TomlParser;
import java.nio.file.Files;
import java.nio.file.Path;

public final class VortexCheck {
    public static void main(String[] args) throws Exception {
        String stock = """
                [vortex]
                enabled = true
                [lights]
                brightness = 85
                lights = false
                lightResolution = "FULL"
                [styles]
                lightStyle = "FLOOD"
                waterStyle = "ALL_RAYS"
                motesStyle = "PLANKTON"
                """;
        var parsed = new TomlParser();
        String changed = ClientPreferences.vortexWater(stock);
        var expect = parsed.parse(stock);
        expect.set("lights.lightResolution", "HALF");
        expect.set("styles.waterStyle", "NONE");
        expect.set("styles.motesStyle", "NONE");
        assert expect.equals(parsed.parse(changed));
        assert ClientPreferences.vortexWater(changed).equals(changed);
        String other = stock.replace("FULL", "QUARTER").replace("ALL_RAYS", "NONE").replace("PLANKTON", "NONE");
        assert ClientPreferences.vortexWater(other).equals(other);
        if (args.length == 2) {
            String real = ClientPreferences.vortexWater(Files.readString(Path.of(args[0])));
            String fresh = Files.readString(Path.of(args[1]));
            assert parsed.parse(real).equals(parsed.parse(fresh));
            assert fresh.equals(ClientPreferences.vortexWater(fresh));
        }
        System.out.println("Vortex stock, customized and repeated profiles passed.");
    }
}
