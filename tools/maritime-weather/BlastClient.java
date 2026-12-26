package friends.maritime;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.client.ConcussionAudioEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = "friends_maritime_weather", value = Dist.CLIENT)
public final class BlastClient {
    private static final BlastPulse PULSE = new BlastPulse();
    private static ClientLevel world;
    private static int trial = -1;

    private static boolean enabled(Minecraft mc) {
        return mc.level != null && mc.player != null && mc.player.isAlive()
                && Config.CLIENT.enableConcussion.get() && Config.CLIENT.concussionDurationMultiplier.get() > 0
                && Config.CLIENT.concussionChanceMultiplier.get() > 0;
    }

    public static void hit(double exposure, float power) {
        var mc = Minecraft.getInstance();
        if (!enabled(mc)) return;
        if (world != mc.level) clear();
        world = mc.level;
        PULSE.hit(exposure, power, Config.CLIENT.concussionDurationMultiplier.get());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (world == null) return;
        var mc = Minecraft.getInstance();
        if (world != mc.level || !enabled(mc)) {
            clear();
            return;
        }
        if (mc.isPaused()) return;
        if (trial >= 0) {
            ++trial;
            if (trial == 20) ConcussionAudioEffect.start(4f, 3.0, true, false);
            boolean recovered = trial > 25 && !PULSE.active();
            if (trial == 1 || trial == 25 || recovered) {
                var pos = mc.player.getEyePosition().add(mc.player.getLookAngle());
                world.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.STONE_BUTTON_CLICK_ON,
                        SoundSource.BLOCKS, 0.65f, 0.85f, false);
            }
            if (recovered) trial = -1;
        }
        float amount = PULSE.advance();
        BlastSound.level = Config.CLIENT.enableLowPass.get() && Config.CLIENT.lowPassChanceMultiplier.get() > 0
                ? amount : 0;
        if (!PULSE.active() && trial < 0) world = null;
    }

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Pre event) {
        if (PULSE.active() && world == Minecraft.getInstance().level) {
            BlastVignette.render(event.getGuiGraphics(), PULSE.sample(event.getPartialTick().getGameTimeDeltaPartialTick(false)));
        }
    }

    @SubscribeEvent
    public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    public static void clear() {
        PULSE.reset();
        BlastSound.level = 0;
        world = null;
        trial = -1;
    }

    @SubscribeEvent
    public static void testCommand(RegisterClientCommandsEvent event) {
        // Use the same entry point as StartConcussionPacket without simulating an explosion in the world.
        event.getDispatcher().register(Commands.literal("concussiontest").executes(context -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null) return 0;
            if (!enabled(mc)) {
                mc.player.displayClientMessage(Component.literal("Контузия отключена в настройках Explosion Overhaul."), false);
                return 0;
            }
            if (trial >= 0 || PULSE.active()) {
                mc.player.displayClientMessage(Component.literal("Дождись окончания текущего эффекта."), false);
                return 0;
            }
            trial = 0;
            world = mc.level;
            mc.player.displayClientMessage(Component.literal("Три щелчка в категории «Блоки». Второй совпадает с контузией."), false);
            return 1;
        }));
    }
}
