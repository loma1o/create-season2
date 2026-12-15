package friends.nature;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;

@EventBusSubscriber(modid="friends_nature_compat")
public final class QuietNights {
    @SubscribeEvent public static void onSpawn(PlayerSpawnPhantomsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int awake=player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        if (!CaveRules.allowNight(awake,player.getRandom().nextInt(4))) {
            event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
        } else if (event.getPhantomsToSpawn()>1) event.setPhantomsToSpawn(1);
    }
}
