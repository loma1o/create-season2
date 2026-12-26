package friends.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RodStand extends Block implements EntityBlock {
 static final String MOD="friends_nature_compat";
 static final String ID="rod_stand";
 static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(MOD);
 static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(MOD);
 // ReelRivals gives each species its own components. Keep the stack out of slime recipes.
 public static final java.util.function.Supplier<Item> LURE=ITEMS.registerSimpleItem("fishing_lure",new Item.Properties().stacksTo(16));
 static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MOD);
 static final java.util.function.Supplier<RodStand> STAND=BLOCKS.register(ID,()->new RodStand(
     Properties.of().strength(1.5f).sound(SoundType.WOOD).noOcclusion()));
 static final java.util.function.Supplier<BlockEntityType<StandData>> TYPE=TYPES.register(ID,
     ()->BlockEntityType.Builder.of(StandData::new,STAND.get()).build(null));
 static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,3,14),box(5,3,5,11,15,11));
 static void register(IEventBus bus){
  ITEMS.register(ID,()->new BlockItem(STAND.get(),new Item.Properties()));
  BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);
  bus.addListener(RodStand::tab);
 }
 static void tab(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e){
  if(e.getTabKey().location().toString().equals("minecraft:tools_and_utilities"))e.accept(STAND.get());
 }
 public RodStand(Properties properties){
  super(properties);
  registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
 }
 @Override protected MapCodec<? extends Block> codec(){return simpleCodec(RodStand::new);}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){
  return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection());
 }
 @Override protected BlockState rotate(BlockState s,Rotation r){
  return s.setValue(BlockStateProperties.HORIZONTAL_FACING,r.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));
 }
 @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
 @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){return SHAPE;}
 @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new StandData(pos,state);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
  if(level.isClientSide || type!=TYPE.get())return null;
  return (l,pos,s,be)->((StandData)be).tick((ServerLevel)l);
 }
 @Override protected ItemInteractionResult useItemOn(ItemStack item,BlockState s,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
  if(hand!=InteractionHand.MAIN_HAND)return ItemInteractionResult.FAIL;
  if(player instanceof ServerPlayer p && !(p instanceof net.neoforged.neoforge.common.util.FakePlayer)
       && p.mayBuild() && !p.isSpectator() && level.getBlockEntity(pos) instanceof StandData data)data.use(p);
  return ItemInteractionResult.sidedSuccess(level.isClientSide);
 }
 @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
  if(!state.is(next.getBlock()) && !moving && level instanceof ServerLevel server &&
       level.getBlockEntity(pos) instanceof StandData data)data.release(server);
  super.onRemove(state,level,pos,next,moving);
 }
}
