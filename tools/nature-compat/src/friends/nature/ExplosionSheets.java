package friends.nature;

import java.util.regex.Pattern;

/** Only the two stock resolutions and the 24 immutable sheets used by Explosion Overhaul 0.2.3.0. */
public final class ExplosionSheets {
    private static final String[] GROUP = {"glow", "glow_2", "sglow"};
    private static final Pattern DUPLICATE = Pattern.compile(
            "textures/particle/sglow/(?:64/)?sglow_(?:e_)?sheet_[1-4]\\.png");

    private ExplosionSheets() {}

    public static boolean matches(int index, String file) {
        if (index < 2 || index >= 26) return false;
        int n = index - 2;
        String group = GROUP[n / 8];
        String leaf = group + ((n & 4) == 0 ? "_" : "_e_") + "sheet_" + (n % 4 + 1) + ".png";
        return (group + "/" + leaf).equals(file) || (group + "/64/" + leaf).equals(file);
    }

    public static boolean duplicate(String namespace, String path) {
        return "explosionoverhaul".equals(namespace) && DUPLICATE.matcher(path).matches();
    }
}
