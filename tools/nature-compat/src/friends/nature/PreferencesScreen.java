package friends.nature;
import friends.maritime.WindDial;
import net.minecraft.client.gui.GuiGraphics;
import strm.emfcompat.core.EMFCompatConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

final class PreferencesScreen extends Screen {
 private static final String MOTION="touchnmotion.enabled";
 private final Screen parent;
 private Button filter,cards,motion,wind;
 PreferencesScreen(){this(null);}
 PreferencesScreen(Screen parent){
  super(Component.literal("Личные настройки"));
  this.parent=parent;
 }
 @Override public void onClose(){minecraft.setScreen(parent);}
 private static Component option(String title,boolean on){
  return Component.literal(title+"   "+(on?"§aВкл":"§7Выкл"));
 }
 protected void init(){
  int left=width/2-110,top=height/2-77;
  filter=addRenderableWidget(Button.builder(Component.empty(),b->CaveClient.toggle())
    .bounds(left,top,220,20).build());
  cards=addRenderableWidget(Button.builder(Component.empty(),b->{
   PacketDistributor.sendToServer(new Reel.Move(0,CaveClient.packs?2:3));
  }).bounds(left,top+46,220,20).build());
  motion=addRenderableWidget(Button.builder(Component.empty(),b->{
   EMFCompatConfig.setBoolean(MOTION,!EMFCompatConfig.getBooleanRaw(MOTION,true));
   EMFCompatConfig.save();
  }).bounds(left,top+82,220,20).build());
  wind=addRenderableWidget(Button.builder(WindDial.label(),b->WindDial.toggle())
    .bounds(left,top+118,220,20).build());
 }
 public void render(GuiGraphics g,int mx,int my,float delta){
  filter.setMessage(option("Арахнофобия",CaveClient.hide));
  wind.setMessage(WindDial.label());
  cards.setMessage(option("Коллекционные карточки",CaveClient.packs));
  motion.setMessage(option("Анимации Touch’n Motion",EMFCompatConfig.getBooleanRaw(MOTION,true)));
  super.render(g,mx,my,delta);
  int x=width/2,y=height/2-16;
  g.drawCenteredString(font,title,x,y-76,0xffffda8b);
  g.drawCenteredString(font,"Жутких членистоногих заменяет",x,y-39,0xffffcee1);
  g.drawCenteredString(font,"розовыми слизнями и убирает их звуки",x,y-29,0xffffcee1);
  g.drawCenteredString(font,"Пачки с мобов, из сундуков и за улов",x,y+8,0xffb3e8df);
  g.drawCenteredString(font,"Жесты и позы игроков на этом клиенте",x,y+44,0xffbbdafa);
  g.drawCenteredString(font,WindDial.hint(),x,y+80,0xffb3e8df);
 }
 public boolean isPauseScreen(){return false;}
}
