package friends.maritime;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SeaVisualConfig {
    public static final ModConfigSpec.BooleanValue SHADER_WAVES;
    public static final ModConfigSpec.BooleanValue APPARENT_WIND;
    public static final ModConfigSpec.DoubleValue CREST_FOAM;
    public static final ModConfigSpec.BooleanValue PROJECTED_COAST_FADE, PROJECTED_RIPPLE;
    public static final ModConfigSpec SPEC;
    static {
        var builder = new ModConfigSpec.Builder();
        APPARENT_WIND = builder.comment("Show airflow relative to the moving vessel on personal instruments.")
                .define("apparentWind", false);
        SHADER_WAVES = builder.comment("Weather-driven water for the supported Complementary shader. Independent of Sablewaves' extra overlay.")
                .define("shaderWaves", true);
        CREST_FOAM = builder.comment("Maximum crest and shoreline foam coverage. Zero disables foam; does not change physics.")
                .defineInRange("crestFoam", 0.35, 0.0, 1.0);
        PROJECTED_COAST_FADE = builder.comment("Smooth extended shore damping for Complementary.")
                .define("projectedShoreDamping", true);
        PROJECTED_RIPPLE = builder.comment("Wind ripples, rain rings and small specular details for Complementary.")
                .define("projectedRipple", true);
        SPEC = builder.build();
    }
}
