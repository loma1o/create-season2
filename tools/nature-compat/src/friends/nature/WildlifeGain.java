package friends.nature;

/** Per-event gain. Keep animals' hurt, combat and interaction sounds intact. */
public final class WildlifeGain {
    private WildlifeGain() {}

    public static float gain(String mod, String path) {
        return switch (mod) {
            case "fowlplay" -> path.startsWith("entity.") &&
                    (path.endsWith(".call") || path.endsWith(".long_call") || path.endsWith(".song"))
                    ? (path.endsWith(".song") || path.endsWith(".long_call") ? .36f : .52f) : 1f;
            case "naturalist" -> path.startsWith("entity.bird.ambient_") ? .42f : 1f;
            case "alexsmobs" -> switch (path) {
                case "blue_jay_song", "blue_jay_idle", "seagull_idle", "hummingbird_idle", "sunbird_idle" -> .46f;
                default -> 1f;
            };
            // The vanilla looping stereo wash fades up to full volume on entry.
            // Keep the entry/exit cues, swimming, creatures and breathing audible.
            case "minecraft" -> path.equals("ambient.underwater.loop") ? .18f : 1f;
            default -> 1f;
        };
    }
}
