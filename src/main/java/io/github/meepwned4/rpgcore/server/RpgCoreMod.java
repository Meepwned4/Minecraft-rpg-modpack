package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import io.github.meepwned4.rpgcore.item.FieldItems;
import io.github.meepwned4.rpgcore.item.ForestryItems;
import io.github.meepwned4.rpgcore.item.WoodworkingContent;
import io.github.meepwned4.rpgcore.item.MagicTreeContent;
import io.github.meepwned4.rpgcore.item.MaterialContent;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod("rpg_core")
public final class RpgCoreMod {
    public RpgCoreMod(IEventBus modBus) {
        FieldItems.register(modBus);
        io.github.meepwned4.rpgcore.entity.WorkerContent.register(modBus);
        ForestryItems.register(modBus);
        MagicTreeContent.register(modBus);
        WoodworkingContent.register(modBus);
        io.github.meepwned4.rpgcore.item.SmithingContent.register(modBus);
        MaterialContent.register(modBus);
        io.github.meepwned4.rpgcore.item.FarmingContent.register(modBus);
        io.github.meepwned4.rpgcore.item.CuisineEffects.register(modBus);
        io.github.meepwned4.rpgcore.item.CookingContent.register(modBus);
        io.github.meepwned4.rpgcore.item.HerbalContent.register(modBus);
        io.github.meepwned4.rpgcore.item.AlchemyContent.register(modBus);
        io.github.meepwned4.rpgcore.item.MagicContent.register(modBus);
        modBus.addListener(SkillsNetwork::register);
        new MiningActions().register();
        new WoodcuttingActions().register();
        new CombatActions().register();
        new CuisineWardActions().register();
        new FarmingActions().register();
        new HerbalismActions().register();
        WorkerBrain.register();
        NeoForge.EVENT_BUS.addListener(this::onStart);
        NeoForge.EVENT_BUS.addListener(this::onLevelSave);
        NeoForge.EVENT_BUS.addListener(this::onStopping);
        NeoForge.EVENT_BUS.addListener(this::onStopped);
    }

    private void onStart(ServerStartedEvent event) { RpgCoreApi.start(event.getServer()); }
    private void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel level && level == level.getServer().overworld()) {
            RpgCoreApi.save(level.getServer());
        }
    }
    private void onStopping(ServerStoppingEvent event) { RpgCoreApi.save(event.getServer()); }
    private void onStopped(ServerStoppedEvent event) { RpgCoreApi.close(event.getServer()); }
}
