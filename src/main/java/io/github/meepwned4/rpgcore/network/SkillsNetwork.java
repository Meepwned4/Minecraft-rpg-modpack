package io.github.meepwned4.rpgcore.network;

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

/** A read-only, self-only request and a bounded authoritative snapshot response. */
public final class SkillsNetwork {
    private static final Map<ServerPlayer, Long> LAST_REQUEST = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Consumer<SkillSnapshot> clientReceiver = ignored -> {};
    private SkillsNetwork() {}

    // No client-only Minecraft class is referenced from this common class.
    public static void setClientReceiver(Consumer<SkillSnapshot> receiver) {
        clientReceiver = java.util.Objects.requireNonNull(receiver);
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Request.TYPE, Request.CODEC, SkillsNetwork::handleRequest);
        registrar.playToClient(Response.TYPE, Response.CODEC, SkillsNetwork::handleResponse);
    }

    private static void handleRequest(Request ignored, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null) return;
            long now = System.nanoTime();
            Long previous = LAST_REQUEST.get(player);
            if (previous != null && now - previous < 250_000_000L) return;
            LAST_REQUEST.put(player, now);
            // The request has no identity, action, XP amount or write fields.
            PacketDistributor.sendToPlayer(player, new Response(
                    RpgCoreApi.skillSnapshot(player.getServer(), player.getUUID())));
        });
    }

    private static void handleResponse(Response response, IPayloadContext context) {
        context.enqueueWork(() -> clientReceiver.accept(response.snapshot()));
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
                for (int i = 0; i < count; i++) {
                    String id = buf.readUtf(128);
                    int kind = buf.readUnsignedByte();
                    if (kind > 1) throw new IllegalArgumentException("Invalid track kind");
                    entries.add(new SkillSnapshot.Entry(id, kind == 0 ? Track.Kind.SKILL : Track.Kind.ATTRIBUTE,
                            buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong()));
                }
                return new Response(new SkillSnapshot(entries));
            }
            @Override public void encode(RegistryFriendlyByteBuf buf, Response value) {
                buf.writeVarInt(value.snapshot().entries().size());
                for (var entry : value.snapshot().entries()) {
                    buf.writeUtf(entry.id(), 128);
                    buf.writeByte(entry.kind() == Track.Kind.SKILL ? 0 : 1);
                    buf.writeVarInt(entry.level());
                    buf.writeVarInt(entry.maxLevel());
                    buf.writeVarLong(entry.totalXp());
                    buf.writeVarLong(entry.xpIntoLevel());
                    buf.writeVarLong(entry.xpToNext());
                }
            }
        };
        @Override public Type<Response> type() { return TYPE; }
    }
}
