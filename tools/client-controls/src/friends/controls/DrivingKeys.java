package friends.controls;

import com.mojang.blaze3d.platform.InputConstants;
import friends.controls.mixin.DefaultKeyAccess;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** Let It Walk owns its keys while driving, including remote and dashboard control. */
public final class DrivingKeys {
    private DrivingKeys() {}

    private static boolean driving;
    private static List<KeyMapping> shared = List.of();

    private enum Pilot implements IKeyConflictContext {
        INSTANCE;
        public boolean isActive() { return driving && KeyConflictContext.IN_GAME.isActive(); }
        public boolean conflicts(IKeyConflictContext other) {
            return other == this || other == KeyConflictContext.IN_GAME || other == KeyConflictContext.UNIVERSAL;
        }
    }

    private record Outside(KeyMapping action, KeyMapping cockpit) implements IKeyConflictContext {
        public boolean isActive() {
            // Moving either binding by hand also separates the pair immediately.
            return KeyConflictContext.IN_GAME.isActive()
                    && (!driving || !action.getKey().equals(cockpit.getKey()));
        }

        public boolean conflicts(IKeyConflictContext other) {
            return other instanceof Outside || other == KeyConflictContext.IN_GAME || other == KeyConflictContext.UNIVERSAL;
        }
    }

    static void install(ControlProfile profile, KeyMapping[] keys, Set<String> reviewed) {
        var controlled = new HashMap<InputConstants.Key, KeyMapping>();
        var switched = new ArrayList<KeyMapping>();
        for (KeyMapping key : keys) {
            if (!reviewed.contains(key.getName())) continue;
            var rule = profile.rules().get(key.getName());
            if (rule.scope().equals("pilot")) {
                controlled.put(key.getDefaultKey(), key);
                key.setKeyConflictContext(Pilot.INSTANCE);
                switched.add(key);
            }
        }
        // The walker polls slots 1..4 directly for limb control, bypassing modifiers.
        if (!controlled.isEmpty()) {
            for (KeyMapping key : keys) {
                if (reviewed.contains(key.getName()) && key.getName().matches("key[.]hotbar[.][1-4]")) {
                    controlled.put(key.getDefaultKey(), key);
                }
            }
        }
        for (KeyMapping key : keys) {
            if (!reviewed.contains(key.getName())) continue;
            var rule = profile.rules().get(key.getName());
            if (!rule.scope().equals("world")) continue;
            var cockpit = controlled.get(key.getDefaultKey());
            if (cockpit != null && cockpit != key) {
                key.setKeyConflictContext(new Outside(key, cockpit));
                switched.add(key);
            } else if (rule.id().equals("key.createrailwaysnavigator.route_overlay_options")
                    && key.getKeyConflictContext() == KeyConflictContext.UNIVERSAL) {
                // Navigator shares Ctrl+R with the quest editor. The recaser, however,
                // tests its mapping again on release inside its own radial screen.
                key.setKeyConflictContext(KeyConflictContext.IN_GAME);
            }
        }
        shared = List.copyOf(switched);
    }

    public static void setDriving(boolean value) {
        if (driving == value) return;
        driving = value;
        // A release can be delivered in the opposite context. Never carry a held
        // dash, queued spell or Tab click into the next control session.
        for (KeyMapping key : shared) {
            key.setDown(false);
            ((DefaultKeyAccess) (Object) key).friendsControls$setQueued(0);
        }
    }

    public static boolean isDriving() { return driving; }
}
