package friends.maritime;

/**
 * Full blocks use Sable's gameplay mass scale (kpg). Rated depth is for a
 * single exposed wall in water. Deep Seas still applies shape and support.
 * A null grade keeps the mod's own mass, hardness-based rating and failure rate.
 */
public final class HullGrades {
    private HullGrades() {}
    public record Grade(double mass,int depth) {
        public Grade part(double material,double strength) {
            return new Grade(Math.round(mass*material*1000)/1000.0,Math.max(1,(int)Math.round(depth*strength)));
        }
    }
    public enum Family { WOOD, ROCK, METAL, GLASS, SOFT, EARTH, OTHER }
    public enum Form { FULL, SLAB, STAIR, DOOR, HATCH, PANE, FENCE, PLATE, FURNITURE, THIN }
    private static final Grade PLANK=new Grade(.6,36), LOG=new Grade(.8,50),
        STONE=new Grade(1.5,72), GLASS=new Grade(.4,22), IRON=new Grade(3,135),
        STEEL=new Grade(3.5,220), COPPER=new Grade(2.6,110), BASIC_METAL=new Grade(2,100);

    public static Grade grade(String ns,String path,Family family,Form shape) {
        Grade full=material(ns,path,family,shape);
        if(full==null)return null;
        return switch(shape) {
            case SLAB -> full.part(.5,.65);
            case STAIR -> full.part(.75,.8);
            case PANE -> full.part(.25,.55);
            case DOOR -> full.part(.20,.65);
            case HATCH -> full.part(.25,.65);
            case PLATE -> full.part(.2,.6);
            case FENCE -> full.part(.35,.55);
            case FURNITURE -> full.part(.55,.65);
            case THIN -> full.part(.125,.35);
            case FULL -> full;
        };
    }
    private static Grade material(String ns,String p,Family family,Form form) {
        // Preserve bespoke weights of working machines, ballast, copycats, and multiblocks.
        if (switch(ns) {
            case "aeroengineering","aeronautics","simulated","create_submarine","create_high_seas",
                "copycats","copycatsplus","sable","sablewaves","create_diesel_generators",
                "createdieselgenerators","create_connected","createcasing","createfood",
                "create_avionics","aeronautics_fly_by_instruments","aerocouriers" -> true;
            default -> false;
        })return null;
        if(p.startsWith("copycat_") || p.contains("_copycat_") || p.contains("ballast") ||
                p.endsWith("_ore") || p.endsWith("_fluid_pipe") || p.endsWith("_tank")
                || p.endsWith("_engine") || p.contains("flywheel") || p.contains("propeller")
                || p.contains("crushing_wheel") || p.contains("cannon") || p.contains("gauge")
                || p.contains("anvil") || p.contains("piston") || p.contains("bedrock"))return null;
        if(ns.equals("createdeco") && p.endsWith("_hull"))return switch(p) {
            case "industrial_iron_hull" -> new Grade(1.65,205);
            case "iron_hull" -> new Grade(1.4,125);
            case "copper_hull" -> new Grade(1.25,100);
            case "brass_hull" -> new Grade(1.3,115);
            case "zinc_hull" -> new Grade(1.1,85);
            default -> new Grade(1.05,75);
        };
        if(p.equals("reinforced_platinum_casing"))return new Grade(2.4,325);
        if(p.contains("reinforced_deepslate"))return new Grade(2.6,360);
        if(p.contains("crying_obsidian"))return new Grade(2.1,235);
        if(p.contains("obsidian") && !p.contains("glass"))return new Grade(2.1,190);
        if(p.contains("netherite_block") || p.contains("nethersteel_block"))return new Grade(3.3,345);
        if(p.contains("mithril_block") || p.contains("mithril_plating"))return new Grade(1.35,245);
        if(p.contains("aeternium_block") || p.contains("terrasteel_block"))return new Grade(2.3,255);
        if(p.contains("platinum_block"))return new Grade(3.3,225);
        if(p.contains("gold_block"))return new Grade(7,95);
        if(p.contains("lead_block"))return new Grade(5,90);
        if(p.contains("tungsten_block"))return new Grade(4.5,250);
        if(p.contains("steel_block") || p.equals("steel_plating"))return STEEL;
        if(p.contains("aluminum_block") || p.contains("aluminium_block"))return new Grade(1.2,110);
        if(p.contains("diamond_block"))return new Grade(1.85,165);
        if(p.contains("emerald_block"))return new Grade(1.75,145);
        if(p.contains("iron_block") || p.equals("industrial_iron_block") || p.equals("industrial_iron")
                || p.equals("iron_door") || p.equals("iron_trapdoor") || p.equals("iron_bars"))return IRON;
        if(p.contains("copper") && (p.contains("block") || p.contains("cut_copper")
                || p.endsWith("copper") || p.endsWith("door") || p.contains("grate")))return COPPER;
        if(p.contains("brass_block") || p.contains("bronze_block"))return new Grade(2.5,125);
        if(p.contains("silver_block") || p.contains("zinc_block") || p.contains("tin_block"))return BASIC_METAL;
        if(p.endsWith("leaves") || p.endsWith("_leaf_pile"))return new Grade(.05,5);
        if(p.endsWith("wool") || p.endsWith("_carpet"))return new Grade(.2,12);
        if(p.endsWith("_log") || p.endsWith("_wood") || p.endsWith("_hyphae")
                || p.equals("crimson_stem") || p.equals("warped_stem") || p.contains("_log_"))return LOG;
        if(p.contains("planks") || p.contains("_plank_") || p.contains("bamboo_mosaic"))return PLANK;
        if(p.contains("glass") || form==Form.PANE || family==Family.GLASS){
            if(p.contains("reinforced") || p.contains("hardened") || p.contains("obsidian"))
                return new Grade(.8,115);
            if(p.contains("framed") && (ns.equals("create") || ns.equals("createframed")))
                return new Grade(.6,60);
            return GLASS;
        }
        if(p.contains("deepslate") || p.contains("blackstone") || p.contains("basalt"))return new Grade(1.75,88);
        if(p.contains("sandstone"))return new Grade(1.2,60);
        if(p.contains("cobblestone"))return new Grade(1.45,64);
        if(p.contains("concrete_powder"))return new Grade(1.05,24);
        if(p.contains("concrete"))return new Grade(1.55,90);
        if(p.contains("terracotta"))return new Grade(1.25,54);
        if(p.endsWith("_bricks") || p.contains("_brick_") || p.equals("bricks"))return new Grade(1.5,80);
        if(p.equals("stone") || p.endsWith("_stone") || p.contains("granite") || p.contains("diorite")
                || p.equals("andesite") || p.endsWith("_andesite") || p.equals("tuff"))return STONE;
        if(p.equals("chest") || p.equals("barrel") || p.equals("trapped_chest"))return new Grade(.45,26);
        if(p.contains("honeycomb") || p.equals("honey_block") || p.equals("slime_block"))return null;
        if(p.equals("dirt") || p.endsWith("_dirt") || p.equals("grass_block") || p.equals("mud")
                || p.equals("sand") || p.equals("red_sand") || p.equals("gravel"))return new Grade(1,24);
        // Keep specialised logic for everything which is not an ordinary construction part.
        if(form==Form.FULL && !ns.equals("chipped") && !ns.equals("everycomp") && !ns.equals("mcwfurnitures")
            && !ns.equals("arts_and_crafts") && !p.endsWith("_block") && !p.endsWith("_tiles")
            && !p.endsWith("_pillar") && !p.endsWith("_panel"))return null;
        return switch(family) {
            case METAL -> BASIC_METAL;
            case ROCK -> STONE;
            case WOOD -> PLANK;
            case EARTH -> new Grade(1,24);
            case SOFT -> new Grade(.25,15);
            default -> form==Form.FURNITURE ? PLANK : null;
        };
    }
}
