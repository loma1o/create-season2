package dev.createfriends.adventure;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** Percent chances for the one native Simply Swords/More shared selection. */
public final class LootPolicy {
    private static final Set<String> MID=Set.of(
        "minecraft:chests/abandoned_mineshaft", "minecraft:chests/desert_pyramid",
        "minecraft:chests/jungle_temple", "minecraft:chests/simple_dungeon",
        "minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing");
    private static final Set<String> HIGH=Set.of(
        "minecraft:chests/ancient_city", "minecraft:chests/bastion_treasure",
        "minecraft:chests/end_city_treasure", "minecraft:chests/woodland_mansion");
    public static float chance(String id) {return HIGH.contains(id)?2.5f:MID.contains(id)?1f:0f;}
    public static float uniqueChance(ResourceLocation id) {return chance(id.toString());}
    public static boolean eligible(boolean nativeEligible,ResourceLocation id) {
        return nativeEligible && uniqueChance(id)>0;
    }
    public static int weaponCooldown(int nativeTicks,net.minecraft.world.entity.LivingEntity actor) {
        return nativeTicks;
    }
}
