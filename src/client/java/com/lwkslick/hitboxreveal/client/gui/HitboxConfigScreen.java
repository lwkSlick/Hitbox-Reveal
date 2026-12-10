package com.lwkslick.hitboxreveal.client.gui;

import com.lwkslick.hitboxreveal.client.ModConfig;
import com.lwkslick.hitboxreveal.client.gui.Model.Bool;
import com.lwkslick.hitboxreveal.client.gui.Model.Choice;
import com.lwkslick.hitboxreveal.client.gui.Model.Color;
import com.lwkslick.hitboxreveal.client.gui.Model.Group;
import com.lwkslick.hitboxreveal.client.gui.Model.Num;
import com.lwkslick.hitboxreveal.client.gui.Model.Opt;
import com.lwkslick.hitboxreveal.client.gui.Model.Tab;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

/**
 * Hitbox Reveal's settings screen. Tabs stay fixed on the left, the 3D preview stays fixed on the right,
 * and only the settings in the middle scroll.
 */
public class HitboxConfigScreen extends Screen {

    // Palette (ARGB; text needs full alpha to be drawn)
    static final int BG = 0xE60C0D10, RAIL = 0xF008090B, CARD = 0xFF111317, CARD_HOVER = 0xFF16181D, LINE = 0xFF1F2228;
    static final int INK = 0xFFE7E9EE, MUTE = 0xFF8B909C, DIM = 0xFF50545E, ACCENT = 0xFF6F8CFF, TRACK = 0xFF2A2D34, SEL = 0xFF181B22;
    static final int WARN = 0xFFF5C542, BAD = 0xFFFF6A6A, GOOD = 0xFF4FD1A5;

    private static final int ROW = 24, ROW_SHORT = 20, TITLE_H = 14, GAP = 8, CONTENT_TOP = 50;
    private static final int PW = 128, PH = 186;
    private static final int[] PALETTE = {
            0xFFFF00, 0xF5C542, 0xFF8A3D, 0xFF4D4D, 0xFF0000, 0xFF4FD8, 0xB78CFF, 0x6F8CFF, 0x0000FF,
            0x6FD3FF, 0x00FFFF, 0x4FD1A5, 0x00FF00, 0x8BC34A, 0xFFFFFF, 0xB9BDC7, 0x5B5F69, 0x000000};
    private static final List<Integer> RECENT = new ArrayList<>();
    private static final ArrayDeque<Map<String, Object>> UNDO = new ArrayDeque<>();

    private final Screen parent;
    private final List<Tab> tabs = Model.build();
    private Tab tab = tabs.get(0);
    private final PreviewPanel preview = new PreviewPanel();
    private TextFieldWidget search, friendField, numField, hexField;
    private double mx, my, scroll;
    private int contentHeight;
    private Num dragging;
    private int dragX0, dragX1;
    private Num editing;
    private int editX, editY;
    private long resetAllArmed;
    private String status = "";
    private long statusUntil;
    private @Nullable Group lastEntity;
    private final String version = FabricLoader.getInstance().getModContainer("hitboxreveal")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");

    // Color picker
    private boolean picking;
    private @Nullable Color pickOpt;
    private @Nullable String pickName;
    private int pickOrig, pickX, pickY, pickDrag;
    private float ph, ps, pv;

    public HitboxConfigScreen(Screen parent) {
        super(Text.translatableWithFallback("hitboxreveal.screen.title", "Hitbox Reveal"));
        this.parent = parent;
    }

    // ── Layout ───────────────────────────────────────────────────────────

    private int railW() { return MathHelper.clamp(width / 6, 92, 128); }
    private int previewW() { return MathHelper.clamp((int) (width * 0.3), 120, 220); }
    private int mainX0() { return railW() + 8; }
    private int mainX1() { return width - previewW() - 8; }
    private int controlW() { return MathHelper.clamp((mainX1() - mainX0()) * 45 / 100, 70, 150); }

    private enum Kind { TITLE, HEADER, OPT, FRIEND, FRIEND_ADD, PINNED, PRESET, SHARE, EMPTY }

    private record Item(Kind kind, int y, int h, Group group, Opt opt, String text, Model.Preset preset, boolean indent) {}

    private record Card(int y0, int y1) {}

    private final List<Item> items = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();

    private String query() { return search == null ? "" : search.getText().trim().toLowerCase(); }

    private int y;

    private void add(Kind k, int h, Group g, Opt o, String text, Model.Preset p, boolean indent) {
        items.add(new Item(k, y, h, g, o, text, p, indent));
        y += h;
    }

    private void title(String text) { add(Kind.TITLE, TITLE_H, null, null, text, null, false); }

    private int rowH(Opt o) { return o.desc.isEmpty() ? ROW_SHORT : ROW; }

    private void layout() {
        items.clear();
        cards.clear();
        y = CONTENT_TOP + 4 - (int) scroll;
        String q = query();
        if (!q.isEmpty()) {
            boolean any = false;
            for (Tab t : tabs) {
                int c0 = -1;
                for (Group g : t.groups) for (Opt o : g.opts) {
                    if (!(o.matches(q) || g.title.toLowerCase().contains(q))) continue;
                    if (c0 < 0) { title(t.title); c0 = y; }
                    String label = g.collapsible ? g.title + " · " + o.label : o.label;
                    add(Kind.OPT, rowH(o), g, o, label, null, false);
                }
                if (c0 >= 0) { cards.add(new Card(c0, y)); y += GAP; any = true; }
            }
            if (!any) add(Kind.EMPTY, 20, null, null, Model.tr("hitboxreveal.search.none", "No settings match your search"), null, false);
        } else {
            layoutGroups(tab);
            if (tab.friends) {
                title(Model.tr("hitboxreveal.group.friendList", "Friends and pinned players"));
                int c0 = y;
                add(Kind.FRIEND_ADD, ROW, null, null, null, null, false);
                for (String name : ModConfig.friends) add(Kind.FRIEND, ROW_SHORT, null, null, name, null, false);
                for (String name : new TreeSet<>(ModConfig.pinnedColors.keySet())) add(Kind.PINNED, ROW_SHORT, null, null, name, null, false);
                if (ModConfig.friends.isEmpty() && ModConfig.pinnedColors.isEmpty())
                    add(Kind.EMPTY, ROW_SHORT, null, null, Model.tr("hitboxreveal.friends.empty", "No friends or pinned players yet"), null, false);
                cards.add(new Card(c0, y));
                y += GAP;
            }
            if (tab.presets) {
                title(Model.tr("hitboxreveal.group.presets", "Presets"));
                int c0 = y;
                for (Model.Preset p : Model.PRESETS) add(Kind.PRESET, 28, null, null, p.title(), p, false);
                cards.add(new Card(c0, y));
                y += GAP;
                title(Model.tr("hitboxreveal.group.share", "Share code"));
                c0 = y;
                add(Kind.SHARE, 26, null, null, null, null, false);
                cards.add(new Card(c0, y));
                y += GAP;
            }
        }
        contentHeight = y + (int) scroll - CONTENT_TOP;
    }

    private void layoutGroups(Tab t) {
        int runStart = -1;
        for (Group g : t.groups) {
            if (g.collapsible) {
                if (runStart < 0) {
                    title(Model.tr("hitboxreveal.group.entityTypes", "Entity types"));
                    runStart = y;
                }
                add(Kind.HEADER, ROW_SHORT, g, null, g.title, null, false);
                if (!g.collapsed) for (Opt o : g.opts) add(Kind.OPT, rowH(o), g, o, o.label, null, true);
                continue;
            }
            if (runStart >= 0) { cards.add(new Card(runStart, y)); y += GAP; runStart = -1; }
            title(g.title);
            int c0 = y;
            for (Opt o : g.opts) add(Kind.OPT, rowH(o), g, o, o.label, null, false);
            cards.add(new Card(c0, y));
            y += GAP;
        }
        if (runStart >= 0) { cards.add(new Card(runStart, y)); y += GAP; }
    }

    private void clampScroll() {
        int visible = height - CONTENT_TOP;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - visible + 8)));
    }

    // ── Lifecycle ────────────────────────────────────────────────────────

    @Override
    protected void init() {
        String keep = search == null ? "" : search.getText();
        search = field(40, "hitboxreveal.search", "Search all settings");
        search.setText(keep);
        search.setChangedListener(s -> scroll = 0);

        String keepFriend = friendField == null ? "" : friendField.getText();
        friendField = field(16, "hitboxreveal.friends.placeholder", "Player name");
        friendField.setText(keepFriend);

        numField = field(10, null, null);
        numField.visible = false;
        editing = null;

        hexField = field(7, null, null);
        hexField.visible = picking;
        hexField.setChangedListener(this::hexTyped);
        if (picking) hexField.setText(hex(currentPick()));
    }

    private TextFieldWidget field(int max, @Nullable String key, @Nullable String placeholder) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, 0, 0, 60, 10, Text.empty());
        f.setDrawsBackground(false);
        f.setMaxLength(max);
        if (key != null) f.setPlaceholder(Text.translatableWithFallback(key, placeholder));
        addSelectableChild(f);
        return f;
    }

    @Override
    public void close() {
        if (picking) closePicker(true);
        commitNum();
        ModConfig.sanitize();
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }

    // ── Undo ─────────────────────────────────────────────────────────────

    private static Object copy(Object v) {
        if (v instanceof List<?> l) return new ArrayList<>(l);
        if (v instanceof Map<?, ?> m) return new HashMap<>(m);
        return v;
    }

    /** Remembers every setting so the next change can be undone. */
    static void push() {
        Map<String, Object> snap = new HashMap<>();
        for (Field f : ModConfig.class.getFields()) {
            int m = f.getModifiers();
            if (!Modifier.isStatic(m) || Modifier.isFinal(m)) continue;
            try { snap.put(f.getName(), copy(f.get(null))); } catch (IllegalAccessException ignored) {}
        }
        UNDO.push(snap);
        while (UNDO.size() > 60) UNDO.removeLast();
    }

    private void undo() {
        Map<String, Object> snap = UNDO.poll();
        if (snap == null) { toast(Model.tr("hitboxreveal.undo.none", "Nothing to undo")); return; }
        for (Map.Entry<String, Object> e : snap.entrySet()) {
            try { ModConfig.class.getField(e.getKey()).set(null, copy(e.getValue())); } catch (ReflectiveOperationException ignored) {}
        }
        toast(Model.tr("hitboxreveal.undo.done", "Undone"));
    }

    private static boolean isDefault(Opt o) {
        Object d = ModConfig.DEFAULTS.get(o.id), v = o.raw();
        if (d instanceof Number a && v instanceof Number b && !(d instanceof Integer && o instanceof Color))
            return Math.abs(a.doubleValue() - b.doubleValue()) < 1e-4;
        return Objects.equals(d, v);
    }

    private void toast(String msg) {
        status = msg;
        statusUntil = System.currentTimeMillis() + 2500;
    }

    // ── Drawing ──────────────────────────────────────────────────────────

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        mx = mouseX; my = mouseY;
        layout();
        clampScroll();
        layout();

        ctx.fill(0, 0, width, height, BG);
        drawRail(ctx);
        drawHeader(ctx, mouseX, mouseY, delta);

        ctx.enableScissor(railW(), CONTENT_TOP, width - previewW(), height);
        Opt tip = drawContent(ctx, mouseX, mouseY, delta);
        ctx.disableScissor();

        int visible = height - CONTENT_TOP;
        if (contentHeight > visible) {
            int trackH = visible - 8;
            int barH = Math.max(20, trackH * visible / contentHeight);
            int barY = CONTENT_TOP + 4 + (int) ((trackH - barH) * (scroll / Math.max(1, contentHeight - visible + 8)));
            ctx.fill(mainX1() + 3, barY, mainX1() + 5, barY + barH, 0xFF2A2D34);
        }

        preview.draw(ctx, textRenderer, width - previewW(), 0, previewW(), height, mouseX, mouseY, entityForPreview());

        if (System.currentTimeMillis() < statusUntil) {
            int tw = textRenderer.getWidth(status) + 12, cx = (mainX0() + mainX1()) / 2;
            ctx.fill(cx - tw / 2, height - 24, cx + tw / 2, height - 8, 0xF0181B22);
            outline(ctx, cx - tw / 2, height - 24, cx + tw / 2, height - 8, 0xFF2A2D34);
            ctx.drawText(textRenderer, status, cx - tw / 2 + 6, height - 20, INK, true);
        }

        if (picking) drawPicker(ctx, mouseX, mouseY, delta);
        else if (tip != null) ctx.drawTooltip(textRenderer, Text.literal(tip.desc), mouseX, mouseY);
    }

    private @Nullable PreviewState.Ent entityForPreview() {
        if (!query().isEmpty() || !"entities".equals(tab.id) || !ModConfig.entityBoxes) return null;
        Group g = lastEntity;
        if (g == null || g.opts.size() < 4 || !(g.opts.get(0) instanceof Bool on) || !on.get()) return null;
        String key = g.key.startsWith("entity.") ? g.key.substring(7) : g.key;
        float[] size = switch (key) {
            case "arrow", "spectralArrow", "trident" -> new float[]{0.5f, 0.5f};
            case "windCharge", "witherSkull", "shulkerBullet" -> new float[]{0.3125f, 0.3125f};
            case "fireball" -> new float[]{1f, 1f};
            case "tnt" -> new float[]{0.98f, 0.98f};
            case "tntMinecart" -> new float[]{0.98f, 0.7f};
            case "endCrystal" -> new float[]{1.6f, 1.6f};
            case "areaEffectCloud" -> new float[]{1.6f, 0.5f};
            case "evokerFangs" -> new float[]{0.5f, 0.8f};
            case "boat" -> new float[]{1.375f, 0.5625f};
            default -> new float[]{0.25f, 0.25f};
        };
        float multi = g.opts.get(2) instanceof Num n ? (float) n.get() : 1f;
        int color = g.opts.get(1) instanceof Color c ? c.get() : 0xFFFFFFFF;
        boolean outlineOnly = g.opts.get(3) instanceof Bool b && b.get();
        return new PreviewState.Ent(size[0] * multi, size[1] * multi, color, outlineOnly);
    }

    private void drawRail(DrawContext ctx) {
        int w = railW();
        ctx.fill(0, 0, w, height, RAIL);
        ctx.fill(w - 1, 0, w, height, LINE);
        // logo: a little hitbox
        outline(ctx, 8, 8, 20, 22, ACCENT);
        ctx.fill(11, 10, 17, 14, ACCENT);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(title.getString(), w - 30), 24, 8, INK, true);
        ctx.drawText(textRenderer, "v" + version, 24, 18, DIM, true);

        int ty = 34;
        for (Tab t : tabs) {
            boolean sel = t == tab && query().isEmpty();
            boolean hover = in(4, ty, w - 4, ty + 18);
            if (sel) { ctx.fill(4, ty, w - 4, ty + 18, SEL); ctx.fill(4, ty, 6, ty + 18, ACCENT); }
            else if (hover) ctx.fill(4, ty, w - 4, ty + 18, 0xFF111317);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(t.title, w - 20), 12, ty + 5, sel ? INK : hover ? 0xFFCFD3DB : MUTE, true);
            ty += 20;
        }

        boolean armed = System.currentTimeMillis() < resetAllArmed;
        button(ctx, 6, height - 70, w - 6, height - 54, Model.tr("hitboxreveal.quickMenu", "Quick menu"), false, MUTE);
        button(ctx, 6, height - 50, w - 6, height - 34,
                armed ? Model.tr("hitboxreveal.resetAll.confirm", "Sure? Click") : Model.tr("hitboxreveal.resetAll", "Reset all"),
                false, armed ? BAD : MUTE);
        button(ctx, 6, height - 26, w - 6, height - 8, Model.tr("hitboxreveal.done", "Done"), true, 0);
    }

    private int headerButtonsX() {
        int uw = textRenderer.getWidth(Model.tr("hitboxreveal.undo", "Undo")) + 10;
        int rw = textRenderer.getWidth(Model.tr("hitboxreveal.resetSection", "Reset tab")) + 10;
        return mainX1() - uw - rw - 4;
    }

    private void drawHeader(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x0 = mainX0(), x1 = mainX1();
        String q = query();
        String t = q.isEmpty() ? tab.title : Model.tr("hitboxreveal.search.results", "Search");
        String s = q.isEmpty() ? tab.sub : countMatches() + Model.tr("hitboxreveal.search.count", " settings match");
        int bx = headerButtonsX();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(t, bx - x0 - 4), x0, 7, INK, true);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(s, bx - x0 - 4), x0, 18, MUTE, true);

        String undo = Model.tr("hitboxreveal.undo", "Undo"), reset = Model.tr("hitboxreveal.resetSection", "Reset tab");
        int uw = textRenderer.getWidth(undo) + 10;
        button(ctx, bx, 6, bx + uw, 20, undo, false, UNDO.isEmpty() ? DIM : MUTE);
        button(ctx, bx + uw + 4, 6, x1, 20, reset, false, q.isEmpty() ? MUTE : DIM);

        // search box, full width
        ctx.fill(x0, 30, x1, 44, 0xFF0B0C0F);
        outline(ctx, x0, 30, x1, 44, search.isFocused() ? ACCENT : 0xFF262930);
        // magnifier
        outline(ctx, x0 + 4, 33, x0 + 10, 39, MUTE);
        ctx.fill(x0 + 10, 39, x0 + 12, 41, MUTE);
        search.setX(x0 + 16); search.setY(33); search.setWidth(x1 - x0 - 20);
        search.render(ctx, mouseX, mouseY, delta);
        ctx.fill(railW(), CONTENT_TOP - 2, width - previewW(), CONTENT_TOP - 1, LINE);
    }

    private int countMatches() {
        int n = 0;
        for (Item it : items) if (it.kind == Kind.OPT) n++;
        return n;
    }

    private Opt drawContent(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x0 = mainX0(), x1 = mainX1();
        for (Card c : cards) {
            ctx.fill(x0, c.y0, x1, c.y1, CARD);
            outline(ctx, x0, c.y0, x1, c.y1, LINE);
        }
        Opt tip = null;
        int cw = controlW(), cx = x1 - 8 - cw;
        boolean overContent = my >= CONTENT_TOP && !picking;
        friendField.visible = false;
        numField.visible = false;
        for (Item it : items) {
            if (it.y + it.h < CONTENT_TOP || it.y > height) continue;
            boolean hover = overContent && in(x0, it.y, x1, it.y + it.h);
            boolean first = isFirstInCard(it);
            switch (it.kind) {
                case TITLE -> ctx.drawText(textRenderer, it.text, x0 + 2, it.y + 3, MUTE, true);
                case EMPTY -> ctx.drawText(textRenderer, it.text, x0 + 8, it.y + (it.h - 8) / 2, MUTE, true);
                case HEADER -> {
                    Group g = it.group;
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!first) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    ctx.drawText(textRenderer, g.collapsed ? "▸" : "▾", x0 + 8, it.y + 6, MUTE, true);
                    ctx.fill(x0 + 18, it.y + 6, x0 + 26, it.y + 14, 0xFF000000 | g.dot.getAsInt());
                    ctx.drawText(textRenderer, g.title, x0 + 31, it.y + 6, INK, true);
                    String sum = g.summary.get();
                    ctx.drawText(textRenderer, sum, x1 - 10 - textRenderer.getWidth(sum), it.y + 6, MUTE, true);
                }
                case OPT -> {
                    Opt o = it.opt;
                    boolean on = o.isAvailable();
                    if (hover && on) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!first) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    int lx = x0 + (it.indent ? 18 : 8);
                    int labelW = Math.max(10, cx - lx - 14);
                    boolean hasDesc = !o.desc.isEmpty();
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(it.text, labelW), lx, it.y + (hasDesc ? 4 : 6), on ? INK : DIM, true);
                    if (hasDesc) {
                        String d = textRenderer.trimToWidth(o.desc, labelW);
                        ctx.drawText(textRenderer, d, lx, it.y + 14, on ? MUTE : DIM, false);
                        if (hover && d.length() < o.desc.length() && mx < cx - 12) tip = o;
                    }
                    if (o.isLimited()) {
                        String lim = Model.tr("hitboxreveal.limited", "Limited by this server");
                        lim = textRenderer.trimToWidth(lim, cw);
                        ctx.drawText(textRenderer, lim, x1 - 8 - textRenderer.getWidth(lim), it.y + it.h / 2 - 4, WARN, true);
                    } else {
                        drawControl(ctx, o, cx, it.y, it.h, cw, on, mouseX, mouseY, delta);
                        if (on && !isDefault(o)) {
                            boolean rh = in(cx - 14, it.y + it.h / 2 - 6, cx - 3, it.y + it.h / 2 + 6);
                            ctx.drawText(textRenderer, "↺", cx - 12, it.y + it.h / 2 - 4, rh ? INK : DIM, true);
                        }
                    }
                }
                case FRIEND_ADD -> {
                    String addL = Model.tr("hitboxreveal.friends.add", "Add friend"), pinL = Model.tr("hitboxreveal.friends.pin", "Pin a color");
                    int aw = textRenderer.getWidth(addL) + 10, pw = textRenderer.getWidth(pinL) + 10;
                    int fx1 = x1 - 8 - aw - pw - 8;
                    ctx.fill(x0 + 8, it.y + 5, fx1, it.y + 19, 0xFF0B0C0F);
                    outline(ctx, x0 + 8, it.y + 5, fx1, it.y + 19, friendField.isFocused() ? ACCENT : 0xFF262930);
                    friendField.visible = !picking;
                    friendField.setX(x0 + 12); friendField.setY(it.y + 8); friendField.setWidth(fx1 - x0 - 16);
                    friendField.render(ctx, mouseX, mouseY, delta);
                    button(ctx, fx1 + 4, it.y + 5, fx1 + 4 + aw, it.y + 19, addL, false, INK);
                    button(ctx, x1 - 8 - pw, it.y + 5, x1 - 8, it.y + 19, pinL, false, INK);
                }
                case FRIEND -> {
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!first) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    ctx.fill(x0 + 8, it.y + 6, x0 + 16, it.y + 14, GOOD);
                    ctx.drawText(textRenderer, it.text, x0 + 22, it.y + 6, INK, true);
                    int nx = x0 + 28 + textRenderer.getWidth(it.text);
                    ctx.drawText(textRenderer, Model.tr("hitboxreveal.friends.friend", "Friend"), nx, it.y + 6, DIM, true);
                    removeLink(ctx, it);
                }
                case PINNED -> {
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!first) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    ctx.drawText(textRenderer, it.text, x0 + 8, it.y + 6, INK, true);
                    Integer pc = ModConfig.pinnedColors.get(it.text);
                    int rx = removeLink(ctx, it);
                    chip(ctx, rx - 8 - chipW(), it.y + it.h / 2 - 7, pc == null ? 0xFFFF4FD8 : pc, true);
                }
                case PRESET -> {
                    Model.Preset p = it.preset;
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!first) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    int col = p.values().get("colorDefault") instanceof Integer c ? c : ModConfig.colorDefault;
                    float fo = p.values().get("fillOpacity") instanceof Float f ? f : 0.25f;
                    ctx.fill(x0 + 8, it.y + 5, x0 + 20, it.y + 23, ((int) (fo * 255) << 24) | (col & 0xFFFFFF));
                    outline(ctx, x0 + 8, it.y + 5, x0 + 20, it.y + 23, 0xFF000000 | col);
                    String apply = Model.tr("hitboxreveal.preset.apply", "Apply");
                    int aw = textRenderer.getWidth(apply) + 12;
                    ctx.drawText(textRenderer, it.text, x0 + 26, it.y + 5, INK, true);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(p.sub(), Math.max(10, x1 - x0 - 44 - aw)), x0 + 26, it.y + 16, MUTE, false);
                    button(ctx, x1 - 8 - aw, it.y + 7, x1 - 8, it.y + 21, apply, false, INK);
                }
                case SHARE -> {
                    String copyL = Model.tr("hitboxreveal.share.copy", "Copy code"), pasteL = Model.tr("hitboxreveal.share.paste", "Paste code");
                    int cw1 = textRenderer.getWidth(copyL) + 10, cw2 = textRenderer.getWidth(pasteL) + 10;
                    String hint = Model.tr("hitboxreveal.share.hint", "Copy your look, or paste a friend's code");
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(hint, Math.max(10, x1 - x0 - cw1 - cw2 - 28)), x0 + 8, it.y + 9, MUTE, true);
                    button(ctx, x1 - 8 - cw2 - 4 - cw1, it.y + 6, x1 - 8 - cw2 - 4, it.y + 20, copyL, false, INK);
                    button(ctx, x1 - 8 - cw2, it.y + 6, x1 - 8, it.y + 20, pasteL, false, INK);
                }
            }
        }
        return tip;
    }

    /** Draws "Remove" at the row's right edge and returns its left x. */
    private int removeLink(DrawContext ctx, Item it) {
        String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
        int rx = mainX1() - 8 - textRenderer.getWidth(rm);
        boolean h = !picking && in(rx - 4, it.y, mainX1(), it.y + it.h);
        ctx.drawText(textRenderer, rm, rx, it.y + it.h / 2 - 4, h ? BAD : MUTE, true);
        return rx;
    }

    private boolean isFirstInCard(Item it) {
        for (Card c : cards) if (c.y0 == it.y) return true;
        return false;
    }

    private int chipW() { return 9 + 4 + textRenderer.getWidth("#DDDDDD") + 6; }

    private void chip(DrawContext ctx, int x, int y, int argb, boolean on) {
        int w = chipW();
        boolean h = on && !picking && in(x, y, x + w, y + 14);
        ctx.fill(x, y, x + w, y + 14, h ? 0xFF16181D : 0xFF0B0C0F);
        outline(ctx, x, y, x + w, y + 14, h ? 0xFF3A3D45 : 0xFF262930);
        ctx.fill(x + 3, y + 3, x + 11, y + 11, on ? 0xFF000000 | argb : dim(argb));
        outline(ctx, x + 2, y + 2, x + 12, y + 12, 0x40FFFFFF);
        ctx.drawText(textRenderer, hex(argb), x + 15, y + 3, on ? 0xFFB9BDC7 : DIM, true);
    }

    private void drawControl(DrawContext ctx, Opt o, int cx, int y, int h, int cw, boolean on, int mouseX, int mouseY, float delta) {
        int cy = y + h / 2;
        if (o instanceof Bool b) {
            toggle(ctx, cx + cw - 20, cy - 5, b.get(), on);
        } else if (o instanceof Num n) {
            int tx0 = cx, tx1 = cx + cw - 38;
            ctx.fill(tx0, cy - 1, tx1, cy + 1, TRACK);
            int kx = tx0 + (int) Math.round((tx1 - tx0) * n.fraction());
            ctx.fill(tx0, cy - 1, kx, cy + 1, on ? ACCENT : DIM);
            ctx.fill(kx - 2, cy - 4, kx + 2, cy + 4, on ? INK : DIM);
            int bx0 = cx + cw - 32, bx1 = cx + cw;
            boolean edit = editing == n;
            boolean bh = on && !picking && in(bx0, cy - 7, bx1, cy + 6);
            ctx.fill(bx0, cy - 7, bx1, cy + 6, 0xFF0B0C0F);
            outline(ctx, bx0, cy - 7, bx1, cy + 6, edit ? ACCENT : bh ? 0xFF3A3D45 : 0xFF262930);
            if (edit) {
                numField.visible = true;
                numField.setX(bx0 + 3); numField.setY(cy - 4); numField.setWidth(bx1 - bx0 - 5);
                editX = bx0; editY = cy - 7;
                numField.render(ctx, mouseX, mouseY, delta);
            } else {
                String v = textRenderer.trimToWidth(n.text(), bx1 - bx0 - 4);
                ctx.drawText(textRenderer, v, bx1 - 3 - textRenderer.getWidth(v), cy - 4, on ? 0xFFB9BDC7 : DIM, true);
            }
        } else if (o instanceof Color c) {
            chip(ctx, cx + cw - chipW(), cy - 7, c.get(), on);
        } else if (o instanceof Choice ch) {
            PreviewPanel.segmented(ctx, textRenderer, cx, cy - 7, cw, ch.options, null, ch.get(),
                    on && !picking ? (int) mx : -1, on && !picking ? (int) my : -1);
        }
    }

    private void button(DrawContext ctx, int x0, int y0, int x1, int y1, String label, boolean primary, int color) {
        boolean h = !picking && in(x0, y0, x1, y1);
        if (primary) ctx.fill(x0, y0, x1, y1, h ? 0xFF8CA3FF : ACCENT);
        else {
            ctx.fill(x0, y0, x1, y1, h ? 0xFF1F2228 : 0xFF121418);
            outline(ctx, x0, y0, x1, y1, h ? 0xFF3A3D45 : 0xFF262930);
        }
        String t = textRenderer.trimToWidth(label, x1 - x0 - 4);
        int c = primary ? 0xFFFFFFFF : h && color != DIM ? INK : color;
        ctx.drawText(textRenderer, t, (x0 + x1 - textRenderer.getWidth(t)) / 2, (y0 + y1) / 2 - 4, c, true);
    }

    static void toggle(DrawContext ctx, int x, int y, boolean value, boolean enabled) {
        int bg = !enabled ? 0xFF1F2228 : value ? ACCENT : TRACK;
        ctx.fill(x, y, x + 20, y + 10, bg);
        int kx = value ? x + 11 : x + 1;
        ctx.fill(kx, y + 1, kx + 8, y + 9, enabled ? 0xFFFFFFFF : 0xFF5B5F69);
    }

    static void outline(DrawContext ctx, int x0, int y0, int x1, int y1, int c) {
        ctx.fill(x0, y0, x1, y0 + 1, c);
        ctx.fill(x0, y1 - 1, x1, y1, c);
        ctx.fill(x0, y0, x0 + 1, y1, c);
        ctx.fill(x1 - 1, y0, x1, y1, c);
    }

    private static int dim(int rgb) {
        int r = (rgb >> 16 & 0xFF) / 3, g = (rgb >> 8 & 0xFF) / 3, b = (rgb & 0xFF) / 3;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static String hex(int argb) { return String.format("#%06X", argb & 0xFFFFFF); }

    private boolean in(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

    // ── Color picker ─────────────────────────────────────────────────────

    private void openPicker(@Nullable Color opt, @Nullable String name, int anchorX1, int anchorY0, int anchorY1) {
        commitNum();
        push();
        pickOpt = opt;
        pickName = name;
        pickOrig = currentPick();
        float[] hsv = toHsv(pickOrig);
        ph = hsv[0]; ps = hsv[1]; pv = hsv[2];
        pickX = MathHelper.clamp(anchorX1 - PW, mainX0(), Math.max(mainX0(), mainX1() - PW));
        pickY = anchorY1 + 3;
        if (pickY + PH > height - 4) pickY = Math.max(4, anchorY0 - PH - 3);
        picking = true;
        hexField.visible = true;
        hexField.setText(hex(pickOrig));
        setFocused(null);
    }

    private int currentPick() {
        if (pickOpt != null) return pickOpt.get();
        if (pickName != null) { Integer c = ModConfig.pinnedColors.get(pickName); return c == null ? 0xFFFF4FD8 : c; }
        return 0xFFFFFFFF;
    }

    private void applyPick(int rgb, boolean updateHex) {
        int alpha = pickOrig & 0xFF000000;
        int argb = (alpha == 0 ? 0xFF000000 : alpha) | (rgb & 0xFFFFFF);
        if (pickOpt != null) pickOpt.set(argb);
        else if (pickName != null) ModConfig.pinnedColors.put(pickName, argb);
        if (updateHex) hexField.setText(hex(argb));
    }

    private void applyHsv() { applyPick(MathHelper.hsvToArgb(ph, ps, pv, 255), true); }

    private void hexTyped(String s) {
        if (!picking) return;
        String t = s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (!t.matches("[0-9a-fA-F]{6}")) return;
        int rgb = Integer.parseInt(t, 16);
        float[] hsv = toHsv(rgb);
        ph = hsv[0]; ps = hsv[1]; pv = hsv[2];
        applyPick(rgb, false);
    }

    private void closePicker(boolean keep) {
        if (!picking) return;
        if (!keep) {
            applyPick(pickOrig, false);
            UNDO.poll(); // nothing changed, so drop the snapshot taken on open
        } else {
            int c = currentPick() & 0xFFFFFF;
            if (c != (pickOrig & 0xFFFFFF)) {
                RECENT.remove((Integer) c);
                RECENT.add(0, c);
                while (RECENT.size() > 10) RECENT.remove(RECENT.size() - 1);
            } else UNDO.poll();
        }
        picking = false;
        pickOpt = null;
        pickName = null;
        pickDrag = 0;
        hexField.visible = false;
        hexField.setFocused(false);
        if (getFocused() == hexField) setFocused(null);
    }

    private static float[] toHsv(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255f, g = (rgb >> 8 & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f;
            if (h < 0) h += 1f;
        }
        return new float[]{h, max == 0 ? 0 : d / max, max};
    }

    private void drawPicker(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = pickX, y = pickY;
        ctx.fill(x - 1, y - 1, x + PW + 1, y + PH + 1, 0xFF000000);
        ctx.fill(x, y, x + PW, y + PH, 0xFF121418);
        outline(ctx, x, y, x + PW, y + PH, 0xFF2A2D34);

        // saturation / value square: each column fades from its full-brightness color to black
        int sx = x + 4, sy = y + 4, sw = 120, sh = 72;
        for (int i = 0; i < sw; i++) {
            int top = MathHelper.hsvToArgb(ph, i / (float) (sw - 1), 1f, 255);
            ctx.fillGradient(sx + i, sy, sx + i + 1, sy + sh, top, 0xFF000000);
        }
        int kx = sx + Math.round(ps * (sw - 1)), ky = sy + Math.round((1 - pv) * (sh - 1));
        outline(ctx, kx - 3, ky - 3, kx + 4, ky + 4, 0xFF000000);
        outline(ctx, kx - 2, ky - 2, kx + 3, ky + 3, 0xFFFFFFFF);

        // hue bar
        int hy = y + 80;
        for (int i = 0; i < sw; i++) ctx.fill(sx + i, hy, sx + i + 1, hy + 8, MathHelper.hsvToArgb(i / (float) sw, 1f, 1f, 255));
        int hx = sx + Math.round(ph * (sw - 1));
        ctx.fill(hx - 2, hy - 2, hx + 3, hy + 10, 0xFF000000);
        ctx.fill(hx - 1, hy - 1, hx + 2, hy + 9, 0xFFFFFFFF);

        // current color + hex
        int ry = y + 92;
        ctx.fill(sx, ry, sx + 13, ry + 13, 0xFF000000 | currentPick());
        outline(ctx, sx, ry, sx + 13, ry + 13, 0x50FFFFFF);
        ctx.fill(sx + 16, ry, x + PW - 4, ry + 13, 0xFF0B0C0F);
        outline(ctx, sx + 16, ry, x + PW - 4, ry + 13, hexField.isFocused() ? ACCENT : 0xFF262930);
        hexField.setX(sx + 20); hexField.setY(ry + 3); hexField.setWidth(PW - 30);
        hexField.render(ctx, mouseX, mouseY, delta);

        ctx.drawText(textRenderer, Model.tr("hitboxreveal.picker.recent", "Recent"), sx, y + 109, MUTE, true);
        if (RECENT.isEmpty()) ctx.drawText(textRenderer, "-", sx, y + 119, DIM, false);
        for (int i = 0; i < RECENT.size(); i++) swatch(ctx, sx + i * 12, y + 118, RECENT.get(i), 10);
        ctx.drawText(textRenderer, Model.tr("hitboxreveal.picker.palette", "Palette"), sx, y + 132, MUTE, true);
        for (int i = 0; i < PALETTE.length; i++) swatch(ctx, sx + (i % 9) * 13, y + 141 + (i / 9) * 13, PALETTE[i], 11);

        picking = false; // let the buttons show hover
        button(ctx, sx + 62, y + PH - 18, x + PW - 4, y + PH - 4, Model.tr("hitboxreveal.done", "Done"), true, 0);
        button(ctx, sx, y + PH - 18, sx + 58, y + PH - 4, Model.tr("hitboxreveal.picker.revert", "Revert"), false, INK);
        picking = true;
    }

    private void swatch(DrawContext ctx, int x, int y, int rgb, int s) {
        boolean sel = (rgb & 0xFFFFFF) == (currentPick() & 0xFFFFFF);
        boolean h = in(x, y, x + s, y + s);
        if (sel || h) ctx.fill(x - 1, y - 1, x + s + 1, y + s + 1, sel ? INK : 0xFF8B909C);
        ctx.fill(x, y, x + s, y + s, 0xFF000000 | rgb);
    }

    private boolean pickerClick(double x, double y) {
        int px = pickX, py = pickY, sx = px + 4;
        if (x < px || x >= px + PW || y < py || y >= py + PH) { closePicker(true); return true; }
        if (y >= py + 4 && y < py + 76) { pickDrag = 1; pickerDrag(x, y); return true; }
        if (y >= py + 78 && y < py + 90) { pickDrag = 2; pickerDrag(x, y); return true; }
        if (y >= py + 92 && y < py + 105) return false; // the hex box
        if (y >= py + 118 && y < py + 128) {
            int i = (int) ((x - sx) / 12);
            if (i >= 0 && i < RECENT.size()) pickSwatch(RECENT.get(i));
            return true;
        }
        if (y >= py + 141 && y < py + 167) {
            int col = (int) ((x - sx) / 13), row = (int) ((y - py - 141) / 13);
            int i = row * 9 + col;
            if (col >= 0 && col < 9 && i >= 0 && i < PALETTE.length) pickSwatch(PALETTE[i]);
            return true;
        }
        if (y >= py + PH - 18 && y < py + PH - 4) {
            if (x < sx + 60) { applyPick(pickOrig, true); float[] hsv = toHsv(pickOrig); ph = hsv[0]; ps = hsv[1]; pv = hsv[2]; }
            else closePicker(true);
        }
        return true;
    }

    private void pickSwatch(int rgb) {
        float[] hsv = toHsv(rgb);
        ph = hsv[0]; ps = hsv[1]; pv = hsv[2];
        applyPick(rgb, true);
    }

    private void pickerDrag(double x, double y) {
        int sx = pickX + 4;
        if (pickDrag == 1) {
            ps = (float) MathHelper.clamp((x - sx) / 119.0, 0, 1);
            pv = 1f - (float) MathHelper.clamp((y - pickY - 4) / 71.0, 0, 1);
        } else if (pickDrag == 2) {
            ph = (float) MathHelper.clamp((x - sx) / 120.0, 0, 0.999);
        }
        applyHsv();
    }

    // ── Number boxes ─────────────────────────────────────────────────────

    private void startEdit(Num n) {
        commitNum();
        editing = n;
        numField.setText(n.editText());
        numField.visible = true;
        setFocused(numField);
        numField.setFocused(true);
        numField.setCursorToEnd(false);
        numField.setSelectionEnd(0);
    }

    private void commitNum() {
        if (editing == null) return;
        Num n = editing;
        editing = null;
        String before = n.editText();
        if (!numField.getText().trim().equals(before)) {
            push();
            if (!n.setFromText(numField.getText())) UNDO.poll();
        }
        numField.visible = false;
        numField.setFocused(false);
        if (getFocused() == numField) setFocused(null);
    }

    // ── Input ────────────────────────────────────────────────────────────

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        mx = mouseX; my = mouseY;
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        mx = click.x(); my = click.y();
        if (picking) {
            if (pickerClick(mx, my)) return true;
            return super.mouseClicked(click, doubled); // the hex box
        }
        if (editing != null && !in(editX, editY, editX + 32, editY + 13)) commitNum();
        if (super.mouseClicked(click, doubled)) return true;
        setFocused(null);
        if (click.button() != 0) return false;
        int w = railW();

        // preview
        if (mx >= width - previewW()) return preview.mouseClicked(textRenderer, mx, my);

        // rail
        if (mx < w) {
            int ty = 34;
            for (Tab t : tabs) {
                if (in(4, ty, w - 4, ty + 18)) { tab = t; scroll = 0; search.setText(""); click(); return true; }
                ty += 20;
            }
            if (in(6, height - 70, w - 6, height - 54)) {
                ModConfig.save();
                if (client != null) client.setScreen(new QuickMenuScreen());
                return true;
            }
            if (in(6, height - 50, w - 6, height - 34)) {
                if (System.currentTimeMillis() < resetAllArmed) {
                    push();
                    for (Tab t : tabs) t.reset();
                    resetAllArmed = 0;
                    toast(Model.tr("hitboxreveal.resetAll.done", "Everything reset. Undo brings it back."));
                } else resetAllArmed = System.currentTimeMillis() + 3000;
                click();
                return true;
            }
            if (in(6, height - 26, w - 6, height - 8)) { click(); close(); return true; }
            return false;
        }

        // header buttons
        if (my < CONTENT_TOP) {
            int bx = headerButtonsX();
            int uw = textRenderer.getWidth(Model.tr("hitboxreveal.undo", "Undo")) + 10;
            if (in(bx, 6, bx + uw, 20)) { undo(); click(); return true; }
            if (query().isEmpty() && in(bx + uw + 4, 6, mainX1(), 20)) {
                push();
                tab.reset();
                toast(Model.tr("hitboxreveal.resetSection.done", "Tab reset. Undo brings it back."));
                click();
                return true;
            }
            return false;
        }

        // content
        layout();
        int x0 = mainX0(), x1 = mainX1(), cw = controlW(), cx = x1 - 8 - cw;
        for (Item it : items) {
            if (!in(x0, it.y, x1, it.y + it.h)) continue;
            switch (it.kind) {
                case HEADER -> {
                    it.group.collapsed = !it.group.collapsed;
                    if (!it.group.collapsed) lastEntity = it.group;
                    click();
                    return true;
                }
                case FRIEND -> {
                    if (overRemove(it)) { push(); ModConfig.friends.remove(it.text); return true; }
                    return false;
                }
                case FRIEND_ADD -> {
                    String addL = Model.tr("hitboxreveal.friends.add", "Add friend"), pinL = Model.tr("hitboxreveal.friends.pin", "Pin a color");
                    int aw = textRenderer.getWidth(addL) + 10, pw = textRenderer.getWidth(pinL) + 10;
                    int fx1 = x1 - 8 - aw - pw - 8;
                    if (mx >= fx1 + 4 && mx < fx1 + 4 + aw) { addFriend(); return true; }
                    if (mx >= x1 - 8 - pw && mx < x1 - 8) {
                        String name = friendField.getText().trim();
                        if (name.isEmpty() || ModConfig.pinnedColor(name) != null) return true;
                        push();
                        ModConfig.pinnedColors.put(name, 0xFFFF4FD8);
                        friendField.setText("");
                        return true;
                    }
                    return false;
                }
                case PINNED -> {
                    if (overRemove(it)) { push(); ModConfig.pinnedColors.remove(it.text); return true; }
                    String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
                    int rx = x1 - 8 - textRenderer.getWidth(rm), chipX = rx - 8 - chipW(), cy = it.y + it.h / 2 - 7;
                    if (in(chipX, cy, chipX + chipW(), cy + 14)) { openPicker(null, it.text, chipX + chipW(), cy, cy + 14); return true; }
                    return false;
                }
                case PRESET -> {
                    String apply = Model.tr("hitboxreveal.preset.apply", "Apply");
                    if (mx >= x1 - 8 - textRenderer.getWidth(apply) - 12) {
                        push();
                        ModConfig.applyPreset(it.preset.values());
                        toast(Model.tr("hitboxreveal.preset.applied", "Applied: ") + it.text);
                        click();
                        return true;
                    }
                    return false;
                }
                case SHARE -> {
                    if (client == null) return false;
                    String copyL = Model.tr("hitboxreveal.share.copy", "Copy code"), pasteL = Model.tr("hitboxreveal.share.paste", "Paste code");
                    int cw1 = textRenderer.getWidth(copyL) + 10, cw2 = textRenderer.getWidth(pasteL) + 10;
                    if (mx >= x1 - 8 - cw2 - 4 - cw1 && mx < x1 - 8 - cw2 - 4) {
                        client.keyboard.setClipboard(ModConfig.exportCode());
                        toast(Model.tr("hitboxreveal.share.copied", "Code copied to your clipboard"));
                        return true;
                    }
                    if (mx >= x1 - 8 - cw2 && mx < x1 - 8) {
                        push();
                        boolean ok = ModConfig.importCode(client.keyboard.getClipboard());
                        if (!ok) UNDO.poll();
                        toast(ok ? Model.tr("hitboxreveal.share.pasted", "Look applied from the code")
                                : Model.tr("hitboxreveal.share.invalid", "Clipboard has no Hitbox Reveal code"));
                        return true;
                    }
                    return false;
                }
                case OPT -> { return clickOpt(it.opt, cx, it.y, it.h, cw); }
                default -> { return false; }
            }
        }
        return false;
    }

    private boolean overRemove(Item it) {
        String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
        return mx >= mainX1() - 12 - textRenderer.getWidth(rm);
    }

    private void addFriend() {
        String name = friendField.getText().trim();
        if (name.isEmpty()) return;
        if (!ModConfig.isFriendName(name)) { push(); ModConfig.friends.add(name); }
        friendField.setText("");
    }

    private void click() {
        if (client != null) client.getSoundManager().play(
                net.minecraft.client.sound.PositionedSoundInstance.ui(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private boolean clickOpt(Opt o, int cx, int y, int h, int cw) {
        if (!o.isAvailable()) return false;
        int cy = y + h / 2;
        if (!isDefault(o) && in(cx - 14, cy - 6, cx - 3, cy + 6)) { push(); o.reset(); click(); return true; }
        if (o instanceof Bool b) { push(); b.toggle(); click(); return true; }
        if (o instanceof Num n) {
            int tx0 = cx, tx1 = cx + cw - 38;
            if (mx >= cx + cw - 32) { startEdit(n); return true; }
            if (mx >= tx0 - 4 && mx <= tx1 + 4) {
                push();
                dragging = n; dragX0 = tx0; dragX1 = tx1;
                n.setFraction((mx - tx0) / (double) Math.max(1, tx1 - tx0));
                return true;
            }
            return false;
        }
        if (o instanceof Color c) {
            int x = cx + cw - chipW();
            if (in(x, cy - 7, x + chipW(), cy + 7)) { openPicker(c, null, x + chipW(), cy - 7, cy + 7); return true; }
            return false;
        }
        if (o instanceof Choice ch) {
            int n = ch.options.length, segW = cw / n;
            if (mx >= cx && mx < cx + segW * n) {
                int i = (int) ((mx - cx) / segW);
                if (i != ch.get()) { push(); ch.set(i); click(); }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        pickDrag = 0;
        preview.mouseReleased();
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        mx = click.x(); my = click.y();
        if (pickDrag != 0) { pickerDrag(mx, my); return true; }
        if (dragging != null) {
            dragging.setFraction((mx - dragX0) / (double) Math.max(1, dragX1 - dragX0));
            return true;
        }
        if (preview.mouseDragged(mx, my)) return true;
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (picking) return true;
        if (mouseX >= width - previewW()) return preview.mouseScrolled(mouseX, mouseY, verticalAmount);
        if (mouseX > railW()) {
            commitNum();
            scroll -= verticalAmount * 20;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (picking) {
            if (input.isEscape()) { closePicker(false); return true; }
            if (input.isEnter()) { closePicker(true); return true; }
            return super.keyPressed(input);
        }
        if (editing != null) {
            if (input.isEnter()) { commitNum(); return true; }
            if (input.isEscape()) {
                editing = null;
                numField.visible = false;
                setFocused(null);
                return true;
            }
            return super.keyPressed(input);
        }
        if (friendField.isFocused() && input.isEnter()) { addFriend(); return true; }
        if (search.isFocused() && input.isEscape() && !search.getText().isEmpty()) { search.setText(""); return true; }
        boolean typing = (search.isFocused() || friendField.isFocused());
        if (!typing && input.hasCtrlOrCmd() && input.getKeycode() == GLFW.GLFW_KEY_Z) { undo(); return true; }
        if (!typing && input.hasCtrlOrCmd() && input.getKeycode() == GLFW.GLFW_KEY_F) { setFocused(search); search.setFocused(true); return true; }
        return super.keyPressed(input);
    }
}
