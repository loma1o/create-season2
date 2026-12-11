package friends.maritime;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class PanelFeedAlpha {
    private PanelFeedAlpha() {}
    public static void opaque(RenderTarget output) {
        int read=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int[] mask=new int[4];float[] clear=new float[4];
        GL11.glGetIntegerv(GL11.GL_COLOR_WRITEMASK,mask);
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE,clear);
        try {
            output.bindWrite(false);
            GlStateManager._disableScissorTest();
            // Vanilla clears empty distance with alpha zero. The monitor is an opaque
            // picture: Complementary must not discard those pixels over its black panel.
            // Run after the final resolve, so a later world clear cannot undo this.
            RenderSystem.colorMask(false,false,false,true);
            RenderSystem.clearColor(0,0,0,1);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT,false);
        } finally {
            RenderSystem.colorMask(mask[0]!=0,mask[1]!=0,mask[2]!=0,mask[3]!=0);
            RenderSystem.clearColor(clear[0],clear[1],clear[2],clear[3]);
            if(scissor)GlStateManager._enableScissorTest();
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
        }
    }
}
