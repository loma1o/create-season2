package friends.nature;

import java.util.*;

/** World-wide totals. Only dish ids and player identity survive a restart.
 * A change of name, model, component or stack size is not a new dish. */
public final class TableRanks {
    private TableRanks(){}
    public static final int PAGE=5;
    public record Row(int rank,String name,long score,boolean self){}
    public record Board(int page,int size,long ownServings,int ownDishes,int servingRank,int dishRank,
                        List<Row> servings,List<Row> dishes){
        public int pages(){return pageCount(size);}
    }
    public static int pageCount(int players){return Math.max(1,1+(players-1)/PAGE);}
    static final class Diner {
        String name;
        long count;
        final SortedSet<String> dishes=new TreeSet<>();
        Diner(String name){this.name=clean(name);}
        private static String clean(String name){
            StringBuilder plain=new StringBuilder();
            name.codePoints().filter(c->!Character.isISOControl(c)&&c!=167&&Character.getType(c)!=Character.FORMAT)
                .limit(16).forEach(plain::appendCodePoint);
            return plain.isEmpty()?"?":plain.toString();
        }
    }
    private record Score(UUID id,String name,long value,int rank){}
    private record Order(List<Score> rows,Map<UUID,Integer> ranks){
        List<Row> slice(int page,UUID viewer){
            int start=page*PAGE;
            var shown=new ArrayList<Row>(PAGE);
            for(int i=start;i<rows.size()&&i-start<PAGE;i++){
                var row=rows.get(i);
                shown.add(new Row(row.rank,row.name,row.value,row.id.equals(viewer)));
            }
            return List.copyOf(shown);
        }
    }
    public static final class Book {
        private final Map<UUID,Diner> diners=new HashMap<>();
        private Order total,kinds;
        private void invalidate(){total=null;kinds=null;}
        private Order order(boolean distinct){
            var scores=new ArrayList<Score>();
            diners.forEach((id,d)->scores.add(new Score(id,d.name,distinct?d.dishes.size():d.count,0)));
            scores.sort(Comparator.comparingLong(Score::value).reversed()
                .thenComparing(Score::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Score::id));
            var ranks=new HashMap<UUID,Integer>();
            int rank=0;
            for(int i=0;i<scores.size();i++){
                var s=scores.get(i);
                if(i==0||scores.get(i-1).value!=s.value)rank=i+1;
                scores.set(i,new Score(s.id,s.name,s.value,rank));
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
            invalidate();
        }
        public boolean rename(UUID id,String name){
            var d=diners.get(id);
            if(d==null||d.name.equals(Diner.clean(name)))return false;
            d.name=Diner.clean(name);
            invalidate();
            return true;
        }
        public Board read(UUID viewer,int requested){
            if(total==null)total=order(false);
            if(kinds==null)kinds=order(true);
            int size=diners.size();
            int page=Math.clamp(requested,0,pageCount(size)-1);
            Diner d=diners.get(viewer);
            return new Board(page,size,d==null?0:d.count,d==null?0:d.dishes.size(),
                    total.ranks.getOrDefault(viewer,0),kinds.ranks.getOrDefault(viewer,0),
                    total.slice(page,viewer),kinds.slice(page,viewer));
        }
        void each(java.util.function.BiConsumer<UUID,Diner> visitor){diners.forEach(visitor);}
        void restore(UUID id,String name,long count,Collection<String> dishes){
            if(count<=0)return;
            var d=new Diner(name);
            for(String key:dishes)if(!key.isBlank())d.dishes.add(key);
            d.count=Math.max(count,d.dishes.size());
            diners.put(id,d);
            invalidate();
        }
    }
}
