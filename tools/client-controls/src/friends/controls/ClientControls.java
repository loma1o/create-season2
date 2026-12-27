package friends.controls;

import com.mojang.blaze3d.platform.InputConstants;
import friends.controls.mixin.DefaultKeyAccess;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.settings.KeyModifier;

@Mod(value = "friends_controls", dist = Dist.CLIENT)
public final class ClientControls {
    private static final System.Logger LOG = System.getLogger("Create Friends Controls");

    private record Shortcut(InputConstants.Key key, KeyModifier modifier) {
        static Shortcut parse(String value) {
            int colon = value.indexOf(':');
            if (colon < 0) return new Shortcut(InputConstants.getKey(value), KeyModifier.NONE);
            return new Shortcut(InputConstants.getKey(value.substring(0, colon)),
                    KeyModifier.valueOf(value.substring(colon + 1)));
        }
    }

    private static String text(InputConstants.Key key, KeyModifier modifier) {
        return key.getName() + (modifier == KeyModifier.NONE ? "" : ":" + modifier.name());
    }

    private static String current(KeyMapping mapping) {
        return text(mapping.getKey(), mapping.getKeyModifier());
    }

    public static Pending install(Path options, KeyMapping[] keys) {
        try {
            var profile = ControlProfile.load();
            var files = new ControlFiles(options);
            var prior = files.savedKeys(profile.rules().keySet());
            var installation = files.installation();
            var original = new ArrayList<ControlProfile.Binding>();
            for (KeyMapping k : keys) {
                String id = k.getName();
                original.add(new ControlProfile.Binding(id, text(k.getDefaultKey(), k.getDefaultKeyModifier()),
                        current(k), prior.containsKey(id)));
            }
            var plan = profile.decide(original, installation);
            var codes = new HashMap<String, Shortcut>();
            // Resolve every key before mutating anything. A typo cannot half-apply a layout.
            for (String code : plan.defaults().values()) codes.computeIfAbsent(code, Shortcut::parse);
            for (String code : plan.changes().values()) codes.computeIfAbsent(code, Shortcut::parse);
            boolean confirmed = installation == ControlProfile.Installation.V2;
            if (!confirmed) files.backup(prior, plan.changes().keySet());
            for (KeyMapping k : keys) {
                String id = k.getName();
                Shortcut reset = codes.get(plan.defaults().get(id));
                if (reset == null) continue;
                if (!k.getDefaultKey().equals(reset.key()) || k.getDefaultKeyModifier() != reset.modifier()) {
                    var access = (DefaultKeyAccess) (Object) k;
                    access.friendsControls$setDefaultKey(reset.key());
                    access.friendsControls$setDefaultModifier(reset.modifier());
                }
                Shortcut active = codes.get(plan.changes().get(id));
                if (active != null) k.setKeyModifierAndCode(active.modifier(), active.key());
            }
            DrivingKeys.install(profile, keys, plan.defaults().keySet());
            if (!plan.changes().isEmpty()) KeyMapping.resetMapping();
            LOG.log(System.Logger.Level.INFO, "Test controls: {0} registered, {1} reviewed, {2} updated",
                    keys.length, plan.defaults().size(), plan.changes().size());
            if (!plan.blocked().isEmpty()) {
                LOG.log(System.Logger.Level.INFO, "Skipped occupied shortcuts to keep personal bindings: " + plan.blocked());
            }
            if (!plan.unexpected().isEmpty()) {
                LOG.log(System.Logger.Level.WARNING, "Kept unexpected native controls: " + plan.unexpected());
            }
            return confirmed || plan.defaults().isEmpty() ? null : new Pending(files, plan.defaults().keySet());
        } catch (IOException | RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "Could not apply the Test keyboard profile", error);
            return null;
        }
    }

    // Only the game writes options.txt. A failed or interrupted first save must not
    // cause the next launch to mistake unmodified upstream keys for custom choices.
    public static final class Pending {
        private final ControlFiles files;
        private final Set<String> ids;

        private Pending(ControlFiles files, Set<String> ids) {
            this.files = files;
            this.ids = Set.copyOf(ids);
        }

        public boolean recordIfSaved(KeyMapping[] keys) {
            Map<String, String> expected = new LinkedHashMap<>();
            for (KeyMapping k : keys) {
                if (ids.contains(k.getName())) expected.put(k.getName(), current(k));
            }
            try {
                return expected.size() == ids.size() && files.markIfSaved(expected);
            } catch (IOException | RuntimeException error) {
                LOG.log(System.Logger.Level.WARNING, "Could not confirm the first controls save", error);
                return false;
            }
        }
    }
}
