package friends.controls;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.settings.KeyModifier;

@Mod(value = "friends_controls", dist = Dist.CLIENT)
public final class ClientControls {
    private static final System.Logger LOG = System.getLogger("Create Friends Controls");

    private record Shortcut(InputConstants.Key key, KeyModifier modifier) {
        static Shortcut current(KeyMapping mapping) {
            return new Shortcut(mapping.getKey(), mapping.getKeyModifier());
        }
        static Shortcut declared(KeyMapping mapping) {
            return new Shortcut(mapping.getDefaultKey(), mapping.getDefaultKeyModifier());
        }
        Shortcut effective() {
            return new Shortcut(key, modifier.matches(key) ? KeyModifier.NONE : modifier);
        }
        String text() {
            return key.getName() + (modifier == KeyModifier.NONE ? "" : ":" + modifier.name());
        }
        void apply(KeyMapping mapping) {
            mapping.setKeyModifierAndCode(modifier, key);
        }
    }

    private static String context(KeyMapping mapping) {
        var context = mapping.getKeyConflictContext();
        if (context instanceof Enum<?> value) return value.getDeclaringClass().getName() + ":" + value.name();
        return context == null ? "" : context.getClass().getName();
    }

    public static Pending install(Path options, KeyMapping[] keys) {
        try {
            var files = new ControlFiles(options);
            if (files.applied() || keys.length == 0) return null;
            var snapshot = files.snapshot();
            var rows = new ArrayList<NativeDefaults.Binding>();
            var previous = new ArrayList<Shortcut>();
            var desired = new ArrayList<Shortcut>();
            for (KeyMapping mapping : keys) {
                var declared = Shortcut.declared(mapping);
                var effective = declared.effective();
                rows.add(new NativeDefaults.Binding(mapping.getName(), declared.text(), effective.text(),
                        mapping.getCategory(), context(mapping)));
                previous.add(Shortcut.current(mapping));
                desired.add(effective);
            }
            var plan = NativeDefaults.plan(rows);
            files.prepare(snapshot, plan.manifest());
            int changed = 0;
            try {
                for (int i = 0; i < keys.length; i++) {
                    if (!previous.get(i).equals(desired.get(i))) {
                        desired.get(i).apply(keys[i]);
                        changed++;
                    }
                }
                KeyMapping.resetMapping();
                for (int i = 0; i < keys.length; i++) {
                    if (!Shortcut.current(keys[i]).equals(desired.get(i))) throw new IOException("Native control did not reset: " + keys[i].getName());
                }
                if (snapshot.exists()) files.resetExisting(snapshot, plan.bindings());
            } catch (IOException | RuntimeException error) {
                restore(keys, previous, error);
                throw error;
            }
            LOG.log(System.Logger.Level.INFO, "Native controls V4: {0} registered mappings, {1} restored", keys.length, changed);
            if (!plan.divergentIds().isEmpty()) {
                LOG.log(System.Logger.Level.WARNING, "Duplicate key IDs use the last native value on disk: " + plan.divergentIds());
            }
            // Existing files were rewritten and verified above. Only a genuinely new options file needs the native save path.
            return snapshot.exists() ? null : new Pending(files, plan.bindings());
        } catch (IOException | RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "Could not restore native controls V4", error);
            return null;
        } finally {
            installContexts(keys);
        }
    }

    private static void restore(KeyMapping[] keys, List<Shortcut> before, Exception error) {
        try {
            for (int i = 0; i < keys.length; i++) {
                if (!Shortcut.current(keys[i]).equals(before.get(i))) before.get(i).apply(keys[i]);
            }
            KeyMapping.resetMapping();
        } catch (RuntimeException restoreError) {
            error.addSuppressed(restoreError);
        }
    }

    private static void installContexts(KeyMapping[] keys) {
        try {
            var profile = ControlProfile.load();
            var reviewed = new HashSet<String>();
            for (KeyMapping key : keys) if (profile.rules().containsKey(key.getName())) reviewed.add(key.getName());
            DrivingKeys.install(profile, keys, reviewed);
            ContextKeys.install(keys);
        } catch (IOException | RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "Could not apply the control contexts", error);
        }
    }

    public static void installLayout(Path options, KeyMapping[] keys) {
        LayoutMigration.install(options, keys);
    }

    public static final class Pending {
        private final ControlFiles files;
        private final Map<String, String> expected;

        private Pending(ControlFiles files, Map<String, String> expected) {
            this.files = files;
            this.expected = Map.copyOf(expected);
        }

        public boolean recordIfSaved() {
            try {
                return files.markIfSaved(expected);
            } catch (IOException | RuntimeException error) {
                LOG.log(System.Logger.Level.WARNING, "Could not confirm the first native controls save", error);
                return false;
            }
        }
    }
}
