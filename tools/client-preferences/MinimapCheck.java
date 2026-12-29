package friends.client.preferences;

import com.google.gson.JsonParser;

public final class MinimapCheck {
    public static void main(String[] args) {
        String profile = "  minimap_zoom = 1  # here\r\nminimap_cave_mode_extra_zoom = 1\r\n";
        String changed = ClientPreferences.minimapZoom(profile);
        assert changed.equals(profile.replace("1  #", "2  #"));
        assert ClientPreferences.minimapZoom(changed).equals(changed);
        assert ClientPreferences.minimapZoom("minimap_zoom = 4").equals("minimap_zoom = 4");
        String far = profile + "minimap_further_zoomout = true";
        assert ClientPreferences.minimapZoom(far).equals(far);
        String old = """
                {"settingOverrides":{"names":0,"icons":1,"displayNameWhenIconFails":true},
                 "child":{"settingOverrides":{"icons":2}}}
                """;
        String dots = ClientPreferences.minimapDots(old);
        var config = JsonParser.parseString(dots).getAsJsonObject();
        assert config.getAsJsonObject("settingOverrides").get("icons").getAsInt() == 0;
        assert !config.getAsJsonObject("settingOverrides").get("displayNameWhenIconFails").getAsBoolean();
        assert config.getAsJsonObject("child").getAsJsonObject("settingOverrides").get("icons").getAsInt() == 2;
        assert ClientPreferences.minimapDots(dots).equals(dots);
        for (String custom : new String[]{old.replace(":1", ":2"),old.replace(":0", ":2"),"{}"})
            assert ClientPreferences.minimapDots(custom).equals(custom);
        System.out.println("Xaero default, custom, tracked and repeated profiles passed.");
    }
}
