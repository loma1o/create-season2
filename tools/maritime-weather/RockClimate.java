package friends.maritime;

/** Degrees Celsius, before local block, lava, hearth, equipment and entity effects. */
public final class RockClimate {
    private RockClimate() {}
    static double blend(double a,double b,double t) {
        return a+(b-a)*Math.clamp(t,0.0,1.0);
    }
    public static double cover(int belowGround, int skylight, int naturalSamples) {
        double f=Math.clamp((belowGround-5)/19.0,0.0,1.0);
        return f*f*(3-2*f) * Math.clamp((14-skylight)/9.0,0.0,1.0)
                * Math.clamp(naturalSamples/3.0,0.0,1.0);
    }
    public static double baseline(int y, String biome) {
        double normal=y>=0 ? blend(17,14,y/100.0)
                : y>=-100 ? blend(17,21,-y/100.0)
                : y>=-200 ? blend(21,26,(-y-100)/100.0) : blend(26,29,(-y-200)/56.0);
        return switch (biome) {
            case "yungscavebiomes:frosted_caves","terralith:cave/frostfire_caves" -> -5+(normal-14)*0.35;
            case "terralith:cave/mantle_caves" -> 37+(normal-14)*0.52;
            case "terralith:cave/thermal_caves","hybrid_aquatic:sulfuric_caves" -> 31+(normal-14)*0.55;
            case "terralith:cave/underground_jungle","terralith:cave/fungal_caves" -> Math.max(normal,22);
            case "minecraft:lush_caves","galosphere:lichen_caves","thaumaturge:magical_forest_caves" ->
                    18+(normal-14)*0.35;
            case "minecraft:deep_dark","galosphere:crystal_canyons" -> normal-3;
            default -> normal;
        };
    }
    public static double at(double outside, double base, double cover) {
        // Keep a small seasonal signal even in insulated rock, without inheriting a
        // vanilla depth region's extreme temperature at the bottom of a 1024 world.
        return blend(outside,base+1.6*Math.tanh((outside-base)/25.0),cover);
    }
}
