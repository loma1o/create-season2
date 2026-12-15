package friends.nature.mixin;
import friends.nature.ReelHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
@Mixin(value=FishingHookRenderer.class,remap=false)
abstract class BobberMixin {
 @Unique private static int friends$tint;
 @Inject(method="render(Lnet/minecraft/world/entity/projectile/FishingHook;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"))
 private void friends$owner(FishingHook hook,float yaw,float dt,PoseStack ps,MultiBufferSource buffers,int light,CallbackInfo ci){
  friends$tint=hook.getPlayerOwner()==Minecraft.getInstance().player?ReelHud.tint():0;
 }
 @ModifyArg(method="vertex",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/VertexConsumer;addVertex(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),index=1)
 private static float friends$shape(float x){
  return x*switch(friends$tint){case 0xff67e2c6->.72f;case 0xffffca65->1.22f;case 0xffc7a6ff->.87f;default->1f;};
 }
 @ModifyArg(method={"vertex","stringVertex"},at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),index=0,require=2)
 private static int friends$color(int color){return friends$tint==0||friends$tint==0xffeeeeee?color:friends$tint;}
}
