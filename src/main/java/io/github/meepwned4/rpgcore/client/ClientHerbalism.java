package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.item.HerbalContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid="rpg_core",value=Dist.CLIENT)
public final class ClientHerbalism {
    private ClientHerbalism(){}
    @SubscribeEvent public static void registerScreens(RegisterMenuScreensEvent event){event.register(HerbalContent.MENU.get(),HerbalScreen::new);}
}
