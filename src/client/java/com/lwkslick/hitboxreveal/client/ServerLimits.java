package com.lwkslick.hitboxreveal.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Server opt-out. A server (plugin or mod) sends one payload on the
 * {@code hitboxreveal:limits} channel holding a VarInt of flags; values under 128
 * are a single byte. Each set bit turns a feature off for as long as you're on that server.
 *
 * <pre>
 *  1  reveal all
 *  2  solo auto-reveal
 *  4  PvP cues
 *  8  entity and mob boxes
 * 16  the whole mod
 * </pre>
 *
 * Limits reset when you leave. Servers that send nothing change nothing.
 */
public final class ServerLimits {
    private ServerLimits() {}

    public static final int REVEAL_ALL = 1, SOLO = 2, CUES = 4, ENTITIES = 8, MOD = 16;

    private static int flags = 0;

    public static boolean has(int bit) { return bit != 0 && (flags & bit) != 0; }
    public static boolean any() { return flags != 0; }
    public static int flags() { return flags; }
    public static void clear() { flags = 0; }

    public record LimitsPayload(int flags) implements CustomPayload {
        public static final CustomPayload.Id<LimitsPayload> ID = new CustomPayload.Id<>(Identifier.of("hitboxreveal", "limits"));
        public static final PacketCodec<PacketByteBuf, LimitsPayload> CODEC = CustomPayload.codecOf(LimitsPayload::write, LimitsPayload::new);

        LimitsPayload(PacketByteBuf buf) { this(buf.readVarInt()); }
        void write(PacketByteBuf buf) { buf.writeVarInt(flags); }

        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(LimitsPayload.ID, LimitsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(LimitsPayload.ID, (payload, context) -> {
            flags = payload.flags();
        });
    }
}
