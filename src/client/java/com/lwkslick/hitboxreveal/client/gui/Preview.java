package com.lwkslick.hitboxreveal.client.gui;

import com.lwkslick.hitboxreveal.client.ModConfig;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** The settings screen's live preview: a flat player figure inside a hitbox drawn from the current settings. */
final class Preview {
    private Preview() {}

    static void draw(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, HitboxConfigScreen.RAIL);
        ctx.fill(x, y, x + 1, y + h, HitboxConfigScreen.LINE);
        ctx.drawText(tr, Model.tr("hitboxreveal.preview", "Live preview"), x + 12, y + 12, HitboxConfigScreen.INK, false);

        int px0 = x + 10, py0 = y + 30, px1 = x + w - 10, py1 = y + h - 10;
        ctx.fill(px0, py0, px1, py1, 0xFF0E1014);
        HitboxConfigScreen.outline(ctx, px0, py0, px1, py1, HitboxConfigScreen.LINE);

        // ground
        int ground = py1 - 24;
        ctx.fill(px0 + 1, ground, px1 - 1, py1 - 1, 0xFF121418);
        ctx.fill(px0 + 1, ground, px1 - 1, ground + 1, 0xFF1F2228);

        // player figure, 32 model pixels tall
        int H = Math.max(48, Math.min(ground - py0 - 50, (px1 - px0) * 3 / 2));
        float u = H / 32f;
        int cx = (px0 + px1) / 2;
        int top = ground - H;
        rect(ctx, cx - 4 * u, top, 8 * u, 8 * u, 0xFF5B5F69);                 // head
        rect(ctx, cx - 2.5f * u, top + 3.5f * u, u, u, 0xFF1A1C21);           // eyes
        rect(ctx, cx + 1.5f * u, top + 3.5f * u, u, u, 0xFF1A1C21);
        rect(ctx, cx - 4 * u, top + 8 * u, 8 * u, 12 * u, 0xFF3D6A8A);        // body
        rect(ctx, cx - 8 * u, top + 8 * u, 4 * u, 12 * u, 0xFF4A4E57);        // arms
        rect(ctx, cx + 4 * u, top + 8 * u, 4 * u, 12 * u, 0xFF4A4E57);
        rect(ctx, cx - 4 * u, top + 20 * u, 4 * u, 12 * u, 0xFF2F3561);       // legs
        rect(ctx, cx, top + 20 * u, 4 * u, 12 * u, 0xFF2B3058);

        if (!ModConfig.enabled) {
            String off = Model.tr("hitboxreveal.preview.off", "Mod is off");
            ctx.drawText(tr, off, cx - tr.getWidth(off) / 2, py0 + 10, HitboxConfigScreen.MUTE, false);
            return;
        }

        // the hitbox: 0.6 x 1.8 blocks, scaled around its centre like the in-game renderer
        float scale = ModConfig.playerSizePreset == 1 ? ModConfig.playerSizeMin : ModConfig.playerSizePreset == 2 ? ModConfig.playerSizeMax : 1f;
        float bh = H * scale, bw = H / 3f * scale;
        float midY = ground - H / 2f;
        int bx0 = Math.round(cx - bw / 2), bx1 = Math.round(cx + bw / 2);
        int by0 = Math.round(midY - bh / 2), by1 = Math.round(midY + bh / 2);

        double t = System.currentTimeMillis() / 1000.0;
        float alpha = ModConfig.pulse ? (float) (0.6 + 0.4 * Math.sin(t * ModConfig.pulseSpeed * Math.PI * 2)) : 1f;

        int bottom = ModConfig.colorDefault & 0xFFFFFF;
        int topC = ModConfig.gradientEnabled ? ModConfig.colorGradientTop & 0xFFFFFF : bottom;
        if (ModConfig.gradientFlip && ModConfig.gradientEnabled) { int s = topC; topC = bottom; bottom = s; }
        int fa = Math.round(ModConfig.fillOpacity * alpha * 255);
        if (fa > 2) ctx.fillGradient(bx0, by0, bx1, by1, fa << 24 | topC, fa << 24 | bottom);

        int la = Math.round(alpha * 255) << 24;
        int lt = Math.max(1, Math.round(ModConfig.lineWidth / 2f));
        if (ModConfig.outline) {
            int cTop = la | topC, cBot = la | bottom;
            if (ModConfig.cornerOnly) {
                int cl = Math.max(2, Math.round(ModConfig.cornerLength / 1.8f * H * scale));
                int clx = Math.min(cl, (bx1 - bx0) / 2), cly = Math.min(cl, (by1 - by0) / 2);
                ctx.fill(bx0, by0, bx0 + clx, by0 + lt, cTop); ctx.fill(bx1 - clx, by0, bx1, by0 + lt, cTop);
                ctx.fill(bx0, by1 - lt, bx0 + clx, by1, cBot); ctx.fill(bx1 - clx, by1 - lt, bx1, by1, cBot);
                ctx.fillGradient(bx0, by0, bx0 + lt, by0 + cly, cTop, cTop); ctx.fillGradient(bx1 - lt, by0, bx1, by0 + cly, cTop, cTop);
                ctx.fillGradient(bx0, by1 - cly, bx0 + lt, by1, cBot, cBot); ctx.fillGradient(bx1 - lt, by1 - cly, bx1, by1, cBot, cBot);
            } else {
                ctx.fill(bx0, by0, bx1, by0 + lt, cTop);
                ctx.fill(bx0, by1 - lt, bx1, by1, cBot);
                ctx.fillGradient(bx0, by0, bx0 + lt, by1, cTop, cBot);
                ctx.fillGradient(bx1 - lt, by0, bx1, by1, cTop, cBot);
            }
        }
        int eyeY = Math.round(ground - H * 1.62f / 1.8f);
        if (ModConfig.eyeHeightBox) {
            for (int dx = bx0; dx < bx1; dx += 4) ctx.fill(dx, eyeY, Math.min(dx + 2, bx1), eyeY + 1, la | bottom);
        }
        if (ModConfig.lookVector) {
            int len = Math.min(px1 - 8 - cx, Math.round(ModConfig.lookVectorLength / 1.8f * H));
            int lw = Math.max(1, Math.round(ModConfig.lookVectorWidth / 2f));
            int ex = cx + len;
            ctx.fill(cx, eyeY, ex, eyeY + lw, la | bottom);
            for (int i = 1; i <= 4; i++) {
                ctx.fill(ex - i, eyeY - i, ex - i + 1, eyeY - i + 1, la | bottom);
                ctx.fill(ex - i, eyeY + lw - 1 + i, ex - i + 1, eyeY + lw + i, la | bottom);
            }
        }

        String info = ModConfig.permanent ? Model.tr("hitboxreveal.preview.permanent", "Stays until you leave")
                : String.format(Model.tr("hitboxreveal.preview.time", "Shows for %.1f s after a hit"), ModConfig.revealTicks / 20f);
        ctx.drawText(tr, tr.trimToWidth(info, px1 - px0 - 12), px0 + 6, py1 - 16, HitboxConfigScreen.MUTE, false);
    }

    private static void rect(DrawContext ctx, float x, float y, float w, float h, int color) {
        ctx.fill(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), color);
    }
}
