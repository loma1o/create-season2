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
 @SubscribeEvent public static void tests(RegisterClientCommandsEvent e){ReelTrialCommands.register(e);}
 @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut e){
  ReelTrialCommands.preview=null;
  ReelTrialCommands.lastCatch=ReelTrialCommands.previous=null;
 }
 static int record;
 static final String[] metals={"Старт","Бронза","Серебро","Золото","Жемчуг","Прилив","Бездна"};
 static final int[] edges={0,0xffd18a58,0xffc7dae6,0xffffca59,0xffffcfea,0xff47efdc,0xffa790ff};
 static void border(net.minecraft.client.gui.GuiGraphics g,int x,int y,int width,int height){
  int level=Tension.frame(record);
  if(level==0)return;
  int color=edges[level];
  g.renderOutline(x,y,width,height,color);
  if(level>=4){
   for(int a:new int[]{x,x+width-3})for(int b:new int[]{y,y+height-3})g.fill(a,b,a+3,b+3,0xfffff5dc);
  }
  if(level>=5){
   int offset=(int)((net.minecraft.Util.getMillis()/32)%(width-9));
   g.fill(x+offset,y,x+offset+9,y+1,0xffffffff);
   g.fill(x+width-offset-9,y+height-1,x+width-offset,y+height,0xffffffff);
  }
 }
 static int run,best,total,season,id,arm,old,awaitResult;
 static Tension fish;
 static boolean last,block;
 public static int tint(){return colors[Tension.skin(total)];}
 static void move(int action){PacketDistributor.sendToServer(new Reel.Move(id,action));}
 static void receive(Reel.View v){
  var mc=Minecraft.getInstance();
  if(v.kind()==-4){CaveClient.packs=v.a()==1;return;}
  if(v.kind()==-3){record=v.a();return;}
  if(v.kind()==-2){season=v.id();run=v.a();best=v.b();total=v.c();return;}
  if(v.kind()==-1){
   if(id!=v.id())return;
   fish=null;
   if(mc.player!=null&&v.a()>0)mc.player.displayClientMessage(Component.literal((v.a()==2?"§6Идеально!  Серия "+(old+1):"§bХорошо!")+"  §a+"+v.b()+" опыта"+(v.c()==1?"  §eНаживка сохранена":"")),true);
   else if(mc.player!=null&&old>0)mc.player.displayClientMessage(Component.literal("Серия прервана · "+old),true);
   return;
  }
  ReelTrialCommands.preview=null;
  ReelTrialCommands.lastCatch=new ReelTrial(v.kind(),v.a(),v.c());
  fish=null;id=v.id();old=v.b();run=0;

  arm=0;awaitResult=0;fish=new Tension(v.kind(),v.a(),v.c());last=mc.options.keyUse.isDown();block=last;move(last?1:0);
 }
 @SubscribeEvent public static void use(InputEvent.InteractionKeyMappingTriggered e){
  var mc=Minecraft.getInstance();
  if(!e.isUseItem()||mc.player==null)return;
  if(fish!=null||ReelTrialCommands.preview!=null||arm>0||block){e.setCanceled(true);e.setSwingHand(false);return;}
  if(mc.player.fishing!=null&&mc.player.getItemInHand(e.getHand()).getItem() instanceof FishingRodItem)arm=40;
 }
 @SubscribeEvent public static void tick(ClientTickEvent.Post e){
  var mc=Minecraft.getInstance();
  if(mc.player==null||!mc.player.isAlive()){fish=null;ReelTrialCommands.preview=null;arm=0;block=false;return;}
  boolean down=mc.options.keyUse.isDown();
  if(!down){arm=0;block=false;}else if(arm>0)arm--;
  if(fish==null){ReelTrialCommands.tick(down);return;}
  if(mc.screen!=null||!mc.isWindowActive())down=false;
  if(last!=down){last=down;move(down?1:0);}
  if(fish.age<fish.length)fish.step(down);
  if(fish.age>=fish.length){
   block=down;
   if(++awaitResult>100)fish=null;
  }
 }
 @SubscribeEvent public static void draw(RenderGuiEvent.Post event){
  var f=fish==null?ReelTrialCommands.preview:fish;var mc=Minecraft.getInstance();
  if(f==null||mc.options.hideGui||mc.screen!=null)return;
  var g=event.getGuiGraphics();int x=g.guiWidth()/2,y=g.guiHeight()/2+17;
  g.fill(x-89,y-2,x+89,y+39,0xde0b202b);
  border(g,x-90,y-3,180,43);
  if(fish==null)g.drawCenteredString(mc.font,"ТЕСТ",x,y-13,0xff67e2c6);
  int grade=Tension.grade(f.good,f.length);
  g.drawCenteredString(mc.font,names[f.kind]+" · "+f.good+"/"+f.length+(grade==2?" · Идеал":grade==1?" · Хорошо":""),x,y+1,grade==2?0xffffca59:grade==1?0xff67e2c6:tint());
  g.fill(x-75,y+13,x+76,y+20,0xff375460);
  float alpha=f.age>=f.length?1f:event.getPartialTick().getGameTimeDeltaPartialTick(false);
  float center=1.5f*(f.prevCenter+(f.center()-f.prevCenter)*alpha);
  float pos=1.5f*(f.prevPos+(f.pos-f.prevPos)*alpha);
  g.pose().pushPose();
  if(f.mirage() && f.active()){
   int ghost=x+75-Math.round(center),half=Math.round(f.radius*1.5f);
   g.fill(ghost-half,y+13,ghost+half,y+20,0xff558b87);
   g.fill(ghost-2,y+14,ghost+2,y+19,0xff375460);
  }
  if(f.reflection() && f.active()){
   int echo=x+75-Math.round(pos);
   if(Math.abs(pos-75)>3){
    g.fill(echo-1,y+12,echo+2,y+16,0xffc7b790);
    g.fill(echo-1,y+17,echo+2,y+21,0xffc7b790);
   }
  }
  g.pose().translate(center,0,0);
  g.pose().pushPose();
  g.pose().translate(x-75,0,0);
  g.pose().scale(f.radius*f.squeeze()*1.5f,1,1);
  int a=f.shimmer() && f.active()?Math.round(177+78*(float)Math.cos((f.age-1+alpha)*.32)):255;
  float time=f.age-1+alpha;
  float envelope=Math.max(0f,Math.min(1f,Math.min(time-8,f.length-6-time)/5f));
  if(f.eclipse()){
   float darkness=Math.max(0,Math.min(1,(10-Math.abs(time-f.length*.5f))/5));
   a=Math.round(255*(1-darkness));
  }
  if(f.ripple() && f.active()){
   // The middle row and edge marks always show the true catch interval.
   for(int row=0;row<7;row++){
    float dx=(float)(Math.sin(time*.49+row*.88)*(row-3)*.05*envelope);
    g.pose().pushPose();
    g.pose().translate(dx,0,0);
    g.fill(-1,y+13+row,1,y+14+row,row==3?0xff83e9ce:0xff39b694);
    g.pose().popPose();
   }
  }else if(a>0)g.fill(-1,y+13,1,y+20,(a<<24)|0x39b694);
  g.pose().popPose();
  if(f.eclipse()||f.ripple()){
   int half=Math.round(f.radius*1.5f);
   for(int edge:new int[]{x-75-half,x-75+half}){
    g.fill(edge-1,y+12,edge+1,y+21,0xffaff9df);
   }
  }
  if(f.mirage()||f.shimmer())g.fill(x-77,y+10,x-73,y+12,0xffadffdf);
  if(f.mist() && f.active()){
   float t=(f.age-10+alpha)/(f.length-15f);
   float cloud=((f.seed&1)==0?t:1-t)*210-30;
   for(int i=0;i<150;i++){
    float fade=1-Math.abs(i-cloud)/30f;
    if(fade>0)g.fill(x-75+i,y+13,x-74+i,y+20,(Math.round(fade*168)<<24)|0x8cabb7);
   }
  }
  g.pose().translate(-center,0,0);
  if(f.fireflies() && f.active()){
   for(int i=0;i<5;i++){
    double phase=i*2.4+Math.floorMod(f.seed,23)+time*(.07+i*.016);
    int sx=x+(int)Math.round(67*Math.sin(phase));
    int sy=y+16+(int)Math.round(4*Math.sin(phase*1.7+i));
    int glow=Math.round(envelope*(170+65*(float)Math.sin(time*.22+i)));
    g.fill(sx-3,sy-2,sx+3,sy+3,((glow/5)<<24)|0xe8ed73);
    g.fill(sx-1,sy-1,sx+1,sy+1,(glow<<24)|0xfffdae);
   }
  }
  g.pose().translate(pos,0,0);
  if(f.reflection())g.fill(x-77,y+10,x-72,y+12,0xfffff1bc);
  g.fill(x-76,y+11,x-73,y+22,((a+255)/2<<24)|0xfff1bc);
  g.pose().popPose();
  if(f.bonus() && (f.active()||f.won())){
   int gold=x-75+Math.round(1.5f*f.gold());
   g.fill(gold-10,y+20,gold+11,y+22,0xff936529);
   g.fill(gold-10,y+20,gold-10+21*f.treasureTicks/6,y+22,0xffffda63);
   g.fill(gold-1,y+11,gold+2,y+13,0xffffda63);
  }
  float age=Math.max(0,f.age-1+alpha);
  g.fill(x-75,y+24,x-75+Math.round(150*(f.length-age)/f.length),y+25,tint());
  g.drawCenteredString(mc.font,f.bonus()&&fish==null?(f.won()?"Метка взята":"Золотая метка"):f.bonus()?(f.won()?"Бонус  +1 XP":"Золотая метка  ·  +1 XP"):f.eclipse()?"Затмение · между краями":f.fireflies()?"Светлячки":f.ripple()?"Рябь · по центру":f.reflection()?"Веди цельный ползунок":f.mist()?"Дымка":f.mirage()?"Цель с отметкой сверху":switch(f.variation()){case 1->"Сужение в середине";case 2->"Течение в середине";case 3->"Затишье в середине";default->"Зажми →   ·   ← Отпусти";},x,y+28,0xffe6f4f4);
 }
}
