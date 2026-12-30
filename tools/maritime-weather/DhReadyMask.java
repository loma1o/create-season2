package friends.maritime;

import com.mojang.blaze3d.platform.GlStateManager;
import java.util.Arrays;
import java.util.Collection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;

public final class DhReadyMask {
    private static final int[] next=new int[DhReadyGrid.PIXELS], current=new int[DhReadyGrid.PIXELS];
    private static DynamicTexture texture;
    private static ClientLevel level;
    private static boolean valid;

    private DhReadyMask() {}

    public static void register(UniformHolder holder) {
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsDhReadyActive",
                (java.util.function.DoubleSupplier)()->valid && !CameraFeedPass.active() ? 1 : 0);
    }

    public static int textureId() {
        return texture==null?0:texture.getId();
    }

    public static void update(Camera camera, Collection<RenderSection> sections, int visibleFrame) {
        if(CameraFeedPass.active() || IrisApi.getInstance().isRenderingShadowPass())return;
        var world=Minecraft.getInstance().level;
        if(world==null || !IrisApi.getInstance().isShaderPackInUse()) {valid=false;return;}
        var pos=camera.getPosition();
        int centerX=(int)Math.floor(pos.x/16.0),centerZ=(int)Math.floor(pos.z/16.0);
        Arrays.fill(next,0);
        for(var section:sections) {
            if(section.isBuilt() && !section.isDisposed() && section.getLastVisibleFrame()==visibleFrame)
                DhReadyGrid.mark(next,section.getChunkX(),section.getChunkY(),section.getChunkZ(),centerX,centerZ);
        }
        boolean reset=texture==null || level!=world;
        if(!reset && valid && Arrays.equals(current,next))return;
        int previous=GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            if(reset) {
                if(texture!=null)texture.close();
                texture=new DynamicTexture(DhReadyGrid.SIDE,DhReadyGrid.SIDE*DhReadyGrid.LAYERS,true);
                texture.setFilter(false,false);
                level=world;
            }
            var image=texture.getPixels();
            for(int i=0;i<next.length;i++)
                if(reset || current[i]!=next[i])image.setPixelRGBA(i%DhReadyGrid.SIDE,i/DhReadyGrid.SIDE,next[i]);
            texture.upload();
            System.arraycopy(next,0,current,0,next.length);
            valid=true;
        } finally {GlStateManager._bindTexture(previous);}
    }
}
