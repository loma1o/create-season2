package friends.nature;

/** 310 × 220 logical pixels. The same geometry drives rendering, hover and keyboard controls. */
public final class Cookbook {
    public static final int WIDTH=310,HEIGHT=220;
    static final int INK=0xff33271f,WOOD=0xff563827,EDGE=0xff926043,GOLD=0xffffc15b,
        CREAM=0xfffff1d0,PAPER=0xfff6e5bb,LINE=0xffd5bd8c,FADE=0xff745b45,
        GREEN=0xff244a3c,DARK=0xff17352f,SAGE=0xffb6dbac,RED=0xff8a402f;
    static final int[] COLOUR={0xffcc8925,0xffd25042,0xff608c41,0xffaa5433,0xff9371aa};
    static final int[] LIGHT={0xffffca59,0xffff8573,0xffabd26b,0xffef9766,0xffd8a8e7};
    static final String[] GROUP={"grains","fruits","vegetables","proteins","sugars"};
    static final String[] EFFECT={"health","strength","speed"};
    public interface Canvas {
        void rect(int x,int y,int width,int height,int colour);
        void text(String label,int x,int y,int width,int colour,boolean centered);
        void icon(int icon,int x,int y);
        void dish(String id,int x,int y);
        String dishName(String id);
        String tr(String key);
    }
    public record Summary(float[] groups,int tier,String[] bonuses){}
    public record Area(int x,int y,int w,int h){
        boolean has(int a,int b){return a>=x&&a<x+w&&b>=y&&b<y+h;}
    }
    public static final Area DIET=new Area(136,7,63,23), STATS=new Area(201,7,77,23),
        CLOSE=new Area(282,7,19,18), PREV=new Area(188,192,20,17), NEXT=new Area(278,192,20,17),
        PORTIONS=new Area(106,37,48,21), KINDS=new Area(155,37,31,21),
        PICKS=new Area(187,37,112,21), OWN=new Area(11,163,288,20),
        FOOTNOTE=new Area(11,190,174,19), PAGE_NUMBER=new Area(209,192,68,17),
        BENEFITS=new Area(200,158,91,16), FAVORITE=new Area(11,190,288,19);
    static final int FIRST_ROW=61, STEP=20;
    static int groupAt(int a,int b){
        return a>=12&&a<186&&b>=53&&b<183?(b-53)/26:-1;
    }
    static int recordAt(int a,int b){
        int dy=b-FIRST_ROW;
        return a>=11&&a<299&&dy>=0&&dy<STEP*TableRanks.PAGE&&dy%STEP<STEP-1?dy/STEP:-1;
    }
    static TableRanks.Row hovered(TableRanks.Board board,boolean byKinds,int x,int y){
        if(board==null)return null;
        if(OWN.has(x,y))return board.own();
        int pos=recordAt(x,y);
        var rows=board.rows(byKinds);
        return pos>=0&&pos<rows.size()?rows.get(pos):null;
    }
    static boolean paged(TableRanks.Board board){return board!=null&&board.pages()>1;}
    static int fillWidth(TableRanks.Favorite f,int width){
        if(f.empty()||width<=0)return 0;
        int n=Math.round((float)f.hits()/f.sample()*width);
        return f.hits()==f.sample()?width:Math.clamp(n,1,Math.max(1,width-1));
    }
    private final Canvas g;
    private int mx,my;
    public Cookbook(Canvas g){this.g=g;}
    private String tr(String key){return g.tr(key);}
    private void box(int x,int y,int w,int h,int c){if(w>0&&h>0)g.rect(x,y,w,h,c);}
    private void line(String s,int x,int y,int width,int c){g.text(s,x,y,width,c,false);}
    private void center(String s,int x,int y,int width,int c){g.text(s,x,y,width,c,true);}
    private void panel(int x,int y,int w,int h,int c){
        box(x+2,y,w-4,h,c);box(x,y+2,w, h-4,c);
        box(x+1,y+1,w-2,1,c);box(x+1,y+h-2,w-2,1,c);
    }
    private void gem(int x,int y,int c){
        box(x+2,y,1,5,c);box(x+1,y+1,3,3,c);box(x,y+2,5,1,c);
    }
    private void tab(Area r,String label,boolean on){
        panel(r.x,r.y,r.w,r.h,on?CREAM:r.has(mx,my)?0xff426751:GREEN);
        if(on){box(r.x,r.y+4,r.w,r.h-4,CREAM);box(r.x+5,r.y,r.w-10,2,GOLD);}
        center(label,r.x+3,r.y+8,r.w-6,on?GREEN:CREAM);
    }
    private void control(Area a,String glyph,boolean active){
        boolean hover=active&&a.has(mx,my);
        panel(a.x,a.y,a.w,a.h,hover?EDGE:active?GREEN:LINE);
        center(glyph,a.x,a.y+5,a.w,hover?GOLD:active?CREAM:FADE);
    }
    private void binding(boolean stats) {
        panel(1,3,309,217,0x640d0c0a);
        panel(0,0,WIDTH,217,INK);
        panel(1,1,308,214,EDGE);
        panel(2,2,306,212,WOOD);
        panel(4,4,302,26,DARK);
        for(int i=9;i<303;i+=6)box(i,4,3,1,0xff6a7350);
        panel(4,29,302,183,LINE);
        panel(4,29,302,181,CREAM);
        box(6,30,298,1,0xfffff8e6);
        box(6,210,298,1,EDGE);
        g.icon(5,11,8);
        line(tr("book"),32,13,99,CREAM);
        tab(DIET,tr("diet"),!stats);tab(STATS,tr("stats"),stats);
        panel(CLOSE.x,CLOSE.y,CLOSE.w,CLOSE.h,CLOSE.has(mx,my)?0xffbc5437:RED);
        for(int i=0;i<7;i++){
            box(CLOSE.x+6+i,CLOSE.y+5+i,2,2,CREAM);
            box(CLOSE.x+12-i,CLOSE.y+5+i,2,2,CREAM);
        }
        box(11,187,288,1,LINE);
    }
    private void meter(int i,float v,boolean over){
        int y=53+i*26;
        if(over)panel(11,y,175,25,0xffebd5a4);
        panel(14,y+2,21,21,over?CREAM:PAPER);
        g.icon(i,16,y+4);
        line(tr(GROUP[i]),40,y+3,101,INK);
        int percent=v>=1?100:Math.min(99,Math.round(v*100));
        center(percent+"%",147,y+3,36,FADE);
        int start=40,w=140,t=y+15;
        box(start,t,w,7,0xffa4885d);
        box(start+1,t+1,w-2,5,0xffdfc99a);
        int fill=Math.round(Math.clamp(v,0f,1f)*(w-2));
        box(start+1,t+1,fill,5,COLOUR[i]);box(start+1,t+1,fill,2,LIGHT[i]);
        for(int k=3;k<=9;k+=3){
            int at=start+1+Math.round((w-2)*k/10f);
            box(at,t-1,1,9,over?INK:0xff795c36);box(at-1,t-1,3,1,WOOD);
        }
    }
    private void heart(int x,int y,int c){
        box(x+1,y,3,1,c);box(x+6,y,3,1,c);
        box(x,y+1,10,3,c);box(x+1,y+1,2,1,0xffffac81);
        for(int i=0;i<4;i++)box(x+1+i,y+4+i,8-2*i,1,c);
    }
    private void favoriteStrip(TableRanks.Favorite f){
        boolean hover=FAVORITE.has(mx,my);
        if(hover)panel(11,190,288,19,PAPER);
        heart(15,196,RED);
        line(tr("favorite"),29,196,85,RED);
        if(f==null||f.empty()){
            line(tr(f==null?"loading":"firstBite"),118,196,177,FADE);
            return;
        }
        g.dish(f.dish(),116,191);
        line(g.dishName(f.dish()),136,196,110,INK);
        panel(249,192,48,15,hover?DARK:GREEN);
        center(f.hits()+"/"+f.sample(),250,196,46,hover?GOLD:CREAM);
    }
    private void diet(Summary summary,TableRanks.Favorite favorite){
        line(tr("levels"),14,39,147,GREEN);
        gem(173,41,0xffb27a2d);
        box(189,40,1,142,LINE);box(190,40,1,142,0xfffffbdf);
        int hover=groupAt(mx,my);
        for(int i=0;i<5;i++)meter(i,summary.groups[i],hover==i);
        panel(194,40,103,143,0xffbfa578);
        panel(194,39,103,142,DARK);
        panel(196,41,99,138,GREEN);
        line(tr("balance"),202,49,61,CREAM);
        for(int j=0;j<3;j++)gem(267+8*j,51,j<summary.tier?GOLD:0xff698971);
        box(201,62,89,1,0xff52715a);
        for(int j=0;j<3;j++){
            int y=69+j*30;
            g.icon(6+j,201,y+2);
            line(tr(EFFECT[j]),221,y,69,SAGE);
            line(summary.bonuses[j],221,y+11,69,CREAM);
        }
        boolean over=BENEFITS.has(mx,my);
        panel(200,158,91,16,over?0xff416450:DARK);
        center(tr("all"),203,162,85,over?CREAM:GOLD);
        favoriteStrip(favorite);
    }
    private void sortLabel(Area area,String key,boolean active){
        boolean over=area.has(mx,my);
        panel(area.x,area.y,area.w,area.h,active?RED:over?0xff416450:GREEN);
        center(tr(key),area.x+1,area.y+6,area.w-2,active||over?GOLD:CREAM);
        int mid=area.x+area.w/2;
        if(active){
            for(int i=0;i<3;i++)box(mid-2+i,area.y+16+i,5-2*i,1,GOLD);
        }else box(mid-5,area.y+17,10,1,over?GOLD:0xff669579);
    }
    private void pick(int y,TableRanks.Favorite f,boolean pinned){
        if(f.empty()){
            center("—",PICKS.x,y+6,PICKS.w,FADE);
            return;
        }
        g.dish(f.dish(),PICKS.x+3,y+1);
        int x=PICKS.x+22,width=PICKS.w-26;
        if(pinned){
            line(f.hits()+"/"+f.sample(),x,y+3,width-32,INK);
            int pct=Math.round(100f*f.hits()/f.sample());
            String percent=pct==0?"<1%":pct==100&&f.hits()!=f.sample()?">99%":pct+"%";
            center(percent,x+width-30,y+3,30,GREEN);
        }else line(g.dishName(f.dish()),x,y+3,width,INK);
        int w=fillWidth(f,width-2);
        box(x,y+13,width,4,0xffac9061);
        box(x+1,y+14,width-2,2,0xffe6ce9d);
        box(x+1,y+14,w,2,0xffcb7423);
        box(x+1,y+14,w,1,GOLD);
    }
    private void diner(int y,TableRanks.Row row,boolean byKinds,boolean pinned,boolean hover){
        int h=pinned?OWN.h:STEP-1;
        if(hover||pinned||row.self()||((y-FIRST_ROW)/STEP)%2==0)
            panel(11,y,288,h,hover?0xffeed29a:pinned?0xffecd4a0:row.self()?0xffd9e3b2:PAPER);
        if(row.self())box(11,y+2,2,h-4,GREEN);
        if(pinned){
            gem(20,y+7,RED);
            line(tr("yourRanks"),32,y+6,71,GREEN);
        }else{
            int rank=row.rank(byKinds);
            int medal=switch(rank){case 1->0xffffc250;case 2->0xffbcc9ce;case 3->0xffe49c61;default->0;};
            if(medal!=0)panel(14,y+3,16,13,medal);
            center(Integer.toString(rank),13,y+6,18,INK);
            line(row.name(),32,y+6,71,row.self()?GREEN:INK);
        }
        box(PORTIONS.x-1,y+3,1,h-6,LINE);box(KINDS.x-1,y+3,1,h-6,LINE);box(PICKS.x-1,y+3,1,h-6,LINE);
        center(pinned?place(row.servingRank()):Long.toString(row.servings()),PORTIONS.x+1,y+6,PORTIONS.w-2,byKinds?INK:RED);
        center(pinned?place(row.dishRank()):Integer.toString(row.dishes()),KINDS.x+1,y+6,KINDS.w-2,byKinds?RED:INK);
        pick(y,row.favorite(),pinned);
    }
    private String place(int rank){return rank==0?"—":"#"+rank;}
    private void stats(TableRanks.Board board,boolean byKinds){
        panel(11,37,94,21,DARK);
        g.icon(0,14,39);
        line(tr("diner"),32,44,71,CREAM);
        sortLabel(PORTIONS,"portions",!byKinds);
        sortLabel(KINDS,"variety",byKinds);
        panel(PICKS.x,PICKS.y,PICKS.w,PICKS.h,DARK);
        heart(PICKS.x+10,44,0xffe86e55);
        center(tr("favorite"),PICKS.x+22,44,PICKS.w-30,CREAM);
        if(board==null||board.size()==0){
            panel(141,84,28,28,PAPER);
            g.icon(1,147,90);
            center(tr(board==null?"loading":"empty"),12,120,286,FADE);
        }
        if(board!=null){
            var rows=board.rows(byKinds);
            int over=recordAt(mx,my);
            for(int i=0;i<rows.size();i++)diner(FIRST_ROW+i*STEP,rows.get(i),byKinds,false,i==over);
            diner(OWN.y,board.own(),byKinds,true,OWN.has(mx,my));
        }
        gem(15,197,EDGE);line(tr("allTime"),26,196,158,FADE);
        if(paged(board)){
            control(PREV,"<",board.page()>0);
            control(NEXT,">",board.page()+1<board.pages());
            String pages=(board.page()+1)+"/"+board.pages();
            center(pages.length()>6?pages:tr("page")+" "+pages,PAGE_NUMBER.x,197,PAGE_NUMBER.w,INK);
        }
    }
    public void draw(int a,int b,Summary summary,boolean records,boolean byKinds,TableRanks.Board board,TableRanks.Favorite favorite){
        mx=a;my=b;
        binding(records);
        if(records)stats(board,byKinds);else diet(summary,favorite);
    }
}
