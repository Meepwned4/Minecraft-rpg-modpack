package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.world.item.Item;
import java.util.Map;

@EventBusSubscriber(modid="rpg_core",value=Dist.CLIENT)
public final class ClientSmithing {
    private ClientSmithing(){}
    private static final Map<String,Integer> WOOD=Map.ofEntries(
            Map.entry("oak",0xbf905c),Map.entry("spruce",0x825831),Map.entry("birch",0xe5d29f),
            Map.entry("jungle",0xb98260),Map.entry("acacia",0xd47847),Map.entry("dark_oak",0x62412a),
            Map.entry("mangrove",0xa54c3f),Map.entry("cherry",0xe9a7b0),Map.entry("crimson",0xa54f76),Map.entry("warped",0x44979a));
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){
        event.register(SmithingContent.FORGE_MENU.get(),SmithingScreen::new);
        event.register(SmithingContent.ANVIL_MENU.get(),SmithingScreen::new);
    }
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Item event){
        event.register((stack,layer)->{
            var stock=Smithing.stock(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).orElse(null);
            if(stock==null)return -1;
            if(layer==0)return 0xff000000|stock.metal().color();
            if(layer==1&&stock.form().equipment()){
                int wood=SmithingItems.handle(stack).map(h->WOOD.getOrDefault(h.species(),magicWoodColor(h.species()))).orElse(0xbf905c);
                return 0xff000000|wood;
            }
            return -1;
        },SmithingContent.products().toArray(Item[]::new));
    }
    private static int magicWoodColor(String id){
        return switch(id){
            case "leywood"->0x59a7a2;case "aetherbloom"->0xb3a1dd;case "emberbark"->0xcb7342;
            case "moonwillow"->0x8686ca;case "blightwood"->0x9c373b;case "hushwood"->0x665275;default->0x92a9bd;
        };
    }
}
