package com.lwkslick.hitboxreveal.client.mixin;

import com.lwkslick.hitboxreveal.client.PvpCues;
import com.lwkslick.hitboxreveal.client.ServerLimits;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Packet hooks. Each handler first hops to the main thread (the network-thread call throws before RETURN),
 * so RETURN only runs once, on the main thread.
 */
@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
    /** Totem pops arrive as entity status 35. */
    @Inject(method = "onEntityStatus", at = @At("RETURN"))
    private void hitboxreveal$onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        if (packet.getStatus() != 35) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        Entity e = packet.getEntity(client.world);
        if (e != null) PvpCues.onTotem(e);
    }

    /** The server tells the client who damaged an entity. Used to reveal whoever hits you. */
    @Inject(method = "onEntityDamage", at = @At("RETURN"))
    private void hitboxreveal$onEntityDamage(EntityDamageS2CPacket packet, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || packet.entityId() != client.player.getId()) return;
        Entity attacker = packet.createDamageSource(client.world).getAttacker();
        if (attacker != null) PvpCues.onSelfDamaged(attacker);
    }

    /**
     * A new world join, which also happens when a network (proxy) moves you to another server without
     * disconnecting. Server limits belong to the server that sent them, so start clean.
     */
    @Inject(method = "onGameJoin", at = @At("HEAD"))
    private void hitboxreveal$onGameJoin(GameJoinS2CPacket packet, CallbackInfo ci) {
        if (MinecraftClient.getInstance().isOnThread()) ServerLimits.clear();
    }
}
