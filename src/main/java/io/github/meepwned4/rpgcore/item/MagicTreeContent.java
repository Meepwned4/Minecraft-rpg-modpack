package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.MagicTreeCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.*;
import java.util.function.Supplier;

/** Real, renewable tree blocks. Register all suppliers before any tree is grown. */
public final class MagicTreeContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("rpg_core");
    private static final List<Supplier<? extends Item>> NATURAL = new ArrayList<>(), BUILDING = new ArrayList<>();
    private static final Map<String, Supplier<? extends Item>> RESINS = new LinkedHashMap<>();

    static {
        for (var tree : MagicTreeCatalog.TREES) {
            String name = tree.id();
            boolean burns = !name.equals("emberbark");
            float hardness = 1.5f + tree.properties().hardness() * .15f;
            var strippedLog = pillar("stripped_" + name + "_log", burns, hardness, null);
            var strippedWood = pillar("stripped_" + name + "_wood", burns, hardness, null);
            var log = pillar(name + "_log", burns, hardness, strippedLog);
            var wood = pillar(name + "_wood", burns, hardness, strippedWood);
            item(name + "_log", log, NATURAL);
            item(name + "_wood", wood, BUILDING);
            item("stripped_" + name + "_log", strippedLog, BUILDING);
            item("stripped_" + name + "_wood", strippedWood, BUILDING);
            var planks = BLOCKS.register(name + "_planks", () -> new TimberPlanks(burns,
                    woodProperties(burns).strength(hardness, 3)));
            item(name + "_planks", planks, BUILDING);
            var leaves = BLOCKS.register(name + "_leaves", () -> new MagicLeaves(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).lightLevel(s -> tree.light())));
            item(name + "_leaves", leaves, NATURAL);
            ResourceKey<ConfiguredFeature<?, ?>> feature = ResourceKey.create(Registries.CONFIGURED_FEATURE,
                    ResourceLocation.fromNamespaceAndPath("rpg_core", name + "_tree"));
            var grower = new TreeGrower("rpg_core:" + name, Optional.empty(), Optional.of(feature), Optional.empty());
            var sapling = BLOCKS.register(name + "_sapling", () -> new MagicSapling(grower,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
            item(name + "_sapling", sapling, NATURAL);
            RESINS.put(tree.resin(), ITEMS.registerSimpleItem(name + "_resin"));
        }
    }
    private MagicTreeContent() {}
    private static BlockBehaviour.Properties woodProperties(boolean burns) {
        var properties = BlockBehaviour.Properties.of().sound(SoundType.WOOD);
        return burns ? properties.ignitedByLava() : properties;
    }
    private static Supplier<? extends Block> pillar(String name, boolean burns, float hardness, Supplier<? extends Block> stripped) {
        return BLOCKS.register(name, () -> new MagicLog(burns, stripped, woodProperties(burns).strength(hardness)));
    }
    private static void item(String name, Supplier<? extends Block> block, List<Supplier<? extends Item>> tab) {
        tab.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }
    public static Item resin(String timber) {
        return MagicTreeCatalog.forTimber(timber).<Item>map(tree -> RESINS.get(tree.resin()).get()).orElseGet(ForestryItems.RESIN::get);
    }
    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus);
        bus.addListener(MagicTreeContent::creativeTab);
    }
    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.NATURAL_BLOCKS)) NATURAL.forEach(i -> event.accept(i.get()));
        if (event.getTabKey().equals(CreativeModeTabs.BUILDING_BLOCKS)) BUILDING.forEach(i -> event.accept(i.get()));
        if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) RESINS.values().forEach(i -> event.accept(i.get()));
    }
    private static final class MagicLog extends RotatedPillarBlock {
        private final boolean burns;
        private final Supplier<? extends Block> stripped;
        private MagicLog(boolean burns, Supplier<? extends Block> stripped, Properties props) {
            super(props); this.burns = burns; this.stripped = stripped;
        }
        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
            if (ability == ItemAbilities.AXE_STRIP && stripped != null && context.getItemInHand().canPerformAction(ability))
                return stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            return null;
        }
        @Override public int getFlammability(BlockState s, BlockGetter l, BlockPos p, Direction d) { return burns ? 5 : 0; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter l, BlockPos p, Direction d) { return burns ? 5 : 0; }
    }
    private static final class TimberPlanks extends Block {
        private final boolean burns;
        private TimberPlanks(boolean burns, Properties props) { super(props); this.burns = burns; }
        @Override public int getFlammability(BlockState s, BlockGetter l, BlockPos p, Direction d) { return burns ? 20 : 0; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter l, BlockPos p, Direction d) { return burns ? 5 : 0; }
    }
    private static final class MagicLeaves extends LeavesBlock {
        private MagicLeaves(Properties props) { super(props); }
        @Override public int getFlammability(BlockState s, BlockGetter l, BlockPos p, Direction d) { return 60; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter l, BlockPos p, Direction d) { return 30; }
    }
    private static final class MagicSapling extends SaplingBlock {
        private MagicSapling(TreeGrower grower, Properties props) { super(grower, props); }
    }
}
