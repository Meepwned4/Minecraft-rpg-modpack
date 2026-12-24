package io.github.meepwned4.rpgcore.entity;

import io.github.meepwned4.rpgcore.core.NpcWork;
import io.github.meepwned4.rpgcore.server.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.*;
import java.util.function.Predicate;

/** Dedicated persistent, server-directed worker, not a fake player or a modified villager. */
public final class RpgWorker extends PathfinderMob {
    private NpcWork.Job job=NpcWork.Job.IDLE;
    private String spec="-", dimension="", status="Idle", lastSurvey="";
    private BlockPos anchor=BlockPos.ZERO,depot;
    private int openers;
    private record Order(NpcWork.Job job,BlockPos site,String spec){}
    private final List<Order> orders=new ArrayList<>();
    private int cursor;
    public int orderCount(){return orders.size();}
    public int orderCursor(){return cursor;}
    public boolean addOrder(NpcWork.Job job,BlockPos site,String spec){
        if(orders.size()>=NpcWork.MAX_ORDERS||!NpcWork.validJob(job,spec)||job==NpcWork.Job.IDLE)return false;
        if(orders.isEmpty()||this.job==NpcWork.Job.IDLE){assign(job,site,spec);return true;}
        if(!dimension.equals(level().dimension().location().toString()))return false;
        var next=new Order(job,site.immutable(),spec);
        var to=new NpcWork.Point(site.getX(),site.getY(),site.getZ());
        if(orders.contains(next)||orders.stream().anyMatch(o->to.distance(new NpcWork.Point(o.site.getX(),o.site.getY(),o.site.getZ()))>1024))return false;
        orders.add(next);return true;
    }
    public boolean rotate(int completed,long idleTicks){
        if(orders.isEmpty())return false;
        int next=NpcWork.nextOrder(cursor,orders.size(),completed,idleTicks,job==NpcWork.Job.SMITHING&&!spec.startsWith("op:"));
        if(next==cursor)return false;cursor=next;select(orders.get(cursor),true);return true;
    }
    private void select(Order order){select(order,false);}
    private void select(Order order,boolean preserveSurvey){
        job=order.job();spec=order.spec();anchor=order.site();brain.reset(preserveSurvey);status="Assigned "+job.name().toLowerCase(Locale.ROOT);
    }
    private final SimpleContainer pack=new SimpleContainer(NpcWork.PACK){
        @Override public boolean stillValid(Player p){return isAlive()&&p.level()==level()&&distanceToSqr(p)<=64&&p.hasPermissions(2);}
        @Override public void startOpen(Player p){openers++;}
        @Override public void stopOpen(Player p){openers=Math.max(0,openers-1);}
    };
    private final WorkerBrain brain=new WorkerBrain(this);
    public RpgWorker(EntityType<? extends RpgWorker> type,Level level){
        super(type,level);setPersistenceRequired();setCanPickUpLoot(false);
        for(var slot:List.of(EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET))setDropChance(slot,2.0f);
    }
    @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));}
    public SimpleContainer pack(){return pack;}
    public NpcWork.Job job(){return job;}
    public String spec(){return spec;}
    public BlockPos anchor(){return anchor;}
    public BlockPos depot(){return depot;}
    public String dimension(){return dimension;}
    public String status(){return status;}
    public String lastSurvey(){return lastSurvey;}
    public void lastSurvey(String report){lastSurvey=report.substring(0,Math.min(1024,report.length()));}
    public void status(String value){status=value;}
    public boolean packOpen(){return openers>0;}
    public void assign(NpcWork.Job job,BlockPos pos,String spec){
        if(!NpcWork.validJob(job,spec))throw new IllegalArgumentException("Invalid worker job");
        dimension=level().dimension().location().toString();cursor=0;orders.clear();
        var order=new Order(job,pos.immutable(),spec);if(job!=NpcWork.Job.IDLE)orders.add(order);
        select(order);
    }
    public void depot(BlockPos pos){depot=pos==null?null:pos.immutable();brain.reset();}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(level() instanceof ServerLevel l&&isAlive()&&RpgCoreApi.isReady(l.getServer())){
            addTag(CombatActions.NPC_MARKER);addTag(FarmingActions.NPC_MARKER);addTag(HerbalismActions.NPC_MARKER);
            addTag(CookingStationActions.NPC_MARKER);addTag(AlchemyStationActions.NPC_MARKER);
            brain.tick(l);
        }
    }
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
        if(!p.hasPermissions(2))return InteractionResult.PASS;
        if(!level().isClientSide)p.openMenu(new SimpleMenuProvider((id,inv,player)->ChestMenu.threeRows(id,inv,pack),
                Component.literal(getName().getString()+" — supplies (top 2 rows), cargo (bottom)")));
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    @Override protected void hurtCurrentlyUsedShield(float amount){CombatActions.damageNpcShield(this,amount);}
    public boolean equip(Predicate<ItemStack> test,InteractionHand hand){
        if(test.test(getItemInHand(hand)))return true;
        if(isUsingItem())return false;
        for(int i=0;i<NpcWork.PACK;i++){
            ItemStack stack=pack.getItem(i);if(stack.isEmpty()||!test.test(stack))continue;
            ItemStack before=getItemInHand(hand);
            pack.setItem(i,before);setItemInHand(hand,stack);return true;
        }
        return false;
    }
    public boolean stow(InteractionHand hand){
        var held=getItemInHand(hand);if(held.isEmpty())return true;
        for(int i=0;i<NpcWork.SUPPLIES;i++)if(pack.getItem(i).isEmpty()){
            pack.setItem(i,held);setItemInHand(hand,ItemStack.EMPTY);return true;
        }
        return false;
    }
    @Override public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);t.putInt("RpgWorkerVersion",1);t.putString("RpgJob",job.name());t.putString("RpgSpec",spec);
        t.putString("RpgDimension",dimension);t.putLong("RpgAnchor",anchor.asLong());t.putString("RpgSurvey",lastSurvey);
        if(depot!=null)t.putLong("RpgDepot",depot.asLong());
        t.putInt("RpgOrderCursor",cursor);var savedOrders=new ListTag();
        for(var order:orders){var entry=new CompoundTag();entry.putString("Job",order.job.name());
            entry.putString("Spec",order.spec);entry.putLong("Site",order.site.asLong());savedOrders.add(entry);}
        t.put("RpgOrders",savedOrders);
        var list=new ListTag();for(int i=0;i<NpcWork.PACK;i++){var s=pack.getItem(i);if(s.isEmpty())continue;
            var v=new CompoundTag();v.putInt("Slot",i);v.put("Stack",s.save(registryAccess()));list.add(v);}
        t.put("RpgPack",list);
    }
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);pack.clearContent();
        // Preserve the real slots and components; never compact the supply/cargo distinction.
        for(var element:t.getList("RpgPack",Tag.TAG_COMPOUND)){
            var v=(CompoundTag)element;int i=v.getInt("Slot");
            if(i>=0&&i<NpcWork.PACK&&pack.getItem(i).isEmpty())
                ItemStack.parse(registryAccess(),v.getCompound("Stack")).ifPresent(s->pack.setItem(i,s));
        }
        if(t.getInt("RpgWorkerVersion")!=1)return;
        orders.clear();cursor=0;
        try{var j=NpcWork.Job.valueOf(t.getString("RpgJob"));String s=t.getString("RpgSpec");
            if(!NpcWork.validJob(j,s))return;job=j;spec=s;
            dimension=t.getString("RpgDimension");anchor=BlockPos.of(t.getLong("RpgAnchor"));lastSurvey(t.getString("RpgSurvey"));
            depot=t.contains("RpgDepot",Tag.TAG_LONG)?BlockPos.of(t.getLong("RpgDepot")):null;
            for(var raw:t.getList("RpgOrders",Tag.TAG_COMPOUND)){
                if(orders.size()>=NpcWork.MAX_ORDERS)break;
                var entry=(CompoundTag)raw;
                try{var type=NpcWork.Job.valueOf(entry.getString("Job"));var detail=entry.getString("Spec");
                    if(type!=NpcWork.Job.IDLE&&NpcWork.validJob(type,detail)&&entry.contains("Site",Tag.TAG_LONG))
                        orders.add(new Order(type,BlockPos.of(entry.getLong("Site")),detail));
                }catch(IllegalArgumentException ignored){}
            }
            if(orders.isEmpty()&&job!=NpcWork.Job.IDLE)orders.add(new Order(job,anchor,spec));
            if(!orders.isEmpty()){cursor=Math.max(0,Math.min(orders.size()-1,t.getInt("RpgOrderCursor")));var active=orders.get(cursor);job=active.job;anchor=active.site;spec=active.spec;}
        }catch(IllegalArgumentException ignored){job=NpcWork.Job.IDLE;spec="-";}
    }
    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean recent){
        super.dropCustomDeathLoot(level,source,recent);
        for(int i=0;i<NpcWork.PACK;i++){var stack=pack.removeItemNoUpdate(i);if(!stack.isEmpty())spawnAtLocation(stack);}
    }
}
