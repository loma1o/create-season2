package friends.nature;

// Explicit gameplay profiles, indexed in the same order as ReelHud.names.
final class Temperaments {
 static int profile(String species){
  return switch(species){
   // Спокойная
   case "cod", "tropical", "lake_perch", "mirror_carp",
        "ua_perch", "ha_carp", "ha_sunfish", "ha_clownfish",
        "ha_boxfish", "ha_snailfish", "ha_seahorse", "ha_discus",
        "ha_gourami", "ha_goldfish", "ha_blobfish", "nd_searing_cod",
        "cc_cavefish", "cc_koi", "aq_atlantic_cod", "aq_pollock",
        "aq_boulti", "aq_bluegill", "aq_carp", "aq_perch" -> 0;
   // Юркая
   case "golden_bass", "ember_snapper", "jungle_piranha", "copper_trout",
        "silver_herring", "ha_piranha", "ha_surgeonfish", "ha_damselfish",
        "ha_tiger_barb", "ha_flying_fish", "ha_pearlfish", "ha_flashlight_fish",
        "ha_squirrelfish", "ha_betta", "ha_danio", "ha_tetra",
        "ha_african_butterflyfish", "ha_mackerel", "ha_herring", "ha_needlefish",
        "nd_glowdine", "nd_blazefish", "cf_opal_loach", "aq_atlantic_herring",
        "aq_rainbow_trout", "aq_smallmouth_bass", "aq_minnow", "aq_piranha" -> 1;
   // Сильная
   case "storm_marlin", "king_sturgeon", "deep_grouper", "sunfin_tuna",
        "thunderfin", "emperor_arowana", "ha_trevally", "ha_sheepshead_wrasse",
        "ha_stingray", "ha_sea_bass", "ha_ocean_sunfish", "ha_tuna",
        "ha_mahi", "ha_opah", "ha_golden_dorado", "nd_fortress_grouper",
        "aq_pacific_halibut", "aq_atlantic_halibut", "aq_bayad", "aq_capitaine",
        "aq_catfish", "aq_gar", "aq_muskellunge", "aq_arapaima",
        "aq_tambaqui", "aq_red_grouper", "aq_tuna" -> 2;
   // Хитрая
   case "midnight_eel", "swamp_lurker", "moonlit_koi", "abyssal_angler",
        "void_skate", "ua_lionfish", "ha_dragonfish", "ha_hagfish",
        "ha_anglerfish", "ha_barreleye", "ha_stonefish", "ha_john_dory",
        "ha_moray_eel", "ha_ratfish", "ha_oarfish", "nd_soulsucker",
        "nd_eyeball_fish", "cf_echo_eel", "aq_synodontis", "aq_brown_shrooma",
        "aq_red_shrooma", "aq_jellyfish" -> 3;
   // Упрямая
   case "salmon", "puffer", "frostfin_char", "whiskered_catfish",
        "mudskip_gar", "glacier_pike", "coral_empress", "ancient_coelacanth",
        "ua_pike", "ha_trout", "ha_pleco", "ha_cichlid",
        "ha_blowfish", "ha_triggerfish", "ha_parrotfish", "ha_rockfish",
        "ha_coelacanth", "nd_wither_bonefish", "nd_lava_pufferfish", "nd_bonefish",
        "nd_obsidianfish", "nd_magmacubefish", "aq_blackfish", "aq_pink_salmon",
        "aq_brown_trout" -> 4;
   default -> -1;
  };
 }
}
