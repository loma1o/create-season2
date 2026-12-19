package friends.nature.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.DifficultyInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="com.teamabnormals.caverns_and_chasms.common.entity.monster.creeper.Deeper",remap=false)
abstract class DeeperHat {
    // This test selects decorative hats. During worldgen do not ask the server thread for a full chunk.
    @Redirect(method="finalizeSpawn",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/StructureManager;hasAnyStructureAt(Lnet/minecraft/core/BlockPos;)Z"),require=1)
    private boolean friends$knownStructure(StructureManager manager,BlockPos pos,ServerLevelAccessor world,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData group){
        LevelChunk chunk=world.getLevel().getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        return chunk!=null && chunk.hasAnyStructureReferences();
    }
}

@Mixin(targets="com.crispytwig.naturalist.world.entity.animal.whale.Whale",remap=false)
abstract class WhaleWater {
    @Redirect(method="isPartAboveWater",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"),require=1)
    private boolean friends$water(Level level,BlockPos pos){
        if(!(level instanceof ServerLevel server))return level.isWaterAt(pos);
        var chunk=server.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        return chunk==null || chunk.getFluidState(pos).is(FluidTags.WATER);
    }
}

// Both visual probes return NaN when the column has no visible water. Use that
// same path for a missing chunk, before the first of up to 25 fluid queries.
@Mixin(targets={"dev.ashok.sablewaves.visual.CrestParticles","dev.ashok.sablewaves.visual.OceanEffects"},remap=false)
abstract class LoadedCrests {
    @Inject(method="findWaterSurface",at=@At("HEAD"),cancellable=true,require=1)
    private static void friends$skipUnloaded(ServerLevel level,double x,double y,double z,CallbackInfoReturnable<Double> cir){
        if(level.getChunkSource().getChunkNow((int)Math.floor(x)>>4,(int)Math.floor(z)>>4)==null)cir.setReturnValue(Double.NaN);
    }
}

@Mixin(targets="friends.maritime.LocalSea",remap=false)
abstract class LoadedWind {
    @Redirect(method="weather",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z"),require=1)
    private static boolean friends$ready(Level level,BlockPos pos){
        return level instanceof ServerLevel server
            ? server.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null : level.hasChunkAt(pos);
    }
}

@Mixin(targets="dev.lopyluna.gnkinetics.register.GearsRotationPropagation",remap=false)
abstract class LoadedGears {
    @Redirect(method={"addPropagationLocations","removePropagationLocations"},at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),require=3)
    private static BlockState friends$loadedState(Level level,BlockPos pos){
        if(!(level instanceof ServerLevel server))return level.getBlockState(pos);
        var chunk=server.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        return chunk==null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
    }
}
