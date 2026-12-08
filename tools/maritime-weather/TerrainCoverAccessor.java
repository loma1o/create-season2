package friends.maritime.mixin;

import net.antopfr.advancedweather.client.render.TerrainUniforms;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = TerrainUniforms.class, remap = false)
public interface TerrainCoverAccessor {
    @Invoker("set")
    static void friends$set(ShaderInstance shader, String name, float[] value) { throw new AssertionError(); }
}
