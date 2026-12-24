package io.github.meepwned4.rpgcore.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

public final class WorkerContent {
    private WorkerContent(){}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"rpg_core");
    public static final DeferredHolder<EntityType<?>,EntityType<RpgWorker>> WORKER=TYPES.register("worker",
            ()->EntityType.Builder.<RpgWorker>of(RpgWorker::new,MobCategory.CREATURE).sized(.6f,1.8f).clientTrackingRange(8).build("rpg_core:worker"));
    public static void register(IEventBus bus){TYPES.register(bus);bus.addListener(WorkerContent::attributes);}
    private static void attributes(EntityAttributeCreationEvent e){
        e.put(WORKER.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.28)
                .add(Attributes.ATTACK_DAMAGE,2).add(Attributes.FOLLOW_RANGE,24).build());
    }
}
