package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.item.WoodworkingContent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only menu and original draw-state artwork. */
@EventBusSubscriber(modid="rpg_core",value=Dist.CLIENT)
public final class ClientWoodworking {
    private ClientWoodworking(){}
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event){
        event.register(WoodworkingContent.MENU.get(),WoodworkingScreen::new);
    }
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(()->{
            for(var bow:WoodworkingContent.bows()){
                ItemProperties.register(bow,ResourceLocation.withDefaultNamespace("pulling"),
                        (stack,level,entity,seed)->entity!=null&&entity.isUsingItem()&&entity.getUseItem()==stack?1f:0f);
                ItemProperties.register(bow,ResourceLocation.withDefaultNamespace("pull"),
                        (stack,level,entity,seed)->entity==null||entity.getUseItem()!=stack?0f:
                                (stack.getUseDuration(entity)-entity.getUseItemRemainingTicks())/20f);
            }
        });
    }
}
