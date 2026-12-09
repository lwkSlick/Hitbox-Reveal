package com.lwkslick.hitboxreveal.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/** Small HUD line in the top-left corner: on/off and the current reveal mode. */
final class StatusHud {
    private StatusHud() {}

    static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        if (!ModConfig.hudStatus || ModConfig.styleStreamer) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.player == null) return;
        String mode = ModConfig.revealAll ? "All" : ModConfig.soloAutoReveal ? "Solo" : "On hit";
        String state = ModConfig.enabled ? mode : "Off";
        String text = "HR · " + state + (ModConfig.entityBoxes ? "" : " · no entities");
        int w = client.textRenderer.getWidth(text);
        ctx.fill(4, 4, 4 + w + 8, 4 + 14, 0x88000000);
        ctx.fill(4, 4, 6, 4 + 14, ModConfig.enabled ? 0xFF6F8CFF : 0xFF5B5F69);
        ctx.drawText(client.textRenderer, text, 9, 7, ModConfig.enabled ? 0xFFE7E9EE : 0xFF8B909C, false);
    }
}
