package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.HerbalMenu;
import io.github.meepwned4.rpgcore.server.HerbalismActions;
import net.minecraft.core.BlockPos;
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

public final class HerbalContent {
    private HerbalContent(){}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("rpg_core");
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"rpg_core");
    public static final Supplier<MenuType<HerbalMenu>> MENU=MENUS.register("herbalism",()->new MenuType<>(HerbalMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<? extends Block> TABLE=BLOCKS.register("herbalist_table",()->new Table(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE)));
    public static final Supplier<? extends Item> TABLE_ITEM=ITEMS.register("herbalist_table",()->new BlockItem(TABLE.get(),new Item.Properties()));
    public static final Supplier<? extends Item> GUIDE=ITEMS.register("herbal_field_guide",()->new Item(new Item.Properties().stacksTo(1)));
    private static final List<Supplier<? extends Item>> PRODUCTS=new ArrayList<>();
    static{
        for(var recipe:HerbalCatalog.RECIPES)PRODUCTS.add(ITEMS.register(recipe.output().substring(9),()->recipe.remedy()==Herbalism.Remedy.NONE
                ?new Item(new Item.Properties()):new RemedyItem(new Item.Properties())));
    }
    public static void register(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);MENUS.register(bus);bus.addListener(HerbalContent::tabs);}
    private static void tabs(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS))e.accept(TABLE_ITEM.get());
        if(e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES))e.accept(GUIDE.get());
        if(e.getTabKey().equals(CreativeModeTabs.INGREDIENTS))PRODUCTS.forEach(x->e.accept(x.get()));
    }
    private static final class Table extends Block{
        Table(Properties props){super(props);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide&&!player.isSpectator())player.openMenu(new SimpleMenuProvider(
                    (menuId,inv,actor)->new HerbalMenu(menuId,inv,ContainerLevelAccess.create(level,pos)),Component.translatable("screen.rpg_core.herbalism")));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
    private static final class RemedyItem extends Item{
        RemedyItem(Properties props){super(props);}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            var stack=player.getItemInHand(hand);
            if(level.isClientSide)return InteractionResultHolder.success(stack);
            return HerbalismActions.applyRemedy(player,player,hand)?InteractionResultHolder.consume(stack):InteractionResultHolder.pass(stack);
        }
        @Override public InteractionResult interactLivingEntity(ItemStack stack,Player player,LivingEntity target,InteractionHand hand){
            if(player.level().isClientSide)return InteractionResult.SUCCESS;
            return HerbalismActions.applyRemedy(player,target,hand)?InteractionResult.CONSUME:InteractionResult.PASS;
        }
    }
}
