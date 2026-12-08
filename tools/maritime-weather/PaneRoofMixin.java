package friends.maritime.mixin;

import friends.maritime.PaneRoofMap;
import java.nio.FloatBuffer;
import java.util.function.Predicate;
import net.antopfr.advancedweather.client.frost.RoofMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=RoofMap.class,remap=false)
abstract class PaneRoofMixin {
    @Shadow @Final private static BlockPos.MutableBlockPos CURSOR;
    @Inject(method="scan",at=@At("HEAD"))
    private static void friends$begin(ClientLevel level,LevelChunk chunk,int x,int z,int top,CallbackInfo ci) { PaneRoofMap.begin(level,x,z); }
    @Redirect(method="scan",at=@At(value="INVOKE",target="Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"),require=3)
    private static boolean friends$shape(Predicate<Object> predicate,Object value) {
        PaneRoofMap.capture((BlockState)value,CURSOR);
        return predicate.test(value);
    }
    @Inject(method="scan",at=@At("RETURN"))
    private static void friends$finish(ClientLevel level,LevelChunk chunk,int x,int z,int top,CallbackInfo ci) { PaneRoofMap.finish(); }
    @Inject(method="send",at=@At("TAIL"))
    private static void friends$upload(int first,int count,FloatBuffer buffer,CallbackInfo ci) { PaneRoofMap.upload(first,count); }
    @Inject(method="bind",at=@At("TAIL"))
    private static void friends$bind(CallbackInfo ci) { PaneRoofMap.bind(); }
}
