package friends.maritime;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity;
import java.util.Arrays;
import me.corvino.aeronauticsdiscovery.event.SubLevelImpactEvent;
import me.corvino.aeronauticsdiscovery.event.manager.FlyoverManager;
import me.corvino.aeronauticsdiscovery.pin.PinEntity;
import me.corvino.aeronauticsdiscovery.pin.PinTrigger;
import me.corvino.aeronauticsdiscovery.pin.behaviour.BurnTimeBehavior;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Only the two stock NPC templates get a finite tank. Never edit the player's
 * fuel inventory, creative engine settings, contraption blocks or pilot. */
@EventBusSubscriber(modid="friends_maritime_weather")
public final class FlyoverFuel {
    private static final String ENGINES = "friends_npc_engines";
    private static final String LANDED = "friends_npc_impact";
    private static final int RUN_DOWN = 5 * 20;
    private FlyoverFuel() {}

    private static boolean automatic(ServerLevel level, ServerSubLevel ship) {
        var entry = FlyoverManager.get(level).getEntry(ship.getUniqueId());
        if (entry == null || ship.getUserDataTag() == null) return false;
        return switch (entry.templateId().toString()) {
            case "aeronauticsdiscovery:airplane", "aeronauticsdiscovery:airplane_pillager" -> true;
            default -> false;
        };
    }

    public static BurnTimeBehavior charge(ServerLevel level, PortableEngineBlockEntity engine,
            PinEntity pin, PinTrigger.Kind kind, BurnTimeBehavior stock) {
        if (!pin.getPersistentData().hasUUID("discovery_sublevel_id")) return stock;
        var id = pin.getPersistentData().getUUID("discovery_sublevel_id");
        var ship = FlyoverManager.get(level).getSubLevel(id);
        if (ship == null || !automatic(level, ship)
                || Sable.HELPER.getContaining(level, engine.getBlockPos()) != ship) return stock;
        var tag = ship.getUserDataTag();
        if (kind == PinTrigger.Kind.ASSEMBLED && !tag.getBoolean(LANDED)) {
            long pos = engine.getBlockPos().asLong();
            long[] engines = tag.getLongArray(ENGINES);
            if (engines.length < 8 && Arrays.stream(engines).noneMatch(p -> p == pos)) {
                long[] next = Arrays.copyOf(engines, engines.length+1);
                next[engines.length] = pos;
                tag.putLongArray(ENGINES, next);
            }
        }
        int time = remaining(kind, tag.getBoolean(LANDED), stock.burnTime(), engine.getCurrentBurnTime());
        return new BurnTimeBehavior(time, stock.superheated());
    }

    // The trigger for player proximity is one-shot. It can fire before the
    // crash trigger, so the registered impact listener must still stop all
    // three engines. Never grant a second tank on handoff to a player.
    static int remaining(PinTrigger.Kind kind, boolean landed, int supplied, int current) {
        int capacity = Math.min(supplied, 10 * 60 * 20);
        if (kind == PinTrigger.Kind.ASSEMBLED && !landed) return capacity;
        if (landed || kind == PinTrigger.Kind.EXTERNAL_FORCE || kind == PinTrigger.Kind.EXPLOSION) {
            capacity = Math.min(capacity, RUN_DOWN);
        }
        return Math.min(capacity, current);
    }

    @SubscribeEvent
    public static void onImpact(SubLevelImpactEvent event) {
        var level = event.getLevel();
        var ship = event.getSubLevel();
        if (!automatic(level, ship)) return;
        var data = ship.getUserDataTag();
        if (data.getBoolean(LANDED)) return;
        data.putBoolean(LANDED, true);
        // Discovery may trigger only the nearest pin. Visit the already known
        // engine blocks once per crash, without searching chunks or firing other pins.
        for (long value : data.getLongArray(ENGINES)) {
            BlockPos pos = BlockPos.of(value);
            if (!level.hasChunkAt(pos) || Sable.HELPER.getContaining(level, pos) != ship) continue;
            if (level.getBlockEntity(pos) instanceof PortableEngineBlockEntity engine
                    && engine.getCurrentBurnTime() > RUN_DOWN) {
                engine.setCurrentBurnTime(RUN_DOWN);
                engine.setChanged();
                engine.sendData();
            }
        }
    }
}
