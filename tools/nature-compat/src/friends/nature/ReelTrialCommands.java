package friends.nature;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;

final class ReelTrialCommands {
 static ReelTrial lastCatch,previous;
 static Tension preview;
 static void register(RegisterClientCommandsEvent event){
  var root=literal("fishtest").executes(c->message("Тест рыбалки · "+String.join(", ",new java.util.TreeSet<>(ReelTrial.presets.keySet()))
   +"\nlast — последняя поклёвка · repeat — повтор теста · stop — выход · raw <0–4> <seed> <0–3>"));
  ReelTrial.presets.forEach((name,trial)->root.then(literal(name).executes(c->play(trial))));
  root.then(literal("last").executes(c->play(lastCatch)));
  root.then(literal("repeat").executes(c->play(previous)));
  root.then(literal("stop").executes(c->{preview=null;return 1;}));
  root.then(literal("raw").then(argument("kind",IntegerArgumentType.integer(0,4))
    .then(argument("seed",IntegerArgumentType.integer())
    .then(argument("bonus",IntegerArgumentType.integer(0,3))
    .executes(c->play(new ReelTrial(getInteger(c,"kind"),getInteger(c,"seed"),getInteger(c,"bonus"))))))));
  event.getDispatcher().register(root);
 }
 private static int message(String text){
  Minecraft.getInstance().gui.getChat().addMessage(Component.literal(text));
  return 1;
 }
 private static int play(ReelTrial t){
  var p=Minecraft.getInstance().player;
  if(p==null||!p.isAlive())return 0;
  if(t==null)return message("Пока нечего повторять. Список режимов — /fishtest");
  if(ReelHud.fish!=null||p.fishing!=null||ReelHud.arm>0)return message("Сначала закончи ловлю и смотай удочку.");
  previous=t;
  preview=t.start();
  return message("§bТест · §f"+ReelHud.names[t.kind()]+" · "+t.command());
 }
 static void tick(boolean down){
  var t=preview;
  if(t==null)return;
  var mc=Minecraft.getInstance();
  if(mc.player.fishing!=null){preview=null;return;}
  if(mc.screen!=null||!mc.isWindowActive())return;
  t.step(down);
  if(t.age>=t.length){
   preview=null;
   ReelHud.block=down;
   mc.player.displayClientMessage(Component.literal("Тест · "+t.good+"/"+t.length+" · /fishtest repeat"),true);
  }
 }
}
