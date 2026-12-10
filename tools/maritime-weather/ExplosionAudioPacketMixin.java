package friends.maritime.mixin;

import com.vinlanx.explosionoverhaul.PacketHandler;
import com.vinlanx.explosionoverhaul.PlayTrackedSoundPacket;
import com.vinlanx.explosionoverhaul.SuppressExplosionSoundPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandler.class, remap = false)
abstract class ExplosionAudioPacketMixin {
    @Inject(method = "send", at = @At("HEAD"), cancellable = true)
    private void friends$preservePackAudio(PacketHandler.PacketTarget target, CustomPacketPayload payload, CallbackInfo ci) {
        if (payload instanceof SuppressExplosionSoundPacket || payload instanceof PlayTrackedSoundPacket) ci.cancel();
    }
}
