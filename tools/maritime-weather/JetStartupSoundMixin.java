package friends.maritime.mixin;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "munurak.jetchamber.JetChamber", remap = false)
abstract class JetStartupSoundMixin {
    @Redirect(method = "startSound", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private static void friends$moveStartupSound(Level level, Player excluded, double x, double y, double z,
            SoundEvent sound, SoundSource source, float volume, float pitch,
            Level engineLevel, BlockPos enginePos, double spool) {
        var ship = Sable.HELPER.getContaining(level, enginePos);
        if (!(level instanceof ServerLevel server) || ship == null) {
            level.playSound(excluded, x, y, z, sound, source, volume, pitch);
            return;
        }
        // Select listeners in world space, but retain the plot address in the packet.
        // Sable's client SoundEngine then creates its moving sound delegate.
        var local = enginePos.getCenter();
        var world = ship.logicalPose().transformPosition(local);
        double range = sound.getRange(volume);
        var packet = new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
            source, local.x, local.y, local.z, volume, pitch, server.random.nextLong());
        for (var player : server.players()) {
            if (player != excluded && player.distanceToSqr(world) < range * range) {
                player.connection.send(packet);
            }
        }
    }
}
