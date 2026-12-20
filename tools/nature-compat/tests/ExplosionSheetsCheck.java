package friends.nature;

import java.util.HashSet;

public final class ExplosionSheetsCheck {
    public static void main(String[] args) {
        var variants = new HashSet<String>();
        int skipped = 0;
        for (String folder : new String[] {"", "64/"}) {
            int index = 2;
            for (String group : new String[] {"glow", "glow_2", "sglow"}) {
                for (String tail : new String[] {"_sheet_", "_e_sheet_"}) {
                    for (int i = 1; i <= 4; i++, index++) {
                        String file = group + "/" + folder + group + tail + i + ".png";
                        assert variants.add(file);
                        for (int test = -1; test <= 27; test++)
                            assert ExplosionSheets.matches(test, file) == (index == test);
                        String path = "textures/particle/" + file;
                        assert !ExplosionSheets.duplicate("minecraft", path);
                        assert !ExplosionSheets.duplicate("explosionoverhaul", "explosions/" + file);
                        boolean skip = ExplosionSheets.duplicate("explosionoverhaul", path);
                        assert skip == group.equals("sglow");
                        if (skip) skipped++;
                    }
                }
            }
        }
        assert variants.size() == 48 && skipped == 16;
        for (String other : new String[] {"soft_glow.png", "sglow/sglow_sheet_5.png",
                "sglow/sglow_sheet_1.png.mcmeta", "sglow/32/sglow_e_sheet_1.png",
                "sglow/sglow_sheet_1Xpng", "sglow/glow_sheet_1.png"}) {
            assert !ExplosionSheets.duplicate("explosionoverhaul", "textures/particle/" + other);
            for (int i = 0; i < 26; i++) assert !ExplosionSheets.matches(i, other);
        }
        System.out.println("48 sheets, 16 preload duplicates, negative checks passed.");
    }
}
