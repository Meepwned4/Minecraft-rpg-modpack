package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.Magic;
import io.github.meepwned4.rpgcore.server.RpgCoreApi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

/**
 * Initial native spellcasting focus. Casts are executed only on the authoritative server,
 * and practice is awarded only after a real effect is committed.
 */
public final class MagicContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("rpg_core");
    public static final Supplier<Item> AETHER_FOCUS = ITEMS.register("aether_focus",
            () -> new Focus(new Item.Properties().stacksTo(1)));
    private MagicContent() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(MagicContent::creativeTab);
    }
    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(AETHER_FOCUS.get());
    }

    private static final class Focus extends Item {
        Focus(Properties properties) { super(properties); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(level instanceof ServerLevel server) || player.isSpectator())
                return InteractionResultHolder.pass(stack);
            if (!RpgCoreApi.isReady(server.getServer()) || player.getCooldowns().isOnCooldown(this))
                return InteractionResultHolder.fail(stack);
            var skill = RpgCoreApi.progress(server.getServer(), player.getUUID(), Magic.SPELLCRAFTING_TRACK);
            if (skill.level() < 1) return InteractionResultHolder.fail(stack);
            // Aether Ward: native resistance effect, 4 seconds. No client-authored effect or XP.
            boolean applied = player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, false, true));
            if (!applied) return InteractionResultHolder.fail(stack);
            player.getCooldowns().addCooldown(this, 80);
            if (!player.isCreative()) RpgCoreApi.awardCompletedAction(server.getServer(), player.getUUID(), Magic.CAST_ACTION);
            player.swing(hand, true);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                                InteractionHand hand) {
            if (!(player.level() instanceof ServerLevel server) || player.isSpectator()
                    || target == player || !target.isAlive() || target.isRemoved()
                    || !RpgCoreApi.isReady(server.getServer()) || player.getCooldowns().isOnCooldown(this))
                return InteractionResult.PASS;
            var skill = RpgCoreApi.progress(server.getServer(), player.getUUID(), Magic.SPELLCRAFTING_TRACK);
            if (skill.level() < 1) return InteractionResult.PASS;
            // Force Bind: brief native slowness on the directly interacted living target.
            if (!target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, true)))
                return InteractionResult.PASS;
            player.getCooldowns().addCooldown(this, 80);
            if (!player.isCreative()) RpgCoreApi.awardCompletedAction(server.getServer(), player.getUUID(), Magic.CAST_ACTION);
            player.swing(hand, true);
            return InteractionResult.sidedSuccess(server.isClientSide());
        }
    }
}
