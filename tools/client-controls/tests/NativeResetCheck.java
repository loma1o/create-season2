package friends.controls;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

/** Exercise the real NeoForge KeyMapping API with no client or world. */
public final class NativeResetCheck {
    private static InputConstants.Key key(String name) { return InputConstants.getKey(name); }
    private static KeyMapping binding(String id, String code, KeyModifier modifier) {
        return new KeyMapping(id, KeyConflictContext.IN_GAME, modifier, key(code), "test.controls");
    }
    private static void check(boolean yes, String message) { if (!yes) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        Path game = Files.createDirectories(Path.of(args[0]));
        Path options = game.resolve("options.txt");
        String existing = "lang:ru_ru\r\nunknownModOption:keep:me\r\nkey_key.appleseed.diet:key.keyboard.unknown\n"
                + "key_test.unlisted:key.keyboard.unknown\r\nkey_test.nativeUnbound:key.keyboard.g\nkey_stale.old.mod:key.keyboard.o\r\n";
        Files.writeString(options, existing);
        var known = binding("key.appleseed.diet", "key.keyboard.b", KeyModifier.NONE);
        var unlisted = binding("test.unlisted", "key.keyboard.v", KeyModifier.CONTROL);
        var unbound = binding("test.nativeUnbound", "key.keyboard.unknown", KeyModifier.NONE);
        var normalized = binding("test.modifierKey", "key.keyboard.left.shift", KeyModifier.SHIFT);
        known.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
        unlisted.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
        unbound.setKeyModifierAndCode(KeyModifier.NONE, key("key.keyboard.g"));
        KeyMapping[] keys = {known, unlisted, unbound, normalized};
        check(ClientControls.install(options, keys) == null, "existing file migration completes directly");
        check(known.isDefault(), "known native restored");
        check(unlisted.isDefault(), "unlisted native modifier restored");
        check(unbound.isDefault(), "native unbound remains unbound");
        check(normalized.getDefaultKeyModifier() == KeyModifier.SHIFT && normalized.getKeyModifier() == KeyModifier.NONE,
                "native constructor/reset normalization preserved");
        var files = new ControlFiles(options);
        check(files.applied(), "verified marker");
        String saved = Files.readString(options);
        check(saved.contains("key_test.unlisted:key.keyboard.v:CONTROL\r\n"), "persisted native modifier");
        check(saved.contains("key_test.nativeUnbound:key.keyboard.unknown\n"), "persisted native unbound");
        check(saved.contains("key_test.modifierKey:key.keyboard.left.shift\r\n"), "effective native modifier normalized on disk");
        check(saved.contains("unknownModOption:keep:me\r\n") && saved.contains("key_stale.old.mod:key.keyboard.o\r\n"), "non-key and stale preservation");
        check(Files.readString(files.folder().resolve("controls-v4.before.txt")).equals(ControlFiles.keyLines(existing)), "full key-only rollback snapshot");
        String manifest = Files.readString(files.folder().resolve("controls-v4.defaults.tsv"));
        check(manifest.contains("test.unlisted\tkey.keyboard.v:CONTROL\ttest.controls\t"), "native defaults manifest covers unlisted binding");
        check(manifest.contains("test.modifierKey\tkey.keyboard.left.shift:SHIFT\ttest.controls\t"), "manifest exact declared default");
        known.setKeyModifierAndCode(KeyModifier.ALT,key("key.keyboard.t"));
        String customized = saved.replace("key_key.appleseed.diet:key.keyboard.b", "key_key.appleseed.diet:key.keyboard.t:ALT");
        Files.writeString(options, customized);
        check(ClientControls.install(options, keys) == null && known.getKey().equals(key("key.keyboard.t"))
                && known.getKeyModifier()==KeyModifier.ALT, "later launch preserves customization");
        check(Files.readString(options).equals(customized), "later launch must not touch disk");
        check(Files.readString(files.folder().resolve("controls-v4.defaults.tsv")).equals(manifest), "one-time manifest");

        Path freshOptions=game.resolve("fresh/options.txt");
        Files.createDirectories(freshOptions.getParent());
        var fresh=ClientControls.install(freshOptions,keys);
        check(fresh!=null && known.isDefault(),"fresh profile uses native defaults and first-save confirmation");
        var freshFiles=new ControlFiles(freshOptions);
        check(!freshFiles.applied(),"fresh marker waits for persistence");
        Files.writeString(freshOptions, "version:3955\n"+String.join("\n",
                "key_key.appleseed.diet:key.keyboard.b", "key_test.unlisted:key.keyboard.v:CONTROL",
                "key_test.nativeUnbound:key.keyboard.unknown", "key_test.modifierKey:key.keyboard.left.shift")+"\n");
        check(fresh.recordIfSaved()&&freshFiles.applied(),"fresh native save verified");
        System.out.println("PASS real NeoForge KeyMapping API: native defaults and modifiers restored (including unlisted), native unbound preserved, later customizations untouched, fresh save verified");
    }
}
