package friends.enchant;

import com.leclowndu93150.thaumaturge.config.ThaumaturgeCommonConfig;
import com.leclowndu93150.thaumaturge.content.taint.spread.TaintOrigins;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.config.ModConfig;

public final class WorldPolicy {
    public static boolean allowBiomeExpansion() {return false;}
    public static boolean biomeRewrite(net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> target) {
        return !target.equals(com.leclowndu93150.thaumaturge.data.worldgen.biome.TTBiomes.TAINTED_LANDS);
    }
    public static boolean natural(ServerLevel level,BlockPos pos) {return level.hasChunkAt(pos) && TaintOrigins.isNaturalTaint(level,pos);}
    public static void configure(ModConfig config) {
        if(!config.getModId().equals("thaumaturge") || config.getSpec()!=ThaumaturgeCommonConfig.SPEC)return;
        if(configureValues())config.getLoadedConfig().save();
    }
    public static boolean configureValues() {
        boolean changed=ThaumaturgeCommonConfig.TAINT_FROM_FLUX.get() || ThaumaturgeCommonConfig.PHYSICAL_FLUX_TAINT_OUTBREAKS.get();
        ThaumaturgeCommonConfig.TAINT_FROM_FLUX.set(false);
        ThaumaturgeCommonConfig.PHYSICAL_FLUX_TAINT_OUTBREAKS.set(false);
        return changed;
    }
}
