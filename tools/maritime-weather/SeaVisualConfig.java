package friends.maritime;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SeaVisualConfig {
    public static final ModConfigSpec.BooleanValue SHADER_WAVES;
    public static final ModConfigSpec.BooleanValue APPARENT_WIND;
    public static final ModConfigSpec.DoubleValue CREST_FOAM;
    public static final ModConfigSpec SPEC;
    static {
        var builder = new ModConfigSpec.Builder();
        APPARENT_WIND = builder.comment("Show airflow relative to the moving vessel on personal instruments.")
                .define("apparentWind", false);
        SHADER_WAVES = builder.comment("Weather-driven water for the supported Complementary shader. Independent of Sablewaves' extra overlay.")
                .define("shaderWaves", true);
        CREST_FOAM = builder.comment("Maximum crest foam opacity. Zero disables crest foam; does not change physics.")
                .defineInRange("crestFoam", 0.35, 0.0, 1.0);
        SPEC = builder.build();
    }
}
