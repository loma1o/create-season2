package friends.nature;

public final class WildlifeGainCheck {
    private static void check(String mod, String sound, float expected) {
        if (WildlifeGain.gain(mod, sound) != expected) throw new AssertionError(mod + ":" + sound);
    }
    public static void main(String[] args) {
        for (String id : new String[] {"lotus_bug", "lotus_bug_night", "lotus_frog", "lotus_frog_night"}) {
            check("fintastic", id, .625f);
            check("another_mod", id, 1f);
        }
        check("fintastic", "lotus_water", 1f);
        check("minecraft", "entity.frog.ambient", 1f);
        check("minecraft", "ambient.underwater.loop", .18f);
        check("minecraft", "ambient.underwater.enter", 1f);
        check("minecraft", "ambient.underwater.exit", 1f);
        check("alexsmobs", "blue_jay_song", 1f);
        check("naturalist", "entity.bird.ambient_cardinal", 1f);
        check("ars_nouveau", "frog_ambient", 1f);
        check("fowlplay", "entity.blue_jay.call", 1f);
        check("fowlplay", "entity.gull.long_call", 1f);
        check("fowlplay", "entity.cardinal.song", 1f);
    }
}
