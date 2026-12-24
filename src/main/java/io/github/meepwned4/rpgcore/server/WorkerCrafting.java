package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.entity.RpgWorker;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.BooleanSupplier;

final class WorkerCrafting {
    private WorkerCrafting(){}
    record Batch(SimpleContainer work,List<NpcWork.Move> moves,int output,int returned){}
    static List<NpcWork.Need> needs(RpgWorker w){
        return switch(w.job()){
            case COOKING->CookingCatalog.recipe(w.spec()).orElseThrow().ingredients().stream().map(i->new NpcWork.Need(Set.copyOf(i.ids()),i.count())).toList();
            case HERBAL_PREP->HerbalCatalog.recipe(w.spec()).orElseThrow().ingredients().stream().map(i->new NpcWork.Need(Set.of(i.item()),i.count())).toList();
            case ALCHEMY->AlchemyCatalog.recipe(w.spec()).orElseThrow().ingredients().stream().map(i->new NpcWork.Need(Set.of(i.item()),i.count())).toList();
            default->List.of();
        };
    }
    static boolean fetch(RpgWorker w,Container depot){
        var list=needs(w);boolean moved=!list.isEmpty()&&WorkerInventory.fetchNeeds(w,depot,list);
        if(w.job()==NpcWork.Job.COOKING){
            var r=CookingCatalog.recipe(w.spec()).orElseThrow();if(r.heat()>0){
                boolean hasFuel=false;for(var stack:WorkerInventory.supplies(w))if(Cooking.fuelPower(stack.item())>0
                        &&stack.count()*Cooking.fuelPower(stack.item())>=r.heat())hasFuel=true;
                if(!hasFuel)for(int i=0;i<depot.getContainerSize();i++){
                    var s=depot.getItem(i);int power=Cooking.fuelPower(NpcHarvest.id(s));if(s.isEmpty()||power<=0)continue;
                    int count=(r.heat()+power-1)/power;
                    if(s.getCount()>=count){moved|=WorkerInventory.transfer(depot,i,w.pack(),0,NpcWork.SUPPLIES,count)>0;break;}
                }
            }
        }
        return moved;
    }
    static Optional<Batch> prepare(RpgWorker w){
        var source=WorkerInventory.supplies(w);int inputs=w.job()==NpcWork.Job.COOKING?Cooking.INPUTS:4;
        int size=w.job()==NpcWork.Job.COOKING?Cooking.SLOTS:6;
        var allocated=NpcWork.allocate(source,needs(w),inputs);if(allocated.isEmpty())return Optional.empty();
        var moves=new ArrayList<>(allocated.get());var work=new SimpleContainer(size);
        if(w.job()==NpcWork.Job.COOKING){
            var recipe=CookingCatalog.recipe(w.spec()).orElseThrow();
            if(recipe.heat()>0){
                boolean fuel=false;
                for(var s:source){
                    int power=Cooking.fuelPower(s.item());if(power<=0)continue;
                    int used=moves.stream().filter(m->m.from()==s.slot()).mapToInt(NpcWork.Move::count).sum();
                    int count=(recipe.heat()+power-1)/power;
                    if(s.count()-used>=count){moves.add(new NpcWork.Move(s.slot(),Cooking.FUEL,count));fuel=true;break;}
                }
                if(!fuel)return Optional.empty();
            }
        }
        for(var m:moves)work.setItem(m.to(),w.pack().getItem(m.from()).copyWithCount(m.count()));
        return Optional.of(new Batch(work,List.copyOf(moves),size-2,size-1));
    }
    /** Remove actual work inputs, call the normal authoritative adapter, return unconsumed items.
     * The work container never outlives this server tick and returned products cannot appear twice. */
    private static boolean transaction(RpgWorker w,Batch b,BooleanSupplier commit){
        if(WorkerInventory.cargoFree(w)<2)return false;
        for(var m:b.moves)w.pack().removeItem(m.from(),m.count());
        boolean completed;
        try{completed=commit.getAsBoolean();}
        finally{
            for(var m:b.moves){
                var remainder=b.work.getItem(m.to());if(remainder.isEmpty())continue;
                var old=w.pack().getItem(m.from());
                if(old.isEmpty())w.pack().setItem(m.from(),remainder);
                else if(ItemStack.isSameItemSameComponents(old,remainder)&&old.getCount()+remainder.getCount()<=old.getMaxStackSize())old.grow(remainder.getCount());
                else {
                    int accepted=WorkerInventory.insert(w.pack(),remainder,0,NpcWork.PACK);
                    if(accepted<remainder.getCount())w.spawnAtLocation(remainder.copyWithCount(remainder.getCount()-accepted));
                }
            }
            for(int slot:new int[]{b.output,b.returned})if(slot>=0){
                var item=b.work.getItem(slot);if(!item.isEmpty()){
                    int accepted=WorkerInventory.insert(w.pack(),item,NpcWork.SUPPLIES,NpcWork.PACK);
                    if(accepted<item.getCount())w.spawnAtLocation(item.copyWithCount(item.getCount()-accepted));
                }
            }
            w.pack().setChanged();
        }
        return completed;
    }
    static boolean craft(RpgWorker w,ServerLevel l,BlockPos pos){
        var prepared=prepare(w);if(prepared.isEmpty())return false;var b=prepared.get();String recipe=w.spec();
        return switch(w.job()){
            case COOKING->CookingStationActions.advise(w,l,pos,b.work,recipe).status()==Cooking.Status.READY
                    &&transaction(w,b,()->CookingStationActions.cookNpc(w,l,pos,b.work,recipe).isPresent());
            case HERBAL_PREP->HerbalStationActions.advise(w,l,pos,b.work,recipe).status()==Herbalism.Status.READY
                    &&transaction(w,b,()->HerbalStationActions.prepareNpc(w,l,pos,b.work,recipe).isPresent());
            case ALCHEMY->AlchemyStationActions.advise(w,l,pos,b.work,recipe).status()==Alchemy.Status.READY
                    &&transaction(w,b,()->AlchemyStationActions.brewNpc(w,l,pos,b.work,recipe).isPresent());
            default->false;
        };
    }
    static Optional<Batch> prepareWood(RpgWorker w){
        var op=Woodworking.Operation.valueOf(w.spec());var work=new SimpleContainer(4);var moves=new ArrayList<NpcWork.Move>();
        int stock=-1,kit=-1,binder=-1;
        for(var s:WorkerInventory.supplies(w)){
            if(stock<0&&Woodworking.stock(s.item()).filter(x->op.inputs().contains(x.form())).isPresent())stock=s.slot();
            if(kit<0&&WoodworkingContent.kit(s.item())&&w.pack().getItem(s.slot()).isDamageableItem())kit=s.slot();
            if(binder<0&&s.item().equals("minecraft:string")&&s.count()>=op.string())binder=s.slot();
        }
        if(stock<0||kit<0||op.string()>0&&binder<0)return Optional.empty();
        moves.add(new NpcWork.Move(stock,0,1));moves.add(new NpcWork.Move(kit,1,1));
        if(op.string()>0)moves.add(new NpcWork.Move(binder,2,op.string()));
        for(var m:moves)work.setItem(m.to(),w.pack().getItem(m.from()).copyWithCount(m.count()));
        return Optional.of(new Batch(work,List.copyOf(moves),3,-1));
    }
    static boolean wood(RpgWorker w,ServerLevel l,BlockPos pos){
        var op=Woodworking.Operation.valueOf(w.spec());var prepared=prepareWood(w);if(prepared.isEmpty())return false;var b=prepared.get();
        if(WoodworkingStationActions.plan(w,l,b.work,op).isEmpty())return false;
        return transaction(w,b,()->WoodworkingStationActions.execute(w,l,pos,b.work,op));
    }
    static boolean fetchWood(RpgWorker w,Container depot){
        var op=Woodworking.Operation.valueOf(w.spec());var source=WorkerInventory.supplies(w);boolean moved=false;
        java.util.function.Predicate<ItemStack> stock=s->Woodworking.stock(NpcHarvest.id(s)).filter(x->op.inputs().contains(x.form())).isPresent();
        java.util.function.Predicate<ItemStack> kit=s->WoodworkingContent.kit(NpcHarvest.id(s))&&s.isDamageableItem();
        if(source.stream().noneMatch(x->stock.test(w.pack().getItem(x.slot()))))
            moved|=pull(w,depot,stock,0,NpcWork.SUPPLIES,4);
        if(source.stream().noneMatch(x->kit.test(w.pack().getItem(x.slot()))))
            moved|=pull(w,depot,kit,0,NpcWork.SUPPLIES,1);
        if(op.string()>0&&source.stream().noneMatch(x->x.item().equals("minecraft:string")&&x.count()>=op.string()))
            moved|=pull(w,depot,s->s.is(Items.STRING),0,NpcWork.SUPPLIES,op.string()*4);
        return moved;
    }
    private static boolean pull(RpgWorker w,Container depot,java.util.function.Predicate<ItemStack> test,int start,int end,int count){
        for(int i=0;i<depot.getContainerSize();i++){
            var s=depot.getItem(i);if(!s.isEmpty()&&test.test(s)&&WorkerInventory.transfer(depot,i,w.pack(),start,end,count)>0)return true;
        }return false;
    }
    static boolean fetchCommission(RpgWorker w,ServerLevel l,Container depot){
        if(w.spec().startsWith("op:"))return false;
        String[] spec=w.spec().split(":");var metal=Smithing.metal(spec[0]).orElseThrow();var product=Smithing.Form.valueOf(spec[1]);
        var op=SmithingWork.DEFAULT_TARGETS.keySet().stream().filter(o->o.form()==product||o.form().assembled()==product).findFirst().orElseThrow();
        var settings=RpgCoreApi.smithing(l.getServer());boolean moved=false;
        if(w.pack().getItem(0).isEmpty())moved|=pull(w,depot,s->NpcHarvest.id(s).equals(metal.ingot())&&s.getCount()>=op.input(),0,1,op.input());
        var fuel=w.pack().getItem(3);if(fuel.isEmpty()||fuel.getCount()<op.input()){
            moved|=pull(w,depot,s->settings.fuels().getOrDefault(NpcHarvest.id(s),0)>=Smithing.workHeat(metal)+100&&(fuel.isEmpty()||ItemStack.isSameItemSameComponents(fuel,s)),3,4,16);
        }
        if(w.pack().getItem(4).isEmpty())moved|=pull(w,depot,s->settings.hammers().containsKey(NpcHarvest.id(s))&&s.isDamageableItem()&&s.getDamageValue()<s.getMaxDamage(),4,5,1);
        if(op.form()!=product&&w.pack().getItem(1).isEmpty())moved|=pull(w,depot,s->Woodworking.stock(NpcHarvest.id(s)).filter(x->x.form()==Woodworking.Form.HAFT).isPresent(),1,2,1);
        return moved;
    }
    /** Commission mode follows real portable stock from forge to anvil. Advanced station
     * operations can also be assigned explicitly, using the first five supply slots as their work layout. */
    record SmithOrder(Smithing.Operation op,boolean commission,Smithing.Form product,boolean complete){}
    static SmithOrder smithOrder(RpgWorker w,ServerLevel l){
        String spec=w.spec();
        if(spec.startsWith("op:"))return new SmithOrder(Smithing.Operation.valueOf(spec.substring(3)),false,null,false);
        String[] s=spec.split(":");var order=new SmithingOrder.Order(s[0],Smithing.Form.valueOf(s[1]));
        var p=w.pack();var d=SmithingStationActions.adviseOrder(w,l,order,p.getItem(0),p.getItem(3),p.getItem(4),p.getItem(1));
        if(d.status()==SmithingOrder.Status.COMPLETE)return new SmithOrder(null,true,order.product(),true);
        if(d.status()!=SmithingOrder.Status.READY){w.status("Smithing: "+d.status().name());return null;}
        return new SmithOrder(d.operation(),true,order.product(),false);
    }
    static boolean smith(RpgWorker w,ServerLevel l,BlockPos pos,SmithOrder order){
        if(order==null||order.op==null||WorkerInventory.cargoFree(w)<2)return false;
        var work=new SimpleContainer(6);var moves=new ArrayList<NpcWork.Move>();
        for(int i=0;i<5;i++){
            // A worker may carry a hammer for other jobs, but smelting does not use it.
            if(order.op==Smithing.Operation.REFINE&&i==4)continue;
            if(order.commission&&i!=0&&!(i==3&&order.op.station()==Smithing.Station.FORGE)
                    &&!(i==4&&order.op.station()==Smithing.Station.ANVIL)&&!(i==1&&order.op==Smithing.Operation.ASSEMBLE))continue;
            var stack=w.pack().getItem(i);if(stack.isEmpty())continue;
            work.setItem(i,stack.copy());moves.add(new NpcWork.Move(i,i,stack.getCount()));
        }
        var preview=SmithingStationActions.preview(w,l,pos,order.op.station(),work,order.op);
        if(preview.isEmpty())return false;
        var plan=preview.get();var output=SmithingItems.output(plan,work.getItem(0));
        if(!SmithingStationActions.fits(work,plan,output))return false;
        boolean intermediate=order.commission&&!plan.inPlace()&&Smithing.stock(plan.item()).filter(s->s.form()!=order.product).isPresent();
        // Intermediate stock must replace the exact consumed billet; never overwrite remaining stock.
        if(intermediate&&work.getItem(0).getCount()!=plan.costs().first()){w.status("Load exact billet quantity in supply slot 1");return false;}
        return transaction(w,new Batch(work,moves,5,-1),()->{
            var result=SmithingStationActions.execute(w,l,pos,order.op.station(),work,order.op);
            if(result.isEmpty())return false;
            if(intermediate)work.setItem(0,work.removeItemNoUpdate(5));
            return true;
        });
    }
}
