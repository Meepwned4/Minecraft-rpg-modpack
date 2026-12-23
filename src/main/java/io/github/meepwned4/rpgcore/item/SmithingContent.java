package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.SmithingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.common.SimpleTier;
import java.util.*;
import java.util.function.Supplier;

public final class SmithingContent {
    private SmithingContent(){}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("rpg_core");
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"rpg_core");
    public static final Supplier<MenuType<SmithingMenu>> FORGE_MENU=MENUS.register("smithing_forge",
            ()->new MenuType<>((id,inv)->new SmithingMenu(id,inv,Smithing.Station.FORGE),FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<SmithingMenu>> ANVIL_MENU=MENUS.register("smithing_anvil",
            ()->new MenuType<>((id,inv)->new SmithingMenu(id,inv,Smithing.Station.ANVIL),FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<? extends Block> FORGE=BLOCKS.register("smithing_forge",()->new StationBlock(Smithing.Station.FORGE,
            BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Supplier<? extends Block> ANVIL=BLOCKS.register("smithing_anvil",()->new StationBlock(Smithing.Station.ANVIL,
            BlockBehaviour.Properties.of().strength(4.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Supplier<? extends Item> FORGE_ITEM=ITEMS.register("smithing_forge",()->new BlockItem(FORGE.get(),new Item.Properties()));
    public static final Supplier<? extends Item> ANVIL_ITEM=ITEMS.register("smithing_anvil",()->new BlockItem(ANVIL.get(),new Item.Properties()));
    public static final Supplier<? extends Item> COKE=ITEMS.register("forge_coke",()->new Item(new Item.Properties()));
    private static final Map<String,Supplier<? extends Item>> PRODUCTS=new LinkedHashMap<>(),HAMMERS=new LinkedHashMap<>();
    static {
        int[] durability={96,240,480,960};
        for(int i=0;i<Smithing.HAMMERS.size();i++){
            int life=durability[i];String id=Smithing.HAMMERS.get(i);
            HAMMERS.put(id,ITEMS.register(id.substring(9),()->new Item(new Item.Properties().durability(life))));
        }
        for(var m:SmithingCatalog.METALS)for(var f:Smithing.Form.values()){
            String id=m.product(f);
            PRODUCTS.put(id,ITEMS.register(id.substring(9),()->create(m,f)));
        }
    }
    public static List<Item> products(){return PRODUCTS.values().stream().<Item>map(Supplier::get).toList();}
    public static Item resolve(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));}
    public static Tier tier(SmithingCatalog.Metal metal,Smithing.ToolStats stats){
        Tier harvest=switch(Smithing.capability(metal)){case WOOD->Tiers.WOOD;case STONE->Tiers.STONE;case IRON->Tiers.IRON;case DIAMOND->Tiers.DIAMOND;case NETHERITE->Tiers.NETHERITE;};
        // Repairs at anvil preserve all metadata; vanilla anvil can also repair with correct ingot.
        return new SimpleTier(harvest.getIncorrectBlocksForDrops(),stats.durability(),stats.speed()/100f,
                stats.attack()/100f-1f,harvest.getEnchantmentValue(),()->Ingredient.of(resolve(metal.ingot())));
    }
    private static Item create(SmithingCatalog.Metal metal,Smithing.Form form){
        if(!form.equipment())return new Item(form==Smithing.Form.WORKPIECE?new Item.Properties().stacksTo(1):new Item.Properties());
        var stats=Smithing.stats(metal,form,-1,0,null);var tier=tier(metal,stats);
        var properties=new Item.Properties().durability(stats.durability());
        float speed=stats.rate()/100f-4f;
        return switch(form){
            case SWORD->new SwordItem(tier,properties.attributes(SwordItem.createAttributes(tier,0,speed)));
            case AXE->new AxeItem(tier,properties.attributes(DiggerItem.createAttributes(tier,0,speed)));
            case PICKAXE->new PickaxeItem(tier,properties.attributes(DiggerItem.createAttributes(tier,0,speed)));
            case SHOVEL->new ShovelItem(tier,properties.attributes(DiggerItem.createAttributes(tier,0,speed)));
            case HOE->new HoeItem(tier,properties.attributes(DiggerItem.createAttributes(tier,0,speed)));
            default->throw new IllegalArgumentException();
        };
    }
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);MENUS.register(bus);bus.addListener(SmithingContent::tabs);
    }
    private static void tabs(BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)){event.accept(FORGE_ITEM.get());event.accept(ANVIL_ITEM.get());}
        if(event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES))HAMMERS.values().forEach(i->event.accept(i.get()));
        if(event.getTabKey().equals(CreativeModeTabs.INGREDIENTS))event.accept(COKE.get());
        for(var e:PRODUCTS.entrySet()){
            var f=Smithing.stock(e.getKey()).orElseThrow().form();
            if(f==Smithing.Form.WORKPIECE)continue;
            if(event.getTabKey().equals(f==Smithing.Form.SWORD?CreativeModeTabs.COMBAT:f.equipment()?CreativeModeTabs.TOOLS_AND_UTILITIES:CreativeModeTabs.INGREDIENTS))event.accept(e.getValue().get());
        }
    }
    private static final class StationBlock extends Block{
        private final Smithing.Station station;
        StationBlock(Smithing.Station station,Properties props){super(props);this.station=station;}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide&&!player.isSpectator())player.openMenu(new SimpleMenuProvider(
                    (id,inv,actor)->new SmithingMenu(id,inv,station,ContainerLevelAccess.create(level,pos)),
                    Component.translatable(station==Smithing.Station.FORGE?"screen.rpg_core.smithing_forge":"screen.rpg_core.smithing_anvil")));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
