package friends.maritime.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = {
    "com.vinlanx.explosionoverhaul.GlassBreakingEffects$DelayedGlassEffect",
    "com.vinlanx.explosionoverhaul.RedstoneLampEffects$DelayedLampEffect"
}, remap = false)
abstract class ExplosionExtraAudioMixin {
    @Redirect(method = "*", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/level/ServerLevel;playSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void friends$skipExtraBlockAudio(ServerLevel level, Player player, BlockPos pos,
            SoundEvent sound, SoundSource source, float volume, float pitch) {
        // Ordinary block destruction already supplies the pack's sound.
    }
}
