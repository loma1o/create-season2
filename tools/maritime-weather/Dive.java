package friends.maritime;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.Level;

@net.neoforged.fml.common.EventBusSubscriber(modid="friends_maritime_weather",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class Dive {
    @net.neoforged.bus.api.SubscribeEvent
    public static void water(net.neoforged.neoforge.client.event.ViewportEvent.RenderFog event) {
        if(event.getType()!=FogType.WATER || ShaderSea.replacesOverlay())return;
        float amount=density();
        if(amount<=0)return;
        event.scaleFarPlaneDistance(1f-0.64f*amount);
        event.setCanceled(true);
    }
    @net.neoforged.bus.api.SubscribeEvent
    public static void tint(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor event) {
        if(event.getCamera().getFluidInCamera()!=FogType.WATER || ShaderSea.replacesOverlay())return;
        float amount=density();
        event.setRed(event.getRed()*(1f-0.79f*amount));
        event.setGreen(event.getGreen()*(1f-0.62f*amount));
        event.setBlue(event.getBlue()*(1f-0.51f*amount));
    }
    private Dive(){}
    public static float density(){
        var mc=Minecraft.getInstance();
        var camera=mc.gameRenderer.getMainCamera();
        if(mc.level==null || mc.level.dimension()!=Level.OVERWORLD ||
                camera.getFluidInCamera()!=FogType.WATER)return 0f;
        double depth=Math.max(0,mc.level.getSeaLevel()-camera.getPosition().y);
        return (float)(1.0-Math.exp(-depth/45.0));
    }
}
