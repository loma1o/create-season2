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
    private static final Path FILTER=FMLPaths.CONFIGDIR.get().resolve("friends-hide-spiders.txt");
    private static final KeyMapping KEY=new KeyMapping("key.friends_nature.spiders",GLFW.GLFW_KEY_F8,"key.categories.misc");
    public static boolean hide=Files.exists(FILTER),packs=false;
    public static EntityRenderer<net.minecraft.world.entity.Mob> substitute;
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){event.register(KEY);}
    static Component preferencesShortcut(){return KEY.isUnbound()?null:KEY.getTranslatedKeyMessage();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var client=Minecraft.getInstance();
        if(client.player==null || client.screen!=null)return;
        if(KEY.consumeClick()){client.setScreen(new PreferencesScreen());return;}
        var p=client.player;
        var level=client.level;
        if(level==null || p.isSpectator() || p.tickCount%80!=0 ||
            level.dimension()!=net.minecraft.world.level.Level.OVERWORLD ||
            p.getY()>level.getSeaLevel()-42 || level.canSeeSky(p.blockPosition()) ||
            level.getMaxLocalRawBrightness(p.blockPosition())>7 || level.random.nextInt(7)!=0)return;
        // A quiet spatial cue at an actual creature, never an artificial mob or server spawn.
        for(var mob:level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,p.getBoundingBox().inflate(12),
                m->scary(m)&&!(hide&&filtered(m))&&m.isAlive()&&!m.isSilent()&&!m.isInvisible()&&p.distanceToSqr(m)>16&&p.hasLineOfSight(m))){
            level.playLocalSound(mob.getX(),mob.getY(),mob.getZ(),net.minecraft.sounds.SoundEvents.SPIDER_STEP,
                net.minecraft.sounds.SoundSource.HOSTILE,0.65f,0.66f,false);
            for(double side:new double[]{-0.11,0.11}){
                var axis=p.getLookAngle().cross(new net.minecraft.world.phys.Vec3(0,1,0)).normalize().scale(side);
                level.addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f,0.27f,0.07f),0.62f),
                    mob.getX()+axis.x,mob.getEyeY(),mob.getZ()+axis.z,0,0,0);
            }
            break;
        }
    }
    public static boolean filtered(net.minecraft.world.entity.Entity e){
        if(!(e instanceof net.minecraft.world.entity.Mob))return false;
        var type=e.getType();
        var key=BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if(Arthropods.familiar(key.getNamespace(),key.getPath()))return false;
        if(e instanceof Spider || e instanceof net.minecraft.world.entity.animal.Bee ||
            type.is(net.minecraft.tags.EntityTypeTags.ARTHROPOD) ||
            type.is(net.minecraft.tags.EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS))return true;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return Arthropods.mob(id.getNamespace(),id.getPath());
    }
    private static boolean muted(ResourceLocation id){
        return Arthropods.sound(id.getNamespace(),id.getPath());
    }
    public static boolean scary(net.minecraft.world.entity.Entity e){
        return e instanceof Colossus || e instanceof DeepHunter || e instanceof com.teamabnormals.caverns_and_chasms.common.entity.monster.Mime || e instanceof Spider || e instanceof JerryEntity ||
            e instanceof com.slainlight.mimicry.MimicEntity mimic && !mimic.isTame();
    }
    static void toggle(){
        try{
            if(hide)Files.deleteIfExists(FILTER);
            else Files.writeString(FILTER,"Rose slimes enabled. F8 to change.");
            hide=!hide;
            if(hide){
                var audio=Minecraft.getInstance().getSoundManager();
                for(var id:audio.getAvailableSounds())if(muted(id))audio.stop(id,null);
            }
        }catch(IOException ex){
            Minecraft.getInstance().player.displayClientMessage(Component.translatable("friends_nature.save_error"),true);
        }
    }
    @SubscribeEvent public static void sounds(PlaySoundEvent event){
        var sound=event.getSound();
        if(hide && sound!=null && muted(sound.getLocation()))event.setSound(null);
    }
    @SubscribeEvent @SuppressWarnings({"unchecked","rawtypes"})
    public static void layers(EntityRenderersEvent.AddLayers event){
        var context=event.getContext();
        substitute=new MobRenderer<net.minecraft.world.entity.Mob,SlimeModel<net.minecraft.world.entity.Mob>>(context,new SlimeModel<>(context.bakeLayer(ModelLayers.SLIME)),0.45f){
            {addLayer(new SlimeOuterLayer<>(this,context.getModelSet()));}
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.Mob spider){return ResourceLocation.parse("friends_nature_compat:textures/entity/rose.png");}
            protected void scale(net.minecraft.world.entity.Mob spider, PoseStack pose,float dt){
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
