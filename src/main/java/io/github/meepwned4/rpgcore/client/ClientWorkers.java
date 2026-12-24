package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.entity.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="rpg_core",value=Dist.CLIENT)
public final class ClientWorkers {
    private ClientWorkers(){}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(WorkerContent.WORKER.get(),Renderer::new);
    }
    private static final class Renderer extends HumanoidMobRenderer<RpgWorker,HumanoidModel<RpgWorker>>{
        Renderer(EntityRendererProvider.Context c){super(c,new HumanoidModel<>(c.bakeLayer(ModelLayers.ZOMBIE)),.5f);}
        @Override public ResourceLocation getTextureLocation(RpgWorker actor){return ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");}
    }
}
