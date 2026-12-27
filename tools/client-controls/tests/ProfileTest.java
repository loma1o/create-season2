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
        assert rules.size() == 305;
        assert rules.get("key.create_horns.vehicle_horn").target().equals(key("u:CONTROL"));
        assert rules.get("key.ars_elemental.open_pouch").target().equals(key("i:CONTROL"));
        assert rules.get("railways.keyinfo.bogey_menu").scope().equals("context");
        assert rules.get("railways.keyinfo.cycle_menu").scope().equals("context");
        assert duplicates(old) == 52 && duplicates(world) == 23;
        assert duplicates(future) == 0;
        // Shift is an alias on a landed dragon only, never a global second binding.
        assert rules.get("key.sneak").target().equals(key("left.shift"));
        assert rules.get("key.bookofdragons.dismount").target().equals(key("g:ALT"));
        assert future.get(key("left.shift")) == 1;
        assert rules.get("key.bookofdragons.open_inventory").target().equals(key("g"));
        assert future.size() == 137 && duplicates(next) == 51;
        assert desired.size() == 122 && desired.values().stream().filter(NONE::equals).count() == 33;
        for (String id : List.of("0", "insert", "enter", "delete", "backspace", "tab")) {
            // These have physical keyboard polling in a cockpit, controller or area planner.
            assert future.keySet().stream().noneMatch(k -> k.startsWith(key(id) + ":"));
        }
        assert old.get(key("b")) == 6 && old.get(key("r")) == 14 && old.get(key("v")) == 14;
        for (String id : List.of("b", "v", "z", "g", "f8", "n", "m", "j", "h", "y")) {
            assert future.get(key(id)) == 1 : id;
        }
        // Never stack a chord on a raw Ars key. Its handler compares key codes directly.
        for (String id : List.of("h", "y", "left.bracket", "right.bracket", "home")) {
            assert future.keySet().stream().noneMatch(k -> k.startsWith(key(id) + ":"));
        }
        assert future.keySet().stream().noneMatch(k -> k.matches("key.keyboard.(f4:ALT|tab:ALT|space:ALT|b:CONTROL)"));
        assert rules.get("key.bookofdragons.dismount").target().equals(key("g:ALT"));
        assert rules.get("key.advancedweather.history").target().equals(NONE);
        assert rules.get("key.gadgetsngizmos.tutorial").target().equals(NONE);
        assert rules.get("key.friends_nature.spiders").target().equals(key("f8"));
        assert rules.get("key.jei.showRecipe").target().equals(key("r"));
        assert rules.get("key.ponder.ponder").target().equals(key("w"));
        assert rules.get("powergrid.keyinfo.rotate_component").target().equals(key("r"));
        assert rules.get("key.irons_spellbooks.spell_wheel").target().equals(key("r"));
        assert rules.get("key.ars_nouveau.selection_hud").target().equals(key("h"));
        assert rules.get("gui.xaero_open_map").target().equals(key("m"));
        assert rules.get("gui.xaero_new_waypoint").target().equals(key("n"));
        assert rules.get("key.sophisticatedbackpacks.open_backpack").target().equals(key("b"));
        assert rules.get("key.backpacked.open_backpack").target().equals(key("b:ALT"));
        assert rules.get("create.keyinfo.toolbelt").target().equals(key("grave.accent"));
        assert rules.get("create.keyinfo.toolmenu").target().equals(key("backslash"));
        assert next.keySet().stream().noneMatch(n -> n.startsWith(key("keypad.")));
        assert rules.get("key.dashpanels.hold_to_open_wiki").scope().equals("screen");
        assert rules.get("key.dashpanels.hold_to_open_wiki").target().equals(key("v"));
        assert rules.get("key.createrailwaysnavigator.route_overlay_options").target().equals(key("r:CONTROL"));
        var prior = new HashMap<String, String>();
        var delta = new HashMap<String, String>();
        var pilot = new HashMap<String, Integer>();
        for (Rule r : rules.values()) {
            prior.put(r.id(), r.previous());
            if (r.revised()) delta.put(r.id(), r.target());
            if (r.scope().equals("pilot")) {
                assert r.id().startsWith("key.let_it_walk.");
                assert r.original().equals(r.target()) && future.containsKey(r.target());
                pilot.merge(r.target(), 1, Integer::sum);
            }
            if (r.revised()) assert !NONE.equals(r.target());
            if (r.target().matches("key[.]keyboard[.][1234]:.*")) {
                assert r.id().startsWith("key.cataclysm.") && r.target().endsWith(":ALT");
            }
        }
        assert duplicates(pilot) == 0 && pilot.size() == 7;
        assert delta.size() == 35 && prior.values().stream().filter(n -> n.startsWith(key("keypad."))).count() == 28;
        assert delta.keySet().stream().filter(k -> prior.get(k).equals(NONE)).count() == 7;
        var legacy = snapshot(profile, prior, true);
        assert profile.decide(legacy, V1).changes().equals(delta);
        assert profile.decide(legacy, V2).changes().isEmpty();
        var customized = new HashMap<>(prior);
        customized.put("key.let_it_walk.dash", key("d"));
        customized.put("key.createthrusters.entity_launcher.cycle_power_mode", key("v"));
        customized.put("key.aerocouriers.open_board", key("j"));
        customized.put("key.jade.config", NONE);
        var upgraded = profile.decide(snapshot(profile, customized, true), V1);
        assert !upgraded.changes().containsKey("key.let_it_walk.dash");
        assert !upgraded.changes().containsKey("key.createthrusters.entity_launcher.cycle_power_mode");
        assert !upgraded.changes().containsKey("key.aerocouriers.open_board");
        assert !upgraded.changes().containsKey("key.jade.config");
        legacy.add(new Binding("third.party", NONE, key("o:CONTROL"), true));
        var occupied = profile.decide(legacy, V1);
        assert occupied.blocked().contains("key.jade.show_overlay");
        assert !occupied.changes().containsKey("key.jade.show_overlay");
        for (boolean oldOptions : List.of(false, true)) {
            var d = profile.decide(snapshot(profile, Map.of(), oldOptions), NEW);
            assert d.changes().equals(desired) && d.blocked().isEmpty() && d.unexpected().isEmpty();
            assert d.defaults().size() == rules.size();
        }
        var after = snapshot(profile, desired, true);
        assert profile.decide(after, V2).changes().isEmpty();
        assert profile.decide(after, NEW).changes().isEmpty();
        var modified = snapshot(profile, Map.of("gui.xaero_open_map", key("n"),
                "iris.keybind.reload", NONE, "key.ars_nouveau.open_book", NONE,
                "key.appleseed.diet", "key.mouse.5:CONTROL"), true);
        modified.add(new Binding("third.party", NONE, key("h:ALT"), true));
        var personal = profile.decide(modified, NEW);
        assert !personal.changes().containsKey("gui.xaero_open_map");
        assert !personal.changes().containsKey("key.appleseed.diet");
        assert !personal.changes().containsKey("key.ars_nouveau.open_book");
        assert !personal.changes().containsKey("third.party");
        assert personal.changes().get("gui.xaero_new_waypoint").equals(NONE);
        assert personal.changes().get("key.ars_nouveau.selection_hud").equals(NONE);
        assert personal.defaults().get("gui.xaero_open_map").equals(key("m"));
        assert personal.defaults().get("key.ars_nouveau.open_book").equals(key("y"));
        assert profile.decide(modified, V2).changes().isEmpty();
        var matchesNew = snapshot(profile, Map.of("key.appleseed.diet", key("f7")), true);
        matchesNew.add(new Binding("third.party", NONE, key("f7:ALT"), true));
        assert !profile.decide(matchesNew, NEW).changes().containsKey("key.appleseed.diet");
        var foreign = snapshot(profile, Map.of(), true);
        foreign.add(new Binding("third.party", NONE, key("f7:ALT"), true));
        assert profile.decide(foreign, NEW).changes().get("key.appleseed.diet").equals(NONE);
        // Manual rebinds back to an old mod key are intentional after the first save.
        var reverted = new HashMap<>(desired);
        reverted.put("key.appleseed.diet", key("b"));
        assert profile.decide(snapshot(profile, reverted, true), V2).changes().isEmpty();
        assert profile.decide(snapshot(profile, Map.of(), false), V2).changes().equals(desired);
        var duplicate = List.of(new Binding("key.appleseed.diet",key("b"),key("b"),true),
                new Binding("key.appleseed.diet",key("b"),key("b"),true));
        assert profile.decide(duplicate, NEW).defaults().isEmpty();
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
        assert Files.readAllLines(files.folder().resolve("controls-v2.before.txt"))
                .equals(List.of("key_key.appleseed.diet:key.keyboard.b"));
        assert original.equals(Files.readString(files.options()));
        assert !files.markIfSaved(Map.of("key.appleseed.diet", key("f7"))) && files.installation() == NEW;
        Files.writeString(files.folder().resolve("controls-v1.applied"), "applied");
        Files.writeString(files.folder().resolve("controls-v1.before.txt"), "keep");
        assert files.installation() == V1;
        assert !files.markIfSaved(Map.of("key.appleseed.diet", key("f7"))) && files.installation() == V1;
        assert files.markIfSaved(saved) && files.installation() == V2;
        assert Files.readString(files.folder().resolve("controls-v1.before.txt")).equals("keep");
        long off = desired.values().stream().filter(NONE::equals).count();
        System.out.printf("PASS  %d rows, %d changed, %d unbound. World groups %d -> %d (%d actions). "
                        + "All shared inputs %d -> %d.%n", rules.size(), desired.size(), off, duplicates(world),
                duplicates(future), future.size(), duplicates(old), duplicates(next));
    }
}
