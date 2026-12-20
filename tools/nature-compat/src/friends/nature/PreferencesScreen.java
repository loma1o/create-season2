package friends.nature;
import net.minecraft.client.gui.GuiGraphics;
import strm.emfcompat.core.EMFCompatConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

final class PreferencesScreen extends Screen {
 private static final String MOTION="touchnmotion.enabled";
 private Button filter,cards,motion,probe,profile;
 PreferencesScreen(){super(Component.literal("Личные настройки"));}
 private static Component option(String title,boolean on){
  return Component.literal(title+"   "+(on?"§aВкл":"§7Выкл"));
 }
 protected void init(){
  int left=width/2-110,top=height/2-78;
  filter=addRenderableWidget(Button.builder(Component.empty(),b->CaveClient.toggle())
    .bounds(left,top,220,20).build());
  cards=addRenderableWidget(Button.builder(Component.empty(),b->{
   PacketDistributor.sendToServer(new Reel.Move(0,CaveClient.packs?2:3));
  }).bounds(left,top+46,220,20).build());
  motion=addRenderableWidget(Button.builder(Component.empty(),b->{
   EMFCompatConfig.setBoolean(MOTION,!EMFCompatConfig.getBooleanRaw(MOTION,true));
   EMFCompatConfig.save();
  }).bounds(left,top+82,220,20).build());
  addRenderableWidget(Button.builder(Component.literal("Вернуть подсказки блоков Jade"),b->{
   var config=snownee.jade.Jade.CONFIG.get();
   var general=config.getGeneral();
   general.setDisplayTooltip(true);
   general.setDisplayBlocks(true);
   general.setDisplayMode(snownee.jade.api.config.IWailaConfig.DisplayMode.TOGGLE);
   general.setBossBarOverlapMode(snownee.jade.api.config.IWailaConfig.BossBarOverlapMode.PUSH_DOWN);
   var overlay=config.getOverlay();
   overlay.setOverlayPosX(0.5f);
   overlay.setOverlayPosY(1f);
   overlay.setAnchorX(0.5f);
   overlay.setAnchorY(0f);
   overlay.setOverlayScale(1f);
   snownee.jade.Jade.CONFIG.save();
   b.setMessage(Component.literal("§aПодсказки Jade включены"));
  }).bounds(left,top+117,220,20).build());
  probe=addRenderableWidget(Button.builder(Component.literal("Замер 60 с"),b->ClientProbe.click(false))
    .bounds(left,top+141,108,20).build());
  profile=addRenderableWidget(Button.builder(Component.literal("Замер + JFR"),b->ClientProbe.click(true))
    .bounds(left+112,top+141,108,20).build());
 }
 public void render(GuiGraphics g,int mx,int my,float delta){
  probe.setMessage(Component.literal(ClientProbe.running()?"Завершить":ClientProbe.saving()?"Сохранение…":"Замер 60 с"));
  probe.active=!ClientProbe.saving();
  profile.active=probe.active&&!ClientProbe.running();
  filter.setMessage(option("Арахнофобия",CaveClient.hide));
  cards.setMessage(option("Коллекционные карточки",CaveClient.packs));
  motion.setMessage(option("Анимации Touch’n Motion",EMFCompatConfig.getBooleanRaw(MOTION,true)));
  super.render(g,mx,my,delta);
  int x=width/2,y=height/2-17;
  g.drawCenteredString(font,title,x,y-76,0xffffda8b);
  g.drawCenteredString(font,"Жутких членистоногих заменяет",x,y-39,0xffffcee1);
  g.drawCenteredString(font,"розовыми слизнями и убирает их звуки",x,y-29,0xffffcee1);
  g.drawCenteredString(font,"Новые паки с монстров и из сундуков",x,y+8,0xffb3e8df);
  g.drawCenteredString(font,"Жесты и позы игроков на этом клиенте",x,y+44,0xffbbdafa);
  g.drawCenteredString(font,"Диагностика  ·  архив на этом ПК",x,y+103,0xffcccccc);
 }
 public boolean isPauseScreen(){return false;}
}
