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
        assert files.savedKeys(rules.keySet()).isEmpty() && files.installation() == NEW;
        String original = "lang:ru_ru\r\nlastServer:test.invalid\r\nkey_key.appleseed.diet:key.keyboard.b\r\n"
                + "key_key.unrelated:key.keyboard.o\r\nkey_key.custom:key.mouse.4:ALT\r\n";
        Files.writeString(files.options(), original);
        var saved = files.savedKeys(Set.of("key.appleseed.diet","key.custom"));
        assert saved.size() == 2 && saved.get("key.custom").equals("key.mouse.4:ALT");
        files.backup(saved, desired.keySet());
        files.backup(Map.of("key.appleseed.diet", key("o")), desired.keySet());
        assert Files.readAllLines(files.folder().resolve("controls-v3.before.txt"))
                .equals(List.of("key_key.appleseed.diet:key.keyboard.b"));
        assert original.equals(Files.readString(files.options()));
        assert !files.markIfSaved(Map.of("key.appleseed.diet", key("f7"))) && files.installation() == NEW;
        Files.writeString(files.folder().resolve("controls-v1.applied"), "applied");
        Files.writeString(files.folder().resolve("controls-v1.before.txt"), "keep");
        assert files.installation() == V1;
        assert !files.markIfSaved(Map.of("key.appleseed.diet", key("f7"))) && files.installation() == V1;
        Files.writeString(files.folder().resolve("controls-v2.applied"), "applied");
        assert files.installation() == V2;
        assert files.markIfSaved(saved) && files.installation() == V3;
        assert Files.readString(files.folder().resolve("controls-v1.before.txt")).equals("keep");
        long off = desired.values().stream().filter(NONE::equals).count();
        System.out.printf("PASS  %d rows, %d changed, %d unbound. World groups %d -> %d (%d actions). "
                        + "All shared inputs %d -> %d.%n", rules.size(), desired.size(), off, duplicates(world),
                duplicates(future), future.size(), duplicates(old), duplicates(next));
    }
}
