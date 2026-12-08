package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.client.SubmarineFogHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SubmarineFogHandler.class, remap = false)
interface HullFogAccessor {
    @Accessor("cachedShouldFog")
    static boolean friends$exteriorWater() { throw new AssertionError(); }
}
