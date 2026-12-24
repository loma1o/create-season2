package friends.nature;

import friends.relaxedaoc.NutritionRules;
import java.util.*;
import net.appleseed.appleseed.client.screen.DietMenu;
import net.appleseed.appleseed.common.capability.DietData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PantryScreen extends AbstractContainerScreen<DietMenu> implements Cookbook.Canvas {
    private static final String PREFIX="friends.diet.";
    private static final String[] ATTR={"max_health","attack_damage","movement_speed","attack_speed",
        "armor_toughness","knockback_resistance"};
    private final Cookbook book=new Cookbook(this);
    private final ItemStack[] icons=java.util.stream.Stream.of(Items.BREAD,Items.APPLE,Items.CARROT,Items.COOKED_BEEF,
        Items.HONEY_BOTTLE,Items.MUSHROOM_STEW,Items.GOLDEN_APPLE,Items.IRON_SWORD,Items.FEATHER,
        Items.COOKED_CHICKEN,Items.SWEET_BERRIES).map(ItemStack::new).toArray(ItemStack[]::new);
    private GuiGraphics g;
    private Button previous,next,portions,kinds;
    private boolean records,byKinds;
    private TableRanks.Board board;
    private TableRanks.Favorite favorite;
    private final Map<String,ItemStack> dishIcons=new HashMap<>();
    private int wanted,cooldown,refresh;
    private Cookbook.Summary summary;
    private NutritionRules.Benefits effects;

    public PantryScreen(DietMenu menu,Inventory inventory){
        super(menu,inventory,Component.translatable(PREFIX+"book"));
        imageWidth=Cookbook.WIDTH;imageHeight=Cookbook.HEIGHT;
    }
    private Button control(Cookbook.Area area,String label,Runnable action){
        return addRenderableWidget(new Button(leftPos+area.x(),topPos+area.y(),area.w(),area.h(),
            Component.translatable(PREFIX+label),b->action.run(),message->message.get()){
            @Override public void renderWidget(GuiGraphics gg,int mx,int my,float delta){
                if(isFocused()&&Minecraft.getInstance().getLastInputType().isKeyboard())
                    gg.renderOutline(getX(),getY(),getWidth(),getHeight(),Cookbook.GOLD);
            }
        });
    }
    @Override protected void init(){
        super.init();
        control(Cookbook.DIET,"diet",()->show(false));
        control(Cookbook.STATS,"stats",()->show(true));
        control(Cookbook.CLOSE,"close",this::onClose);
        portions=control(Cookbook.PORTIONS,"sortServings",()->sort(false));
        kinds=control(Cookbook.KINDS,"sortKinds",()->sort(true));
        previous=control(Cookbook.PREV,"back",()->turn(-1));
        next=control(Cookbook.NEXT,"next",()->turn(1));
        controls();
        updateDiet();
        if(!records&&favorite==null)request();
    }
    private void controls(){
        portions.visible=kinds.visible=records;
        previous.visible=next.visible=records&&Cookbook.paged(board);
        previous.active=records&&board!=null&&wanted>0;
        next.active=records&&board!=null&&wanted+1<board.pages();
    }
    private void show(boolean page){
        if(page==records)return;
        records=page;controls();
        if(records){refresh=0;request();}
    }
    private void sort(boolean distinct){
        if(!records||byKinds==distinct)return;
        byKinds=distinct;
        if(wanted!=0)turn(-wanted);
    }
    private void turn(int direction){
        if(!records||board==null)return;
        int target=Math.clamp(wanted+direction,0,board.pages()-1);
        if(wanted==target)return;
        wanted=target;refresh=0;controls();request();
    }
    private void request(){
        if(cooldown>0)return;
        PacketDistributor.sendToServer(new MealLedger.Request(records?wanted:MealLedger.Request.PERSONAL));
        cooldown=5;refresh=!records||board==null||board.page()!=wanted?25:100;
    }
    static void receiveFavorite(TableRanks.Favorite data){
        if(Minecraft.getInstance().screen instanceof PantryScreen s&&s.board==null)s.favorite=data;
    }
    static void receive(TableRanks.Board data){
        if(!(Minecraft.getInstance().screen instanceof PantryScreen s))return;
        s.favorite=data.own().favorite();
        if(!s.records)return;
        if(data.page()!=s.wanted&&s.wanted<data.pages())return;
        s.wanted=data.page();s.board=data;s.refresh=100;s.controls();
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(records&&dy!=0){turn(dy>0?-1:1);return true;}
        return super.mouseScrolled(x,y,dx,dy);
    }
    @Override protected void containerTick(){
        super.containerTick();
        if(cooldown>0)cooldown--;
        if(records){if(--refresh<=0)request();}
        else{
            updateDiet();
            if(favorite==null&&--refresh<=0)request();
        }
    }
    private static String num(double value){
        double v=Math.round(value*100.0)/100.0;
        if(value>0&&v==0)return "<0.01";
        return v==(long)v?Long.toString((long)v):Double.toString(v);
    }
    private static String plus(double value,boolean percent){
        return "+"+num(value*(percent?100:1))+(percent?"%":"");
    }
    private void updateDiet(){
        var values=DietData.getAllValues(menu.getPlayer());
        float[] amounts=new float[5];
        for(int i=0;i<5;i++)amounts[i]=MealPlan.unit(values.getOrDefault(Cookbook.GROUP[i],0f));
        if(summary!=null&&Arrays.equals(summary.groups(),amounts))return;
        effects=NutritionRules.benefits(values);
        summary=new Cookbook.Summary(amounts,effects.balancedTier(),new String[]{
            plus(effects.health(),false)+" HP",plus(effects.attackDamage(),false),plus(effects.movementSpeed(),true)});
    }
    @Override protected void renderBg(GuiGraphics gg,float dt,int mx,int my){
        g=gg;
        try{book.draw(mx-leftPos,my-topPos,summary,records,byKinds,board,favorite);}
        finally{g=null;}
    }
    @Override protected void renderLabels(GuiGraphics gg,int mx,int my){}
    @Override public String tr(String key){return I18n.get(PREFIX+key);}
    @Override public void rect(int x,int y,int w,int h,int c){
        g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);
    }
    @Override public void text(String label,int x,int y,int width,int c,boolean align){
        String visible=font.width(label)<=width?label:font.plainSubstrByWidth(label,Math.max(0,width-font.width("…")))+"…";
        g.drawString(font,visible,leftPos+x+(align?(width-font.width(visible))/2:0),topPos+y,c,false);
    }
    @Override public void icon(int icon,int x,int y){g.renderFakeItem(icons[icon],leftPos+x,topPos+y);}
    private ItemStack stack(String id){
        return dishIcons.computeIfAbsent(id,key->{
            var location=ResourceLocation.tryParse(key);
            return location==null?ItemStack.EMPTY:
                BuiltInRegistries.ITEM.getOptional(location).map(ItemStack::new).orElse(ItemStack.EMPTY);
        });
    }
    @Override public void dish(String id,int x,int y){
        var item=stack(id);
        g.renderFakeItem(item.isEmpty()?icons[5]:item,leftPos+x,topPos+y);
    }
    @Override public String dishName(String id){
        var item=stack(id);
        return item.isEmpty()?id:item.getHoverName().getString();
    }
    private void favoriteTip(List<Component> tip,TableRanks.Favorite f){
        if(f==null)return;
        if(f.empty())tip.add(Component.translatable(PREFIX+"noFavorite").withStyle(ChatFormatting.GRAY));
        else{
            tip.add(Component.literal(tr("favorite")+" · "+dishName(f.dish())).withStyle(ChatFormatting.GOLD));
            tip.add(Component.translatable(PREFIX+"frequency",f.hits(),f.sample()));
        }
    }
    @Override public void render(GuiGraphics gg,int mx,int my,float dt){
        super.render(gg,mx,my,dt);
        int x=mx-leftPos,y=my-topPos;
        var tip=new ArrayList<Component>();
        if(records){
            var row=Cookbook.hovered(board,byKinds,x,y);
            if(row!=null){
                tip.add(Component.literal(row.name().isEmpty()?tr("you"):row.name()).withStyle(ChatFormatting.GOLD));
                tip.add(Component.literal(tr("servings")+"  "+row.servings()+(row.servingRank()>0?"  #"+row.servingRank():"")));
                tip.add(Component.literal(tr("kinds")+"  "+row.dishes()+(row.dishRank()>0?"  #"+row.dishRank():"")));
                favoriteTip(tip,row.favorite());
            }else if(Cookbook.PORTIONS.has(x,y)||Cookbook.KINDS.has(x,y)){
                boolean distinct=Cookbook.KINDS.has(x,y);
                tip.add(Component.translatable(PREFIX+(distinct?"sortKinds":"sortServings")).withStyle(ChatFormatting.GOLD));
                tip.add(Component.translatable(PREFIX+(distinct?"identity":"scope")));
            }else if(Cookbook.PICKS.has(x,y)){
                tip.add(Component.translatable(PREFIX+"share").withStyle(ChatFormatting.GOLD));
                tip.add(Component.translatable(PREFIX+"window",TableRanks.WINDOW));
                tip.add(Component.translatable(PREFIX+"recentTie").withStyle(ChatFormatting.GRAY));
            }else if(Cookbook.FOOTNOTE.has(x,y)){
                tip.add(Component.translatable(PREFIX+"scope"));
                tip.add(Component.translatable(PREFIX+"identity"));
            }else if(Cookbook.paged(board)&&Cookbook.PAGE_NUMBER.has(x,y)){
                tip.add(Component.translatable(PREFIX+"pagesTip",TableRanks.PAGE));
            }
        }else{
            int i=Cookbook.groupAt(x,y);
            if(i>=0){
                float v=summary.groups()[i];
                tip.add(Component.literal(tr(Cookbook.GROUP[i])+"  "+num(v*100.0)+"%").withStyle(ChatFormatting.GOLD));
                tip.add(Component.translatable(PREFIX+"tier",MealPlan.tier(v)));
                tip.add(Component.translatable(PREFIX+(i==4?"sugarHint":"groupHint")));
                tip.add(Component.translatable(PREFIX+"thresholds").withStyle(ChatFormatting.GRAY));
            }
            if(Cookbook.BENEFITS.has(x,y)){
                tip.add(Component.translatable(PREFIX+"all").withStyle(ChatFormatting.GOLD));
                double[] vals={effects.health(),effects.attackDamage(),effects.movementSpeed(),
                    effects.attackSpeed(),effects.armorToughness(),effects.knockbackResistance()};
                for(int n=0;n<vals.length;n++)
                    tip.add(Component.translatable("attribute.name.generic."+ATTR[n]).append("  "+plus(vals[n],n==2||n==3)));
                tip.add(Component.translatable(PREFIX+"groupHint").withStyle(ChatFormatting.GRAY));
                tip.add(Component.translatable(PREFIX+"retained").withStyle(ChatFormatting.GRAY));
            }
            if(Cookbook.FAVORITE.has(x,y)){
                favoriteTip(tip,favorite);
                tip.add(Component.translatable(PREFIX+"window",TableRanks.WINDOW).withStyle(ChatFormatting.GRAY));
                tip.add(Component.translatable(PREFIX+"recentTie").withStyle(ChatFormatting.GRAY));
            }
        }
        if(!tip.isEmpty())gg.renderComponentTooltip(font,tip,mx,my);
    }
}
