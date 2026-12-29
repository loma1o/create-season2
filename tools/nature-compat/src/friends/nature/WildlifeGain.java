package friends.nature;

/** Per-event gain. Keep animals' hurt, combat and interaction sounds intact. */
public final class WildlifeGain {
    private WildlifeGain() {}

    public static float gain(String mod, String path) {
        return switch (mod) {
            // Lotus pads play recordings even if no wildlife is present. Avoid
            // damping nearby mobs, tools, water drips or the actual frog calls.
            case "fintastic" -> switch (path) {
                case "lotus_bug", "lotus_bug_night", "lotus_frog", "lotus_frog_night" -> .625f;
                default -> 1f;
            };
            // The vanilla looping stereo wash fades up to full volume on entry.
            // Keep the entry/exit cues, swimming, creatures and breathing audible.
            case "minecraft" -> path.equals("ambient.underwater.loop") ? .18f : 1f;
            default -> 1f;
        };
    }
}
