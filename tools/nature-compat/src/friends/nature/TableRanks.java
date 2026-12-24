package friends.nature;

import java.util.*;

/** Lifetime ranks and a bounded, chronological window of the last actual servings per player.
 * A change of name, model, component or stack size is not a new dish. */
public final class TableRanks {
    private TableRanks(){}
    public static final int PAGE=5;
    public static final int WINDOW=250;
    public record Favorite(String dish,int hits,int sample){
        public static final Favorite NONE=new Favorite("",0,0);
        public Favorite {
            if(sample<0||sample>WINDOW||hits<0||hits>sample||(sample==0)!=(hits==0)||(sample==0)!=dish.isEmpty())
                throw new IllegalArgumentException("Invalid favorite serving counts");
        }
        public boolean empty(){return sample==0;}
    }
    public record Row(String name,long servings,int dishes,int servingRank,int dishRank,boolean self,Favorite favorite){
        public int rank(boolean byKinds){return byKinds?dishRank:servingRank;}
    }
    public record Board(int page,int size,Row own,List<Row> servings,List<Row> dishes){
        public int pages(){return pageCount(size);}
        public List<Row> rows(boolean byKinds){return byKinds?dishes:servings;}
    }
    public static int pageCount(int players){return Math.max(1,1+(players-1)/PAGE);}
    static final class Diner {
        String name;
        long count;
        final SortedSet<String> dishes=new TreeSet<>();
        final Deque<String> recent=new ArrayDeque<>();
        private Favorite cached=Favorite.NONE;
        Diner(String name){this.name=clean(name);}
        void remember(String food){
            if(recent.size()==WINDOW)recent.removeFirst();
            recent.addLast(food);
            cached=null;
        }
        Favorite favorite(){
            if(cached!=null)return cached;
            var frequencies=new HashMap<String,Integer>();
            String winner="";
            int best=0;
            // Oldest first: the last dish to reach the winning count wins a tie.
            for(String food:recent){
                int n=frequencies.merge(food,1,Integer::sum);
                if(n>=best){winner=food;best=n;}
            }
            return cached=new Favorite(winner,best,recent.size());
        }
        private static String clean(String name){
            StringBuilder plain=new StringBuilder();
            name.codePoints().filter(c->!Character.isISOControl(c)&&c!=167&&Character.getType(c)!=Character.FORMAT)
                .limit(16).forEach(plain::appendCodePoint);
            return plain.isEmpty()?"?":plain.toString();
        }
    }
    private record Score(UUID id,String name,long value){}
    private record Order(List<Score> rows,Map<UUID,Integer> ranks){
        List<Row> slice(int page,UUID viewer,Book book){
            int start=page*PAGE;
            var shown=new ArrayList<Row>(PAGE);
            for(int i=start;i<rows.size()&&i-start<PAGE;i++)shown.add(book.row(rows.get(i).id,viewer));
            return List.copyOf(shown);
        }
    }
    public static final class Book {
        private final Map<UUID,Diner> diners=new HashMap<>();
        private Order total,kinds;
        private void invalidate(){total=null;kinds=null;}
        private Order order(boolean distinct){
            var scores=new ArrayList<Score>();
            diners.forEach((id,d)->scores.add(new Score(id,d.name,distinct?d.dishes.size():d.count)));
            scores.sort(Comparator.comparingLong(Score::value).reversed()
                .thenComparing(Score::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Score::id));
            var ranks=new HashMap<UUID,Integer>();
            int rank=0;
            for(int i=0;i<scores.size();i++){
                var s=scores.get(i);
                if(i==0||scores.get(i-1).value!=s.value)rank=i+1;
                ranks.put(s.id,rank);
            }
            return new Order(scores,ranks);
        }
        public void serve(UUID id,String name,String food){
            if(food.isBlank())return;
            Diner d=diners.computeIfAbsent(id,k->new Diner(name));
            d.name=Diner.clean(name);
            if(d.count<Long.MAX_VALUE)d.count++;
            d.dishes.add(food);
            d.remember(food);
            invalidate();
        }
        public Favorite favorite(UUID player){
            var diner=diners.get(player);
            return diner==null?Favorite.NONE:diner.favorite();
        }
        public boolean rename(UUID id,String name){
            var d=diners.get(id);
            if(d==null||d.name.equals(Diner.clean(name)))return false;
            d.name=Diner.clean(name);
            invalidate();
            return true;
        }
        // Join by player, never by position. The two leaders may be different people.
        private Row row(UUID id,UUID viewer){
            var d=diners.get(id);
            if(d==null)return new Row("",0,0,0,0,true,Favorite.NONE);
            return new Row(d.name,d.count,d.dishes.size(),total.ranks.get(id),kinds.ranks.get(id),id.equals(viewer),d.favorite());
        }
        public Board read(UUID viewer,int requested){
            if(total==null)total=order(false);
            if(kinds==null)kinds=order(true);
            int size=diners.size();
            int page=Math.clamp(requested,0,pageCount(size)-1);
            return new Board(page,size,row(viewer,viewer),total.slice(page,viewer,this),kinds.slice(page,viewer,this));
        }
        void each(java.util.function.BiConsumer<UUID,Diner> visitor){diners.forEach(visitor);}
        void restore(UUID id,String name,long count,Collection<String> dishes,List<String> recent){
            if(count<=0)return;
            var d=new Diner(name);
            for(String key:dishes)if(!key.isBlank())d.dishes.add(key);
            d.count=Math.max(count,d.dishes.size());
            // An old world has aggregate counts but no timeline. Never infer one from a sorted set.
            int keep=(int)Math.min(d.count,WINDOW);
            for(int i=Math.max(0,recent.size()-keep);i<recent.size();i++){
                String key=recent.get(i);
                if(d.dishes.contains(key))d.remember(key);
            }
            diners.put(id,d);
            invalidate();
        }
    }
}
