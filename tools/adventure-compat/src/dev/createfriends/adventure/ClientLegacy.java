package dev.createfriends.adventure;

import net.minecraft.client.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.*;
import net.minecraft.core.particles.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only half. Never referenced from common method descriptors. */
public final class ClientLegacy {
    public interface ClientTick { void invoke(Minecraft client); }
    public interface WorldRender { void invoke(); }
    public static final class Events {
        public static final Legacy.Callbacks<ClientTick> START_CLIENT_TICK=Legacy.Callbacks.create();
        public static final Legacy.Callbacks<WorldRender> START_RENDER=Legacy.Callbacks.create();
        static {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e)->START_CLIENT_TICK.broadcast(c->c.invoke(Minecraft.getInstance())));
            NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e)->START_RENDER.broadcast(WorldRender::invoke));
        }
    }
    public interface RegistryBridge { static Registrar registrar(String id) { return new RegistrarImpl(id); } }
    public interface ItemColorProvider { int getColor(ItemStack stack,int tint); }
    public interface ModelLayerProvider { LayerDefinition create(); }
    public interface TexturedParticleProvider<T extends ParticleOptions> { ParticleProvider<T> create(SpriteSet sprites); }
    public interface Registrar {
        <E extends Entity> void registerEntityRenderer(Legacy.Deferred<EntityType<?>,EntityType<E>> type,EntityRendererProvider<E> renderer);
        <T extends BlockEntity> void registerBlockEntityRenderer(Legacy.Deferred<BlockEntityType<?>,BlockEntityType<T>> type,BlockEntityRendererProvider<T> renderer);
        <T extends ParticleOptions> void registerParticleRenderer(Legacy.Deferred<ParticleType<?>,ParticleType<T>> type,ParticleProvider<T> renderer);
        <T extends ParticleOptions> void registerTexturedParticleRenderer(Legacy.Deferred<ParticleType<?>,ParticleType<T>> type,TexturedParticleProvider<T> renderer);
        void registerModelLayer(ModelLayerLocation id,ModelLayerProvider provider);
        void registerItemColor(ItemColorProvider provider,Legacy.Deferred<Item,? extends Item>... items);
        void registerItemProperty(ResourceLocation id,ClampedItemPropertyFunction function);
        void registerKeyMapping(KeyMapping mapping);
    }
    private record RegistrarImpl(String modId) implements Registrar {
        public <E extends Entity> void registerEntityRenderer(Legacy.Deferred<EntityType<?>,EntityType<E>> type,EntityRendererProvider<E> renderer) {
            Legacy.bus(modId).addListener((EntityRenderersEvent.RegisterRenderers e)->e.registerEntityRenderer(type.value(),renderer));
        }
        public <T extends BlockEntity> void registerBlockEntityRenderer(Legacy.Deferred<BlockEntityType<?>,BlockEntityType<T>> type,BlockEntityRendererProvider<T> renderer) {
            Legacy.bus(modId).addListener((EntityRenderersEvent.RegisterRenderers e)->e.registerBlockEntityRenderer(type.value(),renderer));
        }
        public <T extends ParticleOptions> void registerParticleRenderer(Legacy.Deferred<ParticleType<?>,ParticleType<T>> type,ParticleProvider<T> renderer) {
            Legacy.bus(modId).addListener((RegisterParticleProvidersEvent e)->e.registerSpecial(type.value(),renderer));
        }
        public <T extends ParticleOptions> void registerTexturedParticleRenderer(Legacy.Deferred<ParticleType<?>,ParticleType<T>> type,TexturedParticleProvider<T> renderer) {
            Legacy.bus(modId).addListener((RegisterParticleProvidersEvent e)->e.registerSpriteSet(type.value(),renderer::create));
        }
        public void registerModelLayer(ModelLayerLocation id,ModelLayerProvider provider) {
            Legacy.bus(modId).addListener((EntityRenderersEvent.RegisterLayerDefinitions e)->e.registerLayerDefinition(id,provider::create));
        }
        public void registerItemColor(ItemColorProvider provider,Legacy.Deferred<Item,? extends Item>... items) {
            Legacy.bus(modId).addListener((RegisterColorHandlersEvent.Item e)-> {
                Item[] values=java.util.Arrays.stream(items).map(Legacy.Deferred::value).toArray(Item[]::new);
                e.register(provider::getColor,values);
            });
        }
        public void registerItemProperty(ResourceLocation id,ClampedItemPropertyFunction function) {
            Legacy.bus(modId).addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e)->e.enqueueWork(()->ItemProperties.registerGeneric(id,function)));
        }
        public void registerKeyMapping(KeyMapping mapping) {
            Legacy.bus(modId).addListener((RegisterKeyMappingsEvent e)->e.register(mapping));
        }
    }
}
