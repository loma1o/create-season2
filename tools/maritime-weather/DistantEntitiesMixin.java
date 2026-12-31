package friends.maritime.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureTemplate.class)
abstract class DistantEntitiesMixin {
    // DH 3.5.0 discards every entity in its rough preview. Preparing a village
    // cat there still asks the real server for chunks during finalizeSpawn.
    // Match only the preview class, without linking a client mod on dedicated servers.
    @Inject(method = "addEntitiesToWorld", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void friends$skipRoughEntities(ServerLevelAccessor world, BlockPos pos,
            StructurePlaceSettings settings, CallbackInfo ci) {
        String type = world.getClass().getName();
        if (type.equals("com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.chunkGen.DhRoughWorldGenLevel")
                || type.equals("com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.chunkGen.DhRoughWorldGenLevel_neoforge")) {
            ci.cancel();
        }
    }
}
