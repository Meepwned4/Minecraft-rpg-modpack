package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Server-independent recipe allocation, ingredient quality, fuel, meal properties and job planning. */
public final class Cooking {
    public static final String TRACK="rpg_core:cooking";
    public static final int INPUTS=5, FUEL=5, OUTPUT=6, REMAINDER=7, SLOTS=8, UNIT=10000, DATA_VERSION=1;
    private Cooking(){}
    public enum Method {
        PREPARE("Prepare","prepare_food"), MIX("Assemble","mix_food"), BAKE("Bake","bake_food"),
        SIMMER("Simmer","simmer_food"), ROAST("Roast / fry","roast_food");
        private final String label, action;
        Method(String label,String action){this.label=label;this.action="rpg_core:"+action;}
        public String label(){return label;}
        public String action(){return action;}
        public boolean heated(){return this==BAKE||this==SIMMER||this==ROAST;}
    }
    public static final Set<String> ACTIONS=Set.of(Method.PREPARE.action(),Method.MIX.action(),Method.BAKE.action(),Method.SIMMER.action(),Method.ROAST.action());
    public record Settings(boolean enabled,int ungradedQuality,int baseQuality,int ingredientWeight,int skillWeight,int saturationBonus,int nutritionBonus){
        public Settings{
            if(ungradedQuality<0||ungradedQuality>UNIT||baseQuality<0||ingredientWeight<0||skillWeight<0
                    ||(long)baseQuality+ingredientWeight+skillWeight>UNIT||saturationBonus<0||saturationBonus>5000
                    ||nutritionBonus<0||nutritionBonus>2)throw new IllegalArgumentException("Invalid cooking settings");
        }
        public static Settings defaults(){return new Settings(true,5000,1000,5500,3500,3000,1);}
        public static Settings parse(Reader reader)throws IOException{
            var values=new LinkedHashMap<String,String>();boolean version=false;var lines=new BufferedReader(reader);
            for(String line;(line=lines.readLine())!=null;){
                line=line.split("#",2)[0].strip();if(line.isEmpty())continue;
                if(!version){if(!line.equals("version 1"))throw new IOException("Expected cooking version 1");version=true;continue;}
                var f=line.split("\\s+");if(f.length!=2||values.putIfAbsent(f[0],f[1])!=null)throw new IOException("Invalid cooking rule");
            }
            if(!version||!values.keySet().equals(Set.of("enabled","ungraded_quality","base_quality","ingredient_weight","skill_weight","saturation_bonus","nutrition_bonus")))
                throw new IOException("Missing/unknown cooking rules");
            try{
                String enabled=values.get("enabled");if(!enabled.equals("true")&&!enabled.equals("false"))throw new IllegalArgumentException();
                return new Settings(Boolean.parseBoolean(enabled),Integer.parseInt(values.get("ungraded_quality")),Integer.parseInt(values.get("base_quality")),
                        Integer.parseInt(values.get("ingredient_weight")),Integer.parseInt(values.get("skill_weight")),
                        Integer.parseInt(values.get("saturation_bonus")),Integer.parseInt(values.get("nutrition_bonus")));
            }catch(IllegalArgumentException e){throw new IOException("Invalid cooking settings",e);}
        }
    }
    public record Ingredient(String label,List<String> ids,int count,boolean grade){
        public Ingredient {
            Objects.requireNonNull(label);ids=List.copyOf(ids);
            if(label.isBlank()||ids.isEmpty()||ids.size()>64||new HashSet<>(ids).size()!=ids.size()||count<1||count>8)throw new IllegalArgumentException("Invalid ingredient");
            ids.forEach(Ids::require);
        }
        public boolean accepts(String id){return ids.contains(id);}
    }
    public record Recipe(String id,String label,Method method,String output,int count,int nutrition,int saturation,int heat,int difficulty,
                         List<Ingredient> ingredients,boolean bowl,String remainder,boolean bottle,List<EnchantedCuisine.Infusion> magic){
        public Recipe(String id,String label,Method method,String output,int count,int nutrition,int saturation,int heat,int difficulty,
                      List<Ingredient> ingredients,boolean bowl,String remainder){
            this(id,label,method,output,count,nutrition,saturation,heat,difficulty,ingredients,bowl,remainder,false,List.of());
        }
        public Recipe{
            Ids.require(id);Ids.require(output);Objects.requireNonNull(label);Objects.requireNonNull(method);ingredients=List.copyOf(ingredients);magic=List.copyOf(magic);
            if(label.isBlank()||count<1||count>8||nutrition<0||nutrition>18||saturation<0||saturation>10000||difficulty<0||difficulty>3000
                    ||ingredients.isEmpty()||ingredients.size()>INPUTS||heat<0||heat>8||method.heated()!=(heat>0)
                    ||(nutrition==0&&(saturation!=0||bowl||bottle||!magic.isEmpty()))||(bowl&&bottle)||magic.size()>2)throw new IllegalArgumentException("Invalid cooking recipe");
            if(ingredients.stream().anyMatch(i->i.accepts(output)))throw new IllegalArgumentException("Recipe uses its own output");
            int bowls=ingredients.stream().filter(i->i.ids().equals(List.of("minecraft:bowl"))).mapToInt(Ingredient::count).sum();
            if(bowl?(bowls!=count):bowls!=0)throw new IllegalArgumentException("Invalid bowl cost");
            int bottles=ingredients.stream().filter(i->i.ids().equals(List.of("minecraft:glass_bottle"))).mapToInt(Ingredient::count).sum();
            if(bottle?(bottles!=count):bottles!=0)throw new IllegalArgumentException("Invalid bottle cost");
            if((bowl||bottle)&&count!=1)throw new IllegalArgumentException("Served meals cannot be stacked in a batch");
            if(!magic.isEmpty()&&!output.startsWith("rpg_core:"))throw new IllegalArgumentException("Magic requires a custom meal");
            var kinds=new HashSet<EnchantedCuisine.Kind>();
            for(var infusion:magic){
                if(!kinds.add(infusion.kind())||ingredients.stream().noneMatch(i->i.grade()&&i.ids().equals(List.of(infusion.kind().reagent()))))
                    throw new IllegalArgumentException("Magic infusion requires its distinct graded reagent");
            }
            for(var input:ingredients)for(String item:input.ids())
                for(var kind:EnchantedCuisine.Kind.values())if(item.equals(kind.reagent())&&!kinds.contains(kind))
                    throw new IllegalArgumentException("Raw magical crop has no matching infusion");

            Set<String> returned=new HashSet<>();int containers=0;
            for(var i:ingredients)for(String name:i.ids()){
                String empty=container(name);
                if(empty!=null){
                    if(i.ids().size()!=1)throw new IllegalArgumentException("Container alternative not supported");
                    returned.add(empty);containers+=i.count();
                }
            }
            if(returned.size()>1||containers>8||(remainder==null?!returned.isEmpty():!returned.equals(Set.of(remainder))))
                throw new IllegalArgumentException("Invalid cooking container return");
        }
        public boolean edible(){return nutrition>0;}
        public boolean enchanted(){return !magic.isEmpty();}
        public int remainderCount(){
            return ingredients.stream().filter(i->i.ids().size()==1&&container(i.ids().getFirst())!=null).mapToInt(Ingredient::count).sum();
        }
    }
    public static String container(String id){return switch(id){case "minecraft:water_bucket","minecraft:milk_bucket"->"minecraft:bucket";case "minecraft:honey_bottle"->"minecraft:glass_bottle";default->null;};}
    public record Input(String item,int count,int quality){
        public Input{
            Ids.require(item);
            if(count<1||count>99||quality< -1||quality>UNIT)throw new IllegalArgumentException("Invalid cooking input");
        }
    }
    public record Batch(String recipe,int quality,int nutrition,int saturation){
        public Batch{
            Ids.require(recipe);
            if(quality<0||quality>UNIT||nutrition<0||nutrition>20||saturation<0||saturation>15000||nutrition==0&&saturation!=0)
                throw new IllegalArgumentException("Invalid cooking batch");
        }
        public MaterialQuality.Grade grade(){return new MaterialQuality.Value(recipe,quality).grade();}
    }
    public record Plan(Recipe recipe,List<Integer> consumed,int fuel,Batch batch){
        public Plan {
            Objects.requireNonNull(recipe);Objects.requireNonNull(batch);consumed=List.copyOf(consumed);
            if(consumed.size()!=INPUTS||consumed.stream().anyMatch(i->i<0||i>99)||fuel<0||fuel>8||!batch.recipe().equals(recipe.id()))
                throw new IllegalArgumentException("Invalid cooking plan");
        }
    }
    public enum Status { READY, DISABLED, MISSING_INGREDIENTS, NEED_FUEL, OUTPUT_BLOCKED, RETURN_BLOCKED, UNAVAILABLE }
    public record Decision(Status status,Plan plan){
        public Decision{Objects.requireNonNull(status);if((status==Status.READY)!=(plan!=null))throw new IllegalArgumentException("Invalid cooking decision");}
        public static Decision blocked(Status s){return new Decision(s,null);}
    }
    public static boolean enabled(Rules rules,Settings settings,Method method){
        var track=rules.tracks().get(TRACK);
        return settings.enabled()&&track!=null&&track.kind()==Track.Kind.SKILL&&rules.hasAction(method.action())&&rules.awardsFor(method.action()).containsKey(TRACK);
    }
    public static int mastery(Track.Progress p){
        return p==null||p.kind()!=Track.Kind.SKILL||!p.id().equals(TRACK)||p.maxLevel()<2||p.level()<1||p.level()>p.maxLevel()?0:(p.level()-1)*UNIT/(p.maxLevel()-1);
    }
    private static int quality(Settings s,Input input){return input.quality()<0?s.ungradedQuality():input.quality();}
    public static int fuelPower(String id){
        if(id==null)return 0;
        if(id.equals("minecraft:stick"))return 1;
        if(id.equals("minecraft:coal")||id.equals("minecraft:charcoal"))return 4;
        if(id.equals("minecraft:blaze_rod"))return 6;
        var stock=Woodworking.stock(id).orElse(null);
        if(stock!=null&&!stock.species().id().equals("warped")&&!stock.species().id().equals("crimson")){
            if(stock.form()==Woodworking.Form.PLANK||stock.form()==Woodworking.Form.BOARD)return 2;
        }
        if(id.equals("minecraft:bamboo_planks"))return 2;
        return 0;
    }
    public static int fuelCount(Recipe recipe,Input fuel){
        if(recipe.heat()==0)return 0;
        if(fuel==null)return -1;int power=fuelPower(fuel.item());if(power<=0)return -1;
        int count=(recipe.heat()+power-1)/power;return fuel.count()>=count?count:-1;
    }
    private record Allocation(List<Integer> used,int ingredientQuality){}
    /** Small deterministic capacitated network: permits split stacks and resolves overlapping
     * ingredient alternatives without consuming any unit twice or relying on slot order for validity. */
    private static Optional<Allocation> allocate(Settings s,Recipe recipe,List<Input> inputs){
        if(inputs.size()!=INPUTS)return Optional.empty();
        int needs=recipe.ingredients().size(),sink=1+INPUTS+needs,n=sink+1;
        int[][] cap=new int[n][n],flow=new int[n][n];int requested=0;
        for(int j=0;j<needs;j++){int amount=recipe.ingredients().get(j).count();cap[1+INPUTS+j][sink]=amount;requested+=amount;}
        for(int i=0;i<INPUTS;i++){
            var input=inputs.get(i);if(input==null)continue;cap[0][1+i]=input.count();
            for(int j=0;j<needs;j++)if(recipe.ingredients().get(j).accepts(input.item()))cap[1+i][1+INPUTS+j]=input.count();
        }
        int sent=0;
        while(sent<requested){
            int[] prior=new int[n];Arrays.fill(prior,-1);prior[0]=0;var queue=new ArrayDeque<Integer>();queue.add(0);
            while(!queue.isEmpty()&&prior[sink]<0){
                int u=queue.remove();
                for(int v=1;v<n;v++)if(prior[v]<0&&cap[u][v]-flow[u][v]>0){prior[v]=u;queue.add(v);}
            }
            if(prior[sink]<0)return Optional.empty();
            int add=requested-sent;
            for(int v=sink;v!=0;v=prior[v])add=Math.min(add,cap[prior[v]][v]-flow[prior[v]][v]);
            for(int v=sink;v!=0;v=prior[v]){int u=prior[v];flow[u][v]+=add;flow[v][u]-=add;}sent+=add;
        }
        List<Integer> used=new ArrayList<>();int weight=0,sum=0;
        for(int i=0;i<INPUTS;i++){
            used.add(flow[0][1+i]);
            for(int j=0;j<needs;j++){int amount=flow[1+i][1+INPUTS+j];if(amount>0&&recipe.ingredients().get(j).grade()){
                weight+=amount;sum+=amount*quality(s,inputs.get(i));
            }}
        }
        return Optional.of(new Allocation(used,weight==0?s.ungradedQuality():sum/weight));
    }
    public static Decision advise(Settings s,Track.Progress progress,Recipe recipe,List<Input> inputs,Input fuel){
        if(!s.enabled()||progress==null||progress.kind()!=Track.Kind.SKILL||!progress.id().equals(TRACK)||progress.maxLevel()<2||progress.level()<1||progress.level()>progress.maxLevel())return Decision.blocked(Status.DISABLED);
        var a=allocate(s,recipe,inputs);if(a.isEmpty())return Decision.blocked(Status.MISSING_INGREDIENTS);
        int cost=fuelCount(recipe,fuel);if(cost<0)return Decision.blocked(Status.NEED_FUEL);
        int skill=mastery(progress);
        int q=Farming.quantize(s.baseQuality()+a.get().ingredientQuality()*s.ingredientWeight()/UNIT+skill*s.skillWeight()/UNIT
                -recipe.difficulty()*(UNIT-skill)/UNIT);
        int nutrition=recipe.edible()?recipe.nutrition()+(q*s.nutritionBonus()+UNIT/2)/UNIT:0;
        int sat=recipe.edible()?recipe.saturation()+q*s.saturationBonus()/UNIT:0;
        return new Decision(Status.READY,new Plan(recipe,a.get().used(),cost,new Batch(recipe.id(),q,nutrition,sat)));
    }
    public static boolean fits(int existing,int produced,int max,boolean compatible){
        return existing>=0&&produced>0&&max>0&&compatible&&existing<=max&&produced<=max-existing;
    }
}
