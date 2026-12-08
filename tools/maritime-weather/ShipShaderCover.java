package friends.maritime;

import friends.maritime.mixin.TerrainCoverAccessor;
import net.minecraft.client.renderer.ShaderInstance;

/** Shared by the Sable pass boundary and Iris's later per-program uniform upload. */
public final class ShipShaderCover {
    public static void apply(ShaderInstance shader,boolean renderingShip,boolean upload) {
        for (String prefix : ShipCover.PREFIXES) {
            if (!ShipCover.sand) set(shader,prefix+"AwSnow",renderingShip?ShipCover.ZERO:ShipCover.snow,upload);
            set(shader,prefix+"AwFrost",renderingShip?ShipCover.ZERO:ShipCover.frost,upload);
        }
    }
    private static void set(ShaderInstance shader,String name,float[] value,boolean upload) {
        TerrainCoverAccessor.friends$set(shader,name,value);
        var uniform=shader.getUniform(name);
        if (upload && uniform!=null) uniform.upload();
    }
}
