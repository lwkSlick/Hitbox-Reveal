package com.lwkslick.hitboxreveal.client.mixin;

import com.lwkslick.hitboxreveal.client.PvpCues;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem pops arrive as entity status 35. RETURN only runs on the main thread (the network thread call throws first). */
@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
    @Inject(method = "onEntityStatus", at = @At("RETURN"))
    private void hitboxreveal$onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        if (packet.getStatus() != 35) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        Entity e = packet.getEntity(client.world);
        if (e != null) PvpCues.onTotem(e);
    }
}
