package friends.nature.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import friends.nature.EntityPoseRecovery;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class EntityPoseMixin {
    private static final String FRIENDS_WORLD_ENTITY =
            "renderEntity(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V";
    // NeoForge 21.1.256 uses a fresh root for the world entity loop. Never
    // assume a nested camera, a custom stack or a caller's extra frames are ours.
    @Inject(method = FRIENDS_WORLD_ENTITY, at = @At("HEAD"), require = 1, allow = 1)
    private void friends$rememberRoot(Entity entity, double x, double y, double z, float tick,
            PoseStack poses, MultiBufferSource buffers, CallbackInfo ci,
            @Share("worldEntityRoot") LocalRef<PoseStack.Pose> root) {
        // PoseStack.clear() is the vanilla depth == 1 predicate.
        if (poses.getClass() == PoseStack.class && poses.clear()) root.set(poses.last());
    }

    @Inject(method = FRIENDS_WORLD_ENTITY, at = @At("RETURN"), require = 1)
    private void friends$endEntity(Entity entity, double x, double y, double z, float tick,
            PoseStack poses, MultiBufferSource buffers, CallbackInfo ci,
            @Share("worldEntityRoot") LocalRef<PoseStack.Pose> root) {
        if (poses.clear() || root.get() == null) return;
        var frames = ((EntityPoseFrames) poses).friends$entityFrames();
        int extra = EntityPoseRecovery.restore(frames, root.get(), poses::popPose);
        if (extra > 0) EntityPoseRecovery.report(entity, extra);
    }
}
