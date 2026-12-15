package friends.nature;

import friends.maritime.FishingLedger;
import friends.maritime.FishingSpecies;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomModelData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AtlasScreen extends Screen {
    @EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
    public static final class Entry {
        @SubscribeEvent public static void add(ScreenEvent.Init.Post event) {
            if(!(event.getScreen() instanceof InventoryScreen inv))return;
            var button=new Button(inv.getGuiLeft()+150,inv.getGuiTop()+61,18,18,Component.literal("Атлас рыбалки"),
                    b->Minecraft.getInstance().setScreen(new AtlasScreen(inv)),supplier->supplier.get()) {
                final ItemStack icon=new ItemStack(Items.TROPICAL_FISH);
                @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt) {
                    setPosition(inv.getGuiLeft()+150,inv.getGuiTop()+61);
                    g.fill(getX(),getY(),getX()+18,getY()+18,isHovered()?GOLD:SEA);
                    g.fill(getX()+1,getY()+1,getX()+17,getY()+17,INK);
                    g.renderItem(icon,getX()+1,getY()+1);
                }
            };
            button.setTooltip(Tooltip.create(Component.literal("Рыболовный атлас и рекорды")));
            event.addListener(button);
        }
    }
    private static final int INK=0xff0a1c28,PANEL=0xff112f3b,SEA=0xff297070,
        MINT=0xff85ead3,GOLD=0xffffcf76,WHITE=0xfff1f8ed,MUTED=0xffa4c4ca;
    private static final int PAGE=25;
    private final Screen parent;
    private record Row(String name,String weight){}
    private final Map<String,List<Row>> records=new HashMap<>();
    private final Map<String,ItemStack> icons=new HashMap<>();
    private List<Atlas.Fish> visible=Atlas.ALL;
    private int x,y,selected,age;
    private String season="",query="";
    private EditBox search;
    private boolean lifetime;
    private AtlasScreen(Screen parent) {
        super(Component.literal("Рыболовный атлас"));
        this.parent=parent;
        for(var f:Atlas.ALL) {
            var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(f.item())));
            if(f.model()>0)stack.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(f.model()));
            icons.put(f.id(),stack);
        }
    }
    static void receive(String data) {
        if(!(Minecraft.getInstance().screen instanceof AtlasScreen screen))return;
        String[] lines=data.split("\n");
        screen.season=lines[0];
        screen.records.clear();
        for(int i=1;i<lines.length;i++) {
            var t=lines[i].split("\t");
            screen.records.computeIfAbsent(t[0],k->new ArrayList<>()).add(new Row(t[1],FishingLedger.kg(Integer.parseInt(t[2]))));
        }
    }
    @Override protected void init() {
        x=(width-310)/2;y=(height-210)/2;
        search=new EditBox(font,x+10,y+30,114,14,Component.literal("Поиск рыбы"));
        search.setHint(Component.literal("Поиск рыбы…"));
        search.setValue(query);
        search.setResponder(q->{
            query=q;selected=0;
            var key=q.trim().toLowerCase(Locale.ROOT).replace('ё','е');
            visible=Atlas.ALL.stream().filter(f->(FishingSpecies.name(f.id())+" "+f.id()+" "+f.place())
                .toLowerCase(Locale.ROOT).replace('ё','е').contains(key)).toList();
        });
        addWidget(search);
        request();
    }
    private void request(){PacketDistributor.sendToServer(new NatureCompat.Request());}
    @Override public void tick(){if(++age==20&&season.isEmpty())request();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.setScreen(parent);}
    private boolean hit(double a,double b,int l,int t,int w,int h){return a>=x+l&&a<x+l+w&&b>=y+t&&b<y+t+h;}
    private void page(int step){
        if(!visible.isEmpty())selected=Math.floorMod(selected/PAGE+step,(visible.size()+PAGE-1)/PAGE)*PAGE;
    }
    @Override public boolean mouseScrolled(double a,double b,double dx,double dy){
        if(dy!=0)page(dy>0?-1:1);
        return true;
    }
    @Override public boolean mouseClicked(double a,double b,int btn) {
        if(btn==0){
            if(hit(a,b,287,4,19,17)){onClose();return true;}
            if(hit(a,b,8,178,24,21)){page(-1);return true;}
            if(hit(a,b,102,178,24,21)){page(1);return true;}
            if(hit(a,b,138,130,164,18)){lifetime=a>=x+220;return true;}
            if(hit(a,b,9,49,115,115)){
                int i=selected/PAGE*PAGE+(int)(a-x-9)/23+5*((int)(b-y-49)/23);
                if(i<visible.size())selected=i;
                return true;
            }
        }
        return super.mouseClicked(a,b,btn);
    }
    private void box(GuiGraphics g,int l,int t,int w,int h,int c){g.fill(x+l,y+t,x+l+w,y+t+h,c);}
    private void label(GuiGraphics g,String text,int l,int t,int c){g.drawString(font,text,x+l,y+t,c,false);}
    private void center(GuiGraphics g,String text,int l,int t,int c){label(g,text,l-font.width(text)/2,t,c);}
    private void fit(GuiGraphics g,String text,int l,int t,int max,int c){
        float scale=Math.min(1f,(float)max/Math.max(1,font.width(text)));
        g.pose().pushPose();g.pose().translate(x+l,y+t,0);g.pose().scale(scale,scale,1);
        g.drawString(font,text,0,0,c,false);g.pose().popPose();
    }
    private static String bonus(Atlas.Fish f){
        String when=switch(f.season()){case "SPRING"->"весна";case "WINTER"->"зима";case "AUTUMN"->"осень";default->"лето";};
        String event=switch(f.bonus()){case "N"->"ночь";case "R"->"дождь";case "S"->"гроза";default->"день";};
        return "Чаще: "+when+" / "+event;
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        super.render(g,mx,my,dt);
        box(g,2,3,310,210,0x66000000);box(g,0,0,310,210,SEA);box(g,1,1,308,208,INK);
        g.fillGradient(x+2,y+2,x+308,y+23,0xff215358,0xff153742);
        label(g,"РЫБОЛОВНЫЙ АТЛАС",10,8,MINT);
        label(g,Atlas.ALL.size()+" вида",225,8,WHITE);
        center(g,"×",296,8,hit(mx,my,287,4,19,17)?GOLD:WHITE);
        search.render(g,mx,my,dt);
        box(g,132,27,171,175,PANEL);
        String tip=null;
        int start=selected/PAGE*PAGE;
        for(int i=0;i<PAGE&&start+i<visible.size();i++) {
            int l=9+i%5*23,t=49+i/5*23;
            var f=visible.get(start+i);
            boolean hover=hit(mx,my,l,t,22,22);
            box(g,l,t,22,22,start+i==selected?GOLD:hover?MINT:PANEL);
            box(g,l+1,t+1,20,20,start+i==selected?SEA:INK);
            g.renderItem(icons.get(f.id()),x+l+3,y+t+3);
            if(hover)tip=FishingSpecies.name(f.id());
        }
        if(visible.isEmpty()){center(g,"Нет совпадений",67,99,MUTED);return;}
        center(g,"Найдено: "+visible.size(),67,166,MUTED);
        for(int l:new int[]{8,102}){
            box(g,l,178,24,21,hit(mx,my,l,178,24,21)?SEA:PANEL);
            center(g,l==8?"<":">",l+12,184,MINT);
        }
        center(g,(selected/PAGE+1)+" / "+((visible.size()+24)/25),67,184,WHITE);
        var f=visible.get(selected);
        g.fillGradient(x+138,y+32,x+178,y+72,0xff25616b,INK);
        g.pose().pushPose();g.pose().translate(x+142,y+36,0);g.pose().scale(2,2,1);
        g.renderItem(icons.get(f.id()),0,0);g.pose().popPose();
        fit(g,FishingSpecies.name(f.id()),183,35,115,WHITE);
        fit(g,FishingLedger.kg(f.min()*100)+" – "+FishingLedger.kg(f.max()*100)+" кг",183,49,115,GOLD);
        String rarity=f.weight()==0?"":f.weight()<=3?"Легендарная":f.weight()<=9?"Редкая":f.weight()<=19?"Необычная":"Обычная";
        label(g,rarity,183,62,f.weight()<=3?GOLD:MINT);
        label(g,"ГДЕ ЛОВИТЬ",139,79,MINT);
        fit(g,f.place(),139,91,157,WHITE);
        fit(g,f.weight()>0?bonus(f):f.place().contains("*")?"* Умеренный биом вне рек":"Без сезонного бонуса",139,103,157,MUTED);
        label(g,"ЛУЧШИЕ УЛОВЫ",139,118,GOLD);
        for(int i=0;i<2;i++){
            int l=138+i*82;
            boolean active=lifetime==(i==1);
            box(g,l,130,80,17,active?SEA:INK);
            center(g,i==0?"Сезон "+season:"За всё время",l+40,134,active?WHITE:MUTED);
        }
        var rows=records.getOrDefault((lifetime?"A":"S")+f.id(),List.of());
        for(int i=0;i<3;i++){
            int t=152+i*16;
            label(g,""+(i+1),140,t,i==0?GOLD:MUTED);
            if(i>=rows.size()){label(g,season.isEmpty()?"Загрузка…":"Свободно",154,t,MUTED);continue;}
            var row=rows.get(i);
            fit(g,row.name(),154,t,78,WHITE);
            String kg=row.weight()+" кг";
            label(g,kg,298-font.width(kg),t,MINT);
        }
        if(tip!=null)g.renderTooltip(font,Component.literal(tip),mx,my);
    }
}
