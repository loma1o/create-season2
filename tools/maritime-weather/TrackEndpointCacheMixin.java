package friends.maritime.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import friends.maritime.TrackEndpointCache;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets="com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviourRenderer",remap=false,priority=900)
abstract class TrackEndpointCacheMixin {
    @WrapMethod(method="bnt$endPoints")
    private static List<Vec3> friends$reuseEndpoints(Vec3 before,Vec3 point,Vec3 after,
            CogwheelChainType.ChainRenderInfo info,Vec3 axis,Matrix3f matrix,Operation<List<Vec3>> original) {
        var cache=TrackEndpointCache.LOCAL.get();
        var hit=cache.find(before,point,after,info,axis,matrix);
        if(hit!=null)return hit;
        var result=original.call(before,point,after,info,axis,matrix);
        cache.put(result);
        return result;
    }
}
