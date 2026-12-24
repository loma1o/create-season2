package friends.nature;

import java.util.List;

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
        CLOSE=new Area(282,7,19,18), PREV=new Area(220,192,20,17), NEXT=new Area(278,192,20,17),
        BENEFITS=new Area(200,158,91,16), FAVORITE=new Area(11,190,288,19);
    static int groupAt(int a,int b){
        return a>=12&&a<186&&b>=53&&b<183?(b-53)/26:-1;
    }
    static int recordAt(int a,int b){
        int n=(b-67)/18;
        return b>=67&&b<157&&n<TableRanks.PAGE&&((a>=12&&a<151)||(a>=159&&a<298))?n:-1;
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
    private void favoriteStrip(TableRanks.Favorite f){
        boolean hover=FAVORITE.has(mx,my);
        if(hover)panel(11,190,288,19,PAPER);
        box(16,196,3,1,RED);box(21,196,3,1,RED);
        box(15,197,10,3,RED);box(16,197,2,1,0xffffac81);
        for(int i=0;i<4;i++)box(16+i,200+i,8-2*i,1,RED);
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
    private void ranks(int x,boolean variety,TableRanks.Board board){
        int c=variety?GREEN:RED;
        panel(x,38,139,25,c);
        g.icon(variety?10:9,x+5,42);
        center(tr(variety?"kinds":"servings"),x+23,47,111,CREAM);
        var rows=board==null?List.<TableRanks.Row>of():variety?board.dishes():board.servings();
        if(rows.isEmpty()){
            if(board!=null){
                panel(x+55,80,29,29,PAPER);
                g.icon(variety?1:0,x+61,86);
                center(tr(variety?"emptyKinds":"empty"),x+3,117,133,FADE);
            }else center(tr("loading"),x+4,105,131,FADE);
        }
        for(int i=0;i<rows.size();i++){
            int y=67+18*i;
            var row=rows.get(i);
            boolean hover=recordAt(mx,my)==i&&mx>=x&&mx<x+139;
            if(hover||row.self()||i%2==0)panel(x,y,139,17,hover?0xffe6ce9d:row.self()?0xffd9e3b2:PAPER);
            if(row.self())box(x,y+2,2,13,GREEN);
            int medal=switch(row.rank()){case 1->0xffffc250;case 2->0xffbcc9ce;case 3->0xffe49c61;default->0;};
            if(medal!=0)panel(x+4,y+2,16,13,medal);
            center(Integer.toString(row.rank()),x+4,y+5,16,INK);
            String score=Long.toString(row.score());
            int space=Math.min(48,Math.max(14,score.length()*6));
            line(row.name(),x+23,y+5,110-space,row.self()?GREEN:INK);
            center(score,x+136-space,y+5,space,c);
        }
        panel(x,161,139,20,0xffecd4a0);
        long value=board==null?0:variety?board.ownDishes():board.ownServings();
        int place=board==null?0:variety?board.dishRank():board.servingRank();
        line(tr("you")+(place>0?"  #"+place:""),x+6,167,84,INK);
        center(board==null?"...":Long.toString(value),x+92,167,44,c);
    }
    private void stats(TableRanks.Board board){
        box(154,39,1,141,LINE);box(155,39,1,141,0xfffffbdf);
        ranks(12,false,board);ranks(159,true,board);
        int pages=board==null?1:board.pages(),page=board==null?0:board.page();
        gem(15,197,EDGE);line(tr("world"),26,196,186,FADE);
        control(PREV,"<",page>0);control(NEXT,">",page+1<pages);
        center((page+1)+"/"+pages,241,197,36,INK);
    }
    public void draw(int a,int b,Summary summary,boolean records,TableRanks.Board board,TableRanks.Favorite favorite){
        mx=a;my=b;
        binding(records);
        if(records)stats(board);else diet(summary,favorite);
    }
}
