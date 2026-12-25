package friends.russian;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Offline. Read an array of the original /give book's page components. No registry or server needed. */
public final class PrintedTest {
    private static void check(boolean ok, String failure) {
        if (!ok) throw new AssertionError(failure);
    }
    private static Component run(JsonObject obj) {
        Style style = Style.EMPTY.withColor(0x84a8cf).withItalic(obj.has("italic"));
        if (obj.has("clickEvent")) {
            var evt = obj.getAsJsonObject("clickEvent");
            check(evt.get("action").getAsString().equals("change_page"),"Non-page link");
            style = style.withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE,evt.get("value").getAsString()));
        }
        return Component.literal(obj.get("text").getAsString()).setStyle(style);
    }
    public static void main(String[] args) throws Exception {
        var list = JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonArray();
        var pages = new ArrayList<Component>();
        for (var page : list) {
            var text = Component.empty();
            for (var part : page.getAsJsonArray()) text.append(run(part.getAsJsonObject()));
            pages.add(text);
        }
        var original = pages.stream().map(Component::getString).toList();
        var ru = PrintedText.almanac(pages);
        int links = 0;
        check(ru.size()==pages.size() && ru.size()==30, "Page count");
        for (int i=0; i<pages.size(); i++) {
            var before = pages.get(i).getSiblings();
            var after = ru.get(i).getSiblings();
            check(before.size()==after.size() && ru.get(i).getString().matches("(?s).*[А-Яа-яЁё]+.*"), "Page " + i);
            check(pages.get(i).getString().equals(original.get(i)), "Mutated source");
            for (int j=0; j<before.size(); j++) {
                var style = before.get(j).getStyle();
                check(style.equals(after.get(j).getStyle()), "Style");
                if (style.getClickEvent()!=null) {
                    int target = Integer.parseInt(style.getClickEvent().getValue());
                    check(target>=1 && target<=pages.size(), "Invalid page " + target);
                    links++;
                }
            }
        }
        check(links==53, "Links " + links);
        var title = Component.literal("Angler's Almanac");
        var lines = new ArrayList<Component>(List.of(title,Component.literal("Bait Tin I"),Component.literal("Weight: 23.301 kg")));
        PrintedText.equipment(lines,true);
        check(lines.get(0)==title && lines.get(1).getString().equals("Прикормка I"),"Custom name or lure");
        PrintedText.equipment(lines,false);
        check(lines.getFirst().getString().equals("Альманах рыболова"),"Title");
        var notice=Component.literal("The Angler's Almanac has been added to your inventory.");
        var person=Component.literal("Bait Tin I").setStyle(Style.EMPTY.withInsertion("player"));
        var message=Component.literal("[Reel Rivals] ").append(notice).append(person);
        var localized=PrintedText.notice(message);
        check(localized.getString().contains("Альманах") && localized.getSiblings().getLast()==person,"Tournament");
        check(PrintedText.notice(title)==title && PrintedText.notice(person)==person,"Unrelated message");
        check(PrintedText.notice(Component.translatable("chat.type.text",person,notice)).getSiblings().isEmpty(),"Chat");
        var event = Component.literal("Your ant queen died, and the colony is now no longer able to repopulate.");
        check(PrintedText.notice(event).getString().contains("муравьиная матка"), "Missing system message");
        var market = Component.literal("Market Day is over. The stalls are packed up until next week.");
        check(PrintedText.notice(market).getString().startsWith("Рыночный день закончился."), "MCA market");
        var clickable = market.copy().setStyle(Style.EMPTY.withClickEvent(
                new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/help")));
        check(PrintedText.notice(clickable) == clickable, "Clickable alert changed");
        var danger = Component.literal("§cBeware... this boss can be destructive to terrain");
        check(PrintedText.notice(danger).getString().startsWith("§cОсторожно!"), "Boss warning color");
        var composite = event.copy().append(person);
        check(PrintedText.notice(composite)==composite,"Unsafe partial match");
        var systemName = event.copy().setStyle(Style.EMPTY.withInsertion("player"));
        check(PrintedText.notice(systemName)==systemName,"Player name");
        var screen = Component.literal("Discovered Essences");
        var translated = ScreenText.label(screen);
        check(translated != screen && translated.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tr
                && tr.getFallback().equals("Discovered Essences") && tr.getKey().startsWith("friends_russian.ui."), "Elixir screen");
        check(ScreenText.label(person)==person && ScreenText.label(title)==title, "Unrelated screen text");
        var collision = Component.literal("TBve");
        check(collision.getString().hashCode()=="Save".hashCode() && ScreenText.label(collision)==collision,
                "Colliding label before lookup");
        var save = Component.literal("Save");
        check(ScreenText.label(save)!=save && ScreenText.label(collision)==collision, "Cached label");
        System.out.printf("PASS: %d pages, %d links, equipment, renames, tournament notices and ordinary chat%n",pages.size(),links);
    }
}
