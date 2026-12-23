package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.MaterialCatalog;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Registration is generated from one immutable catalog; assets/worldgen are datapack resources. */
public final class MaterialContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("rpg_core");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("rpg_core");
    private static final List<Supplier<? extends Item>> ORE_ITEMS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> MATERIAL_ITEMS = new ArrayList<>();
    static {
        for (var ore : MaterialCatalog.ORES) {
            for (String id : ore.blocks()) {
                boolean deep = id.equals(ore.deep()) || id.equals(ore.rich());
                var block = BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
                        .strength(deep ? 4.5f : 3.0f, 3.0f)
                        .sound(deep ? SoundType.DEEPSLATE : SoundType.STONE)
                        .requiresCorrectToolForDrops()));
                ORE_ITEMS.add(ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties())));
            }
        }
        for (String id : MaterialCatalog.ITEMS) MATERIAL_ITEMS.add(ITEMS.registerSimpleItem(id));
    }
    private MaterialContent() {}
    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(MaterialContent::creativeTab);
    }
    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.NATURAL_BLOCKS)) {
            ORE_ITEMS.forEach(item -> event.accept(item.get()));
        }
        if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
            MATERIAL_ITEMS.forEach(item -> event.accept(item.get()));
            for (String material : new java.util.TreeSet<>(MaterialCatalog.TRACES))
                event.accept(FieldItems.trace(material));
            event.accept(FieldItems.SURVEY_LENS.get());
        }
    }
}
