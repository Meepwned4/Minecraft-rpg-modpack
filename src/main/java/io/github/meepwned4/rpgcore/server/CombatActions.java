package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.Combat;
import io.github.meepwned4.rpgcore.item.CombatEquipment;
import net.minecraft.core.registries.Registries;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

/** Validated vanilla damage pipeline adapter, not a second combat engine.
 * Includes enrolled living NPCs without fake-player objects, with their own UUIDs.
 * No packet can request XP or change a damage source. */
public final class CombatActions {
    public static final String NPC_MARKER="rpg_core_combat_actor";
    public static final TagKey<EntityType<?>> ACTORS=TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("rpg_core","combat_actors"));
    private static final TagKey<DamageType> MELEE=damageTag("combat_melee"), ARROW=damageTag("combat_arrow"),
            POLEARM=damageTag("combat_thrown_polearm");
    private static TagKey<DamageType> damageTag(String id){
        return TagKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath("rpg_core",id));
    }
    // Final block state resides in the container *after* the block event returns. Hold at most one
    // receipt per synchronous damage sequence until the level's next post tick.
    private static final int MAX_PENDING_BLOCKS=4096;
    private final Map<ServerLevel,Combat.BlockBatch<DamageContainer>> blocks=new IdentityHashMap<>();
    public void register(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::incoming);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::beforeDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::afterDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::shield);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::unload);
        NeoForge.EVENT_BUS.addListener(this::commands);
    }
    /** NPC job/AI code may enroll its own real entity using its server-controlled type tag or entity tag.
     * Ordinary transient monsters do not create persistent XP records. */
    public static boolean participant(LivingEntity actor){
        if(actor instanceof FakePlayer||actor.isRemoved())return false;
        if(actor instanceof Player p)return !p.isCreative()&&!p.isSpectator();
        return actor.getType().is(ACTORS)||actor.getTags().contains(NPC_MARKER);
    }
    /**
     * NPC entity implementation hook: call from its native hurtCurrentlyUsedShield(float)
     * override with the already-adjusted amount. Vanilla players own their wear logic;
     * vanilla generic living entities do not. Never apply an additional roll in NPC AI.
     */
    public static void damageNpcShield(LivingEntity actor,float adjustedDamage){
        if(actor instanceof Player||!participant(actor)||ready(actor)==null||!actor.isUsingItem())return;
        var stack=actor.getUseItem();int wear=Combat.shieldDamageAttempts(adjustedDamage);
        if(wear<=0||!CombatEquipment.shield(stack)||!stack.isDamageableItem())return;
        var hand=actor.getUsedItemHand();
        if(actor.getItemInHand(hand)!=stack)return;
        var slot=hand==net.minecraft.world.InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(Math.min(wear,stack.getMaxDamage()),actor,slot);
        if(stack.isEmpty())actor.stopUsingItem();
    }
    private static ServerLevel ready(LivingEntity target){
        return target.level() instanceof ServerLevel level&&level.getServer().isSameThread()
                &&RpgCoreApi.isReady(level.getServer())?level:null;
    }
    private static boolean opposing(LivingEntity actor,LivingEntity other){
        if(actor==other||actor.getUUID().equals(other.getUUID())||actor.level()!=other.level()
                ||actor.isAlliedTo(other)||other.isAlliedTo(actor)||actor instanceof FakePlayer||other instanceof FakePlayer)return false;
        if(actor instanceof Player p&&(p.isCreative()||p.isSpectator()))return false;
        return !(other instanceof Player p&&(p.isCreative()||p.isSpectator()));
    }
    private static Combat.Opponent opponent(LivingEntity actor,LivingEntity other){
        if(!opposing(actor,other))return Combat.Opponent.INVALID;
        if(other instanceof Player)return Combat.Opponent.PLAYER;
        if(other instanceof Enemy)return Combat.Opponent.HOSTILE;
        // Neutral creatures and regular NPCs count only when actively attacking this actor.
        if(other instanceof Mob mob&&mob.getTarget()==actor)return Combat.Opponent.ENGAGED;
        return Combat.Opponent.PASSIVE;
    }
    private static Combat.DamageKind kind(DamageSource source,LivingEntity attacker){
        if(source.getDirectEntity()==attacker&&source.is(MELEE))return Combat.DamageKind.MELEE;
        if(source.getDirectEntity() instanceof Projectile projectile&&projectile.getOwner()==attacker){
            if(source.is(POLEARM))return Combat.DamageKind.THROWN_POLEARM;
            if(source.is(ARROW))return Combat.DamageKind.ARROW;
        }
        return Combat.DamageKind.OTHER;
    }
    private static Combat.Discipline discipline(DamageSource source,LivingEntity attacker){
        var kind=kind(source,attacker);
        if(kind!=Combat.DamageKind.MELEE)return Combat.discipline(kind,null);
        ItemStack weapon=source.getWeaponItem();
        return Combat.discipline(kind,CombatEquipment.melee(weapon==null?attacker.getMainHandItem():weapon));
    }
    private static boolean physical(DamageSource source,LivingEntity attacker){
        return kind(source,attacker)!=Combat.DamageKind.OTHER;
    }
    private void incoming(LivingIncomingDamageEvent event){
        var target=event.getEntity();var level=ready(target);var source=event.getSource();
        if(level==null||event.isCanceled()||!(source.getEntity() instanceof LivingEntity attacker)
                ||!participant(attacker)||!opposing(attacker,target)||!Float.isFinite(event.getAmount())||event.getAmount()<=0)return;
        var d=discipline(source,attacker);if(d==null)return;
        var effect=RpgCoreApi.combatEffect(level.getServer(),attacker.getUUID(),d);
        if(effect.level()==0||effect.damage()==Combat.FULL)return;
        float adjusted=effect.attack(event.getAmount());
        if(Float.isFinite(adjusted))event.setAmount(adjusted);
    }
    private void beforeDamage(LivingDamageEvent.Pre event){
        var target=event.getEntity();var level=ready(target);var source=event.getSource();
        if(level==null||!participant(target)||!(source.getEntity() instanceof LivingEntity attacker)||!opposing(target,attacker)
                ||!physical(source,attacker)||event.getContainer().getReduction(DamageContainer.Reduction.ARMOR)<=0
                ||!Float.isFinite(event.getNewDamage())||event.getNewDamage()<=0)return;
        var effect=RpgCoreApi.combatEffect(level.getServer(),target.getUUID(),Combat.Discipline.DEFENSE);
        if(effect.armorReduction()>0)event.setNewDamage(effect.defend(event.getNewDamage()));
    }
    private void afterDamage(LivingDamageEvent.Post event){
        var target=event.getEntity();var level=ready(target);var source=event.getSource();
        if(level==null||!(source.getEntity() instanceof LivingEntity attacker)||!opposing(attacker,target)
                ||!physical(source,attacker))return;
        var d=discipline(source,attacker);var settings=RpgCoreApi.combatSettings(level.getServer());
        if(d!=null&&participant(attacker)){
            // Only completed health/absorption loss; no credit for swings, misses, shields, thorns, fire or magic.
            int scale=Combat.attackRewardScale(settings,opponent(attacker,target),event.getNewDamage(),
                    event.getReduction(DamageContainer.Reduction.ABSORPTION),target.getMaxHealth());
            award(level,attacker.getUUID(),d,d.action(),scale);
        }
        // Blocking has its own receipt. Do not double-count armor and shield from a single hit.
        if(participant(target)){
            int scale=Combat.armorRewardScale(settings,opponent(target,attacker),event.getReduction(DamageContainer.Reduction.ARMOR),
                    event.getBlockedDamage());
            award(level,target.getUUID(),Combat.Discipline.DEFENSE,Combat.ARMOR_ACTION,scale);
        }
    }
    private void shield(LivingShieldBlockEvent event){
        var target=event.getEntity();var level=ready(target);var source=event.getDamageSource();
        if(level==null||event.isCanceled()||!event.getOriginalBlock()||!event.getBlocked()
                ||!participant(target)||!CombatEquipment.shield(target.getUseItem())
                ||!(source.getEntity() instanceof LivingEntity attacker)||!opposing(target,attacker)||!physical(source,attacker)
                ||!Float.isFinite(event.getBlockedDamage())||event.getBlockedDamage()<=0)return;
        var server=level.getServer();
        if(!RpgCoreApi.combatActionEnabled(server,Combat.Discipline.DEFENSE,Combat.BLOCK_ACTION))return;
        var effect=RpgCoreApi.combatEffect(server,target.getUUID(),Combat.Discipline.DEFENSE);
        if(Float.isFinite(event.shieldDamage())&&event.shieldDamage()>0)event.setShieldDamage(effect.shieldWear(event.shieldDamage()));
        var opponent=opponent(target,attacker);
        if(!Combat.trainingOpponent(RpgCoreApi.combatSettings(server),opponent))return;
        blocks.computeIfAbsent(level,ignored->new Combat.BlockBatch<>(MAX_PENDING_BLOCKS))
                .record(event.getDamageContainer(),target.getUUID(),opponent);
    }
    private static void award(ServerLevel level,UUID actor,Combat.Discipline d,String action,int scale){
        var server=level.getServer();
        if(scale>0&&RpgCoreApi.combatActionEnabled(server,d,action))RpgCoreApi.awardCombat(server,actor,d,action,scale);
    }
    private void tick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        var pending=blocks.remove(level);
        if(pending==null||!RpgCoreApi.isReady(level.getServer()))return;
        for(var receipt:pending.finish(RpgCoreApi.combatSettings(level.getServer()),DamageContainer::getBlockedDamage))
            award(level,receipt.actor(),Combat.Discipline.DEFENSE,Combat.BLOCK_ACTION,receipt.scale());
    }
    /** Read-only self inspection; operators may inspect an actual NPC, not award arbitrary XP. */
    private void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("rpgcombat")
                .executes(ctx->inspect(ctx.getSource(),ctx.getSource().getEntity()))
                .then(Commands.argument("actor",EntityArgument.entity()).requires(source->source.hasPermission(2))
                        .executes(ctx->inspect(ctx.getSource(),EntityArgument.getEntity(ctx,"actor")))));
    }
    private static int inspect(CommandSourceStack source,Entity entity){
        if(!(entity instanceof LivingEntity actor)||!RpgCoreApi.isReady(source.getServer())){
            source.sendFailure(Component.literal("A loaded living actor and active RPG world are required."));return 0;
        }
        var profile=RpgCoreApi.combatProfile(source.getServer(),actor.getUUID());
        source.sendSuccess(()->Component.literal("Combat: "+actor.getName().getString()+" | "+(participant(actor)?"enrolled":"not enrolled")),false);
        for(var d:Combat.Discipline.values()){
            var effect=profile.effect(d);if(effect.level()==0)continue;
            var progress=RpgCoreApi.progress(source.getServer(),actor.getUUID(),d.track());
            String stats=d==Combat.Discipline.DEFENSE?"armor -"+Combat.percent(effect.armorReduction())+" / shield wear -"+Combat.percent(effect.shieldWearReduction())
                    :"damage "+Combat.percent(effect.damage());
            source.sendSuccess(()->Component.translatable("track."+d.track().replace(':','.'))
                    .append(": Lv. "+effect.level()+" | "+progress.totalXp()+" XP | "+stats),false);
        }
        return 1;
    }
    private void unload(LevelEvent.Unload event){if(event.getLevel() instanceof ServerLevel level)blocks.remove(level);}
}
