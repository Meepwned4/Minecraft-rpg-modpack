package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Soil, viable seed lineage, crop quality and deterministic proficiency yield. */
public final class Farming {
    private Farming(){}
    public static final String TRACK="rpg_core:farming", ACTION="rpg_core:harvest_crop";
    public static final int UNIT=10000, DATA_VERSION=1, INITIAL_VIGOR=5000, MAX_GENERATION=20;
    public record Settings(boolean enabled,int initialFertility,int compostRestore,int minimumGrowth,int maximumBonus,
                           int rotationBonus,int repeatedCost) {
        public Settings{
            if(initialFertility<0||initialFertility>UNIT||compostRestore<100||compostRestore>UNIT
                    ||minimumGrowth<1000||minimumGrowth>UNIT||maximumBonus<0||maximumBonus>30000
                    ||rotationBonus<0||rotationBonus>2000||repeatedCost<0||repeatedCost>3000)throw new IllegalArgumentException("Invalid farming settings");
        }
        public static Settings defaults(){return new Settings(true,6500,3000,5000,15000,400,200);}
        public static Settings parse(Reader reader)throws IOException{
            var values=new HashMap<String,String>();boolean version=false;var lines=new BufferedReader(reader);String line;
            while((line=lines.readLine())!=null){
                line=line.split("#",2)[0].strip();if(line.isEmpty())continue;
                if(!version){if(!line.equals("version 1"))throw new IOException("Expected farming version 1");version=true;continue;}
                String[] fields=line.split("\\s+");if(fields.length!=2||values.putIfAbsent(fields[0],fields[1])!=null)throw new IOException("Invalid farming rule");
            }
            if(!version||!values.keySet().equals(Set.of("enabled","initial_fertility","compost_restore","minimum_growth","maximum_bonus","rotation_bonus","repeated_cost")))throw new IOException("Missing/unknown farming rules");
            try{
                String enabled=values.get("enabled");if(!enabled.equals("true")&&!enabled.equals("false"))throw new IllegalArgumentException("Invalid boolean");
                return new Settings(Boolean.parseBoolean(enabled),Integer.parseInt(values.get("initial_fertility")),Integer.parseInt(values.get("compost_restore")),
                        Integer.parseInt(values.get("minimum_growth")),Integer.parseInt(values.get("maximum_bonus")),Integer.parseInt(values.get("rotation_bonus")),Integer.parseInt(values.get("repeated_cost")));
            }catch(IllegalArgumentException e){throw new IOException("Invalid farming settings",e);}
        }
    }
    public record Seed(String crop,int vigor,int generation){
        public Seed{
            Ids.require(crop);if(FarmCatalog.crop(crop).isEmpty()||vigor<0||vigor>UNIT||generation<0||generation>MAX_GENERATION)throw new IllegalArgumentException("Invalid seed lineage");
        }
        public static Seed stock(FarmCatalog.Crop crop){return new Seed(crop.id(),INITIAL_VIGOR,0);}
    }
    public record Batch(String crop,int quality,int vigor,int generation){
        public Batch{
            new Seed(crop,vigor,generation);if(quality<0||quality>UNIT)throw new IllegalArgumentException("Invalid crop quality");
        }
        public Seed seed(){return new Seed(crop,vigor,generation);}
        public MaterialQuality.Grade grade(){return new MaterialQuality.Value(crop,quality).grade();}
    }
    public record Plot(int fertility,FarmCatalog.Family lastFamily,Seed planted){
        public Plot{
            if(fertility<0||fertility>UNIT)throw new IllegalArgumentException("Invalid fertility");Objects.requireNonNull(lastFamily);
        }
        public static Plot initial(Settings s){return new Plot(s.initialFertility(),FarmCatalog.Family.NONE,null);}
        public Seed seed(FarmCatalog.Crop crop){return planted!=null&&planted.crop().equals(crop.id())?planted:Seed.stock(crop);}
    }
    public record Harvest(Batch batch,Plot next,int bonusMass) {
        public Harvest{Objects.requireNonNull(batch);Objects.requireNonNull(next);if(bonusMass<0||bonusMass>30000)throw new IllegalArgumentException();}
    }
    public static int skill(Track.Progress progress){
        if(progress==null||!progress.id().equals(TRACK)||progress.kind()!=Track.Kind.SKILL)return 0;
        return (progress.level()-1)*UNIT/(progress.maxLevel()-1);
    }
    public static boolean enabled(Rules rules,Settings s){
        Track track=rules.tracks().get(TRACK);
        return s.enabled()&&track!=null&&track.kind()==Track.Kind.SKILL&&rules.hasAction(ACTION)&&rules.awardsFor(ACTION).containsKey(TRACK);
    }
    private static int clamp(int n){return Math.max(0,Math.min(UNIT,n));}
    /** Coarse half-grade-percent buckets help same-quality produce stack. */
    public static int quantize(int n){return clamp(((clamp(n)+250)/500)*500);}
    public static Plot plant(Plot old,Seed seed){return new Plot(old.fertility(),old.lastFamily(),Objects.requireNonNull(seed));}
    public static Plot clear(Plot old){return new Plot(old.fertility(),old.lastFamily(),null);}
    public static Plot compost(Settings s,Plot old){
        return new Plot(clamp(old.fertility()+s.compostRestore()),old.lastFamily(),old.planted());
    }
    public static int growthAllowance(Settings s,Plot plot,FarmCatalog.Crop crop){
        if(!s.enabled())return UNIT;
        int health=(plot.fertility()*3+plot.seed(crop).vigor())/4;
        return s.minimumGrowth()+(UNIT-s.minimumGrowth())*health/UNIT;
    }
    /** Deterministic spatial/tick filter on vanilla's own growth attempts; never forces growth. */
    public static boolean growthPass(Settings s,Plot plot,FarmCatalog.Crop crop,long position,long gameTick){
        long mixed=position*0x9e3779b97f4a7c15L+gameTick*0xbf58476d1ce4e5b9L;
        mixed=(mixed^(mixed>>>30))*0xbf58476d1ce4e5b9L;mixed=(mixed^(mixed>>>27))*0x94d049bb133111ebL;
        return Math.floorMod(mixed^(mixed>>>31),UNIT)<growthAllowance(s,plot,crop);
    }
    /** Quality reflects current hydrated soil, seed vigor, rotation and harvesting skill.
     * Off-farmland crops use neutral soil/moisture and do not deplete farmland. */
    public static Harvest harvest(Settings s,Plot plot,FarmCatalog.Crop crop,int moisture,int skill,boolean farmland){
        if(moisture<0||moisture>UNIT||skill<0||skill>UNIT)throw new IllegalArgumentException("Invalid cultivation context");
        var seed=plot.seed(crop);int fertility=farmland?plot.fertility():s.initialFertility();
        boolean repeat=farmland&&plot.lastFamily()==crop.family();
        boolean rotation=farmland&&plot.lastFamily()!=FarmCatalog.Family.NONE&&!repeat;
        int quality=quantize(1000+fertility*35/100+seed.vigor()*20/100+moisture*10/100+skill*25/100+(rotation?s.rotationBonus():0));
        int vigor=quantize(seed.vigor()+(quality-seed.vigor())/2);
        int generation=Math.min(MAX_GENERATION,seed.generation()+1);
        int cost=crop.soilCost();
        if(repeat)cost=cost<0?s.repeatedCost():cost+s.repeatedCost();
        else if(rotation&&cost>0)cost=cost*80/100;
        var next=farmland?new Plot(clamp(plot.fertility()-cost),crop.family(),null):clear(plot);
        int bonus=(int)((long)s.maximumBonus()*skill*(5000+quality/2)/UNIT/UNIT);
        return new Harvest(new Batch(crop.id(),quality,vigor,generation),next,bonus);
    }
    public enum Task { NEED_SOIL, NEED_HOE, NEED_SEED, FERTILIZE, TILL, PLANT, WAIT_GROWTH, HARVEST, PICK, OCCUPIED }
    /** NPC job planner: no resources, growth or experience are created by advice. */
    public static Task next(Settings settings,Plot plot,FarmCatalog.Crop desired,FarmCatalog.Crop present,boolean ripe,
                            boolean vacant,boolean farmland,boolean tillable,boolean hoe,boolean seed,boolean compost){
        if(present!=null){
            if(!present.id().equals(desired.id()))return Task.OCCUPIED;
            if(ripe)return present.mode()==FarmCatalog.Mode.BERRY||present.mode()==FarmCatalog.Mode.GLOW?Task.PICK:Task.HARVEST;
            if(farmland&&compost&&plot.fertility()<settings.initialFertility()/2)return Task.FERTILIZE;
            return Task.WAIT_GROWTH;
        }
        if(!vacant)return Task.OCCUPIED;
        if(!farmland){if(!tillable)return Task.NEED_SOIL;return hoe?Task.TILL:Task.NEED_HOE;}
        if(compost&&plot.fertility()<settings.initialFertility()/2)return Task.FERTILIZE;
        return seed?Task.PLANT:Task.NEED_SEED;
    }
    public static boolean eligible(boolean actor,boolean mature,boolean produce,boolean confirmed,boolean placed){
        return actor&&mature&&produce&&confirmed&&!placed;
    }
}
