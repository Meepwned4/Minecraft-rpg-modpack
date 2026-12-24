package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Pure combat proficiency, classification and completed-action reward policy.
 * Damage is expressed in Minecraft health points, modifiers in basis points.
 * No new attack timing, hit rolls, or class/weapon restrictions are introduced. */
public final class Combat {
    private Combat() {}
    public static final int FULL = 10000;
    public static final String ARMOR_ACTION = "rpg_core:armor_defend", BLOCK_ACTION = "rpg_core:shield_block";
    public enum Discipline {
        BLADES("blades","blade_hit","Swords and other tagged blades"),
        HEAVY_WEAPONS("heavy_weapons","heavy_weapon_hit","Axes, maces and other tagged heavy weapons"),
        POLEARMS("polearms","polearm_hit","Tridents and tagged polearms"),
        ARCHERY("archery","archery_hit","Arrows fired from bows and crossbows"),
        UNARMED("unarmed_combat","unarmed_hit","Empty-handed melee attacks"),
        DEFENSE("defense",null,"Actual armor mitigation and successful shield blocks");
        private final String track, action, instruction;
        Discipline(String track,String action,String instruction){
            this.track="rpg_core:"+track;this.action=action==null?null:"rpg_core:"+action;this.instruction=instruction;
        }
        public String track(){return track;}
        public String action(){return action;}
        public String instruction(){return instruction;}
        public List<String> actions(){return this==DEFENSE?List.of(ARMOR_ACTION,BLOCK_ACTION):List.of(action);}
        public static Optional<Discipline> forTrack(String id){
            return Arrays.stream(values()).filter(d->d.track.equals(id)).findFirst();
        }
    }
    public enum DamageKind { MELEE, ARROW, THROWN_POLEARM, OTHER }
    /** Classify from the actual damage source. An arrow never becomes a sword strike if its shooter swaps items. */
    public static Discipline discipline(DamageKind kind,Discipline heldMelee){
        return switch(Objects.requireNonNull(kind)){
            case ARROW->Discipline.ARCHERY;
            case THROWN_POLEARM->Discipline.POLEARMS;
            case MELEE->heldMelee==Discipline.BLADES||heldMelee==Discipline.HEAVY_WEAPONS
                    ||heldMelee==Discipline.POLEARMS||heldMelee==Discipline.UNARMED?heldMelee:null;
            case OTHER->null;
        };
    }
    public enum Opponent { HOSTILE, ENGAGED, PLAYER, PASSIVE, INVALID }
    public record Settings(boolean enabled,boolean trainPvp,int noviceDamage,int masterDamage,
                           int armorMaster,int shieldMaster,int minimumDamage,int fullDamage) {
        public Settings {
            if(noviceDamage<5000||noviceDamage>FULL||masterDamage<FULL||masterDamage>15000
                    ||armorMaster<0||armorMaster>3000||shieldMaster<0||shieldMaster>5000
                    ||minimumDamage<1||minimumDamage>500||fullDamage<minimumDamage||fullDamage>5000)
                throw new IllegalArgumentException("Invalid combat balance");
        }
        public static Settings defaults(){return new Settings(true,false,8500,11500,1500,2500,50,600);}
        /** Strict world-local format; absent config is installed from bundled defaults. */
        public static Settings parse(Reader input)throws IOException{
            var map=new HashMap<String,String>();boolean version=false;
            var lines=new BufferedReader(input);String line;int n=0;
            while((line=lines.readLine())!=null){
                n++;line=line.split("#",2)[0].strip();if(line.isEmpty())continue;
                if(!version){if(!line.equals("version 1"))throw new IOException("Expected combat version 1");version=true;continue;}
                String[] parts=line.split("\\s+");
                if(parts.length!=2||map.putIfAbsent(parts[0],parts[1])!=null)throw new IOException("Invalid combat rule at line "+n);
            }
            Set<String> keys=Set.of("enabled","train_pvp","novice_damage","master_damage","armor_master","shield_master","minimum_damage","full_damage");
            if(!version||!map.keySet().equals(keys))throw new IOException("Missing or unknown combat settings");
            try{return new Settings(bool(map.get("enabled")),bool(map.get("train_pvp")),
                    Integer.parseInt(map.get("novice_damage")),Integer.parseInt(map.get("master_damage")),
                    Integer.parseInt(map.get("armor_master")),Integer.parseInt(map.get("shield_master")),
                    Integer.parseInt(map.get("minimum_damage")),Integer.parseInt(map.get("full_damage")));}
            catch(IllegalArgumentException ex){throw new IOException("Invalid combat settings",ex);}
        }
        private static boolean bool(String value){
            if(value.equals("true"))return true;if(value.equals("false"))return false;throw new IllegalArgumentException("Expected boolean");
        }
    }
    public record Effect(int level,int maxLevel,int damage,int armorReduction,int shieldWearReduction) {
        public static final Effect NEUTRAL=new Effect(0,0,FULL,0,0);
        public Effect {
            if(level<0||maxLevel<0||maxLevel>1000||level>maxLevel||(level==0)!=(maxLevel==0)
                    ||(level>0&&maxLevel<2)||damage<5000||damage>15000||armorReduction<0||armorReduction>3000
                    ||shieldWearReduction<0||shieldWearReduction>5000
                    ||level==0&&(damage!=FULL||armorReduction!=0||shieldWearReduction!=0))
                throw new IllegalArgumentException("Invalid combat profile");
        }
        public float attack(float input){return input*damage/FULL;}
        /** Extra protection is applied to remaining combat damage only, after vanilla armor mitigation. */
        public float defend(float input){return input*(FULL-armorReduction)/FULL;}
        /** Preserve vanilla's three-point wear threshold so a hit that would wear a shield still does. */
        public float shieldWear(float input){return input<3?input:Math.max(3,input*(FULL-shieldWearReduction)/FULL);}
    }
    public record Profile(Map<Discipline,Effect> effects) {
        public static final Profile EMPTY=new Profile(Map.of());
        public Profile {
            effects=Map.copyOf(effects);
            for(var e:effects.entrySet()){
                Effect effect=e.getValue();
                if(effect.level()==0||e.getKey()==Discipline.DEFENSE&&effect.damage()!=FULL
                        ||e.getKey()!=Discipline.DEFENSE&&(effect.armorReduction()!=0||effect.shieldWearReduction()!=0))
                    throw new IllegalArgumentException("Invalid combat discipline effect");
            }
        }
        public Effect effect(Discipline d){return effects.getOrDefault(d,Effect.NEUTRAL);}
    }
    public static boolean actionEnabled(Rules rules,Discipline discipline,String action){
        if(discipline==null||action==null||!discipline.actions().contains(action))return false;
        Track track=rules.tracks().get(discipline.track());
        return track!=null&&track.kind()==Track.Kind.SKILL&&rules.hasAction(action)
                &&rules.awardsFor(action).containsKey(discipline.track());
    }
    public static Effect effect(Settings s,Track.Progress p,Discipline d,boolean armor,boolean shield){
        if(!s.enabled()||p==null||p.kind()!=Track.Kind.SKILL||!p.id().equals(d.track()))return Effect.NEUTRAL;
        int growth=p.level()-1, span=p.maxLevel()-1;
        int damage=d==Discipline.DEFENSE?FULL:s.noviceDamage()+(s.masterDamage()-s.noviceDamage())*growth/span;
        return new Effect(p.level(),p.maxLevel(),damage,d==Discipline.DEFENSE&&armor?s.armorMaster()*growth/span:0,
                d==Discipline.DEFENSE&&shield?s.shieldMaster()*growth/span:0);
    }
    public static Effect effect(Settings s,Rules rules,ProgressionStore store,UUID actor,Discipline d){
        if(d==null||!s.enabled())return Effect.NEUTRAL;
        boolean a=d==Discipline.DEFENSE&&actionEnabled(rules,d,ARMOR_ACTION);
        boolean b=d==Discipline.DEFENSE&&actionEnabled(rules,d,BLOCK_ACTION);
        if(d==Discipline.DEFENSE?!a&&!b:!actionEnabled(rules,d,d.action()))return Effect.NEUTRAL;
        return effect(s,store.progress(actor,rules,d.track()),d,a,b);
    }
    public static Profile profile(Settings s,Rules rules,ProgressionStore store,UUID actor){
        var result=new EnumMap<Discipline,Effect>(Discipline.class);
        for(var d:Discipline.values()){
            var effect=effect(s,rules,store,actor,d);
            if(effect.level()>0)result.put(d,effect);
        }
        return new Profile(result);
    }
    public static boolean trainingOpponent(Settings s,Opponent opponent){
        return s.enabled()&&(opponent==Opponent.HOSTILE||opponent==Opponent.ENGAGED
                ||opponent==Opponent.PLAYER&&s.trainPvp());
    }
    /** Cap reward per completed hit, reject zero/tiny/non-finite amounts, and never reward passive farm targets.
     * A weak hit earns a fraction of the configured action; overkill cannot multiply the full award. */
    public static int rewardScale(Settings s,Opponent opponent,float amount){
        if(!trainingOpponent(s,opponent)||!Float.isFinite(amount)||amount<=0)return 0;
        double hundredths=(double)amount*100;
        if(hundredths+1e-5<s.minimumDamage())return 0;
        return (int)Math.min(FULL,Math.max(1,Math.round(hundredths*FULL/s.fullDamage())));
    }
    /** Post-damage evidence: health loss and consumed absorption are real, overkill is bounded. */
    public static int attackRewardScale(Settings s,Opponent opponent,float healthDamage,float absorption,float maxHealth){
        if(!Float.isFinite(healthDamage)||!Float.isFinite(absorption)||!Float.isFinite(maxHealth)
                ||healthDamage<0||absorption<0||maxHealth<=0)return 0;
        return rewardScale(s,opponent,Math.min(maxHealth,healthDamage)+absorption);
    }
    /** A hit with a shield receipt trains that instead of paying twice for protection. */
    public static int armorRewardScale(Settings s,Opponent opponent,float armorReduction,float blockedDamage){
        if(!Float.isFinite(blockedDamage)||blockedDamage!=0)return 0;
        return rewardScale(s,opponent,armorReduction);
    }
    /** Native shield durability rule for custom NPCs that implement the shield-wear hook.
     * The damage argument has already been adjusted by the shield-block event. */
    public static int shieldDamageAttempts(float damage){
        if(!Float.isFinite(damage)||damage<3)return 0;
        return (int)Math.min(Integer.MAX_VALUE,1.0+Math.floor(damage));
    }
    public record ShieldAward(UUID actor,int scale){
        public ShieldAward{Objects.requireNonNull(actor);if(scale<1||scale>FULL)throw new IllegalArgumentException();}
    }
    /** Bounded synchronous block evidence, keyed by actual damage-sequence identity.
     * A block must be confirmed by the final container (not by an attempted block). */
    public static final class BlockBatch<T> {
        private record Receipt(UUID actor,Opponent opponent){}
        private final int limit;
        private final IdentityHashMap<T,Receipt> pending=new IdentityHashMap<>();
        private final List<T> order=new ArrayList<>();
        public BlockBatch(int limit){if(limit<1||limit>4096)throw new IllegalArgumentException();this.limit=limit;}
        public boolean record(T sequence,UUID actor,Opponent opponent){
            Objects.requireNonNull(sequence);Objects.requireNonNull(actor);Objects.requireNonNull(opponent);
            if(pending.size()>=limit||pending.containsKey(sequence))return false;
            pending.put(sequence,new Receipt(actor,opponent));order.add(sequence);return true;
        }
        public int size(){return pending.size();}
        /** Consume once. A cancelled/failed block leaves a zero final blocked amount. */
        public List<ShieldAward> finish(Settings settings,java.util.function.ToDoubleFunction<T> confirmed){
            Objects.requireNonNull(settings);Objects.requireNonNull(confirmed);
            var receipts=new IdentityHashMap<>(pending);var sequences=List.copyOf(order);pending.clear();order.clear();
            var result=new ArrayList<ShieldAward>();
            for(T sequence:sequences){
                var receipt=receipts.get(sequence);
                int scale=rewardScale(settings,receipt.opponent(),(float)confirmed.applyAsDouble(sequence));
                if(scale>0)result.add(new ShieldAward(receipt.actor(),scale));
            }
            return List.copyOf(result);
        }
    }
    public static String percent(int bp){return String.format(Locale.ROOT,"%.1f%%",bp/100.0);}
}
