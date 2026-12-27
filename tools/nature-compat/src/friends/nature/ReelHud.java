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
  fish=null;input=null;arm=0;block=false;awaitResult=0;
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
 static boolean block;
 static ReelInput input;
 public static int tint(){return colors[Tension.skin(total)];}
 static void move(int action){PacketDistributor.sendToServer(new Reel.Move(id,action));}
 static void receive(Reel.View v){
  var mc=Minecraft.getInstance();
  if(v.kind()==-4){CaveClient.packs=v.a()==1;return;}
  if(v.kind()==-3){record=v.a();return;}
  if(v.kind()==-2){season=v.id();run=v.a();best=v.b();total=v.c();return;}
  if(v.kind()==-1){
   if(id!=v.id())return;
   fish=null;input=null;
   if(mc.player!=null&&v.a()>0)mc.player.displayClientMessage(Component.literal((v.a()==2?"§6Идеально!  Серия "+(old+1):"§bХорошо!")+"  §a+"+v.b()+" опыта"+(v.c()==1?"  §eНаживка сохранена":"")),true);
   else if(mc.player!=null&&old>0)mc.player.displayClientMessage(Component.literal("Серия прервана · "+old),true);
   return;
  }
  ReelTrialCommands.preview=null;
  ReelTrialCommands.lastCatch=new ReelTrial(v.kind(),v.a(),v.c());
  fish=null;id=v.id();old=v.b();run=0;

  arm=0;awaitResult=0;fish=new Tension(v.kind(),v.a(),v.c());block=mc.options.keyUse.isDown();
  input=new ReelInput(fish);
 }
 @SubscribeEvent public static void use(InputEvent.InteractionKeyMappingTriggered e){
  var mc=Minecraft.getInstance();
  if(!e.isUseItem()||mc.player==null)return;
  if(fish!=null||ReelTrialCommands.preview!=null||arm>0||block){e.setCanceled(true);e.setSwingHand(false);return;}
  if(mc.player.fishing!=null&&mc.player.getItemInHand(e.getHand()).getItem() instanceof FishingRodItem)arm=40;
 }
 @SubscribeEvent public static void tick(ClientTickEvent.Post e){
  var mc=Minecraft.getInstance();
  if(mc.player==null||!mc.player.isAlive()){fish=null;input=null;ReelTrialCommands.preview=null;arm=0;block=false;return;}
  if(mc.isPaused())return;
  boolean down=mc.options.keyUse.isDown();
  if(!down){arm=0;block=false;}else if(arm>0)arm--;
  if(fish==null){ReelTrialCommands.tick(down);return;}
  if(mc.screen!=null||!mc.isWindowActive())down=false;
  int packet=input.step(fish,down);
  if(packet!=0)move(packet);
  if(fish.age>=fish.length){
   block=down;
   if(++awaitResult>ReelInput.GRACE){fish=null;input=null;}
  }
 }
 @SubscribeEvent public static void draw(RenderGuiEvent.Post event){
  var f=fish==null?ReelTrialCommands.preview:fish;var mc=Minecraft.getInstance();
  if(f==null||mc.options.hideGui||mc.screen!=null)return;
  var g=event.getGuiGraphics();int x=g.guiWidth()/2,y=ReelInput.panelY(g.guiHeight(),Math.max(mc.gui.leftHeight,mc.gui.rightHeight));
  g.fill(x-89,y-2,x+89,y+39,0xde0b202b);
  border(g,x-90,y-3,180,43);
  if(fish==null)g.drawCenteredString(mc.font,"ТЕСТ",x,y-13,0xff67e2c6);
  int grade=Tension.grade(f.good,f.length);
  g.drawCenteredString(mc.font,names[f.kind]+" · "+f.good+"/"+f.length+(grade==2?" · Идеал":grade==1?" · Хорошо":""),x,y+1,grade==2?0xffffca59:grade==1?0xff67e2c6:tint());
  int left=x-75,right=x+76,top=y+13,bottom=y+20;
  g.fill(left,top,right,bottom,f.inverted()?0xff4c335e:0xff375460);
  float alpha=f.age>=f.length?1f:event.getPartialTick().getGameTimeDeltaPartialTick(false);
  float center=1.5f*(f.prevCenter+(f.center()-f.prevCenter)*alpha);
  float pos=1.5f*(f.prevPos+(f.pos-f.prevPos)*alpha);
  float time=f.age-1+alpha;
  float envelope=Math.clamp(Math.min(time-8,f.length-6-time)/5f,0f,1f);
  int pattern=f.visualPattern(),half=Math.round(f.radius*f.squeeze()*1.5f);
  g.enableScissor(left,top,right,bottom);
  try{
   if(f.mirage()&&f.active()){
    float ghost=switch(pattern){
     case 0->150-center;
     case 1->75+56*(float)Math.sin(time*.12);
     case 2->75-42*(float)Math.sin(time*.19+.8);
     default->center+42*(float)Math.cos(time*.11);
    };
    int gx=left+Math.round(ghost);
    g.fill(gx-half,top,gx+half,bottom,0xff558b87);
    g.fill(gx-2,top+1,gx+2,bottom,0xff375460);
   }
   float fade=f.shimmer()&&f.active()?1-envelope*(1-Math.clamp(((float)Math.cos(time*(.31f+pattern*.04f)+pattern)-.08f)/.92f,0f,1f)):1;
   int opacity=Math.round(255*fade);
   int cx=left+Math.round(center);
   if(opacity>0)g.fill(cx-half,top,cx+half,bottom,(opacity<<24)|(f.inverted()?0xb97afa:0x39b694));
   if(f.mist()&&f.active()){
    float progress=Math.clamp((time-8)/(f.length-14f),0f,1f);
    float path=pattern<2?progress:(float)(.5-.5*Math.cos(progress*2*Math.PI));
    float cloud=150*((pattern&1)==0?path:1-path);
    int width=62+pattern*5;
    for(int i=0;i<150;i++){
     float density=Math.clamp(1-Math.abs(i-cloud)/width,0f,1f)*envelope;
     if(density>0)g.fill(left+i,top,left+i+1,bottom,(Math.round(density*250)<<24)|0x9aafbe);
    }
   }
   if(f.fireflies()&&f.active()){
    for(int i=0;i<5;i++){
     double phase=i*2.4+Math.floorMod(f.seed,23)+time*(.05+pattern*.012+i*.016);
     int sx=x+(int)Math.round(67*Math.sin(phase));
     int sy=y+16+(int)Math.round(3*Math.sin(phase*(1.3+pattern*.3)+i));
     int glow=Math.round(envelope*(170+65*(float)Math.sin(time*.22+i)));
     g.fill(sx-3,sy-2,sx+3,sy+3,((glow/5)<<24)|0xe8ed73);
     g.fill(sx-1,sy-1,sx+1,sy+1,(glow<<24)|0xfffdae);
    }
   }
  }finally{g.disableScissor();}
  if(f.mirage())g.fill(left-2,y+10,left+2,y+12,0xffadffdf);
  if(f.reflection()&&f.active()){
   int echo=left+Math.round(switch(pattern){
    case 0->150-pos;
    case 1->(pos+58)%150;
    case 2->(pos+96)%150;
    default->75+62*(float)Math.sin(time*.15);
   });
   if(Math.abs(echo-left-pos)>4){
    g.fill(echo-1,y+12,echo+2,y+16,0xffc7b790);
    g.fill(echo-1,y+17,echo+2,y+21,0xffc7b790);
   }
  }
  int slider=left+Math.round(pos);
  g.fill(slider-1,y+11,slider+2,y+22,f.inverted()?0xfff4a7ff:0xfffff1bc);
  float age=Math.max(0,f.age-1+alpha);
  g.fill(left,y+24,left+Math.round(150*(f.length-age)/f.length),y+25,tint());
  String label=f.inverted()?"Инверсия · зажми ←   → отпусти":f.fireflies()?"Светлячки":
   f.reflection()?"Веди цельный ползунок":f.mist()?"Дымка":f.mirage()?"Цель с отметкой сверху":
   switch(f.variation()){
    case 1->"Сужение зоны";
    case 2->"Течение";
    case 3->"Затишье";
    default->"Зажми →   ·   ← Отпусти";
   };
  g.drawCenteredString(mc.font,label,x,y+28,0xffe6f4f4);
 }
}
