package io.github.meepwned4.rpgcore.network;

import io.github.meepwned4.rpgcore.core.AwardNotice;
import io.github.meepwned4.rpgcore.core.Combat;
import io.github.meepwned4.rpgcore.core.Forestry;
import io.github.meepwned4.rpgcore.core.MiningProficiency;
import io.github.meepwned4.rpgcore.core.MiningTechniques;
import io.github.meepwned4.rpgcore.core.SkillSnapshot;
import io.github.meepwned4.rpgcore.core.Track;
import io.github.meepwned4.rpgcore.server.RpgCoreApi;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** Visible skill snapshots, committed XP notices, and server-validated extraction selection. */
public final class SkillsNetwork {
    private static final Map<ServerPlayer, Long> LAST_REQUEST = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Consumer<SkillSnapshot> clientReceiver = ignored -> {};
    private static volatile Consumer<AwardNotice> awardReceiver = ignored -> {};
    private static volatile MiningProficiency.Profile clientMiningProfile;
    private static volatile Consumer<MiningProficiency.Profile> miningReceiver = ignored -> {};
    private static final Map<ServerPlayer, Long> LAST_SELECTION = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile MiningTechniques.Profile clientTechniqueProfile;
    private static volatile Consumer<MiningTechniques.Profile> techniqueReceiver = ignored -> {};
    private static volatile WoodcuttingProfile clientWoodcutting;
    private static volatile Consumer<MiningProficiency.Profile> woodcuttingReceiver = ignored -> {};
    private static volatile Combat.Profile clientCombat;
    private static volatile Consumer<Combat.Profile> combatReceiver=ignored->{};
    private SkillsNetwork() {}
    public static boolean hasClientCombatProfile(){return clientCombat!=null;}
    public static Combat.Profile clientCombatProfile(){return clientCombat==null?Combat.Profile.EMPTY:clientCombat;}
    public static void setCombatReceiver(Consumer<Combat.Profile> receiver){combatReceiver=java.util.Objects.requireNonNull(receiver);}
    public static void sendCombatProfile(ServerPlayer player,Combat.Profile profile){
        PacketDistributor.sendToPlayer(player,new CombatProfile(profile));
    }

    public static boolean hasClientWoodcuttingProfile() { return clientWoodcutting != null; }
    public static MiningProficiency.Profile clientWoodcuttingProfile() {
        var p = clientWoodcutting;
        return p == null ? MiningProficiency.Profile.EMPTY : p.profile();
    }
    public static boolean clientWoodcuttingSupports(String block) {
        var p = clientWoodcutting;
        return p != null && Forestry.supports(p.speciesMask(), block);
    }
    public static void setWoodcuttingReceiver(Consumer<MiningProficiency.Profile> receiver) {
        woodcuttingReceiver = java.util.Objects.requireNonNull(receiver);
    }
    public static void sendWoodcuttingProfile(ServerPlayer player, MiningProficiency.Profile profile, int mask) {
        PacketDistributor.sendToPlayer(player, new WoodcuttingProfile(profile, mask));
    }

    public static MiningTechniques.Profile clientTechniqueProfile() {
        var profile = clientTechniqueProfile;
        return profile == null ? MiningTechniques.Profile.EMPTY : profile;
    }

    public static boolean hasClientTechniqueProfile() { return clientTechniqueProfile != null; }
    public static void setTechniqueReceiver(Consumer<MiningTechniques.Profile> receiver) {
        techniqueReceiver = java.util.Objects.requireNonNull(receiver);
    }

    public static MiningProficiency.Profile clientMiningProfile() {
        var profile = clientMiningProfile;
        return profile == null ? MiningProficiency.Profile.EMPTY : profile;
    }

    /** Empty world rules and a profile that has not arrived are distinct states. */
    public static boolean hasClientMiningProfile() { return clientMiningProfile != null; }

    public static void setMiningReceiver(Consumer<MiningProficiency.Profile> receiver) {
        miningReceiver = java.util.Objects.requireNonNull(receiver);
    }

    public static void clearClientMiningProfile() {
        clientMiningProfile = null;
        clientTechniqueProfile = null;
        clientWoodcutting = null;
        clientCombat = null;
    }

    public static void sendMiningProfile(ServerPlayer player, MiningProficiency.Profile profile) {
        PacketDistributor.sendToPlayer(player, new MiningProfile(profile));
        if (player.getServer() != null) PacketDistributor.sendToPlayer(player, new TechniqueProfile(
                RpgCoreApi.techniqueProfile(player.getServer(), player.getUUID())));
    }

    // No client-only Minecraft class is referenced from this common class.
    public static void setClientReceiver(Consumer<SkillSnapshot> receiver) {
        clientReceiver = java.util.Objects.requireNonNull(receiver);
    }

    public static void setAwardReceiver(Consumer<AwardNotice> receiver) {
        awardReceiver = java.util.Objects.requireNonNull(receiver);
    }

    public static void sendAward(ServerPlayer player, AwardNotice notice) {
        PacketDistributor.sendToPlayer(player, new Award(notice));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("14");
        registrar.playToServer(Request.TYPE, Request.CODEC, SkillsNetwork::handleRequest);
        registrar.playToClient(Response.TYPE, Response.CODEC, SkillsNetwork::handleResponse);
        registrar.playToClient(CombatProfile.TYPE,CombatProfile.CODEC,SkillsNetwork::handleCombatProfile);
        registrar.playToClient(Award.TYPE, Award.CODEC, SkillsNetwork::handleAward);
        registrar.playToClient(WoodcuttingProfile.TYPE, WoodcuttingProfile.CODEC, SkillsNetwork::handleWoodcuttingProfile);
        registrar.playToClient(MiningProfile.TYPE, MiningProfile.CODEC, SkillsNetwork::handleMiningProfile);
        registrar.playToClient(TechniqueProfile.TYPE, TechniqueProfile.CODEC, SkillsNetwork::handleTechniqueProfile);
        registrar.playToServer(SelectTechnique.TYPE, SelectTechnique.CODEC, SkillsNetwork::handleSelection);
    }

    private static void handleRequest(Request ignored, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null
                    || !RpgCoreApi.isReady(player.getServer())) return;
            long now = System.nanoTime();
            Long previous = LAST_REQUEST.get(player);
            if (previous != null && now - previous < 250_000_000L) return;
            LAST_REQUEST.put(player, now);
            // The request has no identity, action, XP amount or write fields.
            PacketDistributor.sendToPlayer(player, new Response(
                    RpgCoreApi.skillSnapshot(player.getServer(), player.getUUID())));
            // Refresh the independent tool profile on every accepted sheet request,
            // even if login/level-up delivery was missed or the profile is unchanged.
            sendMiningProfile(player, RpgCoreApi.miningProfile(player.getServer(), player.getUUID()));
            sendWoodcuttingProfile(player, RpgCoreApi.woodcuttingProfile(player.getServer(), player.getUUID()),
                    RpgCoreApi.forestry(player.getServer()).speciesMask());
            sendCombatProfile(player,RpgCoreApi.combatProfile(player.getServer(),player.getUUID()));
        });
    }

    private static void handleCombatProfile(CombatProfile payload,IPayloadContext context){
        context.enqueueWork(()->{clientCombat=payload.profile();combatReceiver.accept(payload.profile());});
    }
    /** Read-only, bounded server effect profile for the six combat disciplines. */
    public record CombatProfile(Combat.Profile profile) implements CustomPacketPayload {
        public CombatProfile{java.util.Objects.requireNonNull(profile);}
        public static final Type<CombatProfile> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core","combat_profile"));
        public static final StreamCodec<RegistryFriendlyByteBuf,CombatProfile> CODEC=new StreamCodec<>(){
            @Override public CombatProfile decode(RegistryFriendlyByteBuf buf){
                int count=buf.readUnsignedByte();
                var disciplines=Combat.Discipline.values();
                if(count>disciplines.length)throw new IllegalArgumentException("Too many combat disciplines");
                var effects=new java.util.EnumMap<Combat.Discipline,Combat.Effect>(Combat.Discipline.class);
                for(int i=0;i<count;i++){
                    int ordinal=buf.readUnsignedByte();
                    if(ordinal>=disciplines.length)throw new IllegalArgumentException("Invalid combat discipline");
                    var effect=new Combat.Effect(buf.readVarInt(),buf.readVarInt(),buf.readVarInt(),buf.readVarInt(),buf.readVarInt());
                    if(effects.putIfAbsent(disciplines[ordinal],effect)!=null)throw new IllegalArgumentException("Duplicate combat discipline");
                }
                return new CombatProfile(new Combat.Profile(effects));
            }
            @Override public void encode(RegistryFriendlyByteBuf buf,CombatProfile value){
                buf.writeByte(value.profile().effects().size());
                for(var d:Combat.Discipline.values()){
                    var e=value.profile().effects().get(d);if(e==null)continue;
                    buf.writeByte(d.ordinal());buf.writeVarInt(e.level());buf.writeVarInt(e.maxLevel());
                    buf.writeVarInt(e.damage());buf.writeVarInt(e.armorReduction());buf.writeVarInt(e.shieldWearReduction());
                }
            }
        };
        @Override public Type<CombatProfile> type(){return TYPE;}
    }

    private static void handleResponse(Response response, IPayloadContext context) {
        context.enqueueWork(() -> clientReceiver.accept(response.snapshot()));
    }

    private static void handleAward(Award award, IPayloadContext context) {
        context.enqueueWork(() -> awardReceiver.accept(award.notice()));
    }

    private static void handleMiningProfile(MiningProfile payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var previous = clientMiningProfile;
            clientMiningProfile = payload.profile();
            if (!payload.profile().equals(previous)) {
                System.out.println("RPG_CORE_MINING_PROFILE received level=" + payload.profile().level()
                        + " tools=" + payload.profile().tools().size());
            }
            miningReceiver.accept(payload.profile());
        });
    }

    /** Server-to-client data only; never used for authoritative calculations. */
    public record MiningProfile(MiningProficiency.Profile profile) implements CustomPacketPayload {
        public static final Type<MiningProfile> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "mining_profile"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MiningProfile> CODEC = new StreamCodec<>() {
            @Override public MiningProfile decode(RegistryFriendlyByteBuf buf) {
                int level = buf.readVarInt();
                int count = buf.readVarInt();
                if (count < 0 || count > MiningProficiency.MAX_TOOLS) throw new IllegalArgumentException("Invalid mining tool count");
                var tools = new java.util.LinkedHashMap<String, MiningProficiency.ToolStatus>();
                for (int i = 0; i < count; i++) {
                    String id = buf.readUtf(128);
                    var status = new MiningProficiency.ToolStatus(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
                    if (tools.putIfAbsent(id, status) != null) throw new IllegalArgumentException("Duplicate mining tool");
                }
                return new MiningProfile(new MiningProficiency.Profile(level, tools));
            }

            @Override public void encode(RegistryFriendlyByteBuf buf, MiningProfile value) {
                buf.writeVarInt(value.profile().level());
                buf.writeVarInt(value.profile().tools().size());
                for (var entry : value.profile().tools().entrySet()) {
                    buf.writeUtf(entry.getKey(), 128);
                    buf.writeVarInt(entry.getValue().familiarLevel());
                    buf.writeVarInt(entry.getValue().speedBasisPoints());
                    buf.writeVarInt(entry.getValue().nextImprovementLevel());
                    buf.writeVarInt(entry.getValue().nextSpeedBasisPoints());
                    buf.writeVarInt(entry.getValue().extraWearBasisPoints());
                }
            }
        };
        @Override public Type<MiningProfile> type() { return TYPE; }
    }

    private static void handleWoodcuttingProfile(WoodcuttingProfile payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            clientWoodcutting = payload;
            woodcuttingReceiver.accept(payload.profile());
        });
    }
    /** Independent axe prediction and enabled-species mask; no write authority. */
    public record WoodcuttingProfile(MiningProficiency.Profile profile, int speciesMask) implements CustomPacketPayload {
        public WoodcuttingProfile {
            java.util.Objects.requireNonNull(profile);
            if (speciesMask < 0 || (speciesMask >>> Forestry.ALL_SPECIES.size()) != 0)
                throw new IllegalArgumentException("Invalid forestry mask");
        }
        public static final Type<WoodcuttingProfile> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "woodcutting_profile"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WoodcuttingProfile> CODEC = new StreamCodec<>() {
            @Override public WoodcuttingProfile decode(RegistryFriendlyByteBuf buf) {
                return new WoodcuttingProfile(MiningProfile.CODEC.decode(buf).profile(), buf.readVarInt());
            }
            @Override public void encode(RegistryFriendlyByteBuf buf, WoodcuttingProfile value) {
                MiningProfile.CODEC.encode(buf, new MiningProfile(value.profile()));
                buf.writeVarInt(value.speciesMask());
            }
        };
        @Override public Type<WoodcuttingProfile> type() { return TYPE; }
    }

    private static void handleTechniqueProfile(TechniqueProfile payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            clientTechniqueProfile = payload.profile();
            techniqueReceiver.accept(payload.profile());
        });
    }

    private static void handleSelection(SelectTechnique payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null
                    || !RpgCoreApi.isReady(player.getServer())) return;
            long now = System.nanoTime();
            Long previous = LAST_SELECTION.get(player);
            if (previous != null && now - previous < 250_000_000L) return;
            LAST_SELECTION.put(player, now);
            RpgCoreApi.selectMiningTechnique(player.getServer(), player.getUUID(), payload.mode());
            sendMiningProfile(player, RpgCoreApi.miningProfile(player.getServer(), player.getUUID()));
        });
    }

    public record SelectTechnique(MiningTechniques.Mode mode) implements CustomPacketPayload {
        public static final Type<SelectTechnique> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "select_technique"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectTechnique> CODEC = new StreamCodec<>() {
            @Override public SelectTechnique decode(RegistryFriendlyByteBuf buf) {
                return new SelectTechnique(MiningTechniques.Mode.fromWire(buf.readUnsignedByte()));
            }
            @Override public void encode(RegistryFriendlyByteBuf buf, SelectTechnique value) {
                buf.writeByte(value.mode().ordinal());
            }
        };
        @Override public Type<SelectTechnique> type() { return TYPE; }
    }

    public record TechniqueProfile(MiningTechniques.Profile profile) implements CustomPacketPayload {
        public static final Type<TechniqueProfile> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "technique_profile"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TechniqueProfile> CODEC = new StreamCodec<>() {
            @Override public TechniqueProfile decode(RegistryFriendlyByteBuf buf) {
                var selected = MiningTechniques.Mode.fromWire(buf.readUnsignedByte());
                int mask = buf.readUnsignedByte();
                if ((mask & ~7) != 0) throw new IllegalArgumentException("Invalid available techniques");
                var available = java.util.EnumSet.noneOf(MiningTechniques.Mode.class);
                for (var mode : MiningTechniques.Mode.values()) if ((mask & (1 << mode.ordinal())) != 0) available.add(mode);
                return new TechniqueProfile(new MiningTechniques.Profile(selected, available,
                        new MiningTechniques.Effect(buf.readVarInt(), buf.readVarInt())));
            }
            @Override public void encode(RegistryFriendlyByteBuf buf, TechniqueProfile value) {
                buf.writeByte(value.profile().selected().ordinal());
                int mask = 0;
                for (var mode : value.profile().available()) mask |= 1 << mode.ordinal();
                buf.writeByte(mask);
                buf.writeVarInt(value.profile().selectedEffect().speedBasisPoints());
                buf.writeVarInt(value.profile().selectedEffect().wearAdjustment());
            }
        };
        @Override public Type<TechniqueProfile> type() { return TYPE; }
    }

    private static SkillSnapshot.Entry readEntry(RegistryFriendlyByteBuf buf) {
        String id = buf.readUtf(128);
        int kind = buf.readUnsignedByte();
        if (kind > 1) throw new IllegalArgumentException("Invalid track kind");
        return new SkillSnapshot.Entry(id, Track.Kind.values()[kind],
                buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong());
    }

    private static void writeEntry(RegistryFriendlyByteBuf buf, SkillSnapshot.Entry entry) {
        buf.writeUtf(entry.id(), 128);
        buf.writeByte(entry.kind().ordinal());
        buf.writeVarInt(entry.level());
        buf.writeVarInt(entry.maxLevel());
        buf.writeVarLong(entry.totalXp());
        buf.writeVarLong(entry.xpIntoLevel());
        buf.writeVarLong(entry.xpToNext());
    }

    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "skills_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = new StreamCodec<>() {
            @Override public Request decode(RegistryFriendlyByteBuf buf) { return new Request(); }
            @Override public void encode(RegistryFriendlyByteBuf buf, Request value) {}
        };
        @Override public Type<Request> type() { return TYPE; }
    }

    public record Response(SkillSnapshot snapshot) implements CustomPacketPayload {
        public static final Type<Response> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "skills_response"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Response> CODEC = new StreamCodec<>() {
            @Override public Response decode(RegistryFriendlyByteBuf buf) {
                int count = buf.readVarInt();
                if (count < 0 || count > SkillSnapshot.MAX_ENTRIES) throw new IllegalArgumentException("Invalid track count");
                var entries = new ArrayList<SkillSnapshot.Entry>(count);
                for (int i = 0; i < count; i++) entries.add(readEntry(buf));
                return new Response(new SkillSnapshot(entries));
            }
            @Override public void encode(RegistryFriendlyByteBuf buf, Response value) {
                buf.writeVarInt(value.snapshot().entries().size());
                for (var entry : value.snapshot().entries()) writeEntry(buf, entry);
            }
        };
        @Override public Type<Response> type() { return TYPE; }
    }

    /** Registered in the server-to-client direction only. */
    public record Award(AwardNotice notice) implements CustomPacketPayload {
        public static final Type<Award> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rpg_core", "award_notice"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Award> CODEC = new StreamCodec<>() {
            @Override public Award decode(RegistryFriendlyByteBuf buf) {
                int count = buf.readVarInt();
                if (count < 1 || count > AwardNotice.MAX_GAINS) throw new IllegalArgumentException("Invalid gain count");
                var gains = new ArrayList<AwardNotice.Gain>(count);
                for (int i = 0; i < count; i++) {
                    gains.add(new AwardNotice.Gain(readEntry(buf), buf.readVarLong(), buf.readVarInt()));
                }
                return new Award(new AwardNotice(gains));
            }
            @Override public void encode(RegistryFriendlyByteBuf buf, Award value) {
                buf.writeVarInt(value.notice().gains().size());
                for (var gain : value.notice().gains()) {
                    writeEntry(buf, gain.progress());
                    buf.writeVarLong(gain.xp());
                    buf.writeVarInt(gain.previousLevel());
                }
            }
        };
        @Override public Type<Award> type() { return TYPE; }
    }
}
