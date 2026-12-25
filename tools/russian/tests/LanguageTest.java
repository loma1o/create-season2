package friends.russian;

import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

/** Offline. Takes original resource layers followed by the extracted Russian resourcepack. */
public final class LanguageTest {
    private static void computerHelp() {
        for (String id : List.of("computer_normal", "computer_advanced", "computer_command",
                "pocket_computer_normal", "pocket_computer_advanced", "turtle_normal", "turtle_advanced")) {
            var lines = new ArrayList<Component>();
            PrintedText.computerHelp(ResourceLocation.fromNamespaceAndPath("computercraft", id), lines);
            var expected = List.of("programs", "help index", id.startsWith("turtle_") ? "help turtle" : "help programming",
                    "edit hello", "hello");
            if (lines.size() != expected.size()) throw new AssertionError(id);
            for (int i = 0; i < lines.size(); i++) {
                var text = lines.get(i).getString();
                if (!text.startsWith(expected.get(i) + " — ") || !text.matches(".*[а-яё].*"))
                    throw new AssertionError(id + " " + text);
            }
        }
        var untouched = new ArrayList<Component>();
        PrintedText.computerHelp(ResourceLocation.fromNamespaceAndPath("computercraft", "monitor_normal"), untouched);
        PrintedText.computerHelp(ResourceLocation.fromNamespaceAndPath("example", "computer_normal"), untouched);
        if (!untouched.isEmpty()) throw new AssertionError("Unexpected computer hint");
    }

    public static void main(String[] args) throws Exception {
        var packs = new ArrayList<PackResources>();
        for (String folder : args) {
            var info = new PackLocationInfo("pack" + packs.size(), Component.literal("Test"),
                    PackSource.BUILT_IN, Optional.empty());
            packs.add(new PathPackResources(info, Path.of(folder)));
        }
        try (var manager = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs)) {
            var ru = ClientLanguage.loadFrom(manager, List.of("en_us", "ru_ru"), false);
            var en = ClientLanguage.loadFrom(manager, List.of("en_us"), false);
            var expected = new TreeMap<String, String>();
            try (var all = Files.walk(Path.of(args[args.length - 1], "assets"))) {
                for (var file : all.filter(p -> p.endsWith("lang/ru_ru.json")).toList()) {
                    try (var input = Files.newInputStream(file)) {
                        Language.loadFromJson(input, expected::put);
                    }
                }
            }
            List<String> missed = expected.keySet().stream()
                    .filter(key -> !ru.has(key) || !expected.get(key).equals(ru.getOrDefault(key, ""))).toList();
            System.out.printf("RU tested %d, missed %d. Russian marker in RU %s, in EN %s%n",
                    expected.size(), missed.size(), ru.has("friends_russian.active"), en.has("friends_russian.active"));
            if (!missed.isEmpty()) throw new AssertionError(missed.stream().limit(12).toList().toString());
            if (!ru.has("friends_russian.active") || en.has("friends_russian.active")) throw new AssertionError("marker");

            // OPAC 0.34.1 obtains the placeholder from Java, not the "default" sentinel in en_us.
            String groupKey = "gui.xaero_pac_player_config_tooltip_playerConfig.claims.protection.exceptions.groups.block.break";
            String userBlocks = "minecraft:barrel, create:depot";
            if (!"default".equals(en.getOrDefault(groupKey, "")) ||
                    !ru.getOrDefault(groupKey, "").formatted(userBlocks).contains(userBlocks))
                throw new AssertionError("Group tooltip lost block list or English fallback");
            if (!"Ясно".equals(ru.getOrDefault("advancedweather.types.clear", "")) ||
                    !"Азимут".equals(ru.getOrDefault("gui.aeronautics_fly_by_instruments.fms.bearing", "")) ||
                    !"Черта «Любитель веточек»".equals(ru.getOrDefault("trait.animalhusbandry.browser.name", "")))
                throw new AssertionError("Context-sensitive label was replaced");

            var previous = Language.getInstance();
            var label = ScreenText.label(Component.literal("Discovered Essences"));
            var newFile = ScreenText.label(Component.literal("New File"));
            var nexus = ScreenText.label(Component.literal("Warp Nexus"));
            var effect = Component.translatable("effect.simplyswords.gloam_grasp");
            var reader = Component.translatable("block.create_optical.beam_reader");
            var weight = Component.translatable("friends_russian.catch_weight", "23,301");
            try {
                for (var language : List.of(en, ru, en, ru)) {
                    Language.inject(language);
                    boolean russian = language == ru;
                    if (!newFile.getString().equals(russian ? "Новый файл" : "New File"))
                        throw new AssertionError("Script editor label " + newFile.getString());
                    if (russian) {
                        computerHelp();
                        String echo = "item.create_deep_dark.echo_upgrade_smithing_template.description_";
                        if (!"§7Эхо-улучшение".equals(ru.getOrDefault(echo + "0", ""))
                                || !"".equals(ru.getOrDefault(echo + "1", "missing")))
                            throw new AssertionError("Duplicate or missing Echo template header");
                    }
                    if (!label.getString().equals(russian ? "Открытые эссенции" : "Discovered Essences"))
                        throw new AssertionError("Cached label " + label.getString());
                    if (!nexus.getString().equals(russian ? "Узел телепортации" : "Warp Nexus"))
                        throw new AssertionError("Nexus label " + nexus.getString());
                    if (!effect.getString().equals(russian ? "Хватка сумрака" : "Gloam Grasp")
                            || !reader.getString().equals(russian ? "Считыватель луча" : "Beam Reader"))
                        throw new AssertionError("Effect or machine name did not switch language");
                    if (russian && (!nexus.getString().equals(Component.translatable("block.ars_additions.warp_nexus").getString())
                            || !weight.getString().equals("Вес: 23,301 кг")))
                        throw new AssertionError("Tooltip or item mismatch");
                }
            } finally {
                Language.inject(previous);
            }
            System.out.println("PASS: cached mod labels and tooltips across EN/RU changes");
        }
    }
}
