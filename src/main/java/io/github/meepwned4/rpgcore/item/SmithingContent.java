package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.SmithingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.registries.DeferredHolder;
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
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,"rpg_core");
    private static final Map<String,DeferredHolder<ArmorMaterial,ArmorMaterial>> ARMOR=new LinkedHashMap<>();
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
    private static final Map<String,Supplier<? extends Item>> PRODUCTS=new LinkedHashMap<>(),HAMMERS=new LinkedHashMap<>(),MOLDS=new LinkedHashMap<>();
    private static final Map<Smithing.Station,Supplier<? extends Block>> STATIONS=new EnumMap<>(Smithing.Station.class);
    private static final Map<Smithing.Station,Supplier<? extends Item>> STATION_ITEMS=new EnumMap<>(Smithing.Station.class);
    private static final Map<Smithing.Station,Supplier<MenuType<SmithingMenu>>> STATION_MENUS=new EnumMap<>(Smithing.Station.class);
    public static final Supplier<? extends Item> OIL=ITEMS.register("quenching_oil",()->new Item(new Item.Properties().stacksTo(16)));
    public static String stationId(Smithing.Station s){return switch(s){
        case FORGE->"smithing_forge";case ANVIL->"smithing_anvil";case CASTING->"casting_table";case TREATMENT->"quenching_trough";case ARMORER->"armorer_bench";
    };}
    public static Block block(Smithing.Station s){return STATIONS.get(s).get();}
    public static MenuType<SmithingMenu> menu(Smithing.Station s){return STATION_MENUS.get(s).get();}
    public static List<Item> shields(){return SmithingCatalog.METALS.stream().map(m->PRODUCTS.get(m.product(Smithing.Form.SHIELD)).get()).map(i->(Item)i).toList();}

    static {
        STATIONS.put(Smithing.Station.FORGE,FORGE);STATIONS.put(Smithing.Station.ANVIL,ANVIL);
        STATION_ITEMS.put(Smithing.Station.FORGE,FORGE_ITEM);STATION_ITEMS.put(Smithing.Station.ANVIL,ANVIL_ITEM);
        STATION_MENUS.put(Smithing.Station.FORGE,FORGE_MENU);STATION_MENUS.put(Smithing.Station.ANVIL,ANVIL_MENU);
        for(var station:List.of(Smithing.Station.CASTING,Smithing.Station.TREATMENT,Smithing.Station.ARMORER)){
            String id=stationId(station);
            var block=BLOCKS.register(id,()->new StationBlock(station,BlockBehaviour.Properties.of().strength(3f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
            STATIONS.put(station,block);STATION_ITEMS.put(station,ITEMS.register(id,()->new BlockItem(block.get(),new Item.Properties())));
            STATION_MENUS.put(station,MENUS.register(id,()->new MenuType<>((mid,inv)->new SmithingMenu(mid,inv,station),FeatureFlags.DEFAULT_FLAGS)));
        }
        for(String id:new TreeSet<>(SmithingMetallurgy.MOLDS.keySet()))MOLDS.put(id,ITEMS.register(id.substring(9),()->new Item(new Item.Properties().durability(24))));
        for(var m:SmithingCatalog.METALS){
            ARMOR.put(m.id(),ARMOR_MATERIALS.register("forged_"+m.id(),()->{
                var defense=new EnumMap<ArmorItem.Type,Integer>(ArmorItem.Type.class);
                for(var f:List.of(Smithing.Form.HELMET,Smithing.Form.CHESTPLATE,Smithing.Form.LEGGINGS,Smithing.Form.BOOTS)){
                    var stats=SmithingMetallurgy.protection(m,f,-1,0,SmithingMetallurgy.Treatment.FORGED,null,10000);
                    defense.put(armorType(f),stats.armor()/100);
                }
                return new ArmorMaterial(defense,10,SoundEvents.ARMOR_EQUIP_IRON,()->Ingredient.of(resolve(m.ingot())),
                        List.of(new ArmorMaterial.Layer(ResourceLocation.parse("rpg_core:forged_"+m.id()))),0f,0f);
            }));
        }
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
    private static ArmorItem.Type armorType(Smithing.Form f){return switch(f){
        case HELMET->ArmorItem.Type.HELMET;case CHESTPLATE->ArmorItem.Type.CHESTPLATE;case LEGGINGS->ArmorItem.Type.LEGGINGS;case BOOTS->ArmorItem.Type.BOOTS;
        default->throw new IllegalArgumentException("Not armor");
    };}
    public static ItemAttributeModifiers protectionAttributes(Smithing.Form f,SmithingMetallurgy.Protection p){
        var slot=switch(f){case HELMET->EquipmentSlotGroup.HEAD;case CHESTPLATE->EquipmentSlotGroup.CHEST;case LEGGINGS->EquipmentSlotGroup.LEGS;case BOOTS->EquipmentSlotGroup.FEET;case SHIELD->EquipmentSlotGroup.HAND;default->throw new IllegalArgumentException();};
        var b=ItemAttributeModifiers.builder();String id="rpg_core:forged_"+f.suffix();
        if(p.armor()>0)b.add(Attributes.ARMOR,new AttributeModifier(ResourceLocation.parse(id+"_armor"),p.armor()/100d,AttributeModifier.Operation.ADD_VALUE),slot);
        if(p.toughness()>0)b.add(Attributes.ARMOR_TOUGHNESS,new AttributeModifier(ResourceLocation.parse(id+"_toughness"),p.toughness()/100d,AttributeModifier.Operation.ADD_VALUE),slot);
        if(p.knockback()>0)b.add(Attributes.KNOCKBACK_RESISTANCE,new AttributeModifier(ResourceLocation.parse(id+"_stability"),p.knockback()/10000d,AttributeModifier.Operation.ADD_VALUE),slot);
        if(p.speedPenalty()>0)b.add(Attributes.MOVEMENT_SPEED,new AttributeModifier(ResourceLocation.parse(id+"_weight"),-p.speedPenalty()/10000d,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),slot);
        return b.build();
    }
    private static Item create(SmithingCatalog.Metal metal,Smithing.Form form){
        if(form.protection()){
            var stats=SmithingMetallurgy.protection(metal,form,-1,0,SmithingMetallurgy.Treatment.FORGED,null,10000);
            var props=new Item.Properties().durability(stats.durability()).attributes(protectionAttributes(form,stats));
            if(form==Smithing.Form.SHIELD)return new ShieldItem(props){
                @Override public boolean isValidRepairItem(ItemStack stack,ItemStack repair){return repair.is(resolve(metal.ingot()));}
            };
            return new ArmorItem(ARMOR.get(metal.id()),armorType(form),props);
        }
        if(!form.tool())return new Item(form==Smithing.Form.WORKPIECE||form==Smithing.Form.CAST_BLANK?new Item.Properties().stacksTo(1):new Item.Properties());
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
        ARMOR_MATERIALS.register(bus);BLOCKS.register(bus);ITEMS.register(bus);MENUS.register(bus);bus.addListener(SmithingContent::tabs);
    }
    private static void tabs(BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS))STATION_ITEMS.values().forEach(i->event.accept(i.get()));
        if(event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)){HAMMERS.values().forEach(i->event.accept(i.get()));MOLDS.values().forEach(i->event.accept(i.get()));}
        if(event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)){event.accept(COKE.get());event.accept(OIL.get());}
        for(var e:PRODUCTS.entrySet()){
            var f=Smithing.stock(e.getKey()).orElseThrow().form();
            if(f==Smithing.Form.WORKPIECE||f==Smithing.Form.CAST_BLANK)continue;
            if(event.getTabKey().equals(f==Smithing.Form.SWORD||f.protection()?CreativeModeTabs.COMBAT:f.equipment()?CreativeModeTabs.TOOLS_AND_UTILITIES:CreativeModeTabs.INGREDIENTS))event.accept(e.getValue().get());
        }
    }
    private static final class StationBlock extends Block{
        private final Smithing.Station station;
        StationBlock(Smithing.Station station,Properties props){super(props);this.station=station;}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide&&!player.isSpectator())player.openMenu(new SimpleMenuProvider(
                    (id,inv,actor)->new SmithingMenu(id,inv,station,ContainerLevelAccess.create(level,pos)),
                    Component.translatable("screen.rpg_core."+stationId(station))));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
