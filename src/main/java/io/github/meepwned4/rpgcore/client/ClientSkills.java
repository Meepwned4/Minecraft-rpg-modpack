package io.github.meepwned4.rpgcore.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.meepwned4.rpgcore.core.SkillSnapshot;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.tags.ItemTags;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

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

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SkillsNetwork.clearClientMiningProfile();
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || event.getEntity() != player || player.isCreative() || player.isSpectator()
                || !event.getItemStack().is(ItemTags.PICKAXES)) return;
        String id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
        var status = SkillsNetwork.clientMiningProfile().tools().get(id);
        if (status == null) return;
        double percent = status.speedBasisPoints() / 100.0;
        event.getToolTip().add(Component.literal(String.format(Locale.ROOT,
                "Natural mining: %.1f%% speed", percent))
                .withStyle(percent == 100 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        if (percent < 100) {
            event.getToolTip().add(Component.literal("Full speed at Mining Lv. " + status.familiarLevel())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static void receiveSnapshot(SkillSnapshot snapshot) {
        if (Minecraft.getInstance().screen instanceof SkillsScreen screen) screen.accept(snapshot);
    }
}
