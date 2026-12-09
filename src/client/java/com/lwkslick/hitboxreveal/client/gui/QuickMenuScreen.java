package com.lwkslick.hitboxreveal.client.gui;

import com.lwkslick.hitboxreveal.client.HitboxRevealClient;
import com.lwkslick.hitboxreveal.client.ModConfig;
import com.lwkslick.hitboxreveal.client.ServerLimits;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * H: a small panel over the game with the toggles you flip mid-fight. The game keeps running.
 * "Edit" picks which rows show. "All settings" opens the full screen. H or Esc closes it.
 */
public class QuickMenuScreen extends Screen {
    private static final int PANEL = 0xF20E1014, LINE = 0xFF1C1F25, INK = 0xFFE7E9EE, MUTE = 0xFF8B909C,
            DIM = 0xFF5B5F69, ACCENT = 0xFF6F8CFF, OFF = 0xFF2A2D35, HOVER = 0xFF15181E, GOLD = 0xFFF5C542;
    private static final int W = 210, ROW = 20, HEAD = 24, FOOT = 24;

    /** A row: a toggle, the mode switch, or the friend action. */
    private record Row(String id, String label, Supplier<String> value, BooleanSupplier on, Runnable click, int limitBit) {}

    private boolean editing = false;
    private double mx, my;

    public QuickMenuScreen() {
        super(Text.translatableWithFallback("hitboxreveal.quick.title", "Hitbox Reveal"));
    }

    private static String t(String key, String english) { return Model.tr("hitboxreveal.quick." + key, english); }

    private static Row toggle(String id, String label, int limitBit) {
        java.lang.reflect.Field f = Model.field(id);
        BooleanSupplier get = () -> { try { return f.getBoolean(null); } catch (IllegalAccessException e) { return false; } };
        return new Row(id, label, () -> get.getAsBoolean() ? t("on", "On") : t("off", "Off"), get,
                () -> { try { f.setBoolean(null, !get.getAsBoolean()); } catch (IllegalAccessException ignored) {} }, limitBit);
    }

    /** Every row the menu can show, in order. */
    private List<Row> pool() {
        List<Row> rows = new ArrayList<>();
        rows.add(toggle("enabled", t("enabled", "Mod"), ServerLimits.MOD));
        rows.add(new Row("mode", t("mode", "Mode"),
                () -> ModConfig.revealAll ? t("mode.all", "Reveal all") : ModConfig.soloAutoReveal ? t("mode.solo", "Solo") : t("mode.hit", "On hit"),
                () -> true, HitboxRevealClient::cycleMode,
                ModConfig.revealAll ? ServerLimits.REVEAL_ALL : ModConfig.soloAutoReveal ? ServerLimits.SOLO : 0));
        rows.add(toggle("cueMaster", t("cues", "PvP cues"), ServerLimits.CUES));
        rows.add(toggle("entityBoxes", t("entities", "Entity boxes"), ServerLimits.ENTITIES));
        rows.add(toggle("styleStreamer", t("streamer", "Streamer mode"), 0));
        rows.add(toggle("mobBoxes", t("mobs", "Mob boxes"), ServerLimits.ENTITIES));
        rows.add(toggle("distanceLabel", t("distance", "Distance label"), 0));
        rows.add(toggle("selfReveal", t("self", "My box"), 0));
        return rows;
    }

    /** The player under your crosshair, if any. Friends are added from here now that there is no friend key. */
    private PlayerEntity target() {
        if (client == null || !(client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult ehr)) return null;
        if (!(ehr.getEntity() instanceof PlayerEntity p) || HitboxRevealClient.isHidden(p, client)) return null;
        return p;
    }

    private List<Row> visibleRows() {
        List<Row> out = new ArrayList<>();
        for (Row r : pool()) if (editing || !ModConfig.styleQuickHidden.contains(r.id())) out.add(r);
        PlayerEntity p = editing ? null : target();
        if (p != null) {
            String name = p.getName().getString();
            boolean friend = ModConfig.friends.contains(name);
            out.add(new Row("friend", t("friend", "Friend") + ": " + name,
                    () -> friend ? t("friend.remove", "Remove") : t("friend.add", "Add"), () -> friend,
                    () -> { if (!ModConfig.friends.remove(name)) ModConfig.friends.add(name); }, 0));
        }
        return out;
    }

    private int x0() { return (width - W) / 2; }
    private int y0(int rows) { return (height - (HEAD + rows * ROW + FOOT)) / 2; }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x55000000); // light dim, no blur, so the fight stays readable
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        mx = mouseX; my = mouseY;
        List<Row> rows = visibleRows();
        int x0 = x0(), x1 = x0 + W, y0 = y0(rows.size()), y1 = y0 + HEAD + rows.size() * ROW + FOOT;

        ctx.fill(x0, y0, x1, y1, PANEL);
        ctx.fill(x0, y0, x1, y0 + 1, ACCENT);
        ctx.drawText(textRenderer, title, x0 + 10, y0 + 8, INK, false);
        String edit = editing ? t("done", "Done") : t("edit", "Edit");
        int ew = textRenderer.getWidth(edit);
        boolean editHover = in(x1 - ew - 16, y0 + 3, x1 - 4, y0 + HEAD - 3);
        ctx.drawText(textRenderer, edit, x1 - ew - 10, y0 + 8, editHover ? INK : MUTE, false);

        int y = y0 + HEAD;
        for (Row r : rows) {
            boolean limited = ServerLimits.has(r.limitBit());
            boolean hidden = ModConfig.styleQuickHidden.contains(r.id());
            if (in(x0, y, x1, y + ROW) && !limited) ctx.fill(x0 + 1, y, x1 - 1, y + ROW, HOVER);
            ctx.fill(x0 + 8, y, x1 - 8, y + 1, LINE);
            int lx = x0 + 10;
            if (editing) {
                ctx.fill(lx, y + 6, lx + 8, y + 14, hidden ? OFF : ACCENT);
                lx += 14;
            }
            ctx.drawText(textRenderer, textRenderer.trimToWidth(r.label(), W - 100), lx, y + 6,
                    editing && hidden ? DIM : limited ? DIM : INK, false);
            if (limited) {
                String l = t("limited", "Server");
                ctx.drawText(textRenderer, l, x1 - 10 - textRenderer.getWidth(l), y + 6, GOLD, false);
            } else if (!editing) {
                String v = r.value().get();
                int vw = Math.max(30, textRenderer.getWidth(v) + 12);
                boolean on = r.on().getAsBoolean();
                ctx.fill(x1 - 10 - vw, y + 3, x1 - 10, y + ROW - 3, on ? ACCENT : OFF);
                ctx.drawText(textRenderer, v, x1 - 10 - vw + (vw - textRenderer.getWidth(v)) / 2, y + 6, on ? 0xFF0B0C0F : MUTE, false);
            }
            y += ROW;
        }

        String all = t("all", "All settings");
        boolean allHover = in(x0, y, x1, y1);
        ctx.fill(x0 + 8, y, x1 - 8, y + 1, LINE);
        ctx.drawText(textRenderer, all + "  ›", x0 + 10, y + 8, allHover ? INK : MUTE, false);
        String hint = editing ? t("hint.edit", "Click to show or hide") : t("hint", "H to close");
        ctx.drawText(textRenderer, hint, x1 - 10 - textRenderer.getWidth(hint), y + 8, DIM, false);
    }

    private boolean in(int ax, int ay, int bx, int by) { return mx >= ax && mx < bx && my >= ay && my < by; }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        mx = mouseX; my = mouseY;
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        List<Row> rows = visibleRows();
        int x0 = x0(), x1 = x0 + W, y0 = y0(rows.size());
        String edit = editing ? t("done", "Done") : t("edit", "Edit");
        if (in(x1 - textRenderer.getWidth(edit) - 16, y0 + 3, x1 - 4, y0 + HEAD - 3)) { editing = !editing; click(); return true; }
        int y = y0 + HEAD;
        for (Row r : rows) {
            if (in(x0, y, x1, y + ROW)) {
                if (editing) {
                    if (!ModConfig.styleQuickHidden.remove(r.id())) ModConfig.styleQuickHidden.add(r.id());
                } else if (!ServerLimits.has(r.limitBit())) {
                    r.click().run();
                }
                click();
                return true;
            }
            y += ROW;
        }
        if (in(x0, y, x1, y + FOOT)) {
            ModConfig.save();
            if (client != null) client.setScreen(new HitboxConfigScreen(null));
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void click() {
        if (client != null) client.getSoundManager().play(
                net.minecraft.client.sound.PositionedSoundInstance.ui(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (HitboxRevealClient.menuKey != null && HitboxRevealClient.menuKey.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        ModConfig.save();
        super.close();
    }
}
