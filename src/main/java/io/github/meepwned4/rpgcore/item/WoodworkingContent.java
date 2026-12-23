package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.Woodworking;
import io.github.meepwned4.rpgcore.menu.WoodworkingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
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

/** Registered workshop, kits, stock components and ordinary usable bows. */
public final class WoodworkingContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("rpg_core");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU,"rpg_core");
    public static final Supplier<MenuType<WoodworkingMenu>> MENU = MENUS.register("woodworking",
            () -> new MenuType<>(WoodworkingMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<? extends Block> BENCH = BLOCKS.register("woodworking_bench",
            () -> new Bench(BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD).ignitedByLava()));
    public static final Supplier<? extends Item> BENCH_ITEM = ITEMS.register("woodworking_bench",
            () -> new BlockItem(BENCH.get(), new Item.Properties()));
    private static final Map<String,Supplier<? extends Item>> PRODUCTS = new LinkedHashMap<>(), KITS = new LinkedHashMap<>();
    private static final List<Supplier<? extends Item>> BOWS = new ArrayList<>();
    static {
        int[] durability = {96,192,384,768};
        for(int i=0;i<Woodworking.TOOLS.size();i++) {
            String id=Woodworking.TOOLS.get(i);
            int life=durability[i];
            KITS.put(id,ITEMS.register(id.substring("rpg_core:".length()),()->new Item(new Item.Properties().durability(life))));
        }
        for(var species:Woodworking.SPECIES) for(var form:Woodworking.PRODUCTS) {
            String id=species.product(form);
            var item=ITEMS.register(id.substring("rpg_core:".length()),()->form==Woodworking.Form.BOW
                    ?new BowItem(new Item.Properties().durability(Woodworking.bowDurability(species,null,0)))
                    :new Item(new Item.Properties()));
            PRODUCTS.put(id,item);
            if(form==Woodworking.Form.BOW) BOWS.add(item);
        }
    }
    private WoodworkingContent(){}
    public static boolean kit(String id){return KITS.containsKey(id);}
    public static Item product(String id) {
        var supplier=PRODUCTS.get(id);
        if(supplier==null) throw new IllegalArgumentException("Unknown woodworking product");
        return supplier.get();
    }
    public static List<Item> bows(){return BOWS.stream().<Item>map(Supplier::get).toList();}
    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); MENUS.register(bus);
        bus.addListener(WoodworkingContent::creativeTabs);
    }
    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if(event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) event.accept(BENCH_ITEM.get());
        if(event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) KITS.values().forEach(i->event.accept(i.get()));
        if(event.getTabKey().equals(CreativeModeTabs.COMBAT)) BOWS.forEach(i->event.accept(i.get()));
        if(event.getTabKey().equals(CreativeModeTabs.INGREDIENTS))
            PRODUCTS.values().stream().filter(i->!(i.get() instanceof BowItem)).forEach(i->event.accept(i.get()));
    }
    private static final class Bench extends Block {
        private Bench(Properties properties){super(properties);}
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && !player.isSpectator()) player.openMenu(new SimpleMenuProvider(
                    (id, inv, actor) -> new WoodworkingMenu(id, inv, ContainerLevelAccess.create(level,pos)),
                    Component.translatable("screen.rpg_core.woodworking")));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
