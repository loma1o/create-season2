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
            var button=new Button(inv.getGuiLeft()+149,inv.getGuiTop()+5,20,18,Component.empty(),
                    b->Minecraft.getInstance().setScreen(new AtlasScreen(inv)),supplier->Component.literal("Рыболовный атлас")) {
                final ItemStack icon=new ItemStack(Items.TROPICAL_FISH);
                @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt) {
                    setPosition(inv.getGuiLeft()+149,inv.getGuiTop()+5);
                    super.renderWidget(g,mx,my,dt);
                    g.renderItem(icon,getX()+2,getY()+1);
                }
            };
            button.setTooltip(Tooltip.create(Component.literal("Рыболовный атлас и рекорды")));
            event.addListener(button);
        }
    }
    private static final int INK=0xff0a1c28,PANEL=0xff112f3b,SEA=0xff297070,
        MINT=0xff85ead3,GOLD=0xffffcf76,WHITE=0xfff1f8ed,MUTED=0xffa4c4ca;
    private static final int PAGE=20;
    private final Screen parent;
    private record Row(String name,long value){}
    private final Map<String,List<Row>> records=new HashMap<>();
    private final Map<String,ItemStack> icons=new HashMap<>();
    private List<Atlas.Fish> visible=Atlas.ALL;
    private int x,y,selected,age,period,current,first,weather,zone,metric,delay,retry=30;
    private String query="";
    private EditBox search;
    private boolean reel,stats,waiting=true,missing;
    private long count,grams;
    private int anglers,species;
    private final Set<String> caught=new HashSet<>();
    private static final String[] METRICS={"Уловы","Масса","Виды","Рекорды","Трофей","Средний вес"};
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
        if(!(Minecraft.getInstance().screen instanceof AtlasScreen s))return;
        String[] lines=data.split("\n");
        var h=lines[0].split("\t",-1);
        int incoming=Integer.parseInt(h[0]),latest=Integer.parseInt(h[1]);
        if(s.period==0&&incoming!=latest)return;
        if(s.period!=0&&s.period!=incoming)return;
        s.current=latest;s.period=incoming;s.first=Integer.parseInt(h[2]);
        s.count=Long.parseLong(h[3]);s.grams=Long.parseLong(h[4]);
        s.anglers=Integer.parseInt(h[5]);s.species=Integer.parseInt(h[6]);
        s.caught.clear();
        if(!h[7].isEmpty())Collections.addAll(s.caught,h[7].split(","));
        s.records.clear();
        for(int i=1;i<lines.length;i++){
            var t=lines[i].split("\t");
            s.records.computeIfAbsent(t[0],k->new ArrayList<>()).add(new Row(t[1],Long.parseLong(t[2])));
        }
        s.waiting=false;s.delay=0;
        if(s.missing)s.filter();
    }
    private void filter(){
        var keep=visible.isEmpty()?null:visible.get(selected);
        visible=Atlas.ALL.stream().filter(f->Guide.matches(f,zone,weather,query)&&(!missing||!caught.contains(f.id()))).toList();
        selected=keep==null?0:Math.max(0,visible.indexOf(keep));
    }
    @Override protected void init(){
        x=(width-310)/2;y=(height-220)/2;
        search=new EditBox(font,x+10,y+29,114,14,Component.literal("Поиск рыбы"));
        search.setHint(Component.literal("Поиск рыбы…"));
        search.setValue(query);
        search.setResponder(q->{query=q;filter();});
        search.visible=!stats&&!reel;
        addWidget(search);
        request();
    }
    private void request(){age=0;waiting=true;PacketDistributor.sendToServer(new NatureCompat.Request(period));}
    @Override public void tick(){
        if(delay>0){if(--delay==0)request();}
        else if(waiting&&++age>=retry){retry=Math.min(240,retry*2);request();}
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.setScreen(parent);}
    private boolean hit(double a,double b,int l,int t,int w,int h){return a>=x+l&&a<x+l+w&&b>=y+t&&b<y+t+h;}
    private void page(int step){
        if(!visible.isEmpty())selected=Math.floorMod(selected/PAGE+step,(visible.size()+PAGE-1)/PAGE)*PAGE;
    }
    private void period(int value){
        if(current==0||value==period)return;
        period=value;waiting=true;delay=3;retry=30;
    }
    private void shift(int step){
        if(current==0)return;
        if(period==-1)period(current);
        else period(Math.clamp(period+step,first,current));
    }
    @Override public boolean mouseScrolled(double a,double b,double dx,double dy){
        if(dy==0)return false;
        int step=dy>0?-1:1;
        if(!stats&&hit(a,b,8,47,118,16)){zone=Math.floorMod(zone+step,Guide.HABITATS.length);filter();}
        else if(!stats&&hit(a,b,8,65,118,16)){weather=Math.floorMod(weather+step,Guide.WEATHER.length);filter();}
        else if(stats||a>=x+132)shift(-step);
        else page(step);
        return true;
    }
    @Override public boolean mouseClicked(double a,double b,int btn) {
        if(btn!=0&&btn!=1)return false;
        int step=btn==0?1:-1;
        if(hit(a,b,287,4,19,17)){onClose();return true;}
        if(hit(a,b,219,4,66,17)){reel=true;search.visible=false;setFocused(null);return true;}
        if(hit(a,b,5,4,212,17)){
            reel=false;
            stats=a>=x+110;search.visible=!stats&&!reel;setFocused(null);return true;
        }
        if(reel)return true;
        int sy=stats?29:134;
        if(hit(a,b,137,sy,19,17)){shift(-1);return true;}
        if(hit(a,b,215,sy,18,17)){shift(1);return true;}
        if(hit(a,b,156,sy,59,17)){period(current);return true;}
        if(hit(a,b,235,sy,64,17)){period(-1);return true;}
        if(stats){
            for(int i=0;i<6;i++)if(hit(a,b,9,83+i*20,94,18)){metric=i;return true;}
            return true;
        }
        if(hit(a,b,8,47,118,16)){zone=Math.floorMod(zone+step,Guide.HABITATS.length);filter();return true;}
        if(hit(a,b,8,65,118,16)){weather=Math.floorMod(weather+step,Guide.WEATHER.length);filter();return true;}
        if(hit(a,b,8,196,118,18)){missing=!missing;filter();return true;}
        if(hit(a,b,8,177,24,17)){page(-1);return true;}
        if(hit(a,b,102,177,24,17)){page(1);return true;}
        if(hit(a,b,9,84,115,92)){
            int i=selected/PAGE*PAGE+(int)(a-x-9)/23+5*((int)(b-y-84)/23);
            if(i<visible.size())selected=i;
            return true;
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
private static String kg(long g){return String.format(Locale.ROOT,"%d.%03d кг",g/1000,g%1000);}
    private void tab(GuiGraphics g,String name,int l,int t,int w,boolean active){
        box(g,l,t,w,17,active?SEA:0xff183c49);
        if(active)box(g,l,t+16,w,1,MINT);
        center(g,name,l+w/2,t+4,active?WHITE:MUTED);
    }
    private void seasons(GuiGraphics g,int t){
        tab(g,"<",137,t,18,period>first);
        tab(g,"Сезон "+(period<1?current:period),156,t,58,period>0);
        tab(g,">",215,t,18,period>0&&period<current);
        tab(g,"Всё время",235,t,64,period==-1);
    }
    private void ranking(GuiGraphics g,String id,int rows,int l,int t,int w,int gap){
        var top=records.getOrDefault(id,List.of());
        if(waiting||top.isEmpty()){
            center(g,waiting?"Загрузка…":"Уловов пока нет",l+w/2,t+gap,MUTED);return;
        }
        for(int i=0;i<rows;i++){
            int y0=t+gap*i;
            box(g,l,y0,w,gap-2,i==0?0xff27494b:INK);
            label(g,""+(i+1),l+4,y0+(gap-10)/2,i==0?GOLD:MUTED);
            if(i>=top.size()){label(g,"—",l+19,y0+(gap-10)/2,MUTED);continue;}
            var row=top.get(i);
            String value=stats&&(metric==0||metric==2||metric==3)?""+row.value():kg(row.value());
            int space=Math.min(w/2,font.width(value));
            fit(g,row.name(),l+17,y0+(gap-10)/2,w-26-space,row.name().equals(minecraft.player.getGameProfile().getName())&&Tension.skin(ReelHud.total)>0?ReelHud.tint():WHITE);
            fit(g,value,l+w-space-4,y0+(gap-10)/2,space,i==0?GOLD:MINT);
        }
    }
    private void statistics(GuiGraphics g){
        label(g,"РЫБАЛКА СЕРВЕРА",10,33,GOLD);
        seasons(g,29);
        String[] keys={"Уловов","Общая масса","Рыбаков","Видов"};
        String[] vals={""+count,kg(grams),""+anglers,species+"/"+Atlas.ALL.size()};
        int[] left={9,72,177,241,303};
        for(int i=0;i<4;i++){
            int l=left[i],w=left[i+1]-l-2;
            box(g,l,50,w,29,PANEL);
            label(g,keys[i],l+4,54,MUTED);
            fit(g,waiting?"…":vals[i],l+4,66,w-8,MINT);
        }
        for(int i=0;i<6;i++)tab(g,METRICS[i],9,83+i*20,94,metric==i);
        String caption=switch(metric){
            case 0->"Больше всего уловов";
            case 1->"Суммарный вес";
            case 2->"Разных видов поймано";
            case 3->"Первых мест по видам";
            case 4->"Самая тяжёлая рыба";
            default->"Средний вес одной рыбы";
        };
        label(g,caption,111,85,GOLD);
        ranking(g,"#"+metric,5,109,99,192,20);
    }
    private String progress(GuiGraphics g,int top,boolean series,int mx,int my){
        String hint=null;
        int value=series?ReelHud.record:ReelHud.total;
        int[] goals=series?new int[]{5,10,20,30,50,100}:new int[]{Tension.need(1),Tension.need(2),Tension.need(3)};
        String[] rewards=series?ReelHud.metals:new String[]{"","Нефрит","Янтарь","Аметист"};
        int[] colors=series?ReelHud.edges:ReelHud.colors;
        int cap=goals[goals.length-1],w=270,left=20,bar=top+22;
        box(g,9,top,292,series?84:66,0xff142e39);
        label(g,series?"Рамки  ·  лучшая серия":"Отделка  ·  идеальные уловы",17,top+7,WHITE);
        String score=value+" / "+cap;
        int accent=series?GOLD:MINT;
        fit(g,score,226,top+7,67,accent);
        box(g,left-2,bar-1,w+4,10,0xff080f18);
        box(g,left,bar,w,8,0xff425463);
        box(g,left,bar+1,w,5,0xff223443);
        int fill=Math.round(w*(Math.min(value,cap)/(float)cap));
        if(fill>0){
            box(g,left,bar,fill,8,series?0xffb67524:0xff338c82);
            box(g,left,bar+1,fill,5,accent);
            box(g,left,bar+1,fill,1,series?0xffffedaa:0xffc7fff2);
        }
        for(int i=1;i<18;i++)box(g,left+15*i,bar,1,8,series?0x9921150a:0x990c2830);
        for(int i=0;i<goals.length;i++){
            int goal=goals[i],mark=left+Math.round(w*goal/(float)cap);
            boolean unlocked=value>=goal;
            int color=colors[i+1];
            box(g,mark-1,bar-2,3,12,0xff08131b);
            box(g,mark,bar-2,1,12,color);
            box(g,mark-2,bar-3,5,2,color);
            int l=18+92*(i%3),t=top+39+13*(i/3);
            box(g,l,t+1,4,7,color);
            fit(g,goal+"  "+rewards[i+1],l+8,t,81,unlocked?color:MUTED);
            if(hit(mx,my,mark-5,bar-4,11,16)||hit(mx,my,l-1,t-1,91,11)){
                String reward=(series?"Рамка «":"Отделка «")+rewards[i+1]+"»";
                hint=reward+(unlocked?"  ·  Получено":"  ·  Осталось "+(goal-value));
            }
        }
        if(series)fit(g,"Сейчас "+ReelHud.run+"   ·   Рекорд сезона "+ReelHud.best,18,top+68,270,MINT);
        return hint;
    }
    private void check(GuiGraphics g,int l,int t){
        box(g,l,t,9,8,INK);
        for(int i=0;i<3;i++)box(g,l+1+i,t+3+i,2,2,MINT);
        for(int i=0;i<5;i++)box(g,l+3+i,t+5-i,1,2,MINT);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        super.render(g,mx,my,dt);
        box(g,2,3,310,220,0x66000000);box(g,0,0,310,220,SEA);box(g,1,1,308,218,INK);
        g.fillGradient(x+2,y+2,x+308,y+23,0xff215358,0xff153742);
        ReelHud.border(g,x,y,310,220);
        tab(g,"Атлас рыб",5,4,58,!stats&&!reel);
        tab(g,"Лига рыбаков",110,4,107,stats&&!reel);
        tab(g,"Серия",219,4,66,reel);
        if(!reel&&!stats)center(g,caught.size()+"/"+Atlas.ALL.size(),88,8,MINT);
        if(reel){
            center(g,"Вываживание  ·  Сезон "+ReelHud.season,155,32,MINT);
            center(g,"×",296,8,WHITE);
            String frames=progress(g,49,true,mx,my);
            String skins=progress(g,140,false,mx,my);
            if(frames!=null || skins!=null)g.renderTooltip(font,Component.literal(frames!=null?frames:skins),mx,my);
            return;
        }
        center(g,"×",296,8,hit(mx,my,287,4,19,17)?GOLD:WHITE);
        String tip=null;
        if(stats)statistics(g);
        else {
            search.render(g,mx,my,dt);
            for(int i=0;i<2;i++){
                int t=47+i*18;
                box(g,8,t,118,16,hit(mx,my,8,t,118,16)?SEA:PANEL);
                fit(g,i==0?Guide.HABITATS[zone]:Guide.WEATHER[weather],12,t+4,99,WHITE);
                label(g,">",115,t+4,MINT);
            }
            int start=selected/PAGE*PAGE;
            for(int i=0;i<PAGE&&start+i<visible.size();i++) {
                int l=9+i%5*23,t=84+i/5*23;
                var f=visible.get(start+i);
                boolean hover=hit(mx,my,l,t,22,22);
                int rarity=Guide.rarity(f),color=Guide.COLORS[rarity];
                box(g,l,t,22,22,start+i==selected?GOLD:hover?WHITE:PANEL);
                box(g,l+1,t+1,20,20,start+i==selected?SEA:INK);
                box(g,l+1,t+19,20,2,color);
                g.renderItem(icons.get(f.id()),x+l+3,y+t+2);
                if(caught.contains(f.id())){
                    g.pose().pushPose();g.pose().translate(0,0,220);check(g,l+13,t+12);g.pose().popPose();
                }
                if(hover)tip=FishingSpecies.name(f.id())+" · "+Guide.RARITY[rarity]+(caught.contains(f.id())?" · Есть":"");
            }
            tab(g,"<",8,177,24,false);tab(g,">",102,177,24,false);
            center(g,visible.isEmpty()?"0 / 0":(selected/PAGE+1)+" / "+((visible.size()+PAGE-1)/PAGE),67,181,WHITE);
            tab(g,missing?"Не пойманы":"Все · "+visible.size(),8,196,118,missing);
            box(g,132,27,171,186,PANEL);
            if(!visible.isEmpty()){
                var f=visible.get(selected);
                int rarity=Guide.rarity(f),color=Guide.COLORS[rarity];
                g.fillGradient(x+138,y+32,x+178,y+72,0xff25616b,INK);
                box(g,138,71,40,2,color);
                g.pose().pushPose();g.pose().translate(x+142,y+36,0);g.pose().scale(2,2,1);
                g.renderItem(icons.get(f.id()),0,0);g.pose().popPose();
                fit(g,FishingSpecies.name(f.id()),183,35,115,WHITE);
                fit(g,kg(f.min()*100).replace(" кг","")+" – "+kg(f.max()*100),183,49,115,GOLD);
                label(g,Guide.RARITY[rarity],183,62,color);
                label(g,"ГДЕ ЛОВИТЬ",139,79,MINT);
                fit(g,f.place(),139,91,157,WHITE);
                fit(g,f.id().equals("ha_oarfish")?"Только гроза · зимой чаще":
                    f.id().equals("ha_golden_dorado")?"Только дождь или гроза":
                    f.zone().equals("C")?"Каменный свод · без неба":f.zone().equals("L")?"Лавовая удочка":f.weight()>0?bonus(f):f.place().contains("*")?"* Умеренный биом вне рек":"Без сезонного бонуса",139,104,157,MUTED);
                label(g,"ЛУЧШИЕ УЛОВЫ",139,120,GOLD);
                seasons(g,134);
                ranking(g,f.id(),3,138,155,161,18);
            } else {
                center(g,"Нет совпадений",217,101,WHITE);
                center(g,"Измени фильтры",217,115,MUTED);
            }
            if(hit(mx,my,8,47,118,34))tip="ЛКМ / ПКМ или колесо";
            if(hit(mx,my,8,196,118,18))tip=missing?"Показать всех":"Только не пойманные";
        }
        if(!stats&&!reel&&!visible.isEmpty()&&hit(mx,my,137,90,160,29)){
            tip=switch(visible.get(selected).id()){
                case "nd_fortress_grouper" -> "Поплавок в лаве в границах адской крепости";
                case "nd_soulsucker" -> "Поплавок в лаве в биоме Долина песка душ";
                case "ha_oarfish" -> "Глубокий океан в грозу · любой сезон, зимой чаще";
                case "ha_golden_dorado" -> "Река осенью во время дождя или грозы";
                default -> tip;
            };
        }
        if(hit(mx,my,137,stats?29:134,97,17))tip="Колесо — сезон, номер — текущий";
        if(hit(mx,my,222,4,62,17))tip="Ваша коллекция за всё время";
        if(tip!=null)g.renderTooltip(font,Component.literal(tip),mx,my);
    }
}
