package io.github.meepwned4.rpgcore.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class ForestryItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("rpg_core");
    public static final Supplier<? extends Item> BARK = ITEMS.registerSimpleItem("tree_bark");
    public static final Supplier<? extends Item> RESIN = ITEMS.registerSimpleItem("tree_resin");
    private ForestryItems() {}
    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(ForestryItems::creativeTab);
    }
    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
            event.accept(BARK.get()); event.accept(RESIN.get());
        }
    }
}
