package friends.nature;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import team.tnt.collectorsalbum.common.Album;
import team.tnt.collectorsalbum.common.card.AlbumCard;
import team.tnt.collectorsalbum.common.item.AlbumItem;
import team.tnt.collectorsalbum.common.resource.AlbumCardManager;
import team.tnt.collectorsalbum.common.tracking.PlayerAlbumTracker;

public final class PackAlbum {
 public static final int LIMIT=64;
 private PackAlbum(){}
 public static ItemStack find(Player player){
  var found=PlayerAlbumTracker.get().findAlbumInInventory(player);
  if(found!=null)return found.key().getItem(player);
  var inventory=player.getInventory();
  for(int i=0;i<inventory.getContainerSize();i++){
   var stack=inventory.getItem(i);
   if(stack.getItem() instanceof AlbumItem)return stack;
  }
  return ItemStack.EMPTY;
 }
 public static AlbumCard card(ItemStack stack){
  return AlbumCardManager.getInstance().getCardInfo(stack.getItem()).orElse(null);
 }
 public static int slot(AlbumCard card){
  if(card==null||!card.enabled()||card.getLinkedCategory()==null)return -1;
  int[] ids=card.getLinkedCategory().getCardNumbers();
  for(int i=0;i<ids.length;i++)if(ids[i]==card.cardNumber())return i;
  return -1;
 }
 public static ItemStack existing(Album album,AlbumCard card,int index){
  if(album==null||index<0)return ItemStack.EMPTY;
  var list=album.getInventory(card.category());
  return index<list.size()?list.get(index):ItemStack.EMPTY;
 }
 public static void store(Player player,ItemStack drop){
  var card=card(drop);
  int index=slot(card);
  if(index<0||drop.isEmpty())return;
  var book=find(player);
  if(!(book.getItem() instanceof AlbumItem)||book.getCount()!=1)return;
  var album=Album.fromItem(book);
  if(album==null)album=Album.emptyAlbum();
  var old=existing(album,card,index);
  boolean fresh=old.isEmpty();
  if(!fresh&&!ItemStack.isSameItemSameComponents(old,drop))return;
  int take=Math.min(drop.getCount(),Math.min(LIMIT,drop.getMaxStackSize())-old.getCount());
  if(take<=0)return;
  var next=new Album.Mutable(album);
  next.set(card.category(),index,drop.copyWithCount(old.getCount()+take));
  var result=next.toImmutable();
  if(result.countCards()!=album.countCards()+(fresh?1:0)||(!fresh&&result.getPoints()!=album.getPoints()))return;
  result.bind(book);
  player.getInventory().setChanged();
  drop.shrink(take);
 }
}