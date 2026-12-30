package friends.controls;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import friends.controls.ControlProfile.Binding;
import friends.controls.ControlProfile.Rule;
import static friends.controls.ControlProfile.NONE;
import static friends.controls.ControlProfile.Installation.*;

/** Run by build.py against the packaged data, without launching a client. */
public final class ProfileTest {
    private static String key(String name) { return "key.keyboard." + name; }

    private static int duplicates(Map<String, Integer> counts) {
        return (int) counts.values().stream().filter(n -> n > 1).count();
    }

    private static List<Binding> snapshot(ControlProfile profile, Map<String, String> overrides, boolean saved) {
        var list = new ArrayList<Binding>();
        for (Rule r : profile.rules().values()) {
            list.add(new Binding(r.id(), r.original(), overrides.getOrDefault(r.id(), r.original()), saved));
        }
        return list;
    }

    public static void main(String[] args) throws Exception {
        ControlProfile profile = ControlProfile.load();
        var rules = profile.rules();
        var old = new HashMap<String, Integer>();
        var next = new HashMap<String, Integer>();
        var world = new HashMap<String, Integer>();
        var future = new HashMap<String, Integer>();
        var desired = new HashMap<String, String>();
        for (Rule r : rules.values()) {
            if (!r.original().equals(NONE)) old.merge(r.original(), 1, Integer::sum);
            if (!r.target().equals(NONE)) next.merge(r.target(), 1, Integer::sum);
            if (r.scope().equals("world")) {
                if (!r.original().equals(NONE)) world.merge(r.original(), 1, Integer::sum);
                if (!r.target().equals(NONE)) future.merge(r.target(), 1, Integer::sum);
            }
            if (!r.target().equals(r.original())) desired.put(r.id(), r.target());
        }
        assert rules.size() == 311 && duplicates(future) == 0;
        assert rules.get("create.keyinfo.toolmenu").target().equals(key("left.alt"));
        assert rules.get("key.bits_n_tracks.previous_mode").target().equals(key("left"));
        assert rules.get("key.bits_n_tracks.next_mode").target().equals(key("right"));
        assert rules.get("key.bits_n_tracks.step_up").target().equals(key("up"));
        assert rules.get("key.bits_n_tracks.step_down").target().equals(key("down"));
        assert rules.get("key.createthrusters.physics_staff.rotate").target().equals(key("tab"));
        assert rules.get("key.createthrusters.physics_staff.drag").target().equals("key.mouse.right");
        assert rules.get("key.createthrusters.physics_staff.lock").target().equals("key.mouse.left");
        assert rules.get("key.createthrusters.physics_staff.fast_distance").target().equals(key("left.control"));
        assert rules.get("key.personality.sit").target().equals(key("z"));
        assert rules.get("key.personality.crawl").target().equals(key("c"));
        assert rules.get("key.bookofdragons.secondary_ability").target().equals(key("c"));
        assert rules.get("key.bookofdragons.target_lock").target().equals(key("z"));
        assert rules.get("key.createrailwaysnavigator.route_overlay_options").target().equals(key("r:CONTROL"));
        assert rules.get("key.create_horns.vehicle_horn").target().equals(key("u:CONTROL"));
        assert rules.get("key.ars_elemental.open_pouch").target().equals(key("i:CONTROL"));
        assert rules.get("key.sneak").target().equals(key("left.shift"));
        assert rules.get("key.bookofdragons.dismount").target().equals(key("g:ALT"));
        assert rules.get("gui.xaero_open_map").target().equals(key("m"));
        assert rules.get("key.friends_nature.spiders").target().equals(key("f8"));
        assert rules.get("key.ars_nouveau.open_book").target().equals(key("y"));
        assert rules.get("key.irons_spellbooks.spell_wheel").target().equals(key("r"));
        assert rules.get("key.backpacked.open_backpack").target().equals(key("b:ALT"));
        assert rules.get("key.sophisticatedbackpacks.open_backpack").target().equals(key("b"));
        assert next.keySet().stream().noneMatch(n -> n.startsWith(key("keypad.")));
        assert rules.values().stream().filter(r -> r.scope().equals("pilot")
                && r.target().equals(r.original())).count() == 7;
        for (var generation : ControlProfile.Installation.values()) {
            var installed = new HashMap<String, String>();
            var wanted = new HashMap<String, String>();
            for (Rule r : rules.values()) {
                var oldKey = switch (generation) {
                    case NEW -> r.original();
                    case V1 -> r.previous();
                    case V2 -> r.v2();
                    case V3 -> r.target();
                };
                installed.put(r.id(), oldKey);
                if (!oldKey.equals(r.target())) wanted.put(r.id(), r.target());
            }
            var input = snapshot(profile, installed, true);
            input.add(new Binding("third.party", key("tab"),key("tab"),true));
            input.add(new Binding("another.tool", key("left.alt"),key("left.alt"),true));
            var d = profile.decide(input, generation);
            assert d.changes().equals(wanted) && d.unexpected().isEmpty() : generation;
            assert d.defaults().size() == rules.size();
            installed.put("key.personality.crawl", key("h"));
            installed.put("gui.xaero_open_map", key("n"));
            installed.put("key.createthrusters.physics_staff.rotate", NONE);
            var fixed = profile.decide(snapshot(profile, installed, true), generation);
            assert !fixed.changes().containsKey("key.personality.crawl");
            assert !fixed.changes().containsKey("gui.xaero_open_map");
            assert (generation == V1 || generation == V2) ==
                    key("tab").equals(fixed.changes().get("key.createthrusters.physics_staff.rotate"));
        }
        // A newly installed mod gets defaults even if the rest of the profile is already saved.
        assert profile.decide(snapshot(profile, Map.of(), false), V3).changes().equals(desired);
        var one = new Binding("key.appleseed.diet",key("b"),key("b"),true);
        assert profile.decide(List.of(one,one), NEW).defaults().isEmpty();
        assert profile.decide(List.of(new Binding("key.appleseed.diet",key("f4"),key("f4"),true)),
                NEW).unexpected().contains("key.appleseed.diet");
        var game = Files.createDirectories(Path.of(args[0]));
        var files = new ControlFiles(game.resolve("options.txt"));
        assert !files.applied() && !files.snapshot().exists();
        String original = "lang:ru_ru\r\nlastServer:test.invalid\r\nkey_key.appleseed.diet:key.keyboard.unknown\r\n"
                + "key_key.unrelated:key.keyboard.o\nkey_key.custom:key.mouse.4:ALT\r\nunknownModOption:keep:me\n"
                + "key_key.duplicate:key.keyboard.b\r\nkey_key.duplicate:key.keyboard.c\nfullscreen:false";
        Files.writeString(files.options(), original);
        Files.createDirectories(files.folder());
        Files.writeString(files.folder().resolve("controls-v1.before.txt"), "keep");
        Files.writeString(files.folder().resolve("controls-v3.applied"), "applied\n");
        var bindings = List.of(
                new NativeDefaults.Binding("key.appleseed.diet",key("b"),key("b"),"diet","IN_GAME"),
                new NativeDefaults.Binding("key.unrelated",key("unknown"),key("unknown"),"misc","UNIVERSAL"),
                new NativeDefaults.Binding("key.custom","key.mouse.4:SHIFT","key.mouse.4:SHIFT","misc","custom.Context"),
                new NativeDefaults.Binding("key.new_mod",key("r"),key("r"),"new","UNIVERSAL"),
                new NativeDefaults.Binding("key.duplicate",key("x"),key("x"),"misc","IN_GAME"),
                new NativeDefaults.Binding("key.duplicate",key("y"),key("y"),"misc","IN_GAME"));
        var plan = NativeDefaults.plan(bindings);
        assert plan.bindings().size() == 5 && plan.divergentIds().equals(Set.of("key.duplicate"));
        assert plan.bindings().get("key.appleseed.diet").equals(key("b"));
        assert plan.bindings().get("key.unrelated").equals(NONE);
        assert plan.bindings().get("key.new_mod").equals(key("r"));
        assert plan.bindings().get("key.duplicate").equals(key("y"));
        assert plan.manifest().startsWith("id\tdefault\tcategory\tcontext\tserialized\n");
        assert plan.manifest().contains("key.custom\tkey.mouse.4:SHIFT\tmisc\tcustom.Context\tkey.mouse.4:SHIFT\n");
        var snapshot = files.snapshot();
        files.prepare(snapshot, plan.manifest());
        assert Files.readString(files.folder().resolve("controls-v4.before.txt")).equals(
                "key_key.appleseed.diet:key.keyboard.unknown\r\nkey_key.unrelated:key.keyboard.o\nkey_key.custom:key.mouse.4:ALT\r\n"
                + "key_key.duplicate:key.keyboard.b\r\nkey_key.duplicate:key.keyboard.c\n");
        assert Files.readString(files.folder().resolve("controls-v4.defaults.tsv")).equals(plan.manifest());
        files.prepare(new ControlFiles.Snapshot(true,"key_key.changed:key.keyboard.p\n"), "different");
        assert Files.readString(files.folder().resolve("controls-v4.defaults.tsv")).equals(plan.manifest());
        assert Files.readString(files.options()).equals(original);
        assert !files.markIfSaved(plan.bindings()) && !files.applied();
        files.resetExisting(snapshot, plan.bindings());
        String rewritten = "lang:ru_ru\r\nlastServer:test.invalid\r\nkey_key.appleseed.diet:key.keyboard.b\r\n"
                + "key_key.unrelated:key.keyboard.unknown\nkey_key.custom:key.mouse.4:SHIFT\r\nunknownModOption:keep:me\n"
                + "key_key.duplicate:key.keyboard.y\r\nkey_key.duplicate:key.keyboard.y\nfullscreen:false\r\nkey_key.new_mod:key.keyboard.r\r\n";
        assert Files.readString(files.options()).equals(rewritten);
        assert files.applied();
        assert Files.readString(files.folder().resolve("controls-v1.before.txt")).equals("keep");
        assert Files.readString(files.folder().resolve("controls-v3.applied")).equals("applied\n");
        assert ControlFiles.savedKeys(rewritten,plan.bindings().keySet()).equals(plan.bindings());
        String changedByPlayer = rewritten.replace("key_key.new_mod:key.keyboard.r", "key_key.new_mod:key.keyboard.t");
        Files.writeString(files.options(), changedByPlayer);
        // The marker is independent of later edits, so a confirmed migration must not run again.
        assert files.applied() && !files.markIfSaved(plan.bindings());
        files.resetExisting(files.snapshot(),plan.bindings());
        assert Files.readString(files.options()).equals(changedByPlayer);
        assert ControlFiles.rewrite("lang:ru_ru\nkey_key.stale:key.keyboard.a\n",Map.of("key.new",key("b")))
                .equals("lang:ru_ru\nkey_key.stale:key.keyboard.a\nkey_key.new:key.keyboard.b\n");

        var fresh = new ControlFiles(game.resolve("fresh/options.txt"));
        Files.createDirectories(fresh.options().getParent());
        fresh.prepare(fresh.snapshot(), plan.manifest());
        assert Files.size(fresh.folder().resolve("controls-v4.before.txt")) == 0;
        assert !fresh.markIfSaved(plan.bindings()) && !fresh.applied();
        Files.writeString(fresh.options(), ControlFiles.rewrite("version:3955\n",plan.bindings()));
        assert fresh.markIfSaved(plan.bindings()) && fresh.applied();
        assert Files.readString(fresh.options()).startsWith("version:3955\n");

        var interrupted = new ControlFiles(game.resolve("interrupted/options.txt"));
        Files.createDirectories(interrupted.options().getParent());
        Files.writeString(interrupted.options(), original);
        var oldSnapshot = interrupted.snapshot();
        interrupted.prepare(oldSnapshot,plan.manifest());
        Files.writeString(interrupted.options(),original+"\nlang:other\n");
        boolean refused=false;
        try { interrupted.resetExisting(oldSnapshot,plan.bindings()); } catch (java.io.IOException expected) { refused=true; }
        assert refused && !interrupted.applied();
        assert Files.readString(interrupted.options()).equals(original+"\nlang:other\n");
        System.out.println("PASS native V4: all registered IDs, duplicate serialization, raw key-only backup, atomic key-only write, verified marker, preserved non-key lines and post-reset edits");
        long off = desired.values().stream().filter(NONE::equals).count();
        System.out.printf("PASS historical V3 table retained only for contexts: %d rows, %d changed, %d unbound. World groups %d -> %d (%d actions). "
                        + "All shared inputs %d -> %d.%n", rules.size(), desired.size(), off, duplicates(world),
                duplicates(future), future.size(), duplicates(old), duplicates(next));
    }
}
