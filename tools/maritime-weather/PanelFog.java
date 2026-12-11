package friends.maritime;
import com.mojang.blaze3d.systems.RenderSystem;
import friends.maritime.mixin.PanelFogAccess;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import org.joml.Vector3d;

public final class PanelFog {
    private PanelFog() {}
    public static void run(Camera camera, DeltaTracker timer, Runnable draw) {
        var client=Minecraft.getInstance();
        float red=PanelFogAccess.friends$getRed(),green=PanelFogAccess.friends$getGreen(),blue=PanelFogAccess.friends$getBlue();
        int target=PanelFogAccess.friends$getTarget(),previous=PanelFogAccess.friends$getPrevious();
        long time=PanelFogAccess.friends$getTime();
        var iris=CapturedRenderingState.INSTANCE;
        var irisColor=new Vector3d(iris.getFogColor());float irisDensity=iris.getFogDensity();
        float[] shader=RenderSystem.getShaderFogColor().clone(),clear=new float[4];
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE,clear);
        try {
            float partial=timer.getGameTimeDeltaPartialTick(false);
            int chunks=Math.max(2,Math.round(client.gameRenderer.getRenderDistance()/16f));
            // Veil renders LevelRenderer directly, bypassing GameRenderer's fog-colour setup.
            // Use this camera's sky/biome instead of an Iris/main-view black fog colour.
            PanelFogAccess.friends$setTime(-1L);
            FogRenderer.setupColor(camera,partial,client.level,chunks,client.gameRenderer.getDarkenWorldAmount(partial));
            FogRenderer.levelFogColor();
            // Empty/unloaded distance has no terrain fragments to fog. Clear only the
            // feed colour attachment to its sky/fog colour, rather than a black void.
            GL30.glClearBufferfv(GL11.GL_COLOR,0,new float[]{PanelFogAccess.friends$getRed(),
                PanelFogAccess.friends$getGreen(),PanelFogAccess.friends$getBlue(),1f});
            draw.run();
        } finally {
            PanelFogAccess.friends$setRed(red);PanelFogAccess.friends$setGreen(green);PanelFogAccess.friends$setBlue(blue);
            PanelFogAccess.friends$setTarget(target);PanelFogAccess.friends$setPrevious(previous);PanelFogAccess.friends$setTime(time);
            iris.setFogColor((float)irisColor.x,(float)irisColor.y,(float)irisColor.z);iris.setFogDensity(irisDensity);
            RenderSystem.setShaderFogColor(shader[0],shader[1],shader[2],shader[3]);
            RenderSystem.clearColor(clear[0],clear[1],clear[2],clear[3]);
        }
    }
}
