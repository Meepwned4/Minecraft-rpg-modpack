package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import java.util.Optional;

public final class SmithingItems {
    private SmithingItems(){}
    private static final String KEY="rpg_core:smithing";
    private static CompoundTag record(ItemStack stack){
        var root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        var r=root.getCompound(KEY);
        return r.contains("version",Tag.TAG_INT)&&r.getInt("version")==Smithing.VERSION?r:new CompoundTag();
    }
    public static int workmanship(ItemStack stack){
        var r=record(stack);if(!r.contains("work",Tag.TAG_INT))return -1;
        int w=r.getInt("work");return w<0||w>Smithing.UNIT?-1:w;
    }
    public static Smithing.Heat heat(ItemStack stack){
        var r=record(stack);
        if(!r.contains("heat",Tag.TAG_INT)||!r.contains("tick",Tag.TAG_LONG))return null;
        try{return new Smithing.Heat(r.getInt("heat"),r.getLong("tick"));}catch(IllegalArgumentException e){return null;}
    }
    /** Strict schema; malformed, legacy or incomplete progress never creates usable work. */
    public static Optional<SmithingWork.State> workpiece(ItemStack stack){
        var r=record(stack).getCompound("workpiece");
        if(!r.contains("version",Tag.TAG_INT)||r.getInt("version")!=SmithingWork.VERSION||
                !r.contains("recipe",Tag.TAG_STRING)||!r.contains("ready",Tag.TAG_LONG))return Optional.empty();
        for(String field:new String[]{"tl","tw","ts","length","width","socket","face","last","heavy","defects","strain","hits","ceiling"})
            if(!r.contains(field,Tag.TAG_INT))return Optional.empty();
        if(r.getInt("heavy")<0||r.getInt("heavy")>1)return Optional.empty();
        try{
            return Optional.of(new SmithingWork.State(Smithing.Operation.valueOf(r.getString("recipe")),
                    new SmithingWork.Target(r.getInt("tl"),r.getInt("tw"),r.getInt("ts")),r.getInt("length"),r.getInt("width"),
                    r.getInt("socket"),r.getInt("face"),r.getInt("last"),r.getInt("heavy")==1,r.getInt("defects"),
                    r.getInt("strain"),r.getInt("hits"),r.getInt("ceiling"),r.getLong("ready")));
        }catch(IllegalArgumentException e){return Optional.empty();}
    }
    public static Optional<Smithing.Handle> handle(ItemStack stack){
        var r=record(stack).getCompound("handle");
        if(!r.contains("species",Tag.TAG_STRING)||!r.contains("quality",Tag.TAG_INT)||!r.contains("work",Tag.TAG_INT))return Optional.empty();
        try {
            var t=r.contains("affinity",Tag.TAG_INT)&&r.contains("flags",Tag.TAG_INT)?new MaterialTraits(r.getInt("affinity"),r.getInt("flags")):null;
            return Optional.of(new Smithing.Handle(r.getString("species"),r.getInt("quality"),r.getInt("work"),t));
        }catch(IllegalArgumentException e){return Optional.empty();}
    }
    public static SmithingMetallurgy.Treatment treatment(ItemStack stack){
        var r=record(stack);if(!r.contains("treatment",Tag.TAG_STRING))return SmithingMetallurgy.Treatment.FORGED;
        try{return SmithingMetallurgy.Treatment.valueOf(r.getString("treatment"));}
        catch(IllegalArgumentException malformed){return null;}
    }
    public static Optional<SmithingMetallurgy.CastState> cast(ItemStack stack){
        var r=record(stack).getCompound("casting");
        if(!r.contains("shape",Tag.TAG_STRING)||!r.contains("accelerated",Tag.TAG_BYTE))return Optional.empty();
        try{return Optional.of(new SmithingMetallurgy.CastState(Smithing.Operation.valueOf(r.getString("shape")),r.getBoolean("accelerated")));}
        catch(IllegalArgumentException malformed){return Optional.empty();}
    }
    public static Optional<SmithingMetallurgy.Protection> protection(ItemStack stack){
        var r=record(stack).getCompound("protection");
        for(String key:new String[]{"durability","armor","toughness","knockback","weight","mobility"})if(!r.contains(key,Tag.TAG_INT))return Optional.empty();
        try{return Optional.of(new SmithingMetallurgy.Protection(r.getInt("durability"),r.getInt("armor"),r.getInt("toughness"),r.getInt("knockback"),r.getInt("weight"),r.getInt("mobility")));}
        catch(IllegalArgumentException malformed){return Optional.empty();}
    }
    public static Smithing.Input input(ItemStack stack){
        if(stack.isEmpty()||stack.getCount()>99)return null;
        String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int w=Woodworking.stock(id).filter(s->s.form()==Woodworking.Form.HAFT||s.form()==Woodworking.Form.BOARD).isPresent()?WoodworkingItems.workmanship(stack):workmanship(stack);
        var t=treatment(stack);if(t==null)return null;
        try{return new Smithing.Input(id,stack.getCount(),MaterialQualityItems.read(stack).orElse(null),MaterialQualityItems.readTraits(stack).orElse(null),
                w,heat(stack),stack.getDamageValue(),stack.getMaxDamage(),workpiece(stack).orElse(null),t,cast(stack).orElse(null));}
        catch(IllegalArgumentException malformed){return null;}
    }
    public static ItemStack output(Smithing.Plan plan,ItemStack original){
        if(plan.repairDamage()>=0){var copy=original.copyWithCount(1);copy.setDamageValue(plan.repairDamage());return copy;}
        var stack=new ItemStack(SmithingContent.resolve(plan.item()),plan.count());
        if(plan.work()>=0||plan.heat()!=null||plan.handle()!=null||plan.workpiece()!=null||!plan.metallurgy().equals(SmithingMetallurgy.Finish.NONE))CustomData.update(DataComponents.CUSTOM_DATA,stack,root->{
            var r=new CompoundTag();r.putInt("version",Smithing.VERSION);
            if(plan.work()>=0)r.putInt("work",plan.work());
            if(plan.heat()!=null){r.putInt("heat",plan.heat().initial());r.putLong("tick",plan.heat().tick());}
            if(plan.handle()!=null){
                var h=plan.handle();var tag=new CompoundTag();tag.putString("species",h.species());tag.putInt("quality",h.quality());tag.putInt("work",h.work());
                if(h.traits()!=null){tag.putInt("affinity",h.traits().affinity());tag.putInt("flags",h.traits().flags());}
                r.put("handle",tag);
            }
            if(plan.workpiece()!=null){
                var w=plan.workpiece();var tag=new CompoundTag();tag.putInt("version",SmithingWork.VERSION);
                tag.putString("recipe",w.recipe().name());tag.putInt("tl",w.target().length());tag.putInt("tw",w.target().width());tag.putInt("ts",w.target().socket());
                tag.putInt("length",w.length());tag.putInt("width",w.width());tag.putInt("socket",w.socket());tag.putInt("face",w.face());
                tag.putInt("last",w.lastFace());tag.putInt("heavy",w.heavy()?1:0);tag.putInt("defects",w.defects());tag.putInt("strain",w.strain());
                tag.putInt("hits",w.hits());tag.putInt("ceiling",w.ceiling());tag.putLong("ready",w.readyAt());r.put("workpiece",tag);
            }
            var advanced=plan.metallurgy();
            if(advanced.treatment()!=SmithingMetallurgy.Treatment.FORGED)r.putString("treatment",advanced.treatment().name());
            if(advanced.cast()!=null){var cs=new CompoundTag();cs.putString("shape",advanced.cast().shape().name());cs.putBoolean("accelerated",advanced.cast().accelerated());r.put("casting",cs);}
            if(advanced.protection()!=null){var p=advanced.protection();var tag=new CompoundTag();
                tag.putInt("durability",p.durability());tag.putInt("armor",p.armor());tag.putInt("toughness",p.toughness());
                tag.putInt("knockback",p.knockback());tag.putInt("weight",p.weight());tag.putInt("mobility",p.speedPenalty());r.put("protection",tag);
            }
            root.put(KEY,r);
        });
        if(plan.grade()!=null)MaterialQualityItems.writeIfAbsent(stack,plan.grade(),plan.traits());
        if(plan.stats()!=null){
            var stock=Smithing.stock(plan.item()).orElseThrow();var stats=plan.stats();var tier=SmithingContent.tier(stock.metal(),stats);
            stack.set(DataComponents.MAX_DAMAGE,stats.durability());
            float rate=stats.rate()/100f-4;
            if(stock.form()==Smithing.Form.SWORD)stack.set(DataComponents.ATTRIBUTE_MODIFIERS,SwordItem.createAttributes(tier,0,rate));
            else {
                stack.set(DataComponents.ATTRIBUTE_MODIFIERS,DiggerItem.createAttributes(tier,0,rate));
                var tag=switch(stock.form()){case AXE->BlockTags.MINEABLE_WITH_AXE;case PICKAXE->BlockTags.MINEABLE_WITH_PICKAXE;
                    case SHOVEL->BlockTags.MINEABLE_WITH_SHOVEL;case HOE->BlockTags.MINEABLE_WITH_HOE;default->throw new IllegalArgumentException();};
                stack.set(DataComponents.TOOL,tier.createToolProperties(tag));
            }
        }
        if(plan.metallurgy().protection()!=null){
            var p=plan.metallurgy().protection();var form=Smithing.stock(plan.item()).orElseThrow().form();
            stack.set(DataComponents.MAX_DAMAGE,p.durability());
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS,SmithingContent.protectionAttributes(form,p));
        }
        return stack;
    }
}
