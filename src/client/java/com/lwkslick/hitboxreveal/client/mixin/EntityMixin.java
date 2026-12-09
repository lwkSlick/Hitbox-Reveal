package com.lwkslick.hitboxreveal.client.mixin;

import com.lwkslick.hitboxreveal.client.PvpCues;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server tells the client who damaged an entity. Used to reveal whoever hits you. */
@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "onDamaged", at = @At("HEAD"))
    private void hitboxreveal$onDamaged(DamageSource source, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || (Object) this != client.player) return;
        Entity attacker = source.getAttacker();
        if (attacker != null) PvpCues.onSelfDamaged(attacker);
    }
}
