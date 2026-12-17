package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets="com.github.alexthe666.alexsmobs.client.render.layer.LayerLeafcutterAntLeaf",remap=false)
abstract class LeafHue {
    @Redirect(
        method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;FFFFFF)V",
        at=@At(value="INVOKE",target="Lcom/github/alexthe666/alexsmobs/client/render/AMColorUtil;packColor(FFFF)I"))
    private int friends$leafGreen(float a,float b,float c,float d){
        int packed=com.github.alexthe666.alexsmobs.client.render.AMColorUtil.packColor(a,b,c,d);
        return (packed&0xffffff)==0xffffff?(packed&0xff000000)|0x699641:packed;
    }
}
