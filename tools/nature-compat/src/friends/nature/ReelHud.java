package friends.nature;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.FishingRodItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="friends_nature_compat",value=Dist.CLIENT)
public final class ReelHud {
 static final String[] names={"Спокойная","Юркая","Сильная","Хитрая","Упрямая"};
 static final int[] colors={0xffeeeeee,0xff67e2c6,0xffffca65,0xffc7a6ff};
 static int run,best,total,season,id,arm,old;
 static Tension fish;
 static boolean last,block;
 public static int tint(){return colors[Tension.skin(total)];}
 static void move(int action){PacketDistributor.sendToServer(new Reel.Move(id,action));}
 static void receive(Reel.View v){
  var mc=Minecraft.getInstance();
  if(v.kind()==-2){season=v.id();run=v.a();best=v.b();total=v.c();return;}
  if(v.kind()==-1){
   if(id!=v.id())return;
   fish=null;
   if(mc.player!=null&&v.a()>0)mc.player.displayClientMessage(Component.literal((v.a()==2?"§6Идеально!  Серия "+(old+1):"§bХорошо!")+"  §a+"+v.b()+" опыта"+(v.c()==1?"  §eНаживка сохранена":"")),true);
   else if(mc.player!=null&&old>0)mc.player.displayClientMessage(Component.literal("Серия прервана · "+old),true);
   return;
  }
  fish=null;id=v.id();old=v.b();run=0;
  if(arm<=0||mc.screen!=null||!mc.options.keyUse.isDown()){move(-1);return;}
  arm=0;block=true;fish=new Tension(v.kind(),v.a());last=true;move(1);
 }
 @SubscribeEvent public static void use(InputEvent.InteractionKeyMappingTriggered e){
  var mc=Minecraft.getInstance();
  if(!e.isUseItem()||mc.player==null)return;
  if(fish!=null||arm>0||block){e.setCanceled(true);e.setSwingHand(false);return;}
  if(mc.player.fishing!=null&&mc.player.getItemInHand(e.getHand()).getItem() instanceof FishingRodItem)arm=40;
 }
 @SubscribeEvent public static void tick(ClientTickEvent.Post e){
  var mc=Minecraft.getInstance();
  if(mc.player==null||!mc.player.isAlive()){fish=null;arm=0;block=false;return;}
  boolean down=mc.options.keyUse.isDown();
  if(!down){arm=0;block=false;}else if(arm>0)arm--;
  if(fish==null)return;
  if(mc.screen!=null||!mc.isWindowActive()){move(-1);fish=null;return;}
  if(last!=down){last=down;move(down?1:0);}
  if(fish.age<fish.length)fish.step(down);
  if(fish.age>=fish.length){fish=null;block=down;}
 }
 @SubscribeEvent public static void draw(RenderGuiEvent.Post event){
  var f=fish;var mc=Minecraft.getInstance();
  if(f==null||mc.options.hideGui||mc.screen!=null)return;
  var g=event.getGuiGraphics();int x=g.guiWidth()/2,y=g.guiHeight()/2+17;
  g.fill(x-89,y-2,x+89,y+39,0xde0b202b);
  g.drawCenteredString(mc.font,names[f.kind]+"  ·  "+(100*f.good/f.length)+"%",x,y+1,tint());
  g.fill(x-75,y+13,x+76,y+20,0xff375460);
  int target=x-75+f.center()*3/2,pos=x-75+f.pos*3/2;
  g.fill(target-20,y+13,target+21,y+20,0xff39b694);
  g.fill(pos-1,y+11,pos+2,y+22,0xfffff1bc);
  g.fill(x-75,y+24,x-75+150*(f.length-f.age)/f.length,y+25,tint());
  g.drawCenteredString(mc.font,"Зажми →   ·   ← Отпусти",x,y+28,0xffe6f4f4);
 }
}
