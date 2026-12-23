package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.SecondaryRecovery;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/** Small initial material catalog. Trace units are not interchangeable with ingots. */
public final class FieldItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("rpg_core");
    private static final Map<String, Supplier<? extends Item>> TRACES = new TreeMap<>();
    static {
        for (String material : new java.util.TreeSet<>(SecondaryRecovery.MATERIALS)) {
            String path = material.substring(material.indexOf(':') + 1);
            TRACES.put(material, ITEMS.registerSimpleItem(path + "_trace"));
        }
    }
    public static final Supplier<? extends Item> SURVEY_LENS = ITEMS.registerSimpleItem("survey_lens",
            new Item.Properties().stacksTo(1));
    private FieldItems() {}
    public static void register(IEventBus bus) { ITEMS.register(bus); }
    public static Item trace(String material) {
        var supplier = TRACES.get(material);
        if (supplier == null) throw new IllegalArgumentException("Unregistered mineral trace " + material);
        return supplier.get();
    }
}
