package friends.maritime.mixin;
import friends.maritime.ChunkSnow;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=PlayerChunkSender.class,remap=false)
abstract class ChunkSnowSendMixin {
    @Inject(method="sendChunk",at=@At("HEAD"))
    private static void friends$catchUp(ServerGamePacketListenerImpl connection,ServerLevel level,LevelChunk chunk,CallbackInfo ci) { ChunkSnow.beforeSend(level,chunk); }
}
