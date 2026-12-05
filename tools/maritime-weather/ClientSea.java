package friends.maritime;

import dev.ashok.sablewaves.ocean.OceanConditions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

public final class ClientSea {
    public static void update(OceanConditions ocean, Level level, double t) {
        if (Wind.active(level)) {
            var pos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            LocalSea.weather(level, ocean, pos.x, pos.z);
        }
        ocean.updateAt(level, t);
    }
}
