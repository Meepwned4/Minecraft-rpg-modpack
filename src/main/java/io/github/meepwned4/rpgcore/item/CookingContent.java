package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.CookingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.*;
import java.util.function.Supplier;

/** Functional kitchen station and ordinary edible, stackable recipe products. */
public final class CookingContent {
    private CookingContent(){}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("rpg_core");
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"rpg_core");
    public static final Supplier<MenuType<CookingMenu>> MENU=MENUS.register("cooking",()->new MenuType<>(CookingMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<? extends Block> STATION=BLOCKS.register("cooking_station",
            ()->new Kitchen(BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Supplier<? extends Item> STATION_ITEM=ITEMS.register("cooking_station",()->new BlockItem(STATION.get(),new Item.Properties()));
    private static final Map<Cooking.Recipe,Supplier<? extends Item>> PRODUCTS=new LinkedHashMap<>();
    static{
        for(var r:CookingCatalog.RECIPES)if(r.output().startsWith("rpg_core:")){
            PRODUCTS.put(r,ITEMS.register(r.output().substring(9),()->{
                var props=new Item.Properties();if(r.bowl()||r.bottle())props.stacksTo(1);
                if(r.edible())props.food(food(r,r.nutrition(),r.saturation()));
                return r.enchanted()?new EnchantedFoodItem(props,r):new Item(props);
            }));
        }
    }
    public static FoodProperties food(Cooking.Recipe recipe,int nutrition,int saturation){
        var b=new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation/10000f);
        if(recipe.bowl())b.usingConvertsTo(Items.BOWL);
        else if(recipe.bottle())b.usingConvertsTo(Items.GLASS_BOTTLE);
        return b.build();
    }
    public static void register(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);MENUS.register(bus);bus.addListener(CookingContent::tabs);}
    private static void tabs(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS))e.accept(STATION_ITEM.get());
        for(var entry:PRODUCTS.entrySet()){
            if(e.getTabKey().equals(entry.getKey().edible()?CreativeModeTabs.FOOD_AND_DRINKS:CreativeModeTabs.INGREDIENTS))e.accept(entry.getValue().get());
        }
    }
    private static final class Kitchen extends Block{
        Kitchen(Properties props){super(props);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide&&!player.isSpectator())player.openMenu(new SimpleMenuProvider(
                    (id,inv,actor)->new CookingMenu(id,inv,ContainerLevelAccess.create(level,pos)),Component.translatable("screen.rpg_core.cooking")));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
