package friends.nature;

public final class CaveRules {
    private CaveRules() {}
    // Conditional probability per eligible vanilla creeper, measured in thousandths.
    public static int creeperPermille(double y) {
        return y>60 ? 0 : 300+(int)Math.clamp(60-Math.floor(y),0,200);
    }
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
