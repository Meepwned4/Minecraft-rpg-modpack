package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.item.AlchemyContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid="rpg_core",value=Dist.CLIENT)
public final class ClientAlchemy {
    private ClientAlchemy(){}
    @SubscribeEvent public static void registerScreens(RegisterMenuScreensEvent event){event.register(AlchemyContent.MENU.get(),AlchemyScreen::new);}
}
