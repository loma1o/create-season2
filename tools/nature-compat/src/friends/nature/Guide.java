package friends.nature;

import java.util.Locale;
import friends.maritime.FishingSpecies;

public final class Guide {
    public static final String[] HABITATS={"Все биомы","Реки","Пруды","Болота","Джунгли","Океан","Тёплый океан","Глубокий океан","Холодные воды","Край","Незер · лава","Пещеры"};
    public static final String[] WEATHER={"Любая погода","Ясно","Дождь","Гроза","Любят дождь","Любят грозу"};
    public static final String[] RARITY={"Обычная","Необычная","Редкая","Легендарная"};
    public static final int[] COLORS={0xff91b7bf,0xff64e2a6,0xffb7a0ff,0xffffbf59};
    public static int rarity(Atlas.Fish f){
        if(f.weight()>0)return f.weight()<=3?3:f.weight()<=9?2:f.weight()<=19?1:0;
        return switch(f.id()){
            case "nd_searing_cod","nd_glowdine" -> 0;
            case "nd_wither_bonefish","nd_magmacubefish" -> 2;
            case "nd_lava_pufferfish","nd_bonefish","nd_obsidianfish","nd_eyeball_fish","nd_blazefish" -> 1;
            case "nd_soulsucker","nd_fortress_grouper" -> 3;

            case "ancient_coelacanth","king_sturgeon" -> 3;
            case "abyssal_angler","emperor_arowana","coral_empress","thunderfin","glacier_pike" -> 2;
            case "cod","salmon","tropical","puffer","ua_pike","ua_perch" -> 0;
            default -> 1;
        };
    }
    public static boolean matches(Atlas.Fish f,int zone,int weather,String query){
        if((zone==11&&!f.zone().equals("C"))||(zone==10 && !f.zone().equals("L")) || (f.zone().equals("L") && weather!=0))return false;
        boolean rain=f.id().equals("storm_marlin")||f.id().equals("ha_golden_dorado"),storm=f.id().equals("thunderfin")||f.id().equals("ha_oarfish");
        if(!switch(weather){
            case 1 -> !rain&&!storm;
            case 2 -> !storm;
            case 4 -> rain||f.bonus().equals("R");
            case 5 -> rain||storm||f.bonus().equals("S")||f.bonus().equals("R");
            default -> true;
        })return false;
        String id=f.id();
        if(zone>0&&!switch(f.zone()){
            case "C" -> zone==11;
            case "L" -> zone==10;
            case "F" -> zone<=4||zone==8;
            case "B" -> zone==7;
            case "W" -> zone==6;
            case "O" -> zone>=5&&zone<=7;
            case "R" -> zone==1;
            default -> switch(id){
                case "aq_atlantic_cod","aq_blackfish","aq_pacific_halibut","aq_pollock" -> zone==5||zone==7||zone==8;
                case "aq_atlantic_halibut","aq_atlantic_herring" -> zone==5||zone==7||zone==8;
                case "aq_pink_salmon" -> zone==1||zone==2||zone==5||zone==7||zone==8;
                case "aq_rainbow_trout" -> zone==1||zone==5||zone==7||zone==8;
                case "aq_bayad","aq_boulti","aq_capitaine","aq_synodontis","aq_red_shrooma","aq_brown_shrooma" -> zone==2;
                case "aq_arapaima","aq_piranha","aq_tambaqui" -> zone==4;
                case "aq_jellyfish","aq_red_grouper","aq_tuna" -> zone>=5&&zone<=7||zone==8;
                case "aq_smallmouth_bass","aq_bluegill","aq_brown_trout","aq_carp","aq_catfish","aq_gar","aq_minnow","aq_muskellunge","aq_perch" -> zone<=3||zone==8;
                case "golden_bass","copper_trout","whiskered_catfish","mudskip_gar" -> zone==1;
                case "lake_perch","mirror_carp","moonlit_koi" -> zone==2;
                case "swamp_lurker","ua_perch" -> zone==3;
                case "ua_pike" -> zone==1||zone==3;
                case "jungle_piranha","emperor_arowana" -> zone==4;
                case "silver_herring","sunfin_tuna","storm_marlin","thunderfin" -> zone>=5&&zone<=7;
                case "coral_empress","ember_snapper" -> zone==6;
                case "deep_grouper","abyssal_angler","ancient_coelacanth" -> zone==7;
                case "glacier_pike","frostfin_char" -> zone==8;
                case "void_skate" -> zone==9;
                default -> true;
            };
        })return false;
        return (FishingSpecies.name(id)+" "+id+" "+f.place()+" "+(storm?"гроза шторм":rain?"дождь гроза":"")).toLowerCase(Locale.ROOT).replace('ё','е')
            .contains(query.trim().toLowerCase(Locale.ROOT).replace('ё','е'));
    }
}
