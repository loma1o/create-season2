package friends.nature;
import net.minecraft.nbt.CompoundTag;
public final class FishRules {
 private FishRules(){}
 public static boolean replaceable(CompoundTag data){
  var reel=data.getCompound("reelrivals");
  return !reel.getBoolean("weighed")&&(!reel.contains("species")||reel.getBoolean("common")&&reel.getBoolean("unweighed"));
 }
}
