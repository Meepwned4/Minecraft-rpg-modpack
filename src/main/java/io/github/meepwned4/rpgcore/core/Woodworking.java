package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Independent, deterministic timber conversion and workmanship policy for player/NPC adapters. */
public final class Woodworking {
    private Woodworking() {}
    public static final String TRACK = "rpg_core:woodworking";
    public static final int UNIT = 10000, DATA_VERSION = 1;
    public static final List<String> TOOLS = List.of("rpg_core:flint_woodworking_kit", "rpg_core:bronze_woodworking_kit",
            "rpg_core:iron_woodworking_kit", "rpg_core:steel_woodworking_kit");

    // Abstract wood mass units; every operation is irreversible or conserves mass.
    public enum Form {
        LOG("log", 8), PLANK("planks", 2), BOARD("sawn_board", 2),
        BEAM("squared_beam", 6), HAFT("tool_haft", 2), SHAFT("shaft", 1),
        STAVE("bow_stave", 4), STAFF("staff_blank", 4), FITTINGS("carved_fitting", 1), BOW("bow", 4);
        private final String suffix; private final int mass;
        Form(String suffix, int mass) { this.suffix = suffix; this.mass = mass; }
        public String suffix() { return suffix; }
        public int mass() { return mass; }
    }
    public static final List<Form> PRODUCTS = List.of(Form.BOARD, Form.BEAM, Form.HAFT, Form.SHAFT,
            Form.STAVE, Form.STAFF, Form.FITTINGS, Form.BOW);

    /** Standard stock identity is separate from mutable site quality or a particular woodcutter. */
    public record Species(String id, int hardness, int flexibility, int density,
                          MaterialProperties.Properties properties) {
        public Species {
            if (!Forestry.ALL_SPECIES.contains(id) || hardness < 0 || hardness > 10 || flexibility < 0 || flexibility > 10
                    || density < 0 || density > 10) throw new IllegalArgumentException("Invalid stock species");
            Objects.requireNonNull(properties);
        }
        public String material() { return "rpg_core:" + id + "_timber"; }
        public String product(Form form) {
            if (!PRODUCTS.contains(form)) throw new IllegalArgumentException("Not a woodworking product");
            return "rpg_core:" + id + "_" + form.suffix();
        }
    }
    public record Stock(Species species, Form form) {}
    public static final List<Species> SPECIES = species();
    private static List<Species> species() {
        List<Species> list = new ArrayList<>();
        // The shipped vanilla forestry profile, plus intrinsic magical species profiles.
        int[][] ordinary = {{6,6,6},{4,7,4},{5,7,5},{6,5,6},{8,4,7},{8,4,8},{7,5,7},{6,7,5},{7,4,7},{5,8,5}};
        for (int i = 0; i < Forestry.VANILLA_SPECIES.size(); i++) {
            String id = Forestry.VANILLA_SPECIES.get(i);
            int[] a = ordinary[i];
            list.add(new Species(id,a[0],a[1],a[2],new MaterialProperties.Properties(
                    a[0], Math.min(10, (a[0]+a[1]+1)/2), a[2], i >= 8 ? 9 : 3,0,0,0)));
        }
        for (var tree : MagicTreeCatalog.TREES) {
            String[] rule = tree.rule().split(" ");
            list.add(new Species(tree.id(),Integer.parseInt(rule[3]),Integer.parseInt(rule[4]),Integer.parseInt(rule[5]),tree.properties()));
        }
        return List.copyOf(list);
    }
    private static final Map<String, Stock> ITEMS = items();
    private static Map<String,Stock> items() {
        Map<String,Stock> map = new HashMap<>();
        for (var species : SPECIES) {
            boolean vanilla = Forestry.VANILLA_SPECIES.contains(species.id());
            String namespace = vanilla ? "minecraft:" : "rpg_core:";
            boolean fungus = species.id().equals("crimson") || species.id().equals("warped");
            for (String suffix : fungus ? List.of("_stem", "_hyphae") : List.of("_log", "_wood"))
                for (String prefix : List.of("", "stripped_"))
                    map.put(namespace+prefix+species.id()+suffix, new Stock(species,Form.LOG));
            map.put(namespace+species.id()+"_planks",new Stock(species,Form.PLANK));
            for (Form form : PRODUCTS) map.put(species.product(form),new Stock(species,form));
        }
        return Map.copyOf(map);
    }
    public static Optional<Stock> stock(String id) { return Optional.ofNullable(id == null ? null : ITEMS.get(id)); }
    public static Optional<MaterialProperties.Properties> propertiesForItem(String id) {
        return stock(id).map(s -> s.species().properties());
    }

    // Stable order is the menu button protocol. The client sends only an operation index.
    public enum Operation {
        SAW("Saw boards", Form.BOARD,4,0,"saw_timber",Form.LOG),
        SQUARE("Square beam",Form.BEAM,1,0,"square_timber",Form.LOG),
        HAFT("Shape haft",Form.HAFT,1,0,"shape_wood",Form.BOARD,Form.PLANK),
        SHAFT("Cut shafts",Form.SHAFT,2,0,"shape_wood",Form.BOARD,Form.PLANK),
        STAVE("Cut bow stave",Form.STAVE,1,0,"shape_wood",Form.BEAM),
        STAFF("Shape staff",Form.STAFF,1,0,"shape_wood",Form.BEAM),
        FITTINGS("Carve fittings",Form.FITTINGS,2,0,"carve_wood",Form.BOARD,Form.PLANK),
        BOW("String bow",Form.BOW,1,3,"assemble_wooden_bow",Form.STAVE);
        private final String label, action; private final Form output;
        private final int count, string; private final Set<Form> input;
        Operation(String label,Form output,int count,int string,String action,Form... input) {
            this.label=label;this.output=output;this.count=count;this.string=string;this.action="rpg_core:"+action;
            this.input=Set.of(input);
            if (this.input.stream().anyMatch(f -> f.mass() < output.mass()*count || f == output))
                throw new IllegalArgumentException("Invalid conversion mass");
        }
        public String label() { return label; }
        public String action() { return action; }
        public Form output() { return output; }
        public int count() { return count; }
        public int string() { return string; }
        public Set<Form> inputs() { return input; }
        public static Optional<Operation> button(int index) {
            return index < 0 || index >= values().length ? Optional.empty() : Optional.of(values()[index]);
        }
    }
    public static final Set<String> ACTIONS = Set.of("rpg_core:saw_timber","rpg_core:square_timber","rpg_core:shape_wood",
            "rpg_core:carve_wood","rpg_core:assemble_wooden_bow");
    public static boolean acceptsStock(String id) {
        return stock(id).map(s -> Arrays.stream(Operation.values()).anyMatch(op -> op.inputs().contains(s.form()))).orElse(false);
    }

    public record Tool(int familiar, int ceiling, int extraWear) {
        public Tool {
            if (familiar < 1 || familiar > 100 || ceiling < 0 || ceiling > UNIT || extraWear < 0 || extraWear > 2)
                throw new IllegalArgumentException("Invalid woodworking tool");
        }
    }
    public record RecipeBalance(int difficulty, int wear) {
        public RecipeBalance {
            if (difficulty < 0 || difficulty > 5000 || wear < 1 || wear > 3) throw new IllegalArgumentException("Invalid operation balance");
        }
    }
    public record Settings(int noviceCeiling, int band, int unfamiliarPenalty, Map<String,Tool> tools,
                           Map<Operation,RecipeBalance> operations) {
        public Settings {
            if (noviceCeiling < 0 || noviceCeiling > UNIT || band < 100 || band > 2500 || UNIT%band!=0
                    || unfamiliarPenalty < 0 || unfamiliarPenalty > 5000) throw new IllegalArgumentException("Invalid woodworking settings");
            tools=Map.copyOf(tools); operations=Map.copyOf(operations);
            if (!tools.keySet().equals(Set.copyOf(TOOLS)) || !operations.keySet().equals(Set.of(Operation.values())))
                throw new IllegalArgumentException("Missing/unknown woodworking entry");
        }
        public static Settings parse(Reader source) throws IOException {
            var in = new BufferedReader(source);
            boolean version=false; Integer novice=null,band=null,penalty=null; int line=0;
            Map<String,Tool> tools=new LinkedHashMap<>(); Map<Operation,RecipeBalance> operations=new EnumMap<>(Operation.class);
            for(String raw; (raw=in.readLine())!=null;) {
                line++;
                String clean=raw.split("#",2)[0].strip();
                if(clean.isEmpty()) continue;
                String[] f=clean.split("\\s+");
                try {
                    if(!version) {
                        if(!clean.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                        version=true;continue;
                    }
                    switch(f[0]) {
                        case "novice" -> { if(novice!=null||f.length!=2) throw new IllegalArgumentException(); novice=Integer.parseInt(f[1]); }
                        case "band" -> { if(band!=null||f.length!=2) throw new IllegalArgumentException(); band=Integer.parseInt(f[1]); }
                        case "unfamiliar" -> { if(penalty!=null||f.length!=2) throw new IllegalArgumentException(); penalty=Integer.parseInt(f[1]); }
                        case "tool" -> {
                            if(f.length!=5||!TOOLS.contains(f[1])||tools.putIfAbsent(f[1],new Tool(Integer.parseInt(f[2]),Integer.parseInt(f[3]),Integer.parseInt(f[4])))!=null)
                                throw new IllegalArgumentException();
                        }
                        case "operation" -> {
                            if(f.length!=4||operations.putIfAbsent(Operation.valueOf(f[1]),new RecipeBalance(Integer.parseInt(f[2]),Integer.parseInt(f[3])))!=null)
                                throw new IllegalArgumentException();
                        }
                        default -> throw new IllegalArgumentException("Unknown directive");
                    }
                } catch(IllegalArgumentException e) { throw new IOException("Invalid woodworking rules at line "+line,e); }
            }
            if(!version||novice==null||band==null||penalty==null) throw new IOException("Missing woodworking settings");
            try {return new Settings(novice,band,penalty,tools,operations);}
            catch(IllegalArgumentException e){throw new IOException("Invalid woodworking settings",e);}
        }
    }

    /** Server-observed stock, not a network request. -1 means no prior workmanship record. */
    public record Input(String item, int count, MaterialQuality.Value grade, MaterialTraits traits, int priorWorkmanship) {
        public Input {
            Ids.require(item);
            if (count < 1 || count > 99 || priorWorkmanship < -1 || priorWorkmanship > UNIT)
                throw new IllegalArgumentException("Invalid input");
        }
    }
    public record Result(Operation operation, Stock stock, String item, int count, int wear, int workmanship,
                         MaterialQuality.Value grade, MaterialTraits traits, int durability) {}

    /** No XP, item mutation, RNG or Minecraft dependency. The adapter must commit the whole operation. */
    public static Optional<Result> plan(Settings settings, Track.Progress progress, Input input, String tool,
                                        int remainingDurability, int stringCount, Operation op) {
        Objects.requireNonNull(settings); Objects.requireNonNull(input); Objects.requireNonNull(op);
        Stock stock=ITEMS.get(input.item());
        Tool kit=tool==null?null:settings.tools().get(tool);
        if (stock==null || !op.inputs().contains(stock.form()) || kit==null || stringCount<op.string()) return Optional.empty();
        RecipeBalance recipe=settings.operations().get(op);
        if (progress!=null && (!TRACK.equals(progress.id())||progress.kind()!=Track.Kind.SKILL)) return Optional.empty();
        int level=progress==null?1:progress.level();
        int mastery=progress==null?0:(level-1)*UNIT/(progress.maxLevel()-1);
        // Familiarity scales to the configured track cap, just as the existing tool profiles do.
        int familiar=progress==null?kit.familiar():1+(kit.familiar()-1)*(progress.maxLevel()-1)/99;
        int remaining=Math.max(0,familiar-level);
        int penalty=familiar<=1?0:settings.unfamiliarPenalty()*remaining/(familiar-1);
        int wear=recipe.wear()+(remaining>0?kit.extraWear():0);
        if(remainingDurability<wear) return Optional.empty();
        int ceiling=settings.noviceCeiling()+(UNIT-settings.noviceCeiling())*mastery/UNIT;
        // Difficulty shrinks away with mastery; kit precision remains an upper bound.
        ceiling-=recipe.difficulty()*(UNIT-mastery)/UNIT;
        ceiling=Math.clamp(ceiling-penalty,0,kit.ceiling());
        int workmanship=ceiling/settings.band()*settings.band();
        if(input.priorWorkmanship()>=0) workmanship=Math.min(workmanship,input.priorWorkmanship())/settings.band()*settings.band();
        // Never fabricate a raw-material grade or transfer foreign material metadata.
        boolean valid=input.grade()!=null&&stock.species().material().equals(input.grade().material());
        MaterialQuality.Value grade=valid?new MaterialQuality.Value(stock.species().material(),
                Math.min(input.grade().quality(),workmanship)/settings.band()*settings.band()):null;
        MaterialTraits traits=valid?input.traits():null;
        int durability=op.output()==Form.BOW?bowDurability(stock.species(),grade,workmanship):0;
        return Optional.of(new Result(op,stock,stock.species().product(op.output()),op.count(),wear,workmanship,grade,traits,durability));
    }
    /** Flexibility and toughness matter more for bows than density or arcane affinity. */
    public static int bowDurability(Species species, MaterialQuality.Value grade, int workmanship) {
        if(workmanship<0||workmanship>UNIT) throw new IllegalArgumentException("Invalid workmanship");
        int raw=grade!=null&&species.material().equals(grade.material())?grade.quality():0;
        int base=200+45*species.flexibility()+20*species.properties().toughness()-8*species.density();
        return base*(5000+raw*3/10+workmanship*2/10)/UNIT;
    }
    /** A result never displaces an existing incompatible or overfull output. */
    public static boolean canFit(int existing, int added, int capacity, boolean sameStack) {
        return existing>=0&&added>0&&capacity>0&&existing<=capacity&&added<=capacity-existing&&(existing==0||sameStack);
    }
}
