package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
@Mixin(FishingHookRenderer.class)
abstract class FloatWaveMixin {
 @Unique private static final String FRIENDS_RENDER="render(Lnet/minecraft/world/entity/projectile/FishingHook;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
 @Inject(method=FRIENDS_RENDER,at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",ordinal=0,shift=At.Shift.AFTER))
 private void friends$float(FishingHook hook,float yaw,float dt,PoseStack pose,MultiBufferSource out,int light,CallbackInfo ci,@Share("drift") LocalDoubleRef drift){
  if(!hook.isInWater()||hook.getHookedIn()!=null)return;
  var pos=hook.getPosition(dt);
  double dy=friends.nature.FloatWave.offset(hook.level(),pos.x,pos.y,pos.z);
  drift.set(dy);pose.translate(0,dy,0);
 }
 // The outer pose moves both parts. Subtract the same displacement from the hand vector.
 @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method=FRIENDS_RENDER,at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/FishingHook;getPosition(F)Lnet/minecraft/world/phys/Vec3;"))
 private Vec3 friends$line(Vec3 pos,@Share("drift") LocalDoubleRef drift){return pos.add(0,drift.get(),0);}
}
