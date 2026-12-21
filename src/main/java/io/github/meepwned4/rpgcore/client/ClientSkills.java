package io.github.meepwned4.rpgcore.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.meepwned4.rpgcore.core.SkillSnapshot;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Registered on physical clients only; no dedicated-server classloading. */
@EventBusSubscriber(modid = "rpg_core", value = Dist.CLIENT)
public final class ClientSkills {
    private static KeyMapping openSkills;

    private ClientSkills() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        openSkills = new KeyMapping("key.rpg_core.skills", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.rpg_core");
        event.register(openSkills);
        SkillsNetwork.setClientReceiver(ClientSkills::receiveSnapshot);
        SkillsNetwork.setAwardReceiver(AwardHud::receive);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        while (openSkills.consumeClick()) {
            if (minecraft.player != null && minecraft.getConnection() != null && minecraft.screen == null) {
                minecraft.setScreen(new SkillsScreen());
            }
        }
    }

    private static void receiveSnapshot(SkillSnapshot snapshot) {
        if (Minecraft.getInstance().screen instanceof SkillsScreen screen) screen.accept(snapshot);
    }
}
