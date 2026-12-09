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
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Hitbox Reveal's own settings screen: dark, minimal, tabs on the left and a live preview on the right. */
public class HitboxConfigScreen extends Screen {

    // Palette (ARGB; text needs full alpha to be drawn)
    static final int BG = 0xEE0B0C0F, RAIL = 0xF508090B, CARD = 0xFF101216, CARD_HOVER = 0xFF15171C, LINE = 0xFF1A1C21;
    static final int INK = 0xFFE7E9EE, MUTE = 0xFF8B909C, DIM = 0xFF4A4E57, ACCENT = 0xFF6F8CFF, TRACK = 0xFF2A2D34, SEL = 0xFF16181D;

    private static final int ROW = 22, GAP = 8, PAD = 12;

    private final Screen parent;
    private final List<Tab> tabs = Model.build();
    private Tab tab = tabs.get(0);
    private TextFieldWidget search, friendField;
    private double mx, my, scroll;
    private int contentHeight;
    private Num dragging;
    private int dragX0, dragX1;
    private long resetAllArmed;
    private String shareStatus = "";
    private long shareStatusUntil;
    private final String version = FabricLoader.getInstance().getModContainer("hitboxreveal")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");

    public HitboxConfigScreen(Screen parent) {
        super(Text.translatableWithFallback("hitboxreveal.screen.title", "Hitbox Reveal"));
        this.parent = parent;
    }

    // ── Layout ───────────────────────────────────────────────────────────

    private int railW() { return Math.max(110, Math.min(150, width / 5)); }
    private int previewW() { return width >= 600 ? Math.max(140, Math.min(200, width / 4)) : 0; }
    private int mainX0() { return railW() + PAD; }
    private int mainX1() { return width - previewW() - PAD; }
    private int contentTop() { return 46; }
    private int controlW() { return Math.min(120, (mainX1() - mainX0()) * 9 / 20); }

    private enum Kind { TITLE, HEADER, OPT, FRIEND, FRIEND_ADD, PINNED, PRESET, SHARE, EMPTY }

    private record Item(Kind kind, int y, int h, Group group, Opt opt, String text, Model.Preset preset) {
        Item(Kind kind, int y, int h, Group group, Opt opt, String text) { this(kind, y, h, group, opt, text, null); }
    }

    private record Card(int y0, int y1) {}

    private final List<Item> items = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();

    private String query() { return search == null ? "" : search.getText().trim().toLowerCase(); }

    private void layout() {
        items.clear();
        cards.clear();
        int y = contentTop() + 4 - (int) scroll;
        String q = query();
        if (!q.isEmpty()) {
            boolean any = false;
            for (Tab t : tabs) {
                List<Opt> hits = new ArrayList<>();
                List<Group> owners = new ArrayList<>();
                for (Group g : t.groups) for (Opt o : g.opts) {
                    if (o.matches(q) || (g.collapsible && g.title.toLowerCase().contains(q))) { hits.add(o); owners.add(g); }
                }
                if (hits.isEmpty()) continue;
                any = true;
                items.add(new Item(Kind.TITLE, y, 14, null, null, t.title));
                y += 14;
                int c0 = y;
                for (int i = 0; i < hits.size(); i++) {
                    Group g = owners.get(i);
                    String prefix = g.collapsible ? g.title + " · " : "";
                    items.add(new Item(Kind.OPT, y, ROW, g, hits.get(i), prefix + hits.get(i).label));
                    y += ROW;
                }
                cards.add(new Card(c0, y));
                y += GAP;
            }
            if (!any) { items.add(new Item(Kind.EMPTY, y, 20, null, null, Model.tr("hitboxreveal.search.none", "No settings match your search"))); y += 20; }
        } else {
            y = layoutGroups(tab, y);
            if (tab.friends) {
                items.add(new Item(Kind.TITLE, y, 14, null, null, Model.tr("hitboxreveal.group.friendList", "Friends and pinned players")));
                y += 14;
                int c0 = y;
                items.add(new Item(Kind.FRIEND_ADD, y, ROW + 4, null, null, null));
                y += ROW + 4;
                for (String name : ModConfig.friends) { items.add(new Item(Kind.FRIEND, y, ROW, null, null, name)); y += ROW; }
                for (String name : new java.util.TreeSet<>(ModConfig.pinnedColors.keySet())) { items.add(new Item(Kind.PINNED, y, ROW, null, null, name)); y += ROW; }
                if (ModConfig.friends.isEmpty() && ModConfig.pinnedColors.isEmpty()) {
                    items.add(new Item(Kind.EMPTY, y, ROW, null, null, Model.tr("hitboxreveal.friends.empty", "Type a name, then Friend or Pin color")));
                    y += ROW;
                }
                cards.add(new Card(c0, y));
                y += GAP;
            }
            if (tab.presets) {
                items.add(new Item(Kind.TITLE, y, 14, null, null, Model.tr("hitboxreveal.group.presets", "Presets")));
                y += 14;
                int c0 = y;
                for (Model.Preset p : Model.PRESETS) { items.add(new Item(Kind.PRESET, y, ROW + 6, null, null, p.title(), p)); y += ROW + 6; }
                cards.add(new Card(c0, y));
                y += GAP;
                items.add(new Item(Kind.TITLE, y, 14, null, null, Model.tr("hitboxreveal.group.share", "Share code")));
                y += 14;
                c0 = y;
                items.add(new Item(Kind.SHARE, y, ROW + 6, null, null, null));
                y += ROW + 6;
                cards.add(new Card(c0, y));
                y += GAP;
            }
        }
        contentHeight = y + (int) scroll - contentTop();
    }

    private int layoutGroups(Tab t, int y) {
        boolean inCollapsibleRun = false;
        int runStart = 0;
        for (Group g : t.groups) {
            if (g.collapsible) {
                if (!inCollapsibleRun) {
                    items.add(new Item(Kind.TITLE, y, 14, null, null, Model.tr("hitboxreveal.group.entityTypes", "Entity types")));
                    y += 14;
                    runStart = y;
                    inCollapsibleRun = true;
                }
                items.add(new Item(Kind.HEADER, y, ROW, g, null, g.title));
                y += ROW;
                if (!g.collapsed) for (Opt o : g.opts) { items.add(new Item(Kind.OPT, y, ROW, g, o, o.label)); y += ROW; }
                continue;
            }
            if (inCollapsibleRun) { cards.add(new Card(runStart, y)); y += GAP; inCollapsibleRun = false; }
            items.add(new Item(Kind.TITLE, y, 14, g, null, g.title));
            y += 14;
            int c0 = y;
            for (Opt o : g.opts) { items.add(new Item(Kind.OPT, y, ROW, g, o, o.label)); y += ROW; }
            cards.add(new Card(c0, y));
            y += GAP;
        }
        if (inCollapsibleRun) { cards.add(new Card(runStart, y)); y += GAP; }
        return y;
    }

    private void clampScroll() {
        int visible = height - contentTop();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - visible + 8)));
    }

    // ── Lifecycle ────────────────────────────────────────────────────────

    @Override
    protected void init() {
        int sw = Math.min(130, Math.max(70, (mainX1() - mainX0()) / 3));
        String keep = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, mainX1() - sw - 4, 15, sw - 8, 12, Text.literal("Search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.translatableWithFallback("hitboxreveal.search", "Search settings"));
        search.setMaxLength(40);
        search.setText(keep);
        search.setChangedListener(s -> scroll = 0);
        addDrawableChild(search);

        friendField = new TextFieldWidget(textRenderer, 0, 0, 100, 12, Text.literal("Player name"));
        friendField.setDrawsBackground(false);
        friendField.setPlaceholder(Text.translatableWithFallback("hitboxreveal.friends.placeholder", "Player name"));
        friendField.setMaxLength(16);
        addDrawableChild(friendField);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }

    // ── Drawing ──────────────────────────────────────────────────────────

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        mx = mouseX; my = mouseY;
        layout();
        clampScroll();
        layout();

        ctx.fill(0, 0, width, height, BG);
        drawRail(ctx);
        drawHeader(ctx);

        ctx.enableScissor(railW(), contentTop(), width - previewW(), height);
        Opt tooltip = drawContent(ctx);
        ctx.disableScissor();
        if (contentHeight > height - contentTop()) {
            int trackH = height - contentTop() - 8;
            int barH = Math.max(20, trackH * (height - contentTop()) / contentHeight);
            int barY = contentTop() + 4 + (int) ((trackH - barH) * (scroll / Math.max(1, contentHeight - (height - contentTop()) + 8)));
            ctx.fill(mainX1() + 5, barY, mainX1() + 7, barY + barH, 0xFF23262D);
        }
        if (previewW() > 0) Preview.draw(ctx, textRenderer, width - previewW(), 0, previewW(), height);

        boolean friendsVisible = query().isEmpty() && tab.friends;
        friendField.visible = friendsVisible;
        super.render(ctx, mouseX, mouseY, delta);

        if (tooltip != null && !tooltip.desc.isEmpty()) ctx.drawTooltip(textRenderer, Text.literal(tooltip.desc), mouseX, mouseY);
    }

    private void drawRail(DrawContext ctx) {
        int w = railW();
        ctx.fill(0, 0, w, height, RAIL);
        ctx.fill(w - 1, 0, w, height, LINE);
        // logo: a little hitbox
        ctx.fill(10, 12, 21, 13, ACCENT); ctx.fill(10, 27, 21, 28, ACCENT); ctx.fill(10, 12, 11, 28, ACCENT); ctx.fill(20, 12, 21, 28, ACCENT);
        ctx.fill(13, 15, 18, 19, ACCENT);
        ctx.drawText(textRenderer, title, 26, 12, INK, false);
        ctx.drawText(textRenderer, "v" + version, 26, 22, MUTE, false);

        int y = 40;
        for (Tab t : tabs) {
            boolean sel = t == tab && query().isEmpty();
            boolean hover = in(4, y, w - 4, y + 20);
            if (sel) { ctx.fill(4, y, w - 4, y + 20, SEL); ctx.fill(4, y, 6, y + 20, ACCENT); }
            else if (hover) ctx.fill(4, y, w - 4, y + 20, 0xFF111317);
            ctx.drawText(textRenderer, t.title, 12, y + 6, sel ? INK : 0xFFB9BDC7, false);
            y += 22;
        }

        // footer: master switch, reset all, done
        int fy = height - 74;
        ctx.fill(8, fy, w - 8, fy + 1, LINE);
        ctx.drawText(textRenderer, Model.tr("hitboxreveal.option.enabled", "Mod enabled"), 12, fy + 10, INK, false);
        toggle(ctx, w - 30, fy + 8, ModConfig.enabled, true);
        boolean armed = System.currentTimeMillis() < resetAllArmed;
        String reset = armed ? Model.tr("hitboxreveal.resetAll.confirm", "Click again to reset all") : Model.tr("hitboxreveal.resetAll", "Reset everything");
        ctx.drawText(textRenderer, reset, 12, fy + 30, armed ? 0xFFFF6A6A : (in(8, fy + 26, w - 8, fy + 40) ? INK : MUTE), false);
        boolean doneHover = in(8, height - 28, w - 8, height - 8);
        ctx.fill(8, height - 28, w - 8, height - 8, doneHover ? 0xFFFFFFFF : INK);
        String done = Model.tr("hitboxreveal.done", "Done");
        ctx.drawText(textRenderer, done, (w - textRenderer.getWidth(done)) / 2, height - 22, 0xFF0B0C0F, false);
    }

    private void drawHeader(DrawContext ctx) {
        int x0 = mainX0(), x1 = mainX1();
        String q = query();
        String t = q.isEmpty() ? tab.title : Model.tr("hitboxreveal.search.results", "Search results");
        String s = q.isEmpty() ? tab.sub : "\"" + search.getText().trim() + "\"";
        ctx.drawText(textRenderer, t, x0, 12, INK, false);
        int sw = Math.min(130, Math.max(70, (x1 - x0) / 3));
        int resetW = textRenderer.getWidth(Model.tr("hitboxreveal.resetSection", "Reset tab")) + 12;
        ctx.drawText(textRenderer, textRenderer.trimToWidth(s, Math.max(10, x1 - x0 - sw - resetW - 16)), x0, 24, MUTE, false);
        // search box
        int bx = x1 - sw - 8;
        ctx.fill(bx, 10, x1, 30, 0xFF121418);
        outline(ctx, bx, 10, x1, 30, search.isFocused() ? ACCENT : 0xFF1F2228);
        search.setX(bx + 6); search.setY(16); search.setWidth(sw - 12);
        // reset tab button
        if (q.isEmpty()) {
            int rx = bx - resetW - 6;
            boolean hover = in(rx, 10, rx + resetW, 30);
            outline(ctx, rx, 10, rx + resetW, 30, hover ? 0xFF3A3D45 : 0xFF23262D);
            ctx.drawText(textRenderer, Model.tr("hitboxreveal.resetSection", "Reset tab"), rx + 6, 16, hover ? INK : 0xFFB9BDC7, false);
        }
        ctx.fill(railW(), 40, width - previewW(), 41, LINE);
    }

    private Opt drawContent(DrawContext ctx) {
        int x0 = mainX0(), x1 = mainX1();
        for (Card c : cards) {
            ctx.fill(x0, c.y0, x1, c.y1, CARD);
            outline(ctx, x0, c.y0, x1, c.y1, LINE);
        }
        Opt tip = null;
        int cw = controlW();
        int cx = x1 - 8 - cw;
        for (Item it : items) {
            if (it.y + it.h < contentTop() || it.y > height) continue;
            boolean hover = in(x0, it.y, x1, it.y + it.h) && my >= contentTop();
            switch (it.kind) {
                case TITLE -> ctx.drawText(textRenderer, it.text, x0 + 2, it.y + 3, MUTE, false);
                case EMPTY -> ctx.drawText(textRenderer, it.text, x0 + 8, it.y + 7, MUTE, false);
                case HEADER -> {
                    Group g = it.group;
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (it.y > contentTop() && !isFirstInCard(it)) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    ctx.drawText(textRenderer, g.collapsed ? "▸" : "▾", x0 + 8, it.y + 7, MUTE, false);
                    ctx.drawText(textRenderer, g.title, x0 + 18, it.y + 7, INK, false);
                    String sum = g.summary.get();
                    int sx = x1 - 10 - textRenderer.getWidth(sum);
                    ctx.drawText(textRenderer, sum, sx, it.y + 7, MUTE, false);
                    ctx.fill(sx - 12, it.y + 7, sx - 4, it.y + 15, g.dot.getAsInt());
                }
                case OPT -> {
                    Opt o = it.opt;
                    boolean on = o.isAvailable();
                    if (hover && on) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!isFirstInCard(it)) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    int indent = it.group != null && it.group.collapsible && query().isEmpty() ? 18 : 8;
                    String label = textRenderer.trimToWidth(it.text, Math.max(10, cx - x0 - indent - 6));
                    ctx.drawText(textRenderer, label, x0 + indent, it.y + 7, on ? INK : DIM, false);
                    if (o.isLimited()) {
                        String lim = Model.tr("hitboxreveal.limited", "Limited by this server");
                        ctx.drawText(textRenderer, lim, x1 - 10 - textRenderer.getWidth(lim), it.y + 7, 0xFFF5C542, false);
                    } else drawControl(ctx, o, cx, it.y, cw, on);
                    if (hover && mx < cx && !o.desc.isEmpty()) tip = o;
                }
                case FRIEND_ADD -> {
                    int fx1 = x1 - 104;
                    ctx.fill(x0 + 8, it.y + 4, fx1, it.y + it.h - 4, 0xFF0B0C0F);
                    outline(ctx, x0 + 8, it.y + 4, fx1, it.y + it.h - 4, friendField.isFocused() ? ACCENT : 0xFF23262D);
                    friendField.setX(x0 + 13); friendField.setY(it.y + 9); friendField.setWidth(fx1 - x0 - 18);
                    button(ctx, x1 - 100, it.y + 4, x1 - 56, it.y + it.h - 4, Model.tr("hitboxreveal.friends.add", "Friend"), true);
                    button(ctx, x1 - 52, it.y + 4, x1 - 8, it.y + it.h - 4, Model.tr("hitboxreveal.friends.pin", "Pin color"), false);
                }
                case PINNED -> {
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    Integer pc = ModConfig.pinnedColors.get(it.text);
                    ctx.fill(x0 + 8, it.y + 7, x0 + 16, it.y + 15, 0xFF000000 | (pc == null ? 0 : pc));
                    ctx.drawText(textRenderer, it.text, x0 + 22, it.y + 7, INK, false);
                    String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
                    int rw = textRenderer.getWidth(rm);
                    ctx.drawText(textRenderer, rm, x1 - 10 - rw, it.y + 7, in(x1 - 14 - rw, it.y, x1, it.y + it.h) ? 0xFFFF6A6A : MUTE, false);
                    int n = Math.min(Color.SWATCHES.length, Math.max(1, (cw - rw - 10) / 11));
                    int sx = x1 - 20 - rw - n * 11;
                    for (int i = 0; i < n; i++) {
                        int col = Color.SWATCHES[i], x = sx + i * 11;
                        if (pc != null && (pc & 0xFFFFFF) == (col & 0xFFFFFF)) ctx.fill(x - 1, it.y + 5, x + 10, it.y + 16, INK);
                        ctx.fill(x, it.y + 6, x + 9, it.y + 15, 0xFF000000 | col);
                    }
                }
                case PRESET -> {
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    if (!isFirstInCard(it)) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    ctx.drawText(textRenderer, it.text, x0 + 8, it.y + 5, INK, false);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(it.preset.sub(), Math.max(10, x1 - x0 - 70)), x0 + 8, it.y + 16, MUTE, false);
                    button(ctx, x1 - 52, it.y + 6, x1 - 8, it.y + it.h - 6, Model.tr("hitboxreveal.preset.apply", "Apply"), false);
                }
                case SHARE -> {
                    boolean showStatus = System.currentTimeMillis() < shareStatusUntil;
                    String label = showStatus ? shareStatus : Model.tr("hitboxreveal.share.hint", "Copy your look, or paste a friend's");
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(label, Math.max(10, x1 - x0 - 150)), x0 + 8, it.y + 10, showStatus ? INK : MUTE, false);
                    button(ctx, x1 - 140, it.y + 6, x1 - 76, it.y + it.h - 6, Model.tr("hitboxreveal.share.copy", "Copy code"), true);
                    button(ctx, x1 - 72, it.y + 6, x1 - 8, it.y + it.h - 6, Model.tr("hitboxreveal.share.paste", "Paste code"), false);
                }
                case FRIEND -> {
                    if (hover) ctx.fill(x0 + 1, it.y, x1 - 1, it.y + it.h, CARD_HOVER);
                    ctx.fill(x0 + 1, it.y, x1 - 1, it.y + 1, LINE);
                    ctx.fill(x0 + 8, it.y + 7, x0 + 16, it.y + 15, 0xFF4FD1A5);
                    ctx.drawText(textRenderer, it.text, x0 + 22, it.y + 7, INK, false);
                    String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
                    int rw = textRenderer.getWidth(rm);
                    ctx.drawText(textRenderer, rm, x1 - 10 - rw, it.y + 7, in(x1 - 14 - rw, it.y, x1, it.y + it.h) ? 0xFFFF6A6A : MUTE, false);
                }
            }
        }
        return tip;
    }

    private boolean isFirstInCard(Item it) {
        for (Card c : cards) if (c.y0 == it.y) return true;
        return false;
    }

    private void drawControl(DrawContext ctx, Opt o, int cx, int y, int cw, boolean on) {
        int cy = y + ROW / 2;
        if (o instanceof Bool b) {
            toggle(ctx, cx + cw - 20, cy - 5, b.get(), on);
        } else if (o instanceof Num n) {
            int tx0 = cx, tx1 = cx + cw - 40;
            ctx.fill(tx0, cy - 1, tx1, cy + 1, TRACK);
            int kx = tx0 + (int) Math.round((tx1 - tx0) * n.fraction());
            ctx.fill(tx0, cy - 1, kx, cy + 1, on ? ACCENT : DIM);
            ctx.fill(kx - 2, cy - 4, kx + 2, cy + 4, on ? INK : DIM);
            String v = n.text();
            ctx.drawText(textRenderer, v, cx + cw - textRenderer.getWidth(v), y + 7, on ? 0xFFB9BDC7 : DIM, false);
        } else if (o instanceof Color c) {
            int cur = c.get();
            int n = Math.min(Color.SWATCHES.length, Math.max(1, (cw + 2) / 11));
            int sx = cx + cw - n * 11 + 2;
            boolean custom = true;
            for (int i = 0; i < n; i++) {
                int col = Color.SWATCHES[i];
                int x = sx + i * 11;
                boolean picked = (col & 0xFFFFFF) == (cur & 0xFFFFFF);
                if (picked) { custom = false; ctx.fill(x - 1, cy - 6, x + 10, cy + 5, INK); }
                ctx.fill(x, cy - 5, x + 9, cy + 4, on ? (0xFF000000 | col) : dim(col));
            }
            if (custom) {
                int x = sx - 14;
                ctx.fill(x - 1, cy - 6, x + 10, cy + 5, INK);
                ctx.fill(x, cy - 5, x + 9, cy + 4, 0xFF000000 | cur);
            }
        } else if (o instanceof Choice ch) {
            int n = ch.options.length, segW = cw / n;
            ctx.fill(cx - 1, cy - 7, cx + segW * n + 1, cy + 7, 0xFF0B0C0F);
            for (int i = 0; i < n; i++) {
                int x = cx + i * segW;
                boolean sel = ch.get() == i;
                if (sel) ctx.fill(x + 1, cy - 6, x + segW - 1, cy + 6, on ? 0xFF2A2D34 : 0xFF16181D);
                String s = textRenderer.trimToWidth(ch.options[i], segW - 4);
                ctx.drawText(textRenderer, s, x + (segW - textRenderer.getWidth(s)) / 2, cy - 4, !on ? DIM : sel ? INK : MUTE, false);
            }
        }
    }

    private void button(DrawContext ctx, int x0, int y0, int x1, int y1, String label, boolean primary) {
        boolean h = in(x0, y0, x1, y1);
        if (primary) ctx.fill(x0, y0, x1, y1, h ? 0xFFFFFFFF : INK);
        else { ctx.fill(x0, y0, x1, y1, h ? 0xFF1F2228 : 0xFF16181D); outline(ctx, x0, y0, x1, y1, 0xFF2A2D34); }
        String t = textRenderer.trimToWidth(label, x1 - x0 - 4);
        ctx.drawText(textRenderer, t, (x0 + x1 - textRenderer.getWidth(t)) / 2, (y0 + y1) / 2 - 4, primary ? 0xFF0B0C0F : INK, false);
    }

    static void toggle(DrawContext ctx, int x, int y, boolean value, boolean enabled) {
        int bg = !enabled ? 0xFF1F2228 : value ? ACCENT : TRACK;
        ctx.fill(x + 1, y, x + 19, y + 10, bg);
        ctx.fill(x, y + 1, x + 20, y + 9, bg);
        int kx = value ? x + 11 : x + 2;
        ctx.fill(kx, y + 2, kx + 7, y + 8, enabled ? 0xFFFFFFFF : 0xFF5B5F69);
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

    private boolean in(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

    // ── Input ────────────────────────────────────────────────────────────

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        mx = mouseX; my = mouseY;
        if (dragging != null) dragging.setFraction((mx - dragX0) / (double) Math.max(1, dragX1 - dragX0));
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        if (click.button() != 0) return false;
        int w = railW();

        // rail
        if (mx < w) {
            int y = 40;
            for (Tab t : tabs) {
                if (in(4, y, w - 4, y + 20)) { tab = t; scroll = 0; search.setText(""); return true; }
                y += 22;
            }
            int fy = height - 74;
            if (in(8, fy + 4, w - 8, fy + 22)) { ModConfig.enabled = !ModConfig.enabled; return true; }
            if (in(8, fy + 26, w - 8, fy + 40)) {
                if (System.currentTimeMillis() < resetAllArmed) {
                    for (Tab t : tabs) t.reset();
                    resetAllArmed = 0;
                } else resetAllArmed = System.currentTimeMillis() + 3000;
                return true;
            }
            if (in(8, height - 28, w - 8, height - 8)) { close(); return true; }
            return false;
        }

        // header
        if (my < contentTop()) {
            int x1 = mainX1(), sw = Math.min(130, Math.max(70, (x1 - mainX0()) / 3));
            int resetW = textRenderer.getWidth(Model.tr("hitboxreveal.resetSection", "Reset tab")) + 12;
            int rx = x1 - sw - 8 - resetW - 6;
            if (query().isEmpty() && in(rx, 10, rx + resetW, 30)) { tab.reset(); return true; }
            return false;
        }

        // content
        layout();
        int x0 = mainX0(), x1 = mainX1(), cw = controlW(), cx = x1 - 8 - cw;
        for (Item it : items) {
            if (!in(x0, it.y, x1, it.y + it.h)) continue;
            switch (it.kind) {
                case HEADER -> { it.group.collapsed = !it.group.collapsed; return true; }
                case FRIEND -> {
                    String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
                    if (mx >= x1 - 14 - textRenderer.getWidth(rm)) { ModConfig.friends.remove(it.text); return true; }
                    return false;
                }
                case FRIEND_ADD -> {
                    String name = friendField.getText().trim();
                    if (name.isEmpty()) return false;
                    if (mx >= x1 - 100 && mx < x1 - 56) {
                        if (!ModConfig.friends.contains(name)) ModConfig.friends.add(name);
                        friendField.setText("");
                        return true;
                    }
                    if (mx >= x1 - 52 && mx < x1 - 8) {
                        ModConfig.pinnedColors.putIfAbsent(name, 0xFFFF4FD8);
                        friendField.setText("");
                        return true;
                    }
                    return false;
                }
                case PINNED -> {
                    String rm = Model.tr("hitboxreveal.friends.remove", "Remove");
                    int rw = textRenderer.getWidth(rm);
                    if (mx >= x1 - 14 - rw) { ModConfig.pinnedColors.remove(it.text); return true; }
                    int n = Math.min(Color.SWATCHES.length, Math.max(1, (cw - rw - 10) / 11));
                    int sx = x1 - 20 - rw - n * 11;
                    for (int i = 0; i < n; i++) {
                        int x = sx + i * 11;
                        if (mx >= x - 1 && mx < x + 10) { ModConfig.pinnedColors.put(it.text, 0xFF000000 | Color.SWATCHES[i]); return true; }
                    }
                    return false;
                }
                case PRESET -> {
                    if (mx >= x1 - 52) { ModConfig.applyPreset(it.preset.values()); status(Model.tr("hitboxreveal.preset.applied", "Applied: ") + it.text); return true; }
                    return false;
                }
                case SHARE -> {
                    if (client == null) return false;
                    if (mx >= x1 - 140 && mx < x1 - 76) {
                        client.keyboard.setClipboard(ModConfig.exportCode());
                        status(Model.tr("hitboxreveal.share.copied", "Code copied to your clipboard"));
                        return true;
                    }
                    if (mx >= x1 - 72 && mx < x1 - 8) {
                        boolean ok = ModConfig.importCode(client.keyboard.getClipboard());
                        status(ok ? Model.tr("hitboxreveal.share.pasted", "Look applied from the code")
                                  : Model.tr("hitboxreveal.share.invalid", "Clipboard has no Hitbox Reveal code"));
                        return true;
                    }
                    return false;
                }
                case OPT -> { return clickOpt(it.opt, cx, it.y, cw); }
                default -> { return false; }
            }
        }
        return false;
    }

    private void status(String msg) {
        shareStatus = msg;
        shareStatusUntil = System.currentTimeMillis() + 4000;
    }

    private boolean clickOpt(Opt o, int cx, int y, int cw) {
        if (!o.isAvailable()) return false;
        int cy = y + ROW / 2;
        if (o instanceof Bool b) { b.toggle(); return true; }
        if (o instanceof Num n) {
            int tx0 = cx, tx1 = cx + cw - 40;
            if (mx >= tx0 - 4 && mx <= tx1 + 4) {
                dragging = n; dragX0 = tx0; dragX1 = tx1;
                n.setFraction((mx - tx0) / (double) Math.max(1, tx1 - tx0));
                return true;
            }
            return false;
        }
        if (o instanceof Color c) {
            int n = Math.min(Color.SWATCHES.length, Math.max(1, (cw + 2) / 11));
            int sx = cx + cw - n * 11 + 2;
            for (int i = 0; i < n; i++) {
                int x = sx + i * 11;
                if (mx >= x - 1 && mx < x + 10 && my >= cy - 6 && my < cy + 6) {
                    int alpha = c.get() & 0xFF000000;
                    c.set((alpha == 0 ? 0xFF000000 : alpha) | (Color.SWATCHES[i] & 0xFFFFFF));
                    return true;
                }
            }
            return false;
        }
        if (o instanceof Choice ch) {
            int n = ch.options.length, segW = cw / n;
            if (mx >= cx && mx < cx + segW * n) { ch.set((int) ((mx - cx) / segW)); return true; }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null) {
            dragging.setFraction((mx - dragX0) / (double) Math.max(1, dragX1 - dragX0));
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX > railW() && mouseX < width - previewW()) {
            scroll -= verticalAmount * 18;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }
}
