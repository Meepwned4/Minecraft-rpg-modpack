package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Stateless, deterministic order planning for human hints and NPC task queues. No inventory or XP mutation. */
public final class SmithingOrder {
    private SmithingOrder(){}
    public record Order(String metal,Smithing.Form product){
        public Order{
            if(Smithing.metal(metal).isEmpty()||recipe(product)==null)throw new IllegalArgumentException("Unsupported forging order");
        }
    }
    public enum Status { READY,COMPLETE,WAIT_FOR_RECOVERY,NEED_STOCK,NEED_FUEL,NEED_HAMMER,NEED_HAFT,INCOMPATIBLE_STOCK }
    public record Decision(Status status,Smithing.Station station,Smithing.Operation operation){
        public static Decision blocked(Status status){return new Decision(status,null,null);}
    }
    private static Smithing.Operation recipe(Smithing.Form product){
        if(product==null)return null;
        return SmithingWork.DEFAULT_TARGETS.keySet().stream().filter(op->op.form()==product||op.form().assembled()==product).findFirst().orElse(null);
    }
    private static Smithing.Operation heat(int mass){return switch(mass){case 1->Smithing.Operation.HEAT_ONE;case 2->Smithing.Operation.HEAT_TWO;case 3->Smithing.Operation.HEAT_THREE;default->throw new IllegalArgumentException();};}
    /**
     * Stock is the currently held ingot/billet/workpiece/finished head; fuel, hammer and haft reflect actual accessible supplies.
     * READY only means the operation can be prepared, not that a station has been reached or output has room.
     * A job must transport the exact inputs, then call the normal server station adapter.
     */
    public static Decision next(Smithing.Settings rules,Order order,Smithing.Input stock,Smithing.Input fuel,Smithing.Input hammer,
                                Smithing.Input haft,int level,long now){
        if(stock==null)return Decision.blocked(Status.NEED_STOCK);
        var metal=Smithing.metal(order.metal()).orElseThrow();var recipe=recipe(order.product());var f=Smithing.stock(stock.item()).orElse(null);
        Smithing.Operation op;
        if(stock.item().equals(metal.ingot())){
            if(stock.count()<recipe.input())return Decision.blocked(Status.NEED_STOCK);
            op=heat(recipe.input());
        }else{
            if(f==null||!f.metal().equals(metal))return Decision.blocked(Status.INCOMPATIBLE_STOCK);
            if(f.form()==order.product())return Decision.blocked(Status.COMPLETE);
            if(f.form()==Smithing.Form.HOT){
                if(stock.count()<recipe.input())return Decision.blocked(Status.NEED_STOCK);
                op=stock.heat()!=null&&stock.heat().current(now,rules)>=Smithing.workHeat(metal)?recipe:heat(recipe.input());
            }else if(f.form()==Smithing.Form.WORKPIECE){
                if(stock.workpiece()==null||stock.workpiece().recipe()!=recipe)return Decision.blocked(Status.INCOMPATIBLE_STOCK);
                if(now<stock.workpiece().readyAt())return Decision.blocked(Status.WAIT_FOR_RECOVERY);
                var choice=SmithingWork.recommend(rules,stock,hammer,level,now);
                if(choice.isEmpty())return Decision.blocked(Status.NEED_HAMMER);
                op=choice.get();
            }else if(f.form().assembled()==order.product()){
                if(haft==null||Woodworking.stock(haft.item()).filter(s->s.form()==Woodworking.Form.HAFT).isEmpty())
                    return Decision.blocked(Status.NEED_HAFT);
                op=Smithing.Operation.ASSEMBLE;
            }else return Decision.blocked(Status.INCOMPATIBLE_STOCK);
        }
        var slots=op.station()==Smithing.Station.FORGE?Arrays.asList(stock,null,null,fuel,null):
                Arrays.asList(stock,op==Smithing.Operation.ASSEMBLE?haft:null,null,null,hammer);
        if(Smithing.plan(rules,op,slots,level,now).isEmpty())return Decision.blocked(op.station()==Smithing.Station.FORGE?Status.NEED_FUEL:Status.NEED_HAMMER);
        return new Decision(Status.READY,op.station(),op);
    }
}
