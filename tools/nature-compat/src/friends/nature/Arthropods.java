package friends.nature;

import java.util.Set;

// The live entity tags are primary. Fall back to exact registry names for
// untagged species; avoid substring tests such as "moth" in "mammoth".
public final class Arthropods {
 private Arthropods(){}
 private static final Set<String> TYPES=Set.of(
  "spider","cave_spider","silverfish","endermite","bee","cave_centipede","grottol",
  "golden_moth","scuttler","dragonfly","silk_moth","amethyst_crab","summoned_amethyst_crab",
  "clawdian","isopod","cochineal","jumping_spider","ladybug","leaf_insect","roly_poly","stag_beetle",
  "stick_bug","weevil","coconut_crab","ice_spider","firefly_swarm","ant","butterfly","caterpillar",
  "crab","desert_scorpion","firefly","giant_isopod","jungle_scorpion","mars_moth","mercury_roach",
  "venus_scorpion","possessed_bee","possessed_endermite","wild_cave_spider","wild_horde_silverfish",
  "wild_silverfish","wild_spider","eldritch_crab","mind_spider","taint_crawler","taint_swarm");
 public static boolean familiar(String ns,String path){
  return ns.equals("alexsmobs")&&path.equals("leafcutter_ant")
      ||ns.equals("naturalist")&&(path.equals("ant")||path.equals("crab"))||ns.equals("ecologics")&&path.equals("coconut_crab")
      ||ns.equals("mowziesmobs")&&path.equals("grottol");
 }
 public static boolean mob(String ns,String path){
  if(familiar(ns,path))return false;
  if(ns.equals("alexsmobs")&&Set.of("centipede_head","centipede_body","centipede_tail").contains(path))return true;
  return ns.equals("arphex")||ns.equals("productivebees")||TYPES.contains(path)
    ||path.endsWith("_spider")||path.endsWith("_centipede")||path.endsWith("_silverfish");
 }
 private static final String[] CALLS={"spider","cave_spider","silverfish","endermite","bee","grottol",
   "crab","golden_moth","scuttler","dragonfly","silk_moth","ladybug","leaf_insect","coconut_crab",
   "ice_spider","firefly_swarm","butterfly","caterpillar","firefly","giant_isopod","scorpion","ant",
   "cochineal","roly_poly","weevil","clawdian","isopod","mars_moth","mercury_roach","venus_scorpion",
   "eldritch_crab","mind_spider","taint_crawler","taint_swarm","stag_beetle","jumping_spider","stick_bug"};
 public static boolean sound(String ns,String path){
  if(ns.equals("naturalist")&&path.startsWith("entity.crab.")||ns.equals("ecologics")&&path.startsWith("entity.coconut_crab.")
    ||ns.equals("mowziesmobs")&&(path.startsWith("grottol")||path.startsWith("entity.grottol.")))return false;
  if(ns.equals("alexsmobs")&&path.startsWith("leafcutter_ant_")
    ||ns.equals("naturalist")&&path.startsWith("entity.ant."))return false;
  if(ns.equals("arphex")||ns.equals("alexsmobs")&&path.startsWith("centipede_"))return true;
  if(ns.equals("thaumaturge")&&(path.startsWith("crab")||path.equals("fly")))return true;
  if(ns.equals("cataclysm")&&path.startsWith("crab_"))return true;
  if(ns.equals("crittersandcompanions")&&path.equals("get_stick_bugged"))return true;
  if(ns.equals("minecraft")&&path.equals("entity.parrot.imitate.spider"))return true;
  int start=path.indexOf("entity.");
  if(start<0&&!ns.equals("northstar")&&!ns.equals("mowziesmobs")&&!ns.equals("productivebees"))return false;
  int offset=start<0?0:start+7;
  for(String name:CALLS)if(path.startsWith(name,offset)){
   int end=offset+name.length();
   if(end==path.length()||path.charAt(end)=='.'||path.charAt(end)=='_')return true;
  }
  return false;
 }
}
