package io.github.meepwned4.rpgcore.item;

import com.mojang.serialization.MapCodec;
import io.github.meepwned4.rpgcore.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.*;
import java.util.function.Supplier;

/** Renewable, native age-state crops and world-generated wild seed sources. */
public final class FarmingContent {
    private FarmingContent(){}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("rpg_core");
    private static final Map<String,Supplier<? extends Item>> SEEDS=new LinkedHashMap<>(),PRODUCE=new LinkedHashMap<>();
    public static final Supplier<? extends Item> COMPOST=ITEMS.registerSimpleItem("farm_compost");
    public static final Supplier<? extends Item> SOIL_TESTER=ITEMS.registerSimpleItem("soil_tester");
    static {
        for(var crop:FarmCustomCatalog.CROPS){
            String name=crop.id().substring(9);
            var block=BLOCKS.register(name+"_crop",()->new CultivatedCrop(crop.id(),BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
            BLOCKS.register(name+"_wild",()->new WildPlant(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
            SEEDS.put(crop.id(),ITEMS.register(name+"_seeds",()->new ItemNameBlockItem(block.get(),new Item.Properties())));
            PRODUCE.put(crop.id(),ITEMS.register(name,()->{
                var properties=new Item.Properties();
                if(crop.nutrition()>0)properties.food(new FoodProperties.Builder().nutrition(crop.nutrition()).saturationModifier(.25f).build());
                return new Item(properties);
            }));
        }
    }
    public static Item item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));}
    public static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
    public static void register(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);bus.addListener(FarmingContent::tabs);}
    private static void tabs(BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey().equals(CreativeModeTabs.NATURAL_BLOCKS))SEEDS.values().forEach(s->event.accept(s.get()));
        if(event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)){
            PRODUCE.values().forEach(s->event.accept(s.get()));event.accept(COMPOST.get());
        }
        if(event.getTabKey().equals(CreativeModeTabs.FOOD_AND_DRINKS))
            FarmCustomCatalog.CROPS.stream().filter(c->c.nutrition()>0).forEach(c->event.accept(PRODUCE.get(c.id()).get()));
        if(event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES))event.accept(SOIL_TESTER.get());
    }
    private static final class CultivatedCrop extends CropBlock{
        private final String crop;
        CultivatedCrop(String crop,Properties props){super(props);this.crop=crop;}
        @Override protected ItemLike getBaseSeedId(){return SEEDS.get(crop).get();}
    }
    private static final class WildPlant extends BushBlock{
        private static final MapCodec<WildPlant> CODEC=simpleCodec(WildPlant::new);
        WildPlant(Properties props){super(props);}
        @Override protected MapCodec<? extends BushBlock> codec(){return CODEC;}
    }
}
