package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.seibel.distanthorizons.core.dataObjects.render.bufferBuilding.LodBufferContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** DH 3.3.3 sizes the two arrays independently before publishing a container.
 * Reject only an empty pass, ahead of the per-buffer program / offset / Iris event.
 * Never suppress a bind, per-buffer event, stamp lock or draw for a populated array. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram_neoforge", remap = false)
abstract class DhEmptyPassMixin {
    @Redirect(method = "render", require = 1, allow = 1, at = @At(value = "FIELD",
        target = "Lcom/seibel/distanthorizons/core/dataObjects/render/bufferBuilding/LodBufferContainer;buffersUploaded:Z"))
    private boolean friends$hasGeometry(LodBufferContainer container, @Local(argsOnly = true) boolean opaque) {
        if (!container.buffersUploaded) return false;
        var buffers = opaque ? container.vboOpaqueWrappers : container.vboTransparentWrappers;
        return buffers != null && buffers.length != 0;
    }
}
