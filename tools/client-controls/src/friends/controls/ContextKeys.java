package friends.controls;

import de.devin.cbbees.content.drone.client.DroneViewClientState;
import net.magister.bookofdragons.entity.base.dragon.DragonModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.tonicarter.cameramonitoring.client.ClientState;

public final class ContextKeys {
    private ContextKeys() {}

    public static boolean remoteControl() {
        return DrivingKeys.isDriving() || DroneViewClientState.INSTANCE.getActive() || ClientState.isViewing();
    }

    public static boolean onDragon() {
        var client = Minecraft.getInstance();
        if (client == null || client.player == null || client.screen != null || client.getOverlay() != null || remoteControl()) return false;
        var vehicle = client.player.getVehicle();
        return vehicle != null && DragonModule.is(vehicle);
    }

    public static boolean posture() {
        var client = Minecraft.getInstance();
        return client != null && client.player != null && client.screen == null && client.getOverlay() == null
                && !client.player.isPassenger() && !remoteControl();
    }

    private enum Mode { DRAGON, POSTURE }

    private record Gate(IKeyConflictContext original, Mode mode) implements IKeyConflictContext {
        @Override public boolean isActive() {
            return original.isActive() && (mode == Mode.DRAGON ? onDragon() : posture());
        }

        @Override public boolean conflicts(IKeyConflictContext other) {
            if (other instanceof Gate gate) return mode == gate.mode && original.conflicts(gate.original);
            return original.conflicts(other);
        }
    }

    static void install(KeyMapping[] mappings) {
        for (var mapping : mappings) {
            Mode mode = switch (mapping.getName()) {
                case "key.bookofdragons.target_lock" -> Mode.DRAGON;
                case "key.personality.sit", "key.personality.crawl" -> Mode.POSTURE;
                default -> null;
            };
            if (mode == null) continue;
            var original = mapping.getKeyConflictContext();
            if (!(original instanceof Gate) && original != null) mapping.setKeyConflictContext(new Gate(original, mode));
        }
    }
}
