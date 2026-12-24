package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.NpcWork;
import io.github.meepwned4.rpgcore.entity.RpgWorker;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

final class WorkerInventory {
    private WorkerInventory(){}
    static int cargoFree(RpgWorker worker){int n=0;for(int i=NpcWork.SUPPLIES;i<NpcWork.PACK;i++)if(worker.pack().getItem(i).isEmpty())n++;return n;}
    static boolean cargo(RpgWorker w){for(int i=NpcWork.SUPPLIES;i<NpcWork.PACK;i++)if(!w.pack().getItem(i).isEmpty())return true;return false;}
    /** Copies for previews only, real transfers shrink original after inserting accepted count. */
    static int room(Container c,ItemStack stack,int start,int end){
        int n=0;for(int i=start;i<end;i++){var current=c.getItem(i);
            if(!c.canPlaceItem(i,stack))continue;
            int cap=Math.min(c.getMaxStackSize(),stack.getMaxStackSize());
            if(current.isEmpty())n+=cap;else if(ItemStack.isSameItemSameComponents(current,stack))n+=Math.max(0,cap-current.getCount());}
        return n;
    }
    static int insert(Container c,ItemStack stack,int start,int end){
        if(stack.isEmpty())return 0;int remaining=stack.getCount();
        for(int pass=0;pass<2&&remaining>0;pass++)for(int i=start;i<end&&remaining>0;i++){
            var old=c.getItem(i);if(!c.canPlaceItem(i,stack)||pass==0&&old.isEmpty()||pass==1&&!old.isEmpty())continue;
            if(!old.isEmpty()&&!ItemStack.isSameItemSameComponents(old,stack))continue;
            int n=Math.min(remaining,Math.max(0,Math.min(c.getMaxStackSize(),stack.getMaxStackSize())-old.getCount()));
            if(n==0)continue;
            if(old.isEmpty())c.setItem(i,stack.copyWithCount(n));else old.grow(n);
            remaining-=n;
        }
        if(remaining!=stack.getCount())c.setChanged();
        return stack.getCount()-remaining;
    }
    static int transfer(Container source,int slot,Container target,int first,int end,int maximum){
        var stack=source.getItem(slot);if(stack.isEmpty()||maximum<=0||source==target)return 0;
        int moved=insert(target,stack.copyWithCount(Math.min(maximum,stack.getCount())),first,end);
        if(moved>0){source.removeItem(slot,moved);source.setChanged();}return moved;
    }
    static boolean deliver(RpgWorker w,Container depot){
        boolean moved=false;for(int i=NpcWork.SUPPLIES;i<NpcWork.PACK;i++)moved|=transfer(w.pack(),i,depot,0,depot.getContainerSize(),99)>0;return moved;
    }
    static List<NpcWork.Stack> supplies(RpgWorker w){
        var result=new ArrayList<NpcWork.Stack>();for(int i=0;i<NpcWork.SUPPLIES;i++){
            var s=w.pack().getItem(i);if(!s.isEmpty()&&s.getCount()<=99)result.add(new NpcWork.Stack(i,NpcHarvest.id(s),s.getCount()));
        }
        return result;
    }
    static boolean fetchNeeds(RpgWorker w,Container depot,List<NpcWork.Need> needs){
        boolean moved=false;int[] reserved=new int[NpcWork.SUPPLIES];
        // Allocate restrictive requirements first; never count the same carried stack twice.
        var ordered=needs.stream().sorted(Comparator.comparingInt(n->n.ids().size())).toList();
        for(var need:ordered){
            int missing=need.count();
            for(var s:supplies(w))if(need.ids().contains(s.item())&&missing>0){
                int n=Math.min(missing,Math.max(0,s.count()-reserved[s.slot()]));reserved[s.slot()]+=n;missing-=n;
            }
            for(int i=0;i<depot.getContainerSize()&&missing>0;i++){
                var stock=depot.getItem(i);if(stock.isEmpty()||!need.ids().contains(NpcHarvest.id(stock)))continue;
                int[] before=new int[NpcWork.SUPPLIES];for(int j=0;j<before.length;j++)before[j]=w.pack().getItem(j).getCount();
                int n=transfer(depot,i,w.pack(),0,NpcWork.SUPPLIES,missing);
                if(n>0){moved=true;missing-=n;for(int j=0;j<before.length;j++)reserved[j]+=Math.max(0,w.pack().getItem(j).getCount()-before[j]);}
            }
        }
        return moved;
    }
}
