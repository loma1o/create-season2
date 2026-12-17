package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.AbstractVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets="dev.otectus.mcamobcompat.client.CharacterRenderHandler",remap=false)
abstract class MobCompatLabels {
    @WrapWithCondition(method="postActorWorldHooks", at=@At(value="INVOKE",
        target="Ldev/otectus/mcamobcompat/client/CharacterRenderHandler;renderUnscaledNameTag(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/network/chat/Component;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private static boolean friends$realName(LivingEntity actor, Component name, float y,
            PoseStack pose, MultiBufferSource buffers, int packedLight) {
        return actor instanceof AbstractVillager || actor instanceof Player || actor.hasCustomName();
    }
}
