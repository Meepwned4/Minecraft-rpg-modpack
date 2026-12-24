package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.AlchemyMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.*;
import java.util.function.Supplier;

/** Genuine PotionItem and SplashPotionItem variants, using native effect application and projectile impact. */
public final class AlchemyContent {
    private AlchemyContent(){}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("rpg_core");
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"rpg_core");
    public static final Supplier<MenuType<AlchemyMenu>> MENU=MENUS.register("alchemy",()->new MenuType<>(AlchemyMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<? extends Block> TABLE=BLOCKS.register("alchemy_table",
            ()->new Table(BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final Supplier<? extends Item> TABLE_ITEM=ITEMS.register("alchemy_table",()->new BlockItem(TABLE.get(),new Item.Properties()));
    private static final List<Supplier<? extends Item>> PRODUCTS=new ArrayList<>();
    static{
        for(var r:AlchemyCatalog.RECIPES)PRODUCTS.add(ITEMS.register(r.id().substring(9),()->{
            var properties=new Item.Properties().stacksTo(1).component(DataComponents.POTION_CONTENTS,AlchemyItems.contents(r,0));
            return r.splash()?new Splash(properties):new Drink(properties);
        }));
    }
    public static void register(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);MENUS.register(bus);bus.addListener(AlchemyContent::tabs);}
    private static void tabs(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS))e.accept(TABLE_ITEM.get());
        if(e.getTabKey().equals(CreativeModeTabs.FOOD_AND_DRINKS))PRODUCTS.forEach(x->e.accept(x.get()));
    }
    private static final class Table extends Block{
        Table(Properties props){super(props);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide&&!player.isSpectator())player.openMenu(new SimpleMenuProvider(
                    (menuId,inv,actor)->new AlchemyMenu(menuId,inv,ContainerLevelAccess.create(level,pos)),Component.translatable("screen.rpg_core.alchemy")));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
    private static final class Drink extends PotionItem{
        Drink(Properties props){super(props);}
        @Override public String getDescriptionId(ItemStack stack){return getDescriptionId();}
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity consumer){
            // Vanilla performs the actual saved effects, use animation, sound, player statistics and player bottle return.
            int before=stack.getCount();
            ItemStack result=super.finishUsingItem(stack,level,consumer);
            // Some native mob consumers handle the container themselves. Our unstackable potion
            // guarantees one consumed bottle and one returned empty bottle without applying effects twice.
            if(!level.isClientSide&&!(consumer instanceof Player)&&before==1){
                if(result.is(this)&&stack.getCount()==before){stack.shrink(1);return new ItemStack(Items.GLASS_BOTTLE);}
                if(result.isEmpty())return new ItemStack(Items.GLASS_BOTTLE);
            }
            return result;
        }
    }
    private static final class Splash extends SplashPotionItem{
        Splash(Properties props){super(props);}
        @Override public String getDescriptionId(ItemStack stack){return getDescriptionId();}
    }
}
