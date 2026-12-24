package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Deterministic, actor-independent metalworking plans. The server adapter alone commits costs/awards. */
public final class Smithing {
    private Smithing() {}
    public static final String TRACK="rpg_core:smithing";
    public static final int UNIT=10000, VERSION=1, MAX_SMELT_INGOTS=8;
    public static final List<String> HAMMERS=List.of("rpg_core:stone_smithing_hammer","rpg_core:bronze_smithing_hammer",
            "rpg_core:iron_smithing_hammer","rpg_core:steel_smithing_hammer");
    public enum Form {
        HOT("hot_billet"), BLADE("sword_blade"), AXE_HEAD("axe_head"), PICKAXE_HEAD("pickaxe_head"),
        SHOVEL_HEAD("shovel_head"), HOE_HEAD("hoe_head"), PLATE("plate"), FITTING("fitting"),
        SWORD("sword"), AXE("axe"), PICKAXE("pickaxe"), SHOVEL("shovel"), HOE("hoe"), WORKPIECE("workpiece"), CAST_BLANK("cast_blank"), HELMET("helmet"), CHESTPLATE("chestplate"), LEGGINGS("leggings"), BOOTS("boots"), SHIELD("shield");
        private final String suffix;
        Form(String suffix){this.suffix=suffix;}
        public String suffix(){return suffix;}
        public boolean tool(){return ordinal()>=SWORD.ordinal()&&ordinal()<=HOE.ordinal();}
        public boolean protection(){return ordinal()>=HELMET.ordinal();}
        public boolean equipment(){return tool()||protection();}
        public Form assembled(){return switch(this){
            case BLADE->SWORD;case AXE_HEAD->AXE;case PICKAXE_HEAD->PICKAXE;case SHOVEL_HEAD->SHOVEL;case HOE_HEAD->HOE;default->null;
        };}
    }
    public enum Station { FORGE, ANVIL, CASTING, TREATMENT, ARMORER }
    public enum Operation {
        REFINE("Smelt","refine_metal"), ALLOY("Alloy","alloy_metal"),
        HEAT_ONE("Heat 1",null), HEAT_TWO("Heat 2",null), HEAT_THREE("Heat 3",null), COOL("Cool",null),
        BLADE("Blade","forge_item",Form.BLADE,2,1), AXE_HEAD("Axe head","forge_item",Form.AXE_HEAD,3,1),
        PICKAXE_HEAD("Pick head","forge_item",Form.PICKAXE_HEAD,3,1), SHOVEL_HEAD("Shovel","forge_item",Form.SHOVEL_HEAD,1,1),
        HOE_HEAD("Hoe head","forge_item",Form.HOE_HEAD,2,1), PLATE("Plate","forge_item",Form.PLATE,2,1),
        FITTING("Fittings","forge_item",Form.FITTING,1,2), ASSEMBLE("Assemble","assemble_metal_tool"), REPAIR("Repair","repair_metal_tool"),
        DRAW("Draw",null), SPREAD("Spread",null), PUNCH("Punch",null), TURN("Turn",null), FORCE("Force",null),
        DRESS("Dress",null), FINISH("Finish","forge_item"),
        WARM("Warm",null), POUR("Pour",null), COOL_CAST("Cool cast",null), DEMOLD("Demold","cast_metal"),
        QUENCH_WATER("Water quench","treat_metal"), QUENCH_OIL("Oil quench","treat_metal"), TEMPER("Temper","treat_metal"), ANNEAL("Anneal","treat_metal"),
        HELMET("Helmet","assemble_armor"), CHESTPLATE("Chestplate","assemble_armor"), LEGGINGS("Leggings","assemble_armor"), BOOTS("Boots","assemble_armor"), SHIELD("Shield","assemble_armor");
        private final String label,action; private final Form form; private final int input,count;
        Operation(String label,String action){this(label,action,null,0,0);}
        Operation(String label,String action,Form form,int input,int count){
            this.label=label;this.action=action==null?null:"rpg_core:"+action;this.form=form;this.input=input;this.count=count;
        }
        public String label(){return label;} public String action(){return action;}
        public Form form(){return form;} public int input(){return input;} public int count(){return count;}
        public Station station(){return switch(this){
            case WARM->Station.FORGE;
            case POUR,COOL_CAST,DEMOLD->Station.CASTING;
            case QUENCH_WATER,QUENCH_OIL,TEMPER,ANNEAL->Station.TREATMENT;
            case HELMET,CHESTPLATE,LEGGINGS,BOOTS,SHIELD->Station.ARMORER;
            default->ordinal()<BLADE.ordinal()?Station.FORGE:Station.ANVIL;
        };}
    }
    public static List<Operation> operations(Station station){
        return Arrays.stream(Operation.values()).filter(op->op.station()==station).toList();
    }
    public static final Set<String> ACTIONS=Set.of("rpg_core:refine_metal","rpg_core:alloy_metal","rpg_core:forge_item",
            "rpg_core:assemble_metal_tool","rpg_core:repair_metal_tool");
    public record Stock(SmithingCatalog.Metal metal,Form form){}
    /** A raw drop or mined metal ore, with a fixed, non-Fortune smelting yield. */
    public record RefiningInput(SmithingCatalog.Metal metal,String output,int ingotsPerItem,String gradeMaterial){}
    private static final Map<String,SmithingCatalog.Metal> METALS=new HashMap<>(), INGOTS=new HashMap<>();
    private static final Map<String,RefiningInput> RAW=new HashMap<>();
    private static final Map<String,Stock> PRODUCTS=new HashMap<>();
    static {
        for(var metal:SmithingCatalog.METALS){
            METALS.put(metal.id(),metal);INGOTS.put(metal.ingot(),metal);
            if(metal.raw()!=null)registerRefining(metal.raw(),metal,1);
            for(var form:Form.values())PRODUCTS.put(metal.product(form),new Stock(metal,form));
        }
        // Register all catalog ore block variants from the same source as their assets.
        for(var ore:MaterialCatalog.ORES)if(ore.metal()){
            var metal=Objects.requireNonNull(METALS.get(ore.id()));
            registerRefining("rpg_core:"+ore.stone(),metal,1);
            registerRefining("rpg_core:"+ore.deep(),metal,1);
            registerRefining("rpg_core:"+ore.rich(),metal,2);
        }
        for(String id:List.of("copper","iron","gold")){
            registerRefining("minecraft:"+id+"_ore",METALS.get(id),1);
            registerRefining("minecraft:deepslate_"+id+"_ore",METALS.get(id),1);
        }
        registerRefining("minecraft:nether_gold_ore",METALS.get("gold"),1);
        var ancient=METALS.get("netherite");
        RAW.put("minecraft:ancient_debris",new RefiningInput(ancient,"minecraft:netherite_scrap",1,"rpg_core:ancient_alloy"));
        INGOTS.put("minecraft:netherite_scrap",ancient);
    }
    private static void registerRefining(String id,SmithingCatalog.Metal metal,int count){
        if(RAW.putIfAbsent(id,new RefiningInput(metal,metal.ingot(),count,metal.material()))!=null)
            throw new IllegalStateException("Duplicate smelting input "+id);
    }
    public static Optional<RefiningInput> refiningInput(String id){return Optional.ofNullable(RAW.get(id));}
    public static Optional<Stock> stock(String id){return Optional.ofNullable(PRODUCTS.get(id));}
    public static Optional<SmithingCatalog.Metal> metal(String id){return Optional.ofNullable(METALS.get(id));}
    public static Optional<SmithingCatalog.Metal> inputMetal(String id){
        return Optional.ofNullable(INGOTS.get(id)).or(()->refiningInput(id).map(RefiningInput::metal)).or(()->stock(id).map(Stock::metal));
    }
    public static Optional<MaterialProperties.Properties> propertiesForItem(String id){return stock(id).map(s->s.metal().properties());}
    public static boolean forgeInput(String id){return RAW.containsKey(id)||INGOTS.containsKey(id)||id.equals("rpg_core:graphite")||stock(id).filter(s->(s.form()==Form.HOT||s.form()==Form.WORKPIECE||SmithingMetallurgy.component(s.form()))).isPresent();}
    public enum Capability { WOOD, STONE, IRON, DIAMOND, NETHERITE }
    public static Capability capability(SmithingCatalog.Metal m){
        if(m.id().equals("netherite"))return Capability.NETHERITE;
        int h=m.properties().hardness();
        return h<=2?Capability.WOOD:h<=4?Capability.STONE:h>=8&&m.properties().toughness()>=5?Capability.DIAMOND:Capability.IRON;
    }
    /** Forged tools inherit the proficiency requirements of their actual harvest tier, unless explicitly configured. */
    public static String proficiencyItem(String id){
        var s=PRODUCTS.get(id);
        if(s==null||!s.form().tool())return id;
        String tier=switch(capability(s.metal())){case WOOD->"wooden";default->capability(s.metal()).name().toLowerCase(Locale.ROOT);};
        return "minecraft:"+tier+"_"+s.form().suffix();
    }
    public record Hammer(int familiar,int ceiling,int extraWear){
        public Hammer {if(familiar<1||familiar>1000||ceiling<0||ceiling>UNIT||extraWear<0||extraWear>3)throw new IllegalArgumentException();}
    }
    public record Balance(int difficulty,int wear){
        public Balance {if(difficulty<0||difficulty>5000||wear<0||wear>6)throw new IllegalArgumentException();}
    }
    public record Settings(int novice,int band,int unfamiliar,int cooling,int repair,
                           Map<String,Integer> fuels,Map<String,Hammer> hammers,Map<Operation,Balance> operations,SmithingWork.Settings workRules,SmithingMetallurgy.Settings metallurgy){
        public Settings {
            fuels=Map.copyOf(fuels);hammers=Map.copyOf(hammers);operations=Map.copyOf(operations);Objects.requireNonNull(workRules);Objects.requireNonNull(metallurgy);
            if(novice<0||novice>UNIT||band<100||band>2000||UNIT%band!=0||unfamiliar<0||unfamiliar>5000
                    ||cooling<1||cooling>100||repair<100||repair>5000||fuels.isEmpty()||fuels.size()>64
                    ||!hammers.keySet().equals(Set.copyOf(HAMMERS))||!operations.keySet().equals(Set.of(Operation.values())))
                throw new IllegalArgumentException("Invalid smithing settings");
            fuels.forEach((id,heat)->{Ids.require(id);if(heat<1||heat>2500)throw new IllegalArgumentException("Invalid fuel heat");});
            operations.forEach((op,b)->{if(op.station()==Station.ANVIL&&!SmithingWork.workOperation(op)&&b.wear()<1||SmithingWork.impact(op)&&b.wear()<1||op.station()==Station.FORGE&&b.wear()!=0||SmithingWork.workOperation(op)&&!SmithingWork.impact(op)&&b.wear()!=0)throw new IllegalArgumentException("Invalid hammer wear");
                if((op.station()==Station.ARMORER||op==Operation.POUR)&&b.wear()<1||op.station()==Station.TREATMENT&&b.wear()!=0||op.station()==Station.CASTING&&op!=Operation.POUR&&b.wear()!=0)throw new IllegalArgumentException("Invalid metallurgy wear");});
        }
        public static Settings parse(Reader source)throws IOException{
            var in=new BufferedReader(source);var values=new HashMap<String,Integer>();var fuels=new HashMap<String,Integer>();
            var hammers=new HashMap<String,Hammer>();var operations=new EnumMap<Operation,Balance>(Operation.class);
            var targets=new EnumMap<Operation,SmithingWork.Target>(Operation.class);
            boolean version=false;int line=0;
            for(String raw;(raw=in.readLine())!=null;){
                line++;String clean=raw.split("#",2)[0].strip();if(clean.isEmpty())continue;
                String[] f=clean.split("\\s+");
                try {
                    if(!version){if(!clean.equals("version 1"))throw new IllegalArgumentException();version=true;continue;}
                    switch(f[0]){
                        case "novice","band","unfamiliar","cooling","repair","work_cadence","impact_heat","defect_penalty","casting_ceiling","cast_release","forced_cool_penalty","armor_weight_scale"->{if(f.length!=2||values.putIfAbsent(f[0],Integer.parseInt(f[1]))!=null)throw new IllegalArgumentException();}
                        case "fuel"->{if(f.length!=3||fuels.putIfAbsent(f[1],Integer.parseInt(f[2]))!=null)throw new IllegalArgumentException();}
                        case "hammer"->{if(f.length!=5||hammers.putIfAbsent(f[1],new Hammer(Integer.parseInt(f[2]),Integer.parseInt(f[3]),Integer.parseInt(f[4])))!=null)throw new IllegalArgumentException();}
                        case "target"->{if(f.length!=5||!SmithingWork.DEFAULT_TARGETS.containsKey(Operation.valueOf(f[1]))||targets.putIfAbsent(Operation.valueOf(f[1]),new SmithingWork.Target(Integer.parseInt(f[2]),Integer.parseInt(f[3]),Integer.parseInt(f[4])))!=null)throw new IllegalArgumentException();}
                        case "operation"->{if(f.length!=4||operations.putIfAbsent(Operation.valueOf(f[1]),new Balance(Integer.parseInt(f[2]),Integer.parseInt(f[3])))!=null)throw new IllegalArgumentException();}
                        default->throw new IllegalArgumentException();
                    }
                }catch(IllegalArgumentException e){throw new IOException("Invalid smithing line "+line,e);}
            }
            if(!version||!values.keySet().containsAll(Set.of("novice","band","unfamiliar","cooling","repair")))throw new IOException("Missing smithing settings");
            // Version-one worlds predate progressive forging; fill only newly introduced entries.
            for(var op:Operation.values())if(SmithingWork.workOperation(op))operations.putIfAbsent(op,new Balance(0,SmithingWork.impact(op)?1:0));
            SmithingWork.DEFAULT_TARGETS.forEach(targets::putIfAbsent);
            SmithingMetallurgy.OPERATIONS.forEach(operations::putIfAbsent);
            try{return new Settings(values.get("novice"),values.get("band"),values.get("unfamiliar"),values.get("cooling"),values.get("repair"),fuels,hammers,operations,
                    new SmithingWork.Settings(values.getOrDefault("work_cadence",8),values.getOrDefault("impact_heat",12),values.getOrDefault("defect_penalty",180),targets),
                    new SmithingMetallurgy.Settings(values.getOrDefault("casting_ceiling",8000),values.getOrDefault("cast_release",500),values.getOrDefault("forced_cool_penalty",500),values.getOrDefault("armor_weight_scale",10000)));}
            catch(IllegalArgumentException e){throw new IOException("Invalid smithing settings",e);}
        }
    }
    public record Heat(int initial,long tick){
        public Heat {if(initial<0||initial>2500||tick<0)throw new IllegalArgumentException();}
        public int current(long now,Settings settings){
            if(now<tick)return 0;
            long seconds=(now-tick)/20;
            return seconds>2500?0:(int)Math.max(0,initial-seconds*settings.cooling());
        }
    }
    public static int workHeat(SmithingCatalog.Metal m){return 450+90*m.properties().heatResistance();}
    public static int refineHeat(SmithingCatalog.Metal m){return 500+110*m.properties().heatResistance();}
    public record Input(String item,int count,MaterialQuality.Value grade,MaterialTraits traits,int work,Heat heat,int damage,int maxDamage,SmithingWork.State workpiece,SmithingMetallurgy.Treatment treatment,SmithingMetallurgy.CastState casting){
        public Input(String item,int count,MaterialQuality.Value grade,MaterialTraits traits,int work,Heat heat,int damage,int maxDamage){
            this(item,count,grade,traits,work,heat,damage,maxDamage,null);
        }
        public Input(String item,int count,MaterialQuality.Value grade,MaterialTraits traits,int work,Heat heat,int damage,int maxDamage,SmithingWork.State workpiece){
            this(item,count,grade,traits,work,heat,damage,maxDamage,workpiece,SmithingMetallurgy.Treatment.FORGED,null);
        }
        public Input {Ids.require(item);Objects.requireNonNull(treatment);if(count<1||count>99||work< -1||work>UNIT||damage<0||maxDamage<0||damage>maxDamage)throw new IllegalArgumentException("Invalid stock");}
    }
    public record Handle(String species,int quality,int work,MaterialTraits traits){
        public Handle {if(Woodworking.SPECIES.stream().noneMatch(s->s.id().equals(species))||quality< -1||quality>UNIT||work< -1||work>UNIT)throw new IllegalArgumentException("Invalid handle");}
    }
    public record Costs(int first,int second,int third,int fuel,int wear){
        public int slot(int i){return switch(i){case 0->first;case 1->second;case 2->third;case 3->fuel;default->0;};}
    }
    public record ToolStats(int durability,int speed,int attack,int rate){}
    public record Plan(Operation operation,String item,int count,Costs costs,MaterialQuality.Value grade,
                       MaterialTraits traits,int work,Heat heat,Handle handle,ToolStats stats,int repairDamage,SmithingWork.State workpiece,boolean inPlace,SmithingMetallurgy.Finish metallurgy){
        public Plan(Operation operation,String item,int count,Costs costs,MaterialQuality.Value grade,MaterialTraits traits,int work,Heat heat,Handle handle,ToolStats stats,int repairDamage){
            this(operation,item,count,costs,grade,traits,work,heat,handle,stats,repairDamage,null,false);
        }
        public Plan(Operation operation,String item,int count,Costs costs,MaterialQuality.Value grade,MaterialTraits traits,int work,Heat heat,Handle handle,ToolStats stats,int repairDamage,SmithingWork.State workpiece,boolean inPlace){
            this(operation,item,count,costs,grade,traits,work,heat,handle,stats,repairDamage,workpiece,inPlace,SmithingMetallurgy.Finish.NONE);
        }
        public String awardAction(){return workpiece!=null||metallurgy.cast()!=null?null:operation.action();}
        /** Batch smelting earns the same practice as refining its ingots separately. */
        public int awardCount(){return awardAction()==null?0:operation==Operation.REFINE?count:1;}
    }
    private static int clamp(int n,int low,int high){return Math.max(low,Math.min(high,n));}
    private static int band(int n,Settings s){return clamp(n,0,UNIT)/s.band()*s.band();}
    static int quality(Input in,String material){return in.grade()!=null&&material.equals(in.grade().material())?in.grade().quality():-1;}
    static MaterialTraits traits(Input in,String material){return quality(in,material)>=0?in.traits():null;}
    static MaterialQuality.Value grade(String material,int value){return value<0?null:new MaterialQuality.Value(material,value);}
    static int work(Settings s,Operation op,int level,Hammer h,int prior){
        level=clamp(level,1,100);
        int c=s.novice()+(UNIT-s.novice())*(level-1)/99-s.operations().get(op).difficulty();
        if(h!=null)c=Math.min(c,h.ceiling())-s.unfamiliar()*Math.max(0,h.familiar()-level)/h.familiar();
        if(prior>=0)c=Math.min(c,prior);
        return band(c,s);
    }
    public static ToolStats stats(SmithingCatalog.Metal metal,Form form,int quality,int workmanship,Handle handle){
        if(!form.tool())throw new IllegalArgumentException("Not tool");
        var p=metal.properties();
        var wood=Woodworking.SPECIES.stream().filter(s->handle!=null&&s.id().equals(handle.species())).findFirst().orElse(Woodworking.SPECIES.getFirst());
        int fit=7800+(handle==null?0:Math.max(0,handle.quality())/10+Math.max(0,handle.work())/10)+wood.flexibility()*20;
        int finish=6000+Math.max(0,quality)*22/100+Math.max(0,workmanship)*18/100;
        int life=(int)((long)(80+p.hardness()*45+p.toughness()*95-p.density()*4+wood.flexibility()*8)*finish*fit/100_000_000L);
        int speed=(200+p.hardness()*55+p.toughness()*12-p.density()*10)*finish/UNIT;
        int base=switch(form){case SWORD->380;case AXE->580;case PICKAXE->230;case SHOVEL->180;case HOE->100;default->throw new IllegalArgumentException();};
        int attack=(base+p.hardness()*40+p.toughness()*12)*finish/UNIT;
        int rate=clamp((form==Form.AXE?115:form==Form.SWORD?190:form==Form.HOE?240:145)-p.density()*5-wood.density()*2,65,250);
        return new ToolStats(clamp(life,30,3000),clamp(speed,100,1600),clamp(attack,100,1800),rate);
    }
    /** Exact consumed mass across separately graded or separately heated stacks. */
    private record MetalBatch(int first,int second,int third,MaterialQuality.Value grade,MaterialTraits traits,
                              int priorWork,Heat coldest,boolean allConsumed){
        Costs costs(int fuel,int wear){return new Costs(first,second,third,fuel,wear);}
    }
    private static Optional<MetalBatch> metalBatch(Settings settings,List<Input> slots,SmithingCatalog.Metal metal,
                                                   int amount,boolean requireHot,long now){
        int left=amount,totalQuality=0,totalAffinity=0,prior=-1;
        int[] counts=new int[3],flags=new int[6];
        boolean known=true,hasTraits=false,allConsumed=true;
        Heat coldest=null;
        for(int i=0;i<3;i++){
            var input=slots.get(i);if(input==null)continue;
            var stock=PRODUCTS.get(input.item());
            boolean billet=stock!=null&&stock.metal().equals(metal)&&stock.form()==Form.HOT;
            boolean ingot=input.item().equals(metal.ingot());
            if(!billet&&(requireHot||!ingot))return Optional.empty();
            int take=Math.min(left,input.count());counts[i]=take;left-=take;
            if(take!=input.count())allConsumed=false;
            if(take==0)continue;
            if(requireHot){
                var h=input.heat();
                if(h==null||h.current(now,settings)<workHeat(metal))return Optional.empty();
                if(coldest==null||h.current(now,settings)<coldest.current(now,settings))coldest=h;
            }
            int q=quality(input,metal.material());
            if(q<0)known=false;else totalQuality+=q*take;
            var t=traits(input,metal.material());
            if(t!=null){
                hasTraits=true;totalAffinity+=t.affinity()*take;
                for(int bit=0;bit<6;bit++)if((t.flags()&(1<<bit))!=0)flags[bit]+=take;
            }
            if(input.work()>=0)prior=prior<0?input.work():Math.min(prior,input.work());
        }
        if(left!=0)return Optional.empty();
        int bits=0;
        for(int bit=0;bit<6;bit++)if(bit==1?flags[bit]>0:flags[bit]*2>=amount)bits|=1<<bit;
        return Optional.of(new MetalBatch(counts[0],counts[1],counts[2],grade(metal.material(),known?totalQuality/amount:-1),
                known&&hasTraits?new MaterialTraits(totalAffinity/amount/1000*1000,bits):null,prior,coldest,allConsumed));
    }
    /** Slots 0..2 metal/haft; slot 3 fuel; slot 4 hammer. Null represents empty. */
    public static Optional<Plan> plan(Settings s,Operation op,List<Input> slots,int level,long now){
        if(slots.size()!=5||level<0||now<0)return Optional.empty();
        Input a=slots.get(0),b=slots.get(1),c=slots.get(2),fuel=slots.get(3),tool=slots.get(4);
        int fuelHeat=fuel==null?0:s.fuels().getOrDefault(fuel.item(),0),fuelCount=fuel==null?0:fuel.count();
        // Smelt the first raw-metal stack from left to right. Other material slots
        // remain untouched; no need to move the next stack into Metal A.
        if(op==Operation.REFINE){
            if(tool!=null)return Optional.empty();
            for(int i=0;i<3;i++){
                Input input=slots.get(i);if(input==null)continue;
                var raw=RAW.get(input.item());if(raw==null)continue;
                if(fuelHeat<refineHeat(raw.metal()))return Optional.empty();
                int per=raw.ingotsPerItem(),items=Math.min(input.count(),Math.min(MAX_SMELT_INGOTS/per,fuelCount/per));
                if(items<=0)return Optional.empty();
                int count=items*per,q=quality(input,raw.gradeMaterial()),w=work(s,op,level,null,input.work());
                return Optional.of(new Plan(op,raw.output(),count,
                        new Costs(i==0?items:0,i==1?items:0,i==2?items:0,count,0),
                        grade(raw.metal().material(),q<0?-1:Math.min(q,w)),traits(input,raw.gradeMaterial()),
                        w,null,null,null,-1));
            }
            return Optional.empty();
        }
        if(a==null)return Optional.empty();
        if(SmithingMetallurgy.OPERATIONS.containsKey(op)||op==Operation.HEAT_ONE&&stock(a.item()).filter(st->SmithingMetallurgy.component(st.form())).isPresent())
            return SmithingMetallurgy.plan(s,op,slots,level,now);
        if(op.station()==Station.FORGE){
            if(tool!=null)return Optional.empty();
            if(op==Operation.ALLOY)return alloy(s,slots,level,fuelHeat,fuelCount);
            var hot=PRODUCTS.get(a.item());
            if(hot!=null&&hot.form()==Form.WORKPIECE){
                if(b!=null||c!=null||op!=Operation.HEAT_ONE||a.count()!=1||a.workpiece()==null||fuelHeat<workHeat(hot.metal())+100)return Optional.empty();
                int cost=(a.workpiece().recipe().input()+1)/2;
                if(fuelCount<cost)return Optional.empty();
                var m=hot.metal();return Optional.of(new Plan(op,a.item(),1,new Costs(1,0,0,cost,0),
                        grade(m.material(),quality(a,m.material())),traits(a,m.material()),a.work(),
                        new Heat(Math.min(fuelHeat,workHeat(m)+400),now),null,null,-1,a.workpiece(),false));
            }
            if(op==Operation.COOL){
                if(b!=null||c!=null||hot==null||hot.form()!=Form.HOT||fuel!=null)return Optional.empty();
                int n=Math.min(3,a.count());var m=hot.metal();
                return Optional.of(new Plan(op,m.ingot(),n,new Costs(n,0,0,0,0),grade(m.material(),quality(a,m.material())),traits(a,m.material()),a.work(),null,null,null,-1));
            }
            // Scrap is an alloy ingredient, never directly convertible to netherite billets.
            var metal=hot!=null&&hot.form()==Form.HOT?hot.metal():INGOTS.get(a.item());
            int n=op==Operation.HEAT_ONE?1:op==Operation.HEAT_TWO?2:3;
            if(metal==null||a.item().equals("minecraft:netherite_scrap")||fuelCount<n||fuelHeat<workHeat(metal)+100)
                return Optional.empty();
            var batch=metalBatch(s,slots,metal,n,false,now).orElse(null);
            if(batch==null)return Optional.empty();
            return Optional.of(new Plan(op,metal.product(Form.HOT),n,batch.costs(n,0),batch.grade(),
                    batch.traits(),batch.priorWork(),new Heat(Math.min(fuelHeat,workHeat(metal)+400),now),null,null,-1));
        }
        if(fuel!=null)return Optional.empty();
        if(SmithingWork.workOperation(op)){
            Stock stock=PRODUCTS.get(a.item());
            if(stock==null||stock.form()!=Form.WORKPIECE||a.count()!=1||a.workpiece()==null||b!=null||c!=null||now<a.workpiece().readyAt())return Optional.empty();
            var state=a.workpiece();var metal=stock.metal();var g=grade(metal.material(),quality(a,metal.material()));var t=traits(a,metal.material());
            if(op==Operation.FINISH){
                if(!state.complete())return Optional.empty();
                int w=band(state.finish(s.workRules()),s);
                return Optional.of(new Plan(op,metal.product(state.recipe().form()),state.recipe().count(),
                        new Costs(1,0,0,0,0),g,t,w,null,null,null,-1));
            }
            return SmithingWork.change(s,op,state,metal,a.heat(),level,tool,now).map(change->
                    new Plan(op,a.item(),1,new Costs(1,0,0,0,change.wear()),g,t,change.state().ceiling(),change.heat(),null,null,-1,change.state(),true));
        }
        if(tool==null)return Optional.empty();
        Hammer h=s.hammers().get(tool.item());if(h==null||tool.maxDamage()<=0||tool.count()!=1)return Optional.empty();
        int wear=s.operations().get(op).wear()+(level<h.familiar()?h.extraWear():0);
        if(tool.maxDamage()-tool.damage()<wear)return Optional.empty();
        Stock stock=PRODUCTS.get(a.item());if(stock==null)return Optional.empty();
        var metal=stock.metal();int q=quality(a,metal.material()),w=work(s,op,level,h,a.work());var t=traits(a,metal.material());
        if(op==Operation.REPAIR){
            if(c!=null||!stock.form().equipment()||a.count()!=1||a.damage()<=0||a.maxDamage()<=0||b==null||!b.item().equals(metal.ingot()))return Optional.empty();
            int restored=Math.max(1,(int)((long)a.maxDamage()*s.repair()*(6000+clamp(level,1,100)*40)/100_000_000L));
            // Original stack is cloned by the adapter: no material/quality/component changes.
            return Optional.of(new Plan(op,a.item(),1,new Costs(1,1,0,0,wear),a.grade(),a.traits(),a.work(),null,null,null,Math.max(0,a.damage()-restored)));
        }
        if(op==Operation.ASSEMBLE){
            Form form=stock.form().assembled();
            if(c!=null||form==null||b==null)return Optional.empty();
            var wood=Woodworking.stock(b.item()).orElse(null);
            if(wood==null||wood.form()!=Woodworking.Form.HAFT)return Optional.empty();
            String timber=wood.species().material();var handle=new Handle(wood.species().id(),quality(b,timber),b.work(),traits(b,timber));
            return Optional.of(new Plan(op,metal.product(form),1,new Costs(1,1,0,0,wear),grade(metal.material(),q),t,w,null,handle,SmithingMetallurgy.apply(stats(metal,form,q,w,handle),a.treatment()),-1,null,false,new SmithingMetallurgy.Finish(a.treatment(),null,null,null,0)));
        }
        if(op.form()==null||stock.form()!=Form.HOT)return Optional.empty();
        var batch=metalBatch(s,slots,metal,op.input(),true,now).orElse(null);
        if(batch==null)return Optional.empty();
        // Starting a shape commits the complete mass and awards no XP.
        // The new piece cannot start hotter than the coldest billet consumed.
        int finish=work(s,op,level,h,batch.priorWork());
        var state=SmithingWork.start(op,s.workRules(),finish,now);
        return Optional.of(new Plan(op,metal.product(Form.WORKPIECE),1,batch.costs(0,wear),
                batch.grade(),batch.traits(),finish,batch.coldest(),null,null,-1,state,batch.allConsumed()));
    }
    private static Optional<Plan> alloy(Settings s,List<Input> slots,int level,int heat,int fuel){
        for(var recipe:SmithingCatalog.ALLOYS){
            var left=new HashMap<>(recipe.ingredients());int[] used=new int[3],flags=new int[6];
            int mass=0,sum=0,affinity=0,prior=-1,total=0,required=refineHeat(METALS.get(recipe.metal()));
            boolean valid=true,graded=true,hasTraits=false;
            for(int i=0;i<3;i++){
                Input x=slots.get(i);if(x==null)continue;
                Integer n=left.get(x.item());if(n==null||n==0){valid=false;break;}
                int take=Math.min(n,x.count());left.put(x.item(),n-take);used[i]=take;total+=take;
                var m=INGOTS.get(x.item());if(m==null)continue; // graphite is non-metal additive
                required=Math.max(required,refineHeat(m));
                mass+=take;int q=quality(x,m.material());
                if(q<0)graded=false;else sum+=q*take;
                var t=traits(x,m.material());
                if(t!=null){hasTraits=true;affinity+=t.affinity()*take;for(int bit=0;bit<6;bit++)if((t.flags()&(1<<bit))!=0)flags[bit]+=take;}
                if(x.work()>=0)prior=prior<0?x.work():Math.min(prior,x.work());
            }
            int cost=Math.max(1,(total+2)/3);if(!valid||mass==0||left.values().stream().anyMatch(n->n!=0)||heat<required||fuel<cost)continue;
            var m=METALS.get(recipe.metal());int w=work(s,Operation.ALLOY,level,null,prior),bits=0;
            for(int bit=0;bit<6;bit++)if(bit==1?flags[bit]>0:flags[bit]*2>=mass)bits|=1<<bit;
            return Optional.of(new Plan(Operation.ALLOY,m.ingot(),recipe.count(),new Costs(used[0],used[1],used[2],cost,0),
                    graded?grade(m.material(),band(Math.min(sum/mass,w),s)):null,
                    graded&&hasTraits?new MaterialTraits(affinity/mass/1000*1000,bits):null,w,null,null,null,-1));
        }
        return Optional.empty();
    }
}
