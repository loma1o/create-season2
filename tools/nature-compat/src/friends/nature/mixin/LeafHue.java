package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

@Pseudo
@Mixin(targets="com.github.alexthe666.alexsmobs.client.render.layer.LayerLeafcutterAntLeaf",remap=false)
abstract class LeafHue {
    private static final String LEAF_PATH = "textures/entity/leafcutter_ant_leaf_";

    @Redirect(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;FFFFFF)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/RenderType;entityCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType friends$greenTexture(ResourceLocation original) {
        return RenderType.entityCutoutNoCull(original.getPath().startsWith(LEAF_PATH)
            ? ResourceLocation.fromNamespaceAndPath("friends_nature_compat", original.getPath()) : original);
    }

    @Redirect(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;FFFFFF)V",
        at=@At(value="INVOKE",target="Lcom/github/alexthe666/alexsmobs/client/render/AMColorUtil;packColor(FFFF)I"))
    private int friends$whiteVertexColor(float red,float green,float blue,float alpha) {
        return 0xffffffff;
    }
}
