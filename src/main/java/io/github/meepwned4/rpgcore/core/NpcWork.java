package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Pure work policy. Real server adapters own all inventories, paths, blocks, and XP. */
public final class NpcWork {
    private NpcWork(){}
    public static final int SUPPLIES=18, PACK=27, RADIUS=6, HEIGHT=2, MAX_PATH_TRIES=4, MAX_ORDERS=8, WORK_QUOTA=4, STALLED_TICKS=200;
    public static final int MAX_CANDIDATES=(2*RADIUS+1)*(2*RADIUS+1)*(2*HEIGHT+1);
    public enum Job {
        IDLE, MINING, SALVAGING, PROSPECTING, WOODCUTTING, FARMING, HERBAL_GATHER,
        WOODWORKING, SMITHING, COOKING, HERBAL_PREP, ALCHEMY, GUARD;
        public boolean field(){return switch(this){
            case MINING,SALVAGING,PROSPECTING,WOODCUTTING,FARMING,HERBAL_GATHER->true;
            default->false;};}
        public boolean destructive(){return field()&&this!=PROSPECTING;}
    }
    public static int nextOrder(int current,int size,int completed,long idleTicks,boolean commission){
        if(size<1||size>MAX_ORDERS||current<0||current>=size||completed<0||idleTicks<0)throw new IllegalArgumentException("Invalid order cursor");
        return size>1&&(idleTicks>=STALLED_TICKS||completed>=(commission?1:WORK_QUOTA))?(current+1)%size:current;
    }
    public enum Task { PAUSED, DEFEND, RECOVER, DELIVER, COLLECT, WORK, REST }
    public static Task next(boolean paused,boolean danger,boolean needsRecovery,boolean hasRecovery,
                            boolean cargo,boolean depot,boolean loot,boolean assigned,boolean capacity){
        if(paused)return Task.PAUSED;
        if(danger)return Task.DEFEND;
        if(needsRecovery&&hasRecovery)return Task.RECOVER;
        if(cargo&&depot)return Task.DELIVER;
        if(loot&&capacity)return Task.COLLECT;
        if(assigned&&capacity)return Task.WORK;
        return Task.REST;
    }
    public record Point(int x,int y,int z){
        public long distance(Point other){long a=(long)x-other.x,b=(long)y-other.y,c=(long)z-other.z;return a*a+b*b+c*c;}
        public boolean inArea(Point center){return Math.abs((long)x-center.x)<=RADIUS&&Math.abs((long)y-center.y)<=HEIGHT&&Math.abs((long)z-center.z)<=RADIUS;}
    }
    public record Candidate(Point point,boolean eligible,boolean loaded,boolean excluded){}
    /** Stable tie order and a bounded number of path queries, never path through unknown chunks. */
    public static List<Point> rank(Point origin,Point center,Collection<Candidate> candidates){
        return candidates.stream().limit(MAX_CANDIDATES).filter(c->c.eligible&&c.loaded&&!c.excluded&&c.point.inArea(center))
                .map(Candidate::point).distinct().sorted(Comparator.comparingLong((Point p)->p.distance(origin))
                        .thenComparingInt(Point::x).thenComparingInt(Point::y).thenComparingInt(Point::z))
                .limit(MAX_PATH_TRIES).toList();
    }
    public record Stack(int slot,String item,int count){
        public Stack{if(slot<0||slot>=PACK||count<1||count>99)throw new IllegalArgumentException("Invalid inventory stack");Ids.require(item);}
    }
    public record Need(Set<String> ids,int count){
        public Need{ids=Set.copyOf(ids);if(ids.isEmpty()||count<1||count>99)throw new IllegalArgumentException("Invalid work need");ids.forEach(Ids::require);}
    }
    public record Move(int from,int to,int count){}
    /** Exact allocation over actual source stacks. Search is bounded by inventory size and recipe slots.
     * Max-flow handles split stacks and overlapping alternatives. Each distinct source gets a work slot;
     * no merging of differently graded items. Excess distinct stacks fail closed. */
    public static Optional<List<Move>> allocate(List<Stack> source,List<Need> needs,int slots){
        if(slots<1||slots>8||needs.isEmpty()||needs.size()>8||source.size()>PACK)return Optional.empty();
        if(source.stream().map(Stack::slot).distinct().count()!=source.size())return Optional.empty();
        source=source.stream().sorted(Comparator.comparingInt(Stack::count).reversed().thenComparingInt(Stack::slot)).toList();
        int n=source.size(),m=needs.size(),sink=1+n+m,vertices=sink+1;
        int[][] cap=new int[vertices][vertices],flow=new int[vertices][vertices];int total=0;
        for(int i=0;i<n;i++){cap[0][i+1]=source.get(i).count;for(int j=0;j<m;j++)if(needs.get(j).ids.contains(source.get(i).item))cap[i+1][1+n+j]=source.get(i).count;}
        for(int j=0;j<m;j++){cap[1+n+j][sink]=needs.get(j).count;total+=needs.get(j).count;}
        int value=0;
        while(value<total){
            int[] parent=new int[vertices];Arrays.fill(parent,-1);parent[0]=0;var queue=new ArrayDeque<Integer>();queue.add(0);
            while(!queue.isEmpty()&&parent[sink]<0){int u=queue.remove();for(int v=0;v<vertices;v++)if(parent[v]<0&&cap[u][v]-flow[u][v]>0){parent[v]=u;queue.add(v);}}
            if(parent[sink]<0)return Optional.empty();
            int delta=total-value;for(int v=sink;v!=0;v=parent[v])delta=Math.min(delta,cap[parent[v]][v]-flow[parent[v]][v]);
            for(int v=sink;v!=0;v=parent[v]){flow[parent[v]][v]+=delta;flow[v][parent[v]]-=delta;}value+=delta;
        }
        var moves=new ArrayList<Move>();for(int i=0;i<n;i++)if(flow[0][i+1]>0)moves.add(new Move(source.get(i).slot,moves.size(),flow[0][i+1]));
        return moves.size()>slots?Optional.empty():Optional.of(List.copyOf(moves));
    }
    /** Same break-speed proportion as a correct-tool survival harvest, no instant block removal. */
    public static double miningProgress(double hardness,double toolSpeed,int proficiency){
        if(!Double.isFinite(hardness)||!Double.isFinite(toolSpeed)||hardness<0||toolSpeed<=0||proficiency<=0)return 0;
        return hardness==0?1:Math.min(1,toolSpeed*proficiency/10000.0/hardness/30);
    }
    public static boolean validJob(Job job,String spec){
        if(job==null||spec==null||spec.length()>128)return false;
        try{return switch(job){
            case IDLE,GUARD,PROSPECTING,HERBAL_GATHER->spec.equals("-");
            case MINING,SALVAGING,WOODCUTTING->{Ids.require(spec);yield true;}
            case FARMING->FarmCatalog.seed(spec).isPresent();
            case COOKING->CookingCatalog.recipe(spec).isPresent();
            case HERBAL_PREP->HerbalCatalog.recipe(spec).isPresent();
            case ALCHEMY->AlchemyCatalog.recipe(spec).isPresent();
            case WOODWORKING->{Woodworking.Operation.valueOf(spec);yield true;}
            case SMITHING->{if(spec.startsWith("op:")){Smithing.Operation.valueOf(spec.substring(3));yield true;}
                String[] parts=spec.split(":",-1);if(parts.length!=2)yield false;new SmithingOrder.Order(parts[0],Smithing.Form.valueOf(parts[1]));yield true;}
        };}catch(IllegalArgumentException ex){return false;}
    }
}
