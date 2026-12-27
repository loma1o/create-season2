package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainBufferContainer;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;
import friends.maritime.DhPassBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** DH 3.5 supplies an already uploaded list. Remove empty draws only for the
 * current pass, including the new opaque-without-SSAO pass. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram_neoforge", remap = false)
abstract class DhEmptyPassMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1, allow = 1)
    private IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> friends$visibleBuffers(
            IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> buffers,
            @Local(argsOnly = true) EDhApiTerrainRenderPass pass) {
        return DhPassBuffers.forPass(buffers, pass);
    }
}
