package friends.nature;

public final class CaveRules {
    private CaveRules() {}
    public static boolean allowNight(int ticks, int roll) {
        return ticks >= 6 * 24000 && roll == 0;
    }
    public static int defaultChance(String name, int original) {
        return switch(name) {
            case "mimic_chance" -> 3;
            case "primed_mimic_chance" -> 0;
            default -> original;
        };
    }
    public static boolean eligible(String path) {
        return path.startsWith("chests/") && !path.contains("village") &&
            !path.contains("bonus_chest") && !path.contains("starter");
    }
}
