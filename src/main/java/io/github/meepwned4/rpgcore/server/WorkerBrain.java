package io.github.meepwned4.rpgcore.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.entity.RpgWorker;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import java.util.*;
import java.util.function.Predicate;

/** A bounded, server-side task loop belonging to each real worker. No chunk tickets,
 * no teleportation, no raw XP calls, no simulated inventory, no offscreen work. */
public final class WorkerBrain {
    private static final int RETRY=100, SCAN_INTERVAL=30;
    private final RpgWorker w;
    private BlockPos target,route;
    private long routeSince,nextScan,nextAction,combatAt,lastWork;
    private int completed;
    private double progress;
    private BlockState digging;
    private ItemStack digTool;
    private final Map<Long,Long> blocked=new HashMap<>();
    private final Set<Long> sampled=new HashSet<>();
    private Mob enemy;
    private boolean drawing;
    public WorkerBrain(RpgWorker w){this.w=w;}
    public static void register(){NeoForge.EVENT_BUS.addListener(WorkerBrain::commands);}
    public void reset(){reset(false);}
    public void reset(boolean preserveSurvey){
        target=null;route=null;progress=0;digging=null;digTool=null;blocked.clear();if(!preserveSurvey)sampled.clear();
        nextScan=0;nextAction=0;lastWork=0;completed=0;enemy=null;drawing=false;w.getNavigation().stop();if(w.isUsingItem())w.stopUsingItem();
    }
    private static NpcWork.Point point(BlockPos p){return new NpcWork.Point(p.getX(),p.getY(),p.getZ());}
    private boolean inArea(BlockPos p){return point(p).inArea(point(w.anchor()));}
    private String lootTag(){return "rpg_core_worker_"+w.getUUID();}
    private boolean has(Predicate<ItemStack> test){
        if(!w.getMainHandItem().isEmpty()&&test.test(w.getMainHandItem()))return true;
        for(int i=0;i<NpcWork.PACK;i++){var s=w.pack().getItem(i);if(!s.isEmpty()&&test.test(s))return true;}
        return false;
    }
    private static boolean within(RpgWorker w,BlockPos p,int n){return w.distanceToSqr(Vec3.atCenterOf(p))<=n*n;}
    private Container depot(ServerLevel l){
        var p=w.depot();if(p==null||!l.hasChunkAt(p))return null;
        var entity=l.getBlockEntity(p);
        return entity instanceof BarrelBlockEntity||entity instanceof ChestBlockEntity?(Container)entity:null;
    }
    private void stopRoute(){route=null;w.getNavigation().stop();}
    private void forget(ServerLevel l,BlockPos p,String why){
        blocked.put(p.asLong(),l.getGameTime()+RETRY);if(p.equals(target)){target=null;digging=null;progress=0;digTool=null;}
        stopRoute();w.status(why);
    }
    /** Native navigation to a reachable adjacent standing position; a failed path is not a completed task. */
    private boolean go(ServerLevel l,BlockPos p){
        if(NpcHarvest.reachable(w,l,p)){stopRoute();w.getLookControl().setLookAt(p.getX()+.5,p.getY()+.5,p.getZ()+.5);return true;}
        if(!l.hasChunkAt(p)||!within(w,p,40)){forget(l,p,"Work site unavailable");return false;}
        long now=l.getGameTime();if(blocked.getOrDefault(p.asLong(),0L)>now)return false;
        if(p.equals(route)){
            if(now-routeSince>RETRY||w.getNavigation().isDone())forget(l,p,"No reachable path");
            return false;
        }
        var stands=new LinkedHashSet<BlockPos>();
        // Including the root itself supports passable crops and loot.
        if(l.getBlockState(p).getCollisionShape(l,p).isEmpty())stands.add(p);
        for(var dir:Direction.Plane.HORIZONTAL){var adjacent=p.relative(dir);
            if(l.hasChunkAt(adjacent)&&l.getBlockState(adjacent).getCollisionShape(l,adjacent).isEmpty())stands.add(adjacent);}
        if(stands.isEmpty()){forget(l,p,"No standing space");return false;}
        var path=w.getNavigation().createPath(stands,0);
        if(path==null||!path.canReach()||!w.getNavigation().moveTo(path,1.0)){forget(l,p,"No reachable path");return false;}
        route=p.immutable();routeSince=now;w.status("Walking to "+p.toShortString());return false;
    }
    public void tick(ServerLevel l){
        long now=l.getGameTime();
        if(w.packOpen()||w.job()==NpcWork.Job.IDLE||!w.dimension().equals(l.dimension().location().toString())){
            stopRoute();w.status(w.packOpen()?"Inventory open":w.job()==NpcWork.Job.IDLE?"Idle":"Wrong work dimension");
            if(w.isUsingItem())w.stopUsingItem();drawing=false;return;
        }
        if(!within(w,w.anchor(),45)){stopRoute();w.status("Outside assigned work area");return;}
        if(now%40==Math.floorMod(w.getId(),40)){
            for(int i=5;i<NpcWork.SUPPLIES;i++){
                var stack=w.pack().getItem(i);
                if(stack.getItem() instanceof ArmorItem armor&&w.getItemBySlot(armor.getEquipmentSlot()).isEmpty())
                    w.setItemSlot(armor.getEquipmentSlot(),w.pack().removeItem(i,1));
            }
        }
        if(now%10==Math.floorMod(w.getId(),10)){
            blocked.entrySet().removeIf(e->e.getValue()<=now);
            enemy=l.getEntitiesOfClass(Mob.class,w.getBoundingBox().inflate(10),m->m!=w&&m.isAlive()&&m instanceof Enemy
                    &&!w.isAlliedTo(m)&&within(w,m.blockPosition(),10)&&
                    (w.job()==NpcWork.Job.GUARD&&inArea(m.blockPosition())||m.getTarget()==w||w.getLastHurtByMob()==m))
                    .stream().min(Comparator.comparingDouble(m->w.distanceToSqr(m))).orElse(null);
        }
        if(drawing&&!w.isUsingItem()){drawing=false;combatAt=now+10;}
        if(enemy!=null&&enemy.isAlive()&&within(w,enemy.blockPosition(),12)){
            defend(l,enemy);return;
        }else if(drawing||w.isUsingItem()&&CombatEquipment.shield(w.getUseItem())){w.stopUsingItem();drawing=false;}
        if(w.isUsingItem())return; // native drink/food animation completes uninterrupted
        if(lastWork==0)lastWork=now;
        if(now<nextAction)return;
        // Low health and active conditions are handled by real held consumables only.
        if(recover(l)){nextAction=now+10;return;}
        if(now%5!=Math.floorMod(w.getId(),5)&&digging==null)return;
        Container depot=depot(l);boolean cargo=WorkerInventory.cargo(w);
        // A defined depot is required to be real and loaded. A full depot leaves cargo with the worker.
        var task=NpcWork.next(false,false,false,false,cargo,depot!=null&&blocked.getOrDefault(w.depot().asLong(),0L)<=now,
                false,w.job()!=NpcWork.Job.IDLE,WorkerInventory.cargoFree(w)>=2);
        if(task==NpcWork.Task.DELIVER){
            if(go(l,w.depot())){
                if(WorkerInventory.deliver(w,depot)){w.status("Delivered cargo");lastWork=now;nextAction=now+10;return;}
                forget(l,w.depot(),"Depot full");nextAction=now+20;
            }
            return;
        }
        if(WorkerInventory.cargoFree(w)>0&&collect(l))return;
        if(digging!=null&&progress>0)lastWork=now;
        if(w.rotate(completed,Math.max(0,now-lastWork)))return;
        if(w.job()==NpcWork.Job.GUARD){w.status("Guarding");return;}
        if(WorkerInventory.cargoFree(w)<2){w.status("Cargo full — empty pack or assign depot");stopRoute();return;}
        if(w.job().destructive()&&!l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)){w.status("Mob griefing disabled");stopRoute();return;}
        if(w.job().field())field(l);else station(l,depot);
    }
    private boolean recover(ServerLevel l){
        boolean wounded=w.getHealth()<w.getMaxHealth()*.75f,poison=w.hasEffect(MobEffects.POISON),burn=w.isOnFire();
        if(!wounded&&!poison&&!burn)return false;
        Predicate<ItemStack> remedy=s->HerbalCatalog.product(NpcHarvest.id(s)).filter(r->Herbalism.remedyApplicable(r.remedy(),wounded,poison,burn)).isPresent();
        if(w.equip(remedy,InteractionHand.MAIN_HAND)&&HerbalismActions.applyRemedy(w,w,InteractionHand.MAIN_HAND)){w.status("Administering remedy");return true;}
        Predicate<ItemStack> healing=s->AlchemyCatalog.product(NpcHarvest.id(s)).filter(r->!r.splash()
                &&r.profiles().stream().anyMatch(p->p.kind()==Alchemy.Kind.HEALING||p.kind()==Alchemy.Kind.REGENERATION)
                &&r.profiles().stream().noneMatch(p->p.kind()==Alchemy.Kind.HARMING||p.kind()==Alchemy.Kind.POISON)
                &&!w.hasEffect(MobEffects.REGENERATION)).isPresent();
        if(wounded&&w.equip(healing,InteractionHand.MAIN_HAND)&&AlchemyStationActions.drinkNpc(w,l,InteractionHand.MAIN_HAND)){
            stopRoute();w.status("Drinking healing potion");return true;
        }
        Predicate<ItemStack> meal=s->s.get(DataComponents.FOOD)!=null&&CookingCatalog.product(NpcHarvest.id(s)).filter(
                r->r.magic().stream().anyMatch(m->m.kind()==EnchantedCuisine.Kind.REGENERATION)&&!w.hasEffect(MobEffects.REGENERATION)).isPresent();
        if(wounded&&w.equip(meal,InteractionHand.MAIN_HAND)){
            w.startUsingItem(InteractionHand.MAIN_HAND);if(w.isUsingItem()){stopRoute();w.status("Eating regenerative meal");return true;}
        }
        return false;
    }
    private int ammoSlot(){
        for(int i=0;i<NpcWork.SUPPLIES;i++)if(w.pack().getItem(i).getItem() instanceof ArrowItem)return i;return -1;
    }
    private void defend(ServerLevel l,Mob mob){
        long now=l.getGameTime();route=null;target=null;progress=0;digging=null;digTool=null;
        w.getLookControl().setLookAt(mob,30,30);w.status("Defending against "+mob.getName().getString());
        if(w.isUsingItem()&&!drawing&&!CombatEquipment.shield(w.getUseItem()))w.stopUsingItem();
        double distance=w.distanceToSqr(mob);
        int ammo=ammoSlot();
        if(distance>9&&distance<=100&&ammo>=0&&w.hasLineOfSight(mob)&&(drawing||w.equip(s->s.getItem() instanceof BowItem,InteractionHand.MAIN_HAND))){
            w.getNavigation().stop();
            if(!drawing&&now>=combatAt){w.stopUsingItem();w.startUsingItem(InteractionHand.MAIN_HAND);drawing=w.isUsingItem();combatAt=now+20;}
            else if(drawing&&now>=combatAt){
                var bow=w.getMainHandItem();var arrows=w.pack().getItem(ammo);w.stopUsingItem();drawing=false;
                if(bow.getItem() instanceof BowItem&&arrows.getItem() instanceof ArrowItem arrowItem){
                    AbstractArrow arrow=arrowItem.createArrow(l,arrows.copyWithCount(1),w,bow);
                    double dx=mob.getX()-w.getX(),dz=mob.getZ()-w.getZ(),dy=mob.getY(.33)-arrow.getY();
                    arrow.shoot(dx,dy+Math.sqrt(dx*dx+dz*dz)*.2,dz,1.6f,1.0f);
                    arrow.pickup=AbstractArrow.Pickup.ALLOWED;
                    if(l.addFreshEntity(arrow)){w.pack().removeItem(ammo,1);bow.hurtAndBreak(1,w,EquipmentSlot.MAINHAND);w.swing(InteractionHand.MAIN_HAND);}
                }combatAt=now+15;
            }
            return;
        }
        if(drawing){w.stopUsingItem();drawing=false;}
        if(distance>6.25||!w.hasLineOfSight(mob)){
            if(now%10==Math.floorMod(w.getId(),10))w.getNavigation().moveTo(mob,1.15);
            return;
        }
        w.getNavigation().stop();
        if(now<combatAt){
            if(!w.isUsingItem()&&w.equip(CombatEquipment::shield,InteractionHand.OFF_HAND))w.startUsingItem(InteractionHand.OFF_HAND);
            return;
        }
        if(w.isUsingItem())w.stopUsingItem();
        Predicate<ItemStack> melee=s->!s.isEmpty()&&CombatEquipment.melee(s)!=null;
        if(!w.equip(melee,InteractionHand.MAIN_HAND)&&!w.getMainHandItem().isEmpty()&&!w.stow(InteractionHand.MAIN_HAND))return;
        var weapon=w.getMainHandItem();int damage=weapon.getDamageValue();
        w.swing(InteractionHand.MAIN_HAND);
        if(w.doHurtTarget(mob)&&!weapon.isEmpty()&&weapon.isDamageableItem()&&weapon.getDamageValue()==damage)weapon.hurtAndBreak(1,w,EquipmentSlot.MAINHAND);
        combatAt=now+20;
    }
    private boolean collect(ServerLevel l){
        var list=l.getEntitiesOfClass(ItemEntity.class,w.getBoundingBox().inflate(10),e->e.isAlive()&&e.getTags().contains(lootTag())
                &&blocked.getOrDefault(e.blockPosition().asLong(),0L)<=l.getGameTime()
                &&WorkerInventory.room(w.pack(),e.getItem(),NpcWork.SUPPLIES,NpcWork.PACK)>0);
        var loot=list.stream().min(Comparator.comparingDouble(e->w.distanceToSqr(e))).orElse(null);
        if(loot==null)return false;
        if(w.distanceToSqr(loot)<=4&&w.hasLineOfSight(loot)&&!loot.hasPickUpDelay()){
            int n=0;
            if(w.job()==NpcWork.Job.FARMING&&NpcHarvest.id(loot.getItem()).equals(w.spec()))
                n=WorkerInventory.insert(w.pack(),loot.getItem(),0,NpcWork.SUPPLIES);
            if(n==0)n=WorkerInventory.insert(w.pack(),loot.getItem(),NpcWork.SUPPLIES,NpcWork.PACK);
            if(n>0){w.take(loot,n);var left=loot.getItem().copy();left.shrink(n);if(left.isEmpty())loot.discard();else loot.setItem(left);w.status("Recovered actual loot");lastWork=l.getGameTime();}
            return true;
        }
        if(go(l,loot.blockPosition()))w.getNavigation().moveTo(loot.getX(),loot.getY(),loot.getZ(),1.0);
        return true;
    }
    private boolean candidate(ServerLevel l,BlockPos p){
        if(!l.hasChunkAt(p)||p.getY()<l.getMinBuildHeight()||p.getY()>=l.getMaxBuildHeight()||blocked.getOrDefault(p.asLong(),0L)>l.getGameTime())return false;
        var s=l.getBlockState(p);
        return switch(w.job()){
            case MINING,SALVAGING,WOODCUTTING->NpcHarvest.valid(w,l,p,w.job());
            case PROSPECTING->!sampled.contains(p.asLong())&&MiningActions.isProspectingHost(s)&&!OreProvenance.get(l).contains(p);
            case HERBAL_GATHER->RpgCoreApi.herbalEnabled(l.getServer(),Herbalism.GATHER)&&HerbalCatalog.wild(NpcHarvest.id(s)).isPresent();
            case FARMING->{
                if(!RpgCoreApi.farmingEnabled(l.getServer()))yield false;
                var desired=FarmCatalog.seed(w.spec()).orElseThrow();var crop=FarmCatalog.block(NpcHarvest.id(s)).orElse(null);
                if(crop!=null)yield desired.id().equals(crop.id())&&FarmingActions.ripe(s,crop);
                if(!s.isAir()||!has(i->NpcHarvest.id(i).equals(desired.seed())))yield false;
                yield l.getBlockState(p.below()).is(Blocks.FARMLAND)
                        ||p.equals(w.anchor())&&has(i->i.is(ItemTags.HOES))&&(l.getBlockState(p.below()).is(Blocks.DIRT)||l.getBlockState(p.below()).is(Blocks.GRASS_BLOCK));
            }
            default->false;
        };
    }
    private BlockPos find(ServerLevel l,Predicate<BlockPos> eligible){
        var center=w.anchor();var candidates=new ArrayList<NpcWork.Candidate>();
        for(var p:BlockPos.betweenClosed(center.offset(-NpcWork.RADIUS,-NpcWork.HEIGHT,-NpcWork.RADIUS),center.offset(NpcWork.RADIUS,NpcWork.HEIGHT,NpcWork.RADIUS))){
            if(!l.hasChunkAt(p)||!eligible.test(p))continue;
            boolean exposed=false;
            for(var d:Direction.Plane.HORIZONTAL){var q=p.relative(d);
                if(l.hasChunkAt(q)&&l.getBlockState(q).getCollisionShape(l,q).isEmpty()){exposed=true;break;}}
            if(exposed||NpcHarvest.reachable(w,l,p))candidates.add(new NpcWork.Candidate(point(p),true,true,blocked.getOrDefault(p.asLong(),0L)>l.getGameTime()));
        }
        var ranked=NpcWork.rank(point(w.blockPosition()),point(center),candidates);
        return ranked.isEmpty()?null:new BlockPos(ranked.get(0).x(),ranked.get(0).y(),ranked.get(0).z());
    }
    private void field(ServerLevel l){
        long now=l.getGameTime();
        if(w.job()==NpcWork.Job.PROSPECTING&&!w.equip(s->s.is(FieldItems.SURVEY_LENS.get()),InteractionHand.MAIN_HAND)){w.status("Needs Survey Lens");return;}
        if(w.job()==NpcWork.Job.MINING||w.job()==NpcWork.Job.SALVAGING||w.job()==NpcWork.Job.WOODCUTTING){
            var tag=w.job()==NpcWork.Job.WOODCUTTING?ItemTags.AXES:ItemTags.PICKAXES;
            if(!w.equip(s->s.is(tag)&&s.isDamageableItem(),InteractionHand.MAIN_HAND)){w.status("Needs correct harvesting tool");return;}
        }
        if(target!=null&&!candidate(l,target)){target=null;progress=0;digging=null;digTool=null;stopRoute();}
        if(target==null){
            if(now<nextScan)return;nextScan=now+SCAN_INTERVAL;target=find(l,p->candidate(l,p));
            if(target==null){w.status("No eligible work target");return;}
        }
        var p=target;
        if(!go(l,p)){progress=0;digging=null;digTool=null;return;}
        if(w.job()==NpcWork.Job.PROSPECTING){
            var observation=RpgCoreApi.surveyRock(l,p,w.getUUID(),null);
            if(observation.status()==RpgCoreApi.FieldStatus.BUSY){nextAction=now+20;return;}
            if(observation.status()==RpgCoreApi.FieldStatus.OK){
                if(sampled.size()<NpcWork.MAX_CANDIDATES*NpcWork.MAX_ORDERS)sampled.add(p.asLong());if(observation.newObservation()){completed++;lastWork=now;}
                // Keep the sampled rock position so a worker's employer can compare samples.
                // Do not disclose the target ore's coordinates or internal search metrics.
                w.lastSurvey("Sample at "+p.toShortString()+": "+
                        String.join("; ",ProspectingReadout.field(observation.report(),null)));
                w.status(observation.report().complete()?"Sampled rock":"Incomplete sample");
            }else forget(l,p,"Survey: "+observation.status());
            target=null;nextAction=now+20;return;
        }
        if(w.job()==NpcWork.Job.MINING||w.job()==NpcWork.Job.SALVAGING||w.job()==NpcWork.Job.WOODCUTTING){
            var state=l.getBlockState(p);var tag=w.job()==NpcWork.Job.WOODCUTTING?ItemTags.AXES:ItemTags.PICKAXES;
            if(!w.equip(s->s.is(tag)&&s.isDamageableItem()&&s.isCorrectToolForDrops(state),InteractionHand.MAIN_HAND)){
                forget(l,p,"No correct-tier harvesting tool");return;
            }
            var hand=w.getMainHandItem();
            if(digging==null||!state.equals(digging)||digTool!=hand){digging=state;digTool=hand;progress=0;}
            double rate=NpcHarvest.progress(w,l,p,w.job());
            if(rate<=0){forget(l,p,"Incorrect tool or inaccessible block");return;}
            progress+=rate;w.status("Harvesting "+NpcHarvest.id(state));if(now%5==0)w.swing(InteractionHand.MAIN_HAND);
            if(progress<1)return;
            boolean result=withLoot(l,p,()->NpcHarvest.complete(w,l,p,w.job()));progress=0;digging=null;digTool=null;target=null;
            if(!result)forget(l,p,"Harvest denied");else {w.status("Harvest completed");completed++;lastWork=now;}nextAction=now+10;return;
        }
        boolean result=false;
        if(w.job()==NpcWork.Job.HERBAL_GATHER){
            if(NpcHarvest.allowed(w,l,p))result=withLoot(l,p,()->HerbalismActions.harvestNpc(w,l,p));
        }else if(w.job()==NpcWork.Job.FARMING){
            var desired=FarmCatalog.seed(w.spec()).orElseThrow();var state=l.getBlockState(p);
            if(!state.isAir()&&NpcHarvest.allowed(w,l,p))result=withLoot(l,p,()->FarmingActions.harvestNpc(w,l,p));
            else if(state.isAir()){
                if(!l.getBlockState(p.below()).is(Blocks.FARMLAND)&&w.equip(i->i.is(ItemTags.HOES),InteractionHand.MAIN_HAND))
                    result=FarmingActions.tillNpc(w,l,p.below(),InteractionHand.MAIN_HAND);
                else if(w.equip(i->NpcHarvest.id(i).equals(desired.seed()),InteractionHand.MAIN_HAND))
                    result=FarmingActions.plantNpc(w,l,p,InteractionHand.MAIN_HAND);
            }
        }
        if(!result)forget(l,p,"Field action blocked");else {w.status("Field action completed");completed++;lastWork=now;}
        target=null;nextAction=now+10;
    }
    private boolean withLoot(ServerLevel l,BlockPos p,java.util.function.BooleanSupplier action){
        var box=new AABB(p).inflate(3);var before=new HashSet<UUID>();
        for(var e:l.getEntitiesOfClass(ItemEntity.class,box))before.add(e.getUUID());
        boolean ok=action.getAsBoolean();
        if(ok)for(var e:l.getEntitiesOfClass(ItemEntity.class,box))if(!before.contains(e.getUUID()))e.addTag(lootTag());
        return ok;
    }
    private void station(ServerLevel l,Container depot){
        long now=l.getGameTime();BlockPos p=w.anchor();
        if(w.job()==NpcWork.Job.SMITHING){
            var order=WorkerCrafting.smithOrder(w,l);if(order==null){
                if(depot!=null&&!w.spec().startsWith("op:")&&!w.status().contains("WAIT_FOR_RECOVERY")&&blocked.getOrDefault(w.depot().asLong(),0L)<=now){
                    if(go(l,w.depot())){
                        if(WorkerCrafting.fetchCommission(w,l,depot)){lastWork=now;w.status("Collected commission materials");}
                        else forget(l,w.depot(),"Commission supplies unavailable");nextAction=now+15;
                    }
                }else nextAction=now+20;
                return;
            }
            if(order.complete()){w.status("Commission finished — load new billet");completed=1;nextAction=now+40;return;}
            if(target==null||!l.hasChunkAt(target)||!l.getBlockState(target).is(SmithingContent.block(order.op().station()))){
                if(now<nextScan)return;nextScan=now+SCAN_INTERVAL;
                target=find(l,x->l.getBlockState(x).is(SmithingContent.block(order.op().station())));
            }
            if(target==null){w.status("Needs "+order.op().station()+" nearby");return;}
            if(go(l,target)){
                boolean done=WorkerCrafting.smith(w,l,target,order);
                w.status(done?"Smithing: "+order.op().label():"Smithing inputs/heat/output blocked");
                if(done){lastWork=now;if(!order.commission())completed++;else if(w.pack().getItem(0).isEmpty())completed=1;}
                nextAction=now+(done?5:20);
            }
            return;
        }
        boolean recipe=w.job()==NpcWork.Job.COOKING||w.job()==NpcWork.Job.HERBAL_PREP||w.job()==NpcWork.Job.ALCHEMY;
        if(recipe&&WorkerCrafting.prepare(w).isEmpty()||w.job()==NpcWork.Job.WOODWORKING&&WorkerCrafting.prepareWood(w).isEmpty()){
            if(depot!=null&&blocked.getOrDefault(w.depot().asLong(),0L)<=now){
                if(go(l,w.depot())){
                    if(w.job()==NpcWork.Job.WOODWORKING?WorkerCrafting.fetchWood(w,depot):WorkerCrafting.fetch(w,depot)){w.status("Collected work supplies");lastWork=now;}else forget(l,w.depot(),"Missing ingredients or fuel");
                    nextAction=now+15;
                }
            }else{w.status("Needs recipe ingredients or fuel");nextAction=now+40;}
            return;
        }
        if(!go(l,p))return;
        boolean done=w.job()==NpcWork.Job.WOODWORKING?WorkerCrafting.wood(w,l,p):recipe&&WorkerCrafting.craft(w,l,p);
        w.status(done?"Completed "+w.spec():"Station, ingredients, grade or output blocked");
        if(done){completed++;lastWork=now;}
        nextAction=now+(done?10:40);
    }
    private static RpgWorker worker(CommandContextAdapter ctx)throws com.mojang.brigadier.exceptions.CommandSyntaxException{return ctx.worker();}
    private record CommandContextAdapter(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx){
        RpgWorker worker()throws com.mojang.brigadier.exceptions.CommandSyntaxException{
            return EntityArgument.getEntity(ctx,"worker") instanceof RpgWorker w&&w.level()==ctx.getSource().getLevel()?w:null;
        }
    }
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> jobCommand(String name,boolean append){
        return Commands.literal(name).then(Commands.argument("worker",EntityArgument.entity()).then(
                Commands.argument("kind",StringArgumentType.word()).suggests((ctx,b)->{
                    for(var j:NpcWork.Job.values())b.suggest(j.name().toLowerCase(Locale.ROOT));return b.buildFuture();
                }).then(Commands.argument("site",BlockPosArgument.blockPos()).then(Commands.argument("spec",StringArgumentType.greedyString()).executes(ctx->{
                    var w=worker(new CommandContextAdapter(ctx));if(w==null){ctx.getSource().sendFailure(Component.literal("Select an RPG worker."));return 0;}
                    var p=BlockPosArgument.getLoadedBlockPos(ctx,"site");var spec=StringArgumentType.getString(ctx,"spec");
                    NpcWork.Job job;try{job=NpcWork.Job.valueOf(StringArgumentType.getString(ctx,"kind").toUpperCase(Locale.ROOT));}
                    catch(IllegalArgumentException ex){ctx.getSource().sendFailure(Component.literal("Unknown worker job."));return 0;}
                    if(!NpcWork.validJob(job,spec)||!within(w,p,32)){ctx.getSource().sendFailure(Component.literal("Invalid job specification or site more than 32 blocks away."));return 0;}
                    if(append){if(!w.addOrder(job,p,spec)){ctx.getSource().sendFailure(Component.literal("Cannot add duplicate/invalid job, max 8."));return 0;}}
                    else w.assign(job,p,spec);
                    ctx.getSource().sendSuccess(()->Component.literal("Assigned "+w.getName().getString()+" to "+job+" at "+p.toShortString()),false);return 1;
                })))));
    }
    private static void commands(RegisterCommandsEvent e){
        var root=Commands.literal("rpgworker").requires(s->s.hasPermission(2));
        root.then(jobCommand("job",false));root.then(jobCommand("addjob",true));
        root.then(Commands.literal("depot").then(Commands.argument("worker",EntityArgument.entity()).then(Commands.argument("pos",BlockPosArgument.blockPos()).executes(ctx->{
            var w=worker(new CommandContextAdapter(ctx));var p=BlockPosArgument.getLoadedBlockPos(ctx,"pos");var be=ctx.getSource().getLevel().getBlockEntity(p);
            if(w==null||!within(w,p,24)||!(be instanceof BarrelBlockEntity||be instanceof ChestBlockEntity)){
                ctx.getSource().sendFailure(Component.literal("Select a worker and a loaded chest/barrel within 24 blocks."));return 0;}
            w.depot(p);ctx.getSource().sendSuccess(()->Component.literal("Worker depot assigned: "+p.toShortString()),false);return 1;
        }))));
        root.then(Commands.literal("nodepot").then(Commands.argument("worker",EntityArgument.entity()).executes(ctx->{
            var w=worker(new CommandContextAdapter(ctx));if(w==null)return 0;w.depot(null);return 1;
        })));
        root.then(Commands.literal("stop").then(Commands.argument("worker",EntityArgument.entity()).executes(ctx->{
            var w=worker(new CommandContextAdapter(ctx));if(w==null)return 0;w.assign(NpcWork.Job.IDLE,w.blockPosition(),"-");return 1;
        })));
        root.then(Commands.literal("status").then(Commands.argument("worker",EntityArgument.entity()).executes(ctx->{
            var w=worker(new CommandContextAdapter(ctx));if(w==null)return 0;var source=ctx.getSource();var server=source.getServer();
            source.sendSuccess(()->Component.literal(w.getName().getString()+" | "+w.job()+" "+w.spec()+" | "+w.status()+" | order "+(w.orderCursor()+1)+"/"+w.orderCount()+" | cargo slots free "+WorkerInventory.cargoFree(w)),false);
            // Retain old saved observations, but do not expose their obsolete detailed readouts.
            if(!w.lastSurvey().isEmpty())source.sendSuccess(()->Component.literal(
                    w.lastSurvey().startsWith("Sample at ")?w.lastSurvey():"Sample again for the updated trace report."),false);
            if(RpgCoreApi.isReady(server))for(var track:RpgCoreApi.tracks(server).values()){
                var progress=RpgCoreApi.progress(server,w.getUUID(),track.id());if(progress!=null&&progress.totalXp()>0)
                    source.sendSuccess(()->Component.literal(track.id()+" Lv. "+progress.level()+" | "+progress.totalXp()+" XP"),false);
            }return 1;
        })));
        e.getDispatcher().register(root);
    }
}
