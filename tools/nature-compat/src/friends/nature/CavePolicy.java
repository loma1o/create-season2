package friends.nature;

// Applies only to the mod's own server pack, never to higher priority datapacks or client assets.
public final class CavePolicy {
 public static final int PERIOD=6, MAX_BATS=96, BATCH=48, LOOK=16, FLOCK=5, MAX_HUNTERS=12, MAX_BLASTS=4;
 public static int budget(int n){return Math.min(n,BATCH);}
 public static int neighbors(int n){return Math.max(0,Math.min(LOOK,n-1));}
 public static boolean underground(int y){return y>=0 && y<=60;}
 public static boolean ours(String id){return id.equals("mod/caverns_and_chasms");}
 public static boolean allow(String ns,String path){
  if(path.startsWith("recipe/"))return ns.equals("caverns_and_chasms") &&
     (path.equals("recipe/rotten_flesh_block.json")||path.equals("recipe/rotten_flesh.json")||path.equals("recipe/bone_meal_from_bone_flute.json"));
  if(path.startsWith("advancement/")||path.startsWith("remolders/")||path.startsWith("blueprint/structure_repaletters/")||
     path.startsWith("neoforge/biome_modifier/")||path.startsWith("worldgen/structure_set/"))return false;
  return !ns.equals("minecraft") || (!path.startsWith("worldgen/") && !path.startsWith("loot_table/"));
 }
}
