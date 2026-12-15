package friends.nature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.veinkeepers.entity.JerryEntity;
import java.nio.file.*;
import java.io.IOException;
import net.minecraft.client.*;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.lwjgl.glfw.GLFW;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

@EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
public final class CaveClient {
    private static final Path SHOW=FMLPaths.CONFIGDIR.get().resolve("friends-show-spiders.txt");
    private static final KeyMapping KEY=new KeyMapping("key.friends_nature.spiders",GLFW.GLFW_KEY_F8,"key.categories.misc");
    public static boolean hide=!Files.exists(SHOW);
    public static EntityRenderer<Spider> substitute;
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){event.register(KEY);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var client=Minecraft.getInstance();
        if(client.player==null || client.screen!=null)return;
        while(KEY.consumeClick()){
            try{
                if(hide)Files.writeString(SHOW,"Show spider models. Toggle with the in-game key.\n");
                else Files.deleteIfExists(SHOW);
                hide=!hide;
                client.player.displayClientMessage(Component.translatable(hide?"friends_nature.hidden":"friends_nature.visible"),true);
            } catch(IOException ex){client.player.displayClientMessage(Component.translatable("friends_nature.save_error"),true);}
        }
    }
    @SubscribeEvent public static void sounds(PlaySoundEvent event){
        var sound=event.getSound();
        if(hide && sound!=null && sound.getLocation().toString().startsWith("minecraft:entity.spider."))event.setSound(null);
    }
    @SubscribeEvent @SuppressWarnings({"unchecked","rawtypes"})
    public static void layers(EntityRenderersEvent.AddLayers event){
        var context=event.getContext();
        substitute=new MobRenderer<Spider,SlimeModel<Spider>>(context,new SlimeModel<>(context.bakeLayer(ModelLayers.SLIME)),0.45f){
            {addLayer(new SlimeOuterLayer<>(this,context.getModelSet()));}
            public ResourceLocation getTextureLocation(Spider spider){return ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");}
            protected void scale(Spider spider, PoseStack pose,float dt){
                float scale=spider.getBbWidth()*1.75f;
                pose.scale(scale,spider.getBbHeight()*2,scale);
            }
        };
        var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("veinkeepers:jerry"));
        if(event.getRenderer(type) instanceof GeoEntityRenderer renderer){
            GeoEntityRenderer<JerryEntity> guard=(GeoEntityRenderer<JerryEntity>)renderer;
            guard.addRenderLayer(new AutoGlowingGeoLayer<>(guard));
        }
    }
}
