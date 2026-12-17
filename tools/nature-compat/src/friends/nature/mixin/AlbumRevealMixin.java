package friends.nature.mixin;
import friends.nature.PackAlbum;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import team.tnt.collectorsalbum.common.Album;

@Mixin(targets="team.tnt.collectorsalbum.client.screen.CardPackOpeningScreen",remap=false)
abstract class AlbumRevealMixin {
 @Shadow @Final private List<ItemStack> drops;
 @Shadow @Final private List<AbstractWidget> cardWidgets;
 @Unique private final BitSet friends$seen=new BitSet();
 @Unique private final List<String> friends$labels=new ArrayList<>();
 @Unique private int friends$last=-1;
 @Inject(method="init",at=@At("TAIL"))
 private void friends$init(CallbackInfo ci){
  friends$seen.clear();
  friends$last=-1;
  friends$labels.clear();
  var player=Minecraft.getInstance().player;
  var book=player==null?ItemStack.EMPTY:PackAlbum.find(player);
  var album=Album.fromItem(book);
  var known=new HashSet<String>();
  for(var stack:drops){
   var card=PackAlbum.card(stack);
   int slot=PackAlbum.slot(card);
   String label="";
   if(slot>=0){
    var old=PackAlbum.existing(album,card,slot);
    String key=card.category()+"#"+slot;
    if(book.isEmpty())label="Без альбома";
    else if(!old.isEmpty())label=ItemStack.isSameItemSameComponents(old,stack)?(old.getCount()>=old.getMaxStackSize()?"Дубль · нет места":"Дубль · в альбоме "+old.getCount()):"Слот занят";
    else label=known.add(key)?"Новая":"Повтор";
   }
   friends$labels.add(label);
  }
 }
 @Inject(method="onCardFlipped",at=@At("HEAD"))
 private void friends$flip(@Coerce Object widget,CallbackInfo ci){
  int i=cardWidgets.indexOf(widget);
  if(i>=0){friends$last=i;friends$seen.set(i);}
 }
 @Inject(method="renderBackground",at=@At("TAIL"))
 private void friends$caption(GuiGraphics g,int mx,int my,float dt,CallbackInfo ci){
  if(friends$last<0)return;
  var mc=Minecraft.getInstance();
  var font=mc.font;
  int cx=g.guiWidth()/2,top=(g.guiHeight()-((drops.size()+5)/6*40-8))/2;
  int selected=friends$last;
  for(int i=friends$seen.nextSetBit(0);i>=0;i=friends$seen.nextSetBit(i+1)){
   var widget=cardWidgets.get(i);
   if(widget.isMouseOver(mx,my))selected=i;
   int x=widget.getX(), y=widget.getY();
   if("Новая".equals(friends$labels.get(i))){
    g.fill(x-1,y-2,x+33,y,0xffffce66);
   }
  }
  var stack=drops.get(selected);
  var card=PackAlbum.card(stack);
  if(card==null)return;
  var cat=card.getLinkedCategory();
  String category=cat==null?card.category().getPath():cat.getDisplayText().getString();
  String label=friends$labels.get(selected);
  int pos=Math.max(3,top-46), half=Math.min(cx-4,148);
  g.fill(cx-half,pos,cx+half,pos+38,0xe2131926);
  g.fill(cx-half,pos,cx+half,pos+1,0xffffce66);
  g.drawCenteredString(font,font.plainSubstrByWidth(stack.getHoverName().getString(),2*half-6),cx,pos+4,0xffffffff);
  g.drawCenteredString(font,font.plainSubstrByWidth(category,2*half-6),cx,pos+15,0xffa8e8d6);
  g.drawCenteredString(font,label,cx,pos+26,0xffffce66);
  var current=cardWidgets.get(selected);
  g.fill(current.getX(),current.getY()+32,current.getX()+32,current.getY()+34,0xffa8e8d6);
 }
}