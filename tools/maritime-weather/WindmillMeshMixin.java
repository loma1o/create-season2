package friends.maritime.mixin;

import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import friends.maritime.WindmillDetail;
import net.createmod.catnip.render.ShadeSeparatingSuperByteBuffer;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.render.TemplateMesh;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ShadeSeparatingSuperByteBuffer.class, remap = false)
abstract class WindmillMeshMixin implements WindmillDetail {
    @Shadow @Final private TemplateMesh template;
    @Shadow @Final private int[] shadeSwapVertices;
    @Shadow @Final private boolean invertFakeDiffuseNormal;
    @Unique private SuperByteBuffer friends$farSails;

    @Override public SuperByteBuffer friends$distantSails(BearingContraption bearing) {
        if (friends$farSails == null) {
            var mesh = shadeSwapVertices.length == 0 && WindmillDetail.simple(bearing)
                    ? WindmillDetail.trim(template, bearing.getSailBlocks()) : null;
            friends$farSails = mesh == null ? (SuperByteBuffer)(Object)this
                    : new ShadeSeparatingSuperByteBuffer(mesh, new int[0], invertFakeDiffuseNormal);
        }
        return friends$farSails;
    }
}
