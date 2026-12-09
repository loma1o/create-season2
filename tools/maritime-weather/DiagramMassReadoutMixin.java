package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.rieno.gadgetsandgizmos.lib.client.render.SimulatedDiagramMiniRenderer", remap = false)
abstract class DiagramMassReadoutMixin {
    // Target teardown clears the measured mass, but visibility is a user preference.
    @WrapWithCondition(method = "releaseScreen", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
        target = "Lcom/rieno/gadgetsandgizmos/lib/client/render/SimulatedDiagramMiniRenderer;massReadoutVisible:Z"))
    private boolean friends$keepVisibility(@Coerce Object renderer, boolean visible) {
        return false;
    }
}
