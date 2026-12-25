package friends.russian;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Only the displayed copy is localized. Keep click events, colors, book indices and custom item data. */
public final class PrintedText {
    private static final Pattern WEIGHT = Pattern.compile("Weight: ([0-9]+(?:[.,][0-9]+)?) kg");
    private static final class Fishing {
        static final Map<String, String> equipment = Tables.read("equipment");
        static final Map<String, String> pages = Tables.read("almanac");
    }
    private static final class Tournament {
        static final Map<String, String> anchors = Tables.read("notice-markers");
        static final Map<String, String> lines = Tables.read("notices");
        static final Pattern counts = Pattern.compile("([0-9]+) (emeralds|fish)");
    }
    private static final class SystemNotices {
        static final Map<String, String> events = Tables.read("events");
    }
    private static final class Achievements {
        static final Map<String, String> names = Tables.read("advancements");
    }

    private PrintedText() {}

    // CraftOS uses a byte-wide terminal. Keep its ROM, shell and input unchanged.
    static void computerHelp(ResourceLocation item, List<Component> lines) {
        if (!"computercraft".equals(item.getNamespace())) return;
        boolean turtle;
        switch (item.getPath()) {
            case "computer_normal", "computer_advanced", "computer_command",
                    "pocket_computer_normal", "pocket_computer_advanced" -> turtle = false;
            case "turtle_normal", "turtle_advanced" -> turtle = true;
            default -> { return; }
        }
        command(lines, "programs", "programs");
        command(lines, "index", "help index");
        if (turtle) command(lines, "turtle", "help turtle");
        else command(lines, "programming", "help programming");
        command(lines, "edit", "edit hello");
        command(lines, "run", "hello");
    }

    private static void command(List<Component> lines, String key, String input) {
        var literal = Component.literal(input).withStyle(ChatFormatting.AQUA);
        lines.add(Component.translatable("friends_russian.cc." + key, literal).withStyle(ChatFormatting.GRAY));
    }

    public static Component advancement(Component source) {
        if (!Russian.active() || !(source.getContents() instanceof PlainTextContents text) || text.text().isEmpty()) {
            return source;
        }
        return translate(source, Achievements.names, "");
    }

    public static List<Component> almanac(List<Component> pages) {
        var result = new ArrayList<Component>(pages.size());
        for (int i = 0; i < pages.size(); i++) result.add(translate(pages.get(i), Fishing.pages, i + "\0"));
        return List.copyOf(result);
    }

    public static void equipment(List<Component> lines, boolean renamed) {
        for (int i = renamed ? 1 : 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            var matcher = WEIGHT.matcher(line.getString());
            Component next = matcher.matches()
                    ? Component.translatable("friends_russian.catch_weight", matcher.group(1).replace('.', ','))
                            .withStyle(line.getStyle())
                    : translate(line, Fishing.equipment, "");
            if (next != line) lines.set(i, next);
        }
    }

    private static boolean tournament(Component component) {
        if (!(component.getContents() instanceof PlainTextContents text) || component.getStyle().getInsertion() != null) {
            return false;
        }
        if (!text.text().isBlank() && (Tournament.anchors.containsKey(Tables.hash(text.text()))
                || text.text().strip().startsWith("/trigger rr."))) return true;
        for (Component sibling : component.getSiblings()) if (tournament(sibling)) return true;
        return false;
    }

    public static Component notice(Component message) {
        // Only a whole, known server notification. Do not rewrite fragments, chat or player names.
        if (message.getSiblings().isEmpty() && message.getContents() instanceof PlainTextContents text
                && message.getStyle().getInsertion() == null && message.getStyle().getClickEvent() == null) {
            String localized = SystemNotices.events.get(Tables.hash(text.text()));
            if (localized != null) return Component.literal(localized).setStyle(message.getStyle());
        }
        return tournament(message) ? translate(message, Tournament.lines, "") : message;
    }

    static Component translate(Component source, Map<String, String> dictionary, String prefix) {
        if (source.getStyle().getInsertion() != null) return source;
        String replacement = null;
        if (source.getContents() instanceof PlainTextContents text && !text.text().isBlank()) {
            replacement = dictionary.get(Tables.hash(prefix + text.text()));
            if (replacement == null && dictionary == Tournament.lines) {
                var count = Tournament.counts.matcher(text.text());
                if (count.matches()) replacement = count.group(1) + ("fish".equals(count.group(2)) ? " рыб." : " изумр.");
            }
        }
        var copy = replacement == null ? null : Component.literal(replacement).setStyle(source.getStyle());
        List<Component> children = source.getSiblings();
        for (int i = 0; i < children.size(); i++) {
            var original = children.get(i);
            var next = translate(original, dictionary, prefix);
            if (next != original && copy == null) {
                copy = source.plainCopy().setStyle(source.getStyle());
                for (int j = 0; j < i; j++) copy.append(children.get(j));
            }
            if (copy != null) copy.append(next);
        }
        return copy == null ? source : copy;
    }
}
