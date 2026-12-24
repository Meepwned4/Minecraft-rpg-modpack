package io.github.meepwned4.rpgcore.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.meepwned4.rpgcore.core.SkillSnapshot;
import io.github.meepwned4.rpgcore.core.Combat;
import io.github.meepwned4.rpgcore.core.FarmCatalog;
import io.github.meepwned4.rpgcore.item.FarmItems;
import io.github.meepwned4.rpgcore.item.CookingItems;
import io.github.meepwned4.rpgcore.item.HerbalItems;
import io.github.meepwned4.rpgcore.item.AlchemyItems;
import io.github.meepwned4.rpgcore.core.AlchemyCatalog;
import io.github.meepwned4.rpgcore.item.CuisineEffects;
import io.github.meepwned4.rpgcore.core.EnchantedCuisine;
import net.minecraft.core.component.DataComponents;
import io.github.meepwned4.rpgcore.core.HerbalCatalog;
import io.github.meepwned4.rpgcore.core.Herbalism;
import io.github.meepwned4.rpgcore.item.CombatEquipment;
import io.github.meepwned4.rpgcore.core.MiningProficiency;
import io.github.meepwned4.rpgcore.core.MiningTechniques;
import io.github.meepwned4.rpgcore.item.MaterialQualityItems;
import io.github.meepwned4.rpgcore.core.MaterialProperties;
import io.github.meepwned4.rpgcore.core.Woodworking;
import io.github.meepwned4.rpgcore.item.WoodworkingItems;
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
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Registered on physical clients only; no dedicated-server classloading. */
@EventBusSubscriber(modid = "rpg_core", value = Dist.CLIENT)
public final class ClientSkills {
    private static KeyMapping openSkills;
    private static int profileRetryTicks;

    private ClientSkills() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        openSkills = new KeyMapping("key.rpg_core.skills", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.rpg_core");
        event.register(openSkills);
        SkillsNetwork.setClientReceiver(ClientSkills::receiveSnapshot);
        SkillsNetwork.setAwardReceiver(AwardHud::receive);
        SkillsNetwork.setMiningReceiver(ClientSkills::receiveMiningProfile);
        SkillsNetwork.setWoodcuttingReceiver(ClientSkills::receiveWoodcuttingProfile);
        SkillsNetwork.setTechniqueReceiver(ClientSkills::receiveTechniques);
        SkillsNetwork.setCombatReceiver(ClientSkills::receiveCombatProfile);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.getConnection() != null
                && (!SkillsNetwork.hasClientMiningProfile() || !SkillsNetwork.hasClientTechniqueProfile() || !SkillsNetwork.hasClientWoodcuttingProfile() || !SkillsNetwork.hasClientCombatProfile())) {
            if (++profileRetryTicks >= 20) {
                profileRetryTicks = 0;
                // Existing rate-limited, read-only request; stop as soon as the profile arrives.
                PacketDistributor.sendToServer(new SkillsNetwork.Request());
            }
        } else {
            profileRetryTicks = 0;
        }
        if (openSkills == null) return;
        while (openSkills.consumeClick()) {
            if (minecraft.player != null && minecraft.getConnection() != null && minecraft.screen == null) {
                minecraft.setScreen(new SkillsScreen());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SkillsNetwork.clearClientMiningProfile();
        profileRetryTicks = 0;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) return;
        MaterialQualityItems.read(event.getItemStack()).ifPresent(value ->
                event.getToolTip().add(Component.literal("Material quality: " + value.grade().label()
                        + " (" + MiningProficiency.speedLabel(value.quality()) + ")").withStyle(switch (value.grade()) {
                    case CRUDE -> ChatFormatting.GRAY;
                    case COMMON -> ChatFormatting.WHITE;
                    case FINE -> ChatFormatting.GREEN;
                    case SUPERIOR -> ChatFormatting.AQUA;
                    case EXCEPTIONAL -> ChatFormatting.LIGHT_PURPLE;
                    case PRISTINE -> ChatFormatting.GOLD;
                })));
        MaterialQualityItems.readTraits(event.getItemStack()).ifPresent(properties -> {
            event.getToolTip().add(Component.literal("Magical affinity: " + MiningProficiency.speedLabel(properties.affinity()))
                    .withStyle(ChatFormatting.DARK_AQUA));
            for (var trait : properties.traits()) event.getToolTip().add(Component.literal(trait.label())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        });
        String itemId=BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
        CookingItems.read(event.getItemStack()).ifPresent(batch->{
            event.getToolTip().add(Component.literal("Cooking quality: "+batch.grade().label()+" ("+MiningProficiency.speedLabel(batch.quality())+")").withStyle(ChatFormatting.GOLD));
            if(batch.nutrition()>0)event.getToolTip().add(Component.literal(String.format(java.util.Locale.ROOT,"Hunger: %d | Saturation: %.1f",batch.nutrition(),2*batch.nutrition()*batch.saturation()/10000.0)).withStyle(ChatFormatting.GREEN));
        });
        for(var infusion:CookingItems.enchantments(event.getItemStack()))event.getToolTip().add(Component.literal(infusion.description()).withStyle(ChatFormatting.LIGHT_PURPLE));
        if(itemId.equals("rpg_core:cooking_station"))event.getToolTip().add(Component.literal("Prepare and cook graded ingredients and meals").withStyle(ChatFormatting.GRAY));
        HerbalItems.read(event.getItemStack()).ifPresent(batch->event.getToolTip().add(Component.literal("Herbal quality: "+batch.grade().label()+" ("+MiningProficiency.speedLabel(batch.quality())+")").withStyle(ChatFormatting.GOLD)));
        HerbalCatalog.product(itemId).ifPresent(r->{
            if(r.remedy()==Herbalism.Remedy.NONE)event.getToolTip().add(Component.literal("Herbal reagent | "+r.affinity()+" affinity").withStyle(ChatFormatting.LIGHT_PURPLE));
            else {
                int heal=Herbalism.healing(r.remedy(),HerbalItems.remedyQuality(event.getItemStack()));
                event.getToolTip().add(Component.literal(r.remedy().label()+" | Up to "+heal+" HP").withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.literal("Use on self or an affected living target").withStyle(ChatFormatting.GRAY));
            }
        });
        HerbalCatalog.raw(itemId).filter(r->FarmCatalog.ingredient(itemId).isEmpty()).ifPresent(r->event.getToolTip().add(Component.literal("Herbal reagent: "+r.affinity()).withStyle(ChatFormatting.LIGHT_PURPLE)));
        if(itemId.equals("rpg_core:herbal_field_guide"))event.getToolTip().add(Component.literal("Use on a wild herb to identify its affinity and harvest quality").withStyle(ChatFormatting.GRAY));
        if(itemId.equals("rpg_core:herbalist_table"))event.getToolTip().add(Component.literal("Prepare powders, extracts and field remedies").withStyle(ChatFormatting.GRAY));
        AlchemyCatalog.product(itemId).ifPresent(r->{
            var batch=AlchemyItems.read(event.getItemStack());
            if(batch.isPresent())event.getToolTip().add(Component.literal("Alchemy quality: "+batch.get().grade().label()+" ("+MiningProficiency.speedLabel(batch.get().quality())+")").withStyle(ChatFormatting.GOLD));
            else event.getToolTip().add(Component.literal("Ungraded alchemical potion").withStyle(ChatFormatting.GRAY));
            if(r.splash())event.getToolTip().add(Component.literal("Impact strength falls with distance").withStyle(ChatFormatting.GRAY));
            var contents=event.getItemStack().get(DataComponents.POTION_CONTENTS);
            if(contents!=null)for(var effect:contents.getAllEffects()){
                boolean frost=effect.getEffect().equals(CuisineEffects.FROST_WARD),ley=effect.getEffect().equals(CuisineEffects.LEY_WARD);
                if(frost||ley)event.getToolTip().add(Component.literal((frost?"Frost Ward: ":"Ley Ward: ")+EnchantedCuisine.wardReduction(effect.getAmplifier())/100+"% less "+(frost?"fire":"arcane")+" damage").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        });
        if(itemId.equals("rpg_core:alchemy_table"))event.getToolTip().add(Component.literal("Brew potions, infuse elixirs and convert splash potions").withStyle(ChatFormatting.GRAY));
        var farmingBatch=FarmItems.read(event.getItemStack());
        farmingBatch.ifPresent(batch->{
            event.getToolTip().add(Component.literal("Harvest quality: "+batch.grade().label()+" ("+MiningProficiency.speedLabel(batch.quality())+")").withStyle(ChatFormatting.GREEN));
        });
        FarmCatalog.seed(itemId).filter(FarmCatalog.Crop::plantingTracked).ifPresent(c->{
            var seed=FarmItems.seed(event.getItemStack(),c);
            event.getToolTip().add(Component.literal("Seed vigor: "+MiningProficiency.speedLabel(seed.vigor())+" | Generation "+seed.generation()).withStyle(ChatFormatting.GRAY));
        });
        FarmCatalog.ingredient(itemId).ifPresent(c->{
            if(!c.roles().isEmpty())event.getToolTip().add(Component.literal("Ingredient: "+String.join(", ",new java.util.TreeSet<>(c.roles()))).withStyle(ChatFormatting.GRAY));
            if(!c.essence().equals("none"))event.getToolTip().add(Component.literal("Reagent affinity: "+c.essence().replace('_',' ')).withStyle(ChatFormatting.LIGHT_PURPLE));
        });
        if(itemId.equals("rpg_core:soil_tester"))event.getToolTip().add(Component.literal("Inspect cultivated soil and crops").withStyle(ChatFormatting.GRAY));
        if(itemId.equals("rpg_core:farm_compost"))event.getToolTip().add(Component.literal("Use on farmland or a crop to restore fertility").withStyle(ChatFormatting.GRAY));
        int workmanship=WoodworkingItems.workmanship(event.getItemStack());
        if(workmanship>=0)event.getToolTip().add(Component.literal("Woodworking workmanship: "+MiningProficiency.speedLabel(workmanship))
                .withStyle(ChatFormatting.GOLD));
        Woodworking.stock(itemId).ifPresent(stock -> {
            event.getToolTip().add(Component.literal("Wood flexibility: "+stock.species().flexibility()).withStyle(ChatFormatting.GRAY));
            if(Woodworking.PRODUCTS.contains(stock.form())&&MaterialQualityItems.read(event.getItemStack()).isEmpty())
                event.getToolTip().add(Component.literal("Ungraded source timber").withStyle(ChatFormatting.GRAY));
            if(stock.form()==Woodworking.Form.BOW)
                event.getToolTip().add(Component.literal("Bow durability: "+(event.getItemStack().getMaxDamage()-event.getItemStack().getDamageValue())
                        +"/"+event.getItemStack().getMaxDamage()).withStyle(ChatFormatting.GRAY));
        });
        if(Woodworking.TOOLS.contains(itemId))event.getToolTip().add(Component.literal("Use in a Woodworking Bench").withStyle(ChatFormatting.GRAY));
        io.github.meepwned4.rpgcore.core.Smithing.stock(itemId).ifPresent(stock -> {
            int w=io.github.meepwned4.rpgcore.item.SmithingItems.workmanship(event.getItemStack());
            if(w>=0)event.getToolTip().add(Component.literal("Smithing workmanship: "+MiningProficiency.speedLabel(w)).withStyle(ChatFormatting.GOLD));
            if(stock.form()==io.github.meepwned4.rpgcore.core.Smithing.Form.HOT)
                event.getToolTip().add(Component.literal("Billet heat is shown at the Smithing stations.").withStyle(ChatFormatting.GRAY));
            if(stock.form()==io.github.meepwned4.rpgcore.core.Smithing.Form.WORKPIECE)
                io.github.meepwned4.rpgcore.item.SmithingItems.workpiece(event.getItemStack()).ifPresent(workpiece->{
                    event.getToolTip().add(Component.literal("Unfinished: "+workpiece.recipe().label()).withStyle(ChatFormatting.GOLD));
                    event.getToolTip().add(Component.literal("Length "+workpiece.length()+"/"+workpiece.target().length()+" | Width "+workpiece.width()+"/"+workpiece.target().width()+
                            " | Socket "+workpiece.socket()+"/"+workpiece.target().socket()).withStyle(ChatFormatting.GRAY));
                    event.getToolTip().add(Component.literal("Flaws "+workpiece.defects()+" | Strain "+workpiece.strain()).withStyle(ChatFormatting.GRAY));
                });
            var treatment=io.github.meepwned4.rpgcore.item.SmithingItems.treatment(event.getItemStack());
            if(treatment!=null&&treatment!=io.github.meepwned4.rpgcore.core.SmithingMetallurgy.Treatment.FORGED)
                event.getToolTip().add(Component.literal("Treatment: "+treatment.label()).withStyle(ChatFormatting.GOLD));
            io.github.meepwned4.rpgcore.item.SmithingItems.cast(event.getItemStack()).ifPresent(c->
                    event.getToolTip().add(Component.literal("Cast blank: "+c.shape().label()+"; cool then demold").withStyle(ChatFormatting.GRAY)));
            io.github.meepwned4.rpgcore.item.SmithingItems.protection(event.getItemStack()).ifPresent(p->{
                event.getToolTip().add(Component.literal("Armor: "+p.armor()/100.0+" | Toughness: "+p.toughness()/100.0).withStyle(ChatFormatting.GRAY));
                event.getToolTip().add(Component.literal("Weight: "+p.weight()+" | Mobility: -"+MiningProficiency.speedLabel(p.speedPenalty())).withStyle(ChatFormatting.GOLD));
            });
            if(stock.form().equipment()){
                if(stock.form().tool())event.getToolTip().add(Component.literal("Harvest tier: "+io.github.meepwned4.rpgcore.core.Smithing.capability(stock.metal()).name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY));
                io.github.meepwned4.rpgcore.item.SmithingItems.handle(event.getItemStack()).ifPresent(h->{
                    String woodPart=stock.form().protection()?"Board":"Haft";
                    event.getToolTip().add(Component.literal(woodPart+": "+h.species().replace('_',' ')+(h.quality()<0?" (ungraded)":" ("+MiningProficiency.speedLabel(h.quality())+")")).withStyle(ChatFormatting.GOLD));
                    if(h.traits()!=null)event.getToolTip().add(Component.literal(woodPart+" affinity: "+MiningProficiency.speedLabel(h.traits().affinity())).withStyle(ChatFormatting.DARK_AQUA));
                });
                event.getToolTip().add(Component.literal("Durability: "+(event.getItemStack().getMaxDamage()-event.getItemStack().getDamageValue())+"/"+event.getItemStack().getMaxDamage()).withStyle(ChatFormatting.GRAY));
            }
        });
        MaterialProperties.forItem(itemId)
                .ifPresent(properties -> {
                    event.getToolTip().add(Component.literal("Material: hardness " + properties.hardness()
                            + " | toughness " + properties.toughness() + " | density " + properties.density()
                            + " | heat " + properties.heatResistance()).withStyle(ChatFormatting.GRAY));
                    event.getToolTip().add(Component.literal("Arcane: conduction " + properties.conduction()
                            + " | capacity " + properties.capacity() + " | suppression " + properties.suppression())
                            .withStyle(ChatFormatting.GRAY));
                });
        var player = minecraft.player;
        // Creative inventory/search tooltips may not provide the local player.
        if (player == null || (event.getEntity() != null && event.getEntity() != player)) return;
        var discipline=CombatEquipment.equipment(event.getItemStack());
        if(discipline!=null&&SkillsNetwork.hasClientCombatProfile()&&!player.isCreative()&&!player.isSpectator()){
            var effect=SkillsNetwork.clientCombatProfile().effect(discipline);
            if(effect.level()>0){
                if(discipline==Combat.Discipline.DEFENSE){
                    String info=CombatEquipment.shield(event.getItemStack())
                            ?"Defense: shield wear -"+Combat.percent(effect.shieldWearReduction())
                            :"Defense: remaining damage -"+Combat.percent(effect.armorReduction());
                    event.getToolTip().add(Component.literal(info).withStyle(ChatFormatting.GOLD));
                }else{
                    event.getToolTip().add(Component.translatable("track."+discipline.track().replace(':','.'))
                            .append(" Lv. "+effect.level()+" | Combat damage: "+Combat.percent(effect.damage())).withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (event.getItemStack().is(ItemTags.AXES)) {
            if (!SkillsNetwork.hasClientWoodcuttingProfile()) {
                event.getToolTip().add(Component.literal("Woodcutting proficiency: waiting for server").withStyle(ChatFormatting.GRAY));
                return;
            }
            var profile = SkillsNetwork.clientWoodcuttingProfile();
            String id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
            var status = profile.statusFor(id);
            if (status == null) {
                event.getToolTip().add(Component.literal("Woodcutting: no configured axe penalty").withStyle(ChatFormatting.GRAY));
                return;
            }
            event.getToolTip().add(Component.literal("Woodcutting Lv. " + profile.level() + ": "
                    + MiningProficiency.speedLabel(status.speedBasisPoints()) + " timber speed")
                    .withStyle(status.fullSpeed() ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            event.getToolTip().add(Component.literal(status.wearLabel())
                    .withStyle(status.extraWearBasisPoints() == 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            if (!status.fullSpeed() || status.extraWearBasisPoints() > 0)
                event.getToolTip().add(Component.literal("Fully familiar at Woodcutting Lv. " + status.familiarLevel()).withStyle(ChatFormatting.GRAY));
            if (!status.fullSpeed()) event.getToolTip().add(Component.literal(status.nextLabel()).withStyle(ChatFormatting.GRAY));
            if (player.isCreative() || player.isSpectator())
                event.getToolTip().add(Component.literal("Applies in Survival/Adventure only").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!event.getItemStack().is(ItemTags.PICKAXES)) return;
        if (!SkillsNetwork.hasClientMiningProfile() || !SkillsNetwork.hasClientTechniqueProfile()) {
            event.getToolTip().add(Component.literal("Mining proficiency: waiting for server")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        var profile = SkillsNetwork.clientMiningProfile();
        String id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
        var status = profile.statusFor(id);
        if (status == null) {
            event.getToolTip().add(Component.literal("Mining: no configured tool penalty").withStyle(ChatFormatting.GRAY));
            return;
        }
        var technique = SkillsNetwork.clientTechniqueProfile();
        int speed = technique.selectedEffect().speed(status.speedBasisPoints());
        int wear = technique.selectedEffect().wear(status.extraWearBasisPoints());
        event.getToolTip().add(Component.literal("Mining Lv. " + profile.level() + ": "
                + MiningProficiency.speedLabel(speed) + " natural mining speed")
                .withStyle(speed >= MiningProficiency.FULL_SPEED ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        event.getToolTip().add(Component.literal("Extra wear: +" + MiningProficiency.speedLabel(wear))
                .withStyle(wear == 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        event.getToolTip().add(Component.literal("Extraction: " + technique.selected().label()).withStyle(ChatFormatting.GRAY));
        if (!status.fullSpeed() || status.extraWearBasisPoints() > 0) {
            event.getToolTip().add(Component.literal("Fully familiar at Mining Lv. " + status.familiarLevel())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!status.fullSpeed()) {
            event.getToolTip().add(Component.literal("Base familiarity: " + status.nextLabel()).withStyle(ChatFormatting.GRAY));
        }
        if (player.isCreative() || player.isSpectator()) {
            event.getToolTip().add(Component.literal("Applies in Survival/Adventure only").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void receiveMiningProfile(MiningProficiency.Profile profile) {
        if (Minecraft.getInstance().screen instanceof SkillsScreen screen) screen.acceptMining(profile);
    }

    private static void receiveWoodcuttingProfile(MiningProficiency.Profile profile) {
        if (Minecraft.getInstance().screen instanceof SkillsScreen screen) screen.acceptWoodcutting(profile);
    }

    private static void receiveTechniques(MiningTechniques.Profile profile) {
        if (Minecraft.getInstance().screen instanceof SkillsScreen screen) screen.acceptTechniques(profile);
    }

    private static void receiveCombatProfile(Combat.Profile profile){
        if(Minecraft.getInstance().screen instanceof SkillsScreen screen)screen.acceptCombat(profile);
    }

    private static void receiveSnapshot(SkillSnapshot snapshot) {
        if (Minecraft.getInstance().screen instanceof SkillsScreen screen) screen.accept(snapshot);
    }
}
