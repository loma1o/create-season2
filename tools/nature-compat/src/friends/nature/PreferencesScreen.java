package friends.nature;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

final class PreferencesScreen extends Screen {
 private Button filter,cards;
 PreferencesScreen(){super(Component.literal("Личные настройки"));}
 private static Component option(String title,boolean on){
  return Component.literal(title+"   "+(on?"§aВкл":"§7Выкл"));
 }
 protected void init(){
  int left=width/2-110,top=height/2-41;
  filter=addRenderableWidget(Button.builder(Component.empty(),b->CaveClient.toggle())
    .bounds(left,top,220,20).build());
  cards=addRenderableWidget(Button.builder(Component.empty(),b->{
   PacketDistributor.sendToServer(new Reel.Move(0,CaveClient.packs?2:3));
  }).bounds(left,top+48,220,20).build());
 }
 public void render(GuiGraphics g,int mx,int my,float delta){
  filter.setMessage(option("Арахнофобия",CaveClient.hide));
  cards.setMessage(option("Коллекционные карточки",CaveClient.packs));
  super.render(g,mx,my,delta);
  int x=width/2,y=height/2;
  g.drawCenteredString(font,title,x,y-62,0xffffda8b);
  g.drawCenteredString(font,"Жутких членистоногих заменяет",x,y-19,0xffffcee1);
  g.drawCenteredString(font,"розовыми слизнями и убирает их звуки",x,y-9,0xffffcee1);
  g.drawCenteredString(font,"Новые паки с монстров и из сундуков",x,y+31,0xffb3e8df);
  g.drawCenteredString(font,"Esc  ·  Закрыть",x,y+53,0xffcccccc);
 }
 public boolean isPauseScreen(){return false;}
}
