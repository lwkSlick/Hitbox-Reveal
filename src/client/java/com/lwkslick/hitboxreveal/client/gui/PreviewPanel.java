package com.lwkslick.hitboxreveal.client.gui;

import com.lwkslick.hitboxreveal.client.mixin.DrawContextAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PlayerSkinWidget;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.function.Supplier;

import static com.lwkslick.hitboxreveal.client.gui.HitboxConfigScreen.*;

/** The fixed right-hand panel: your own skin in 3D with its hitbox, drawn from the current settings. */
final class PreviewPanel {
    private static final String[] POSES = {"Stand", "Walk", "Sneak"};
    private static final String[] STATES = {"Just hit", "Aimed at", "Friend", "Fading out", "My box"};

    private float yaw = 155f, pitch = 12f, zoom = 1f;
    private int pose, mode;
    private boolean dragging;
    private double lastX, lastY;
    private final long start = System.currentTimeMillis();

    private PlayerEntityModel wide, slim;
    private Supplier<SkinTextures> skin;
    private boolean loadFailed;

    // last drawn layout, for clicks
    private int x, y, w, h, stageY0, stageY1, poseY, statesY;

    private void load(MinecraftClient client) {
        if (wide != null || loadFailed) return;
        try {
            skin = client.getSkinProvider().supplySkinTextures(client.getGameProfile(), true);
            PlayerSkinWidget widget = new PlayerSkinWidget(10, 10, client.getLoadedEntityModels(), skin);
            for (Field f : PlayerSkinWidget.class.getDeclaredFields()) {
                if (f.getType() != PlayerEntityModel.class) continue;
                f.setAccessible(true);
                PlayerEntityModel m = (PlayerEntityModel) f.get(widget);
                if (wide == null) wide = m; else if (slim == null) slim = m;
            }
            if (wide == null) loadFailed = true;
        } catch (Throwable t) {
            loadFailed = true;
        }
    }

    void draw(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, int mx, int my, @Nullable PreviewState.Ent entity) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        MinecraftClient client = MinecraftClient.getInstance();
        load(client);

        ctx.fill(x, y, x + w, y + h, RAIL);
        ctx.fill(x, y, x + 1, y + h, LINE);
        ctx.drawText(tr, Model.tr("hitboxreveal.preview", "Live preview"), x + 8, y + 10, INK, true);

        // Stand / Walk / Sneak
        poseY = y + 24;
        segmented(ctx, tr, x + 8, poseY, w - 16, POSES, "hitboxreveal.preview.pose.", pose, mx, my);

        // Stage
        stageY0 = poseY + 18;
        statesY = y + h - stateRowsH(tr) - 6;
        stageY1 = statesY - 6;
        int sx0 = x + 8, sx1 = x + w - 8;
        ctx.fill(sx0, stageY0, sx1, stageY1, 0xFF0B0C0F);
        outline(ctx, sx0, stageY0, sx1, stageY1, LINE);
        // floor glow
        int fy = stageY0 + (stageY1 - stageY0) * 4 / 5;
        ctx.fillGradient(sx0 + 1, fy - 20, sx1 - 1, stageY1 - 1, 0x00000000, 0xFF14161B);

        float seconds = (System.currentTimeMillis() - start) / 1000f;
        int stageH = stageY1 - stageY0;
        float scale = stageH * 0.8f / 2.1f * zoom;
        Identifier tex = null;
        PlayerEntityModel model = null;
        if (skin != null && wide != null) {
            try {
                SkinTextures st = skin.get();
                tex = st.body().texturePath();
                model = String.valueOf(st.model()).toLowerCase().contains("slim") && slim != null ? slim : wide;
            } catch (Throwable ignored) {}
        }
        ((DrawContextAccessor) ctx).hitboxreveal$getState().addSpecialElement(new PreviewState(
                model, tex, yaw, pitch, pose, mode, seconds, entity,
                sx0 + 1, stageY0 + 1, sx1 - 1, stageY1 - 1, scale, null));

        if (!dragging && in(mx, my, sx0, stageY0, sx1, stageY1)) {
            String hint = Model.tr("hitboxreveal.preview.hint", "Drag to turn, scroll to zoom");
            ctx.drawText(tr, tr.trimToWidth(hint, sx1 - sx0 - 8), sx0 + 4, stageY1 - 12, DIM, true);
        }

        // State chips
        int cx = x + 8, cy = statesY;
        for (int i = 0; i < STATES.length; i++) {
            String s = Model.tr("hitboxreveal.preview.state." + i, STATES[i]);
            int cw = tr.getWidth(s) + 8;
            if (cx + cw > x + w - 8 && cx > x + 8) { cx = x + 8; cy += 15; }
            boolean sel = mode == i, hov = in(mx, my, cx, cy, cx + cw, cy + 13);
            ctx.fill(cx, cy, cx + cw, cy + 13, sel ? 0xFF1E2230 : hov ? 0xFF16181D : 0xFF0F1114);
            outline(ctx, cx, cy, cx + cw, cy + 13, sel ? ACCENT : 0xFF262930);
            ctx.drawText(tr, s, cx + 4, cy + 3, sel ? INK : MUTE, true);
            cx += cw + 3;
        }
    }

    private int stateRowsH(TextRenderer tr) {
        int cx = 0, rows = 1, avail = w - 16;
        for (int i = 0; i < STATES.length; i++) {
            int cw = tr.getWidth(Model.tr("hitboxreveal.preview.state." + i, STATES[i])) + 8;
            if (cx + cw > avail && cx > 0) { cx = 0; rows++; }
            cx += cw + 3;
        }
        return rows * 15 - 2;
    }

    static void segmented(DrawContext ctx, TextRenderer tr, int x, int y, int w, String[] labels, String key, int sel, int mx, int my) {
        int n = labels.length, seg = w / n;
        ctx.fill(x, y, x + seg * n, y + 13, 0xFF0B0C0F);
        outline(ctx, x, y, x + seg * n, y + 13, 0xFF262930);
        for (int i = 0; i < n; i++) {
            int sx = x + i * seg;
            boolean on = sel == i, hov = in(mx, my, sx, y, sx + seg, y + 13);
            if (on) ctx.fill(sx + 1, y + 1, sx + seg - 1, y + 12, 0xFF2A2D34);
            else if (hov) ctx.fill(sx + 1, y + 1, sx + seg - 1, y + 12, 0xFF16181D);
            String s = tr.trimToWidth(key == null ? labels[i] : Model.tr(key + i, labels[i]), seg - 4);
            ctx.drawText(tr, s, sx + (seg - tr.getWidth(s)) / 2, y + 3, on ? INK : MUTE, true);
        }
    }

    boolean mouseClicked(TextRenderer tr, double mx, double my) {
        if (mx < x || mx >= x + w) return false;
        if (my >= poseY && my < poseY + 13) {
            int seg = (w - 16) / 3;
            int i = (int) ((mx - x - 8) / seg);
            if (i >= 0 && i < 3) pose = i;
            return true;
        }
        if (my >= stageY0 && my < stageY1) {
            dragging = true; lastX = mx; lastY = my;
            return true;
        }
        int cx = x + 8, cy = statesY;
        for (int i = 0; i < STATES.length; i++) {
            int cw = tr.getWidth(Model.tr("hitboxreveal.preview.state." + i, STATES[i])) + 8;
            if (cx + cw > x + w - 8 && cx > x + 8) { cx = x + 8; cy += 15; }
            if (in(mx, my, cx, cy, cx + cw, cy + 13)) { mode = i; return true; }
            cx += cw + 3;
        }
        return true;
    }

    boolean mouseDragged(double mx, double my) {
        if (!dragging) return false;
        yaw += (float) (mx - lastX) * 1.5f;
        pitch = Math.max(-30f, Math.min(60f, pitch + (float) (my - lastY) * 1.2f));
        lastX = mx; lastY = my;
        return true;
    }

    void mouseReleased() { dragging = false; }

    boolean mouseScrolled(double mx, double my, double amount) {
        if (mx < x || mx >= x + w || my < stageY0 || my >= stageY1) return mx >= x;
        zoom = Math.max(0.5f, Math.min(2.2f, zoom * (amount > 0 ? 1.1f : 1 / 1.1f)));
        return true;
    }

    boolean contains(double mx) { return mx >= x; }

    static boolean in(double mx, double my, int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }
}
