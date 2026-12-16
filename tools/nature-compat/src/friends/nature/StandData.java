package friends.nature;

import com.teammetallurgy.aquaculture.api.AquacultureAPI;
import com.teammetallurgy.aquaculture.api.bait.IBaitItem;
import com.teammetallurgy.aquaculture.api.fishing.*;
import com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity;
import com.teammetallurgy.aquaculture.item.AquaFishingRodItem;
import dev.ryanhcode.sable.companion.SableCompanion;
import friends.nature.mixin.StandHookMixin;
import friends.nature.mixin.StandLavaMixin;
import com.scouter.netherdepthsupgrade.items.LavaFishingRodItem;
import com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import org.joml.Vector3d;

public final class StandData extends BlockEntity {
 ItemStack rod=ItemStack.EMPTY;
 UUID owner;
 Vec3 water;
 boolean bite;
 private int wait,window;
 private boolean busy;
 StandData(BlockPos p,BlockState s){super(RodStand.TYPE.get(),p,s);}
 @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider lookup){
  super.saveAdditional(t,lookup);
  if(!rod.isEmpty())t.put("Rod",rod.save(lookup));
  if(owner!=null)t.putUUID("Angler",owner);
 }
 @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider lookup){
  super.loadAdditional(t,lookup);
  rod=(!t.contains("HasRod")||t.getBoolean("HasRod"))&&t.contains("Rod")?ItemStack.parseOptional(lookup,t.getCompound("Rod")):ItemStack.EMPTY;
  owner=t.hasUUID("Angler")?t.getUUID("Angler"):null;
  // Only update packets carry a live float. Never resume a bite after unloading.
  water=!rod.isEmpty()&&t.contains("FloatX")?new Vec3(t.getDouble("FloatX"),t.getDouble("FloatY"),t.getDouble("FloatZ")):null;
  bite=water!=null && t.getBoolean("Bite");
  wait=window=0;
 }
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){
  var tag=saveWithoutMetadata(lookup);
  // NeoForge skips empty block entity packets, including the final removal.
  tag.putBoolean("HasRod",!rod.isEmpty());
  if(water!=null){
   tag.putDouble("FloatX",water.x);tag.putDouble("FloatY",water.y);tag.putDouble("FloatZ",water.z);
   tag.putBoolean("Bite",bite);
  }
  return tag;
 }
 @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
 private void sync(){
  setChanged();
  if(level!=null&&!isRemoved())level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
 }
 private void reset(){water=null;wait=window=0;bite=false;}
 private Hook hook(){return rod.getItem() instanceof AquaFishingRodItem?AquaFishingRodItem.getHookType(rod):Hooks.EMPTY;}
 private static void say(ServerPlayer player,String text){player.displayClientMessage(Component.literal(text),true);}
 private Vec3 world(double ahead,double y){
  Direction d=getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
  var v=new Vector3d(worldPosition.getX()+.5+ahead*d.getStepX(),worldPosition.getY()+y,worldPosition.getZ()+.5+ahead*d.getStepZ());
  var ship=SableCompanion.INSTANCE.getContaining(level,worldPosition);
  if(ship!=null)ship.logicalPose().transformPosition(v);
  return new Vec3(v.x,v.y,v.z);
 }
 private boolean nether(){return rod.getItem() instanceof LavaFishingRodItem;}
 private boolean wet(ServerLevel l,BlockPos pos){
  if(!l.hasChunkAt(pos))return false;
  var fluid=l.getFluidState(pos);
  if(!fluid.isSource())return false;
  var h=hook();
  boolean allowed=nether()?fluid.is(FluidTags.LAVA):
    h==Hooks.EMPTY?fluid.is(FluidTags.WATER):
    (fluid.is(FluidTags.WATER)&&h.getFluids().contains(FluidTags.WATER))||
    (fluid.is(FluidTags.LAVA)&&h.getFluids().contains(FluidTags.LAVA));
  return allowed
     &&l.getBlockState(pos).getCollisionShape(l,pos).isEmpty()&&l.isEmptyBlock(pos.above());
 }
 private Vec3 cast(ServerLevel l,ServerPlayer p){
  Vec3 tip=world(.85,1.45),to=world(4.5,1.45);
  var pos=BlockPos.containing(to);
  if(!l.hasChunksAt(pos.offset(-3,0,-3),pos.offset(3,0,3)) ||
     !l.hasChunksAt(BlockPos.containing(tip),pos))return null;
  if(l.clip(new ClipContext(tip,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()!=HitResult.Type.MISS)return null;
  for(int i=0;i<13;i++,pos=pos.below()){
   if(wet(l,pos))return new Vec3(to.x,pos.getY()+.89,to.z);
   if(!l.getFluidState(pos).isEmpty())break;
   if(!l.getBlockState(pos).getCollisionShape(l,pos).isEmpty())break;
  }
  return null;
 }
 private boolean valid(ServerLevel l){
  if(water==null)return false;
  BlockPos pos=BlockPos.containing(water);
  return world(4.5,1.45).subtract(water).horizontalDistanceSqr()<=6.25 &&
    world(0,1).distanceToSqr(water)<196 && wet(l,pos);
 }
 private void begin(ServerLevel l,ServerPlayer p){
  reset();
  water=cast(l,p);
  if(water==null){sync();return;}
  int speed=(int)(20*EnchantmentHelper.getFishingTimeReduction(l,rod,p));
  if(rod.getItem() instanceof AquaFishingRodItem aqua){
   if(aqua.getTier()==AquacultureAPI.MATS.NEPTUNIUM)speed+=100;
   if(AquaFishingRodItem.getBait(rod).getItem() instanceof IBaitItem bait)speed+=bait.getLureSpeedModifier();
  }
  wait=StandRules.delay(nether(),speed,l.random::nextInt);
  sync();
 }
 void tick(ServerLevel l){
  if(water==null||rod.isEmpty()||owner==null||busy||(l.getGameTime()+worldPosition.asLong())%5!=0)return;
  var p=l.getServer().getPlayerList().getPlayer(owner);
  if(p==null||p.level()!=l||!p.isAlive()||p.isSpectator()||p.distanceToSqr(world(0,1))>256){
   if(water!=null){reset();sync();}
   return;
  }
  // No float means parked. Only use() may cast from this state.
  if(!valid(l)){reset();sync();return;}
  if(bite){
   window-=5;
   if(window<=0)begin(l,p);
   return;
  }
  var above=BlockPos.containing(water).above();
  wait-=StandRules.elapsed(l.isRainingAt(above),!l.canSeeSky(above),l.random::nextInt);
  if(wait>0)return;
  var h=hook();
  bite=true;window=60+Math.max(0,h.getMaxCatchable()-40);
  sync();
  boolean lava=l.getFluidState(above.below()).is(FluidTags.LAVA);
  l.sendParticles(lava?ParticleTypes.LAVA:ParticleTypes.SPLASH,water.x,water.y,water.z,10,.16,.08,.16,.05);
  l.playSound(null,water.x,water.y,water.z,lava?SoundEvents.LAVA_POP:SoundEvents.FISHING_BOBBER_SPLASH,SoundSource.NEUTRAL,.65f,1);
  if(h.getCatchSound()!=null){
   var pos=world(0,1);
   l.playSound(null,pos.x,pos.y,pos.z,h.getCatchSound(),SoundSource.BLOCKS,.8f,1);
  }
 }
 private String missing(){
  if(nether())return "Впереди нужен открытый источник лавы";
  if(hook()!=Hooks.EMPTY&&hook().getFluids().contains(FluidTags.LAVA))
   return "Проверь жидкость перед стойкой и тип крючка";
  return "Впереди нужна открытая вода";
 }
 void use(ServerPlayer p){
  if(busy)return;
  var l=p.serverLevel();
  var hand=p.getMainHandItem();
  if(rod.isEmpty()){
   if(!hand.is(Items.FISHING_ROD)&&!(hand.getItem() instanceof LavaFishingRodItem)&&!(hand.getItem() instanceof AquaFishingRodItem)){
    say(p,"Нужна обычная, лавовая или аквакультурная удочка");return;
   }
   if(p.fishing!=null){say(p,"Сначала смотай леску");return;}
   rod=hand.split(1);owner=p.getUUID();begin(l,p);
   say(p,water==null?missing():"Заброшено · Shift + ПКМ пустой рукой, чтобы снять");
   return;
  }
  if(owner!=null&&!p.getUUID().equals(owner)){say(p,"Здесь рыбачит другой игрок");return;}
  if(!hand.isEmpty()){say(p,"Освободи основную руку");return;}
  if(p.isShiftKeyDown()){
   p.setItemInHand(InteractionHand.MAIN_HAND,rod);
   rod=ItemStack.EMPTY;owner=null;reset();sync();return;
  }
  if(p.fishing!=null||Reel.tracking(p)){say(p,"Сначала закончи предыдущую ловлю");return;}
  if(!valid(l)){begin(l,p);say(p,water==null?missing():"Заброшено");return;}
  if(!bite){say(p,"Ждём поклёвку…");return;}
  var pos=BlockPos.containing(water);
  if(!l.hasChunksAt(pos.offset(-3,0,-3),pos.offset(3,0,3))||p.distanceToSqr(water)>900)return;
  retrieve(l,p,pos);
 }
 // FishingHook owns a single Player.fishing slot. Only borrow it for the actual
 // synchronous retrieval. Idle stands never spawn hooks or simulate players.
 private void retrieve(ServerLevel l,ServerPlayer p,BlockPos pos){
  busy=true;
  var hand=InteractionHand.MAIN_HAND;
  var previous=p.getMainHandItem();
  p.setItemInHand(hand,rod);
  try{
   var h=hook();
   int luck=EnchantmentHelper.getFishingLuckBonus(l,rod,p)+Math.max(0,h.getLuckModifier());
   FishingHook bobber=nether()?new LavaFishingBobberEntity(p,l,luck,0):rod.getItem() instanceof AquaFishingRodItem?
    new AquaFishingBobberEntity(p,l,luck,0,h,AquaFishingRodItem.getFishingLine(rod),AquaFishingRodItem.getBobber(rod),rod):
    new FishingHook(p,l,luck,0);
   bobber.setPos(water.x,water.y,water.z);
   if(bobber instanceof LavaFishingBobberEntity){
    var access=(StandLavaMixin)bobber;
    access.friends$openLava(access.friends$checkLava(pos));
    access.friends$lavaBite(1);
   }else{
    var access=(StandHookMixin)bobber;
    access.friends$open(access.friends$check(pos));
    access.friends$bite(1);
   }
   p.fishing=bobber;
   rod.use(l,p,hand);
  }finally{
   var hook=p.fishing;
   if(hook!=null)hook.discard();
   p.fishing=null;
   p.setItemInHand(hand,previous);
   busy=false;
   reset();
   if(rod.isEmpty())owner=null;
   sync();
  }
 }
 void release(ServerLevel l){
  if(rod.isEmpty())return;
  var drop=rod;rod=ItemStack.EMPTY;owner=null;reset();setChanged();
  net.minecraft.world.level.block.Block.popResource(l,worldPosition,drop);
 }
}
