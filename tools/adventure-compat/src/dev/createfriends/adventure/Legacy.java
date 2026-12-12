package dev.createfriends.adventure;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.*;
import net.minecraft.commands.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Independently authored, narrowly scoped Elixirum 0.2.2 API bridge.
 * Original Elixirum/Fragmentum files remain unchanged. Coremod redirects only
 * the pinned Elixirum bytecode to this namespace, avoiding split packages. */
public final class Legacy {
    private Legacy() {}
    public static boolean physicalClient() { return FMLEnvironment.dist.isClient(); }
    public static IEventBus bus(String id) {
        return Objects.requireNonNull(ModList.get().getModContainerById(id).orElseThrow().getEventBus());
    }
    public static final class Deferred<T,V extends T> {
        private final Supplier<? extends Holder<T>> holder;
        public Deferred(Supplier<? extends Holder<T>> holder) { this.holder=holder; }
        public Holder<T> holder() { return holder.get(); }
        @SuppressWarnings("unchecked") public V value() { return (V)holder().value(); }
    }
    public interface PlatformInfo { boolean isClient(); }
    public static final class PlatformAccess {
        public static final PlatformInfo PLATFORM=() -> {
            if (!FMLEnvironment.dist.isClient()) return false;
            MinecraftServer server=ServerLifecycleHooks.getCurrentServer();
            return server==null || !server.isSameThread();
        };
    }
    public interface RegistryAccessBridge {
        static Registrar registrar(String id) { return new RegistrarImpl(id); }
    }
    public interface Registrar {
        <T,V extends T> Deferred<T,V> register(Registry<T> registry,ResourceLocation id,Supplier<V> supplier);
        <T> void newDataRegistry(ResourceKey<Registry<T>> key,Codec<T> codec);
        <T> void newSyncedDataRegistry(ResourceKey<Registry<T>> key,Codec<T> codec);
    }
    private static final class RegistrarImpl implements Registrar {
        private final String id;
        private final Map<ResourceLocation,DeferredRegister<?>> registers=new HashMap<>();
        private RegistrarImpl(String id) { this.id=id; }
        @SuppressWarnings("unchecked") public <T,V extends T> Deferred<T,V> register(Registry<T> registry,ResourceLocation key,Supplier<V> supplier) {
            if (!key.getNamespace().equals(id)) throw new IllegalArgumentException("Foreign registry namespace "+key);
            DeferredRegister<T> register=(DeferredRegister<T>)registers.computeIfAbsent(registry.key().location(), unused -> {
                DeferredRegister<T> created=DeferredRegister.create(registry,id); created.register(bus(id)); return created;
            });
            DeferredHolder<T,V> value=register.register(key.getPath(),supplier);
            return new Deferred<>(() -> value);
        }
        public <T> void newDataRegistry(ResourceKey<Registry<T>> key,Codec<T> codec) {
            bus(id).addListener((DataPackRegistryEvent.NewRegistry event)->event.dataPackRegistry(key,codec));
        }
        public <T> void newSyncedDataRegistry(ResourceKey<Registry<T>> key,Codec<T> codec) {
            bus(id).addListener((DataPackRegistryEvent.NewRegistry event)->event.dataPackRegistry(key,codec,codec));
        }
    }
    public interface Factory {
        static <T extends BlockEntity> BlockEntityType.Builder<T> createBlockEntityType(BiFunction<BlockPos,BlockState,T> factory,Block... blocks) {
            return BlockEntityType.Builder.of((pos,state)->factory.apply(pos,state),blocks);
        }
        static <T extends ParticleOptions> ParticleType<T> createParticleType(boolean override,MapCodec<T> codec,StreamCodec<RegistryFriendlyByteBuf,T> stream) {
            return new ParticleType<>(override) {
                public MapCodec<T> codec() { return codec; }
                public StreamCodec<? super RegistryFriendlyByteBuf,T> streamCodec() { return stream; }
            };
        }
    }
    public interface Networking {
        static PayloadRegistrar registrar(String id) { return new PayloadRegistrarImpl(id); }
        static <T extends CustomPacketPayload> void sendTo(ServerPlayer player,T packet) { PacketDistributor.sendToPlayer(player,packet); }
        static <T extends CustomPacketPayload> void sendToServer(T packet) { PacketDistributor.sendToServer(packet); }
    }
    public interface PayloadRegistrar {
        <T extends CustomPacketPayload> void registerClientbound(Class<T> type,CustomPacketPayload.Type<T> id,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<Player,T> handler);
        <T extends CustomPacketPayload> void registerServerbound(Class<T> type,CustomPacketPayload.Type<T> id,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<ServerPlayer,T> handler);
    }
    private record PayloadRegistrarImpl(String modId) implements PayloadRegistrar {
        public <T extends CustomPacketPayload> void registerClientbound(Class<T> type,CustomPacketPayload.Type<T> id,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<Player,T> handler) {
            bus(modId).addListener((RegisterPayloadHandlersEvent event) -> event.registrar("friends-elixirum-1").playToClient(id,codec,(packet,context)-> {
                context.enqueueWork(()->handler.accept(context.player(),packet));
            }));
        }
        public <T extends CustomPacketPayload> void registerServerbound(Class<T> type,CustomPacketPayload.Type<T> id,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<ServerPlayer,T> handler) {
            bus(modId).addListener((RegisterPayloadHandlersEvent event) -> event.registrar("friends-elixirum-1").playToServer(id,codec,(packet,context)-> {
                context.enqueueWork(()->handler.accept((ServerPlayer)context.player(),packet));
            }));
        }
    }
    public interface Token { void unregister(); }
    public interface EventHandler<T> { void invoke(T callback); }
    public interface Callbacks<T> {
        Token register(T callback);
        void broadcast(EventHandler<T> action);
        static <T> Callbacks<T> create() { return new CallbacksImpl<>(); }
    }
    private static final class CallbacksImpl<T> implements Callbacks<T> {
        private final List<T> callbacks=new CopyOnWriteArrayList<>();
        public Token register(T callback) { callbacks.add(callback); return () -> callbacks.remove(callback); }
        public void broadcast(EventHandler<T> action) { for(T callback:callbacks) action.invoke(callback); }
    }
    public interface ServerStart { void invoke(MinecraftServer server); }
    public interface ServerStop { void invoke(MinecraftServer server); }
    public interface ServerSave { void invoke(MinecraftServer server,boolean flush,boolean force); }
    public interface ServerReload { void invoke(MinecraftServer server,CloseableResourceManager resources); }
    public static final class ServerEvents {
        public static final Callbacks<ServerStart> SERVER_STARTED=Callbacks.create();
        public static final Callbacks<ServerStop> SERVER_STOPPING=Callbacks.create();
        public static final Callbacks<ServerSave> AFTER_SAVE=Callbacks.create();
        public static final Callbacks<ServerReload> START_DATA_PACK_RELOAD=Callbacks.create();
        static {
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent e)->SERVER_STARTED.broadcast(c->c.invoke(e.getServer())));
            NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e)->SERVER_STOPPING.broadcast(c->c.invoke(e.getServer())));
            NeoForge.EVENT_BUS.addListener((LevelEvent.Save e)-> {
                if(e.getLevel() instanceof ServerLevel level && level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD))
                    AFTER_SAVE.broadcast(c->c.invoke(level.getServer(),false,false));
            });
            // Dispatch after a successful reload so the server's registry/tag
            // state is current. The sole pinned consumer ignores resources.
            NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e)-> {
                if(e.getPlayer()==null) START_DATA_PACK_RELOAD.broadcast(c->c.invoke(e.getPlayerList().getServer(),null));
            });
        }
    }
    public interface CommandRegistrar { void register(CommandDispatcher<CommandSourceStack> dispatcher,CommandBuildContext context,Commands.CommandSelection selection); }
    public interface ServerRegistry {
        static void registerCommand(CommandRegistrar callback) {
            NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e)->callback.register(e.getDispatcher(),e.getBuildContext(),e.getCommandSelection()));
        }
    }
    public interface EasingFunction {
        float compute(float value);
        default EasingFunction reversed() { return x->1.0f-compute(x); }
        default EasingFunction mergeOut(EasingFunction other,float split) {
            if(!(split>0 && split<1)) throw new IllegalArgumentException("split");
            return x->x<=split ? compute(Math.clamp(x/split,0f,1f)) : 1-other.compute(Math.clamp((x-split)/(1-split),0f,1f));
        }
    }
    public enum Easing implements EasingFunction {
        EASE_IN_CUBIC { public float compute(float x) { return x*x*x; } },
        EASE_OUT_CUBIC { public float compute(float x) { float a=1-x;return 1-a*a*a; } };
    }
    public interface TextWrapper {
        static TextWrapper create(net.minecraft.network.chat.Component text) { return new WrappedText(text); }
        TextWrapper withMaxLength(int length);
        TextWrapper withStyle(net.minecraft.network.chat.Style style);
        List<? extends net.minecraft.network.chat.Component> build();
    }
    private static final class WrappedText implements TextWrapper {
        private final net.minecraft.network.chat.Component text;
        private int width=60;
        private net.minecraft.network.chat.Style style=net.minecraft.network.chat.Style.EMPTY;
        WrappedText(net.minecraft.network.chat.Component text) { this.text=text; }
        public TextWrapper withMaxLength(int n) { width=Math.max(1,n);return this; }
        public TextWrapper withStyle(net.minecraft.network.chat.Style value) { style=value;return this; }
        public List<? extends net.minecraft.network.chat.Component> build() {
            List<net.minecraft.network.chat.Component> result=new ArrayList<>();
            // Character wrapping is intentional: this utility is also safe on
            // dedicated servers and must never initialize Minecraft's Font.
            for(String paragraph:text.getString().split("\\n",-1)) {
                StringBuilder line=new StringBuilder();
                for(String word:paragraph.split(" ")) {
                    if(!line.isEmpty() && line.length()+1+word.length()>width) {
                        result.add(net.minecraft.network.chat.Component.literal(line.toString()).withStyle(style));line.setLength(0);
                    }
                    if(!line.isEmpty())line.append(' ');line.append(word);
                }
                result.add(net.minecraft.network.chat.Component.literal(line.toString()).withStyle(style));
            }
            return result;
        }
    }
}
