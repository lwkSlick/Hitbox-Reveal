package com.lwkslick.hitboxreveal.client.gui;

import com.lwkslick.hitboxreveal.client.ModConfig;
import net.minecraft.text.Text;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The settings screen's content: tabs, groups and options bound to {@link ModConfig} fields by name. */
public final class Model {
    private Model() {}

    static String tr(String key, String english) {
        return Text.translatableWithFallback(key, english).getString();
    }

    static Field field(String name) {
        try {
            return ModConfig.class.getField(name);
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException("Unknown setting " + name, e);
        }
    }

    // ── Options ──────────────────────────────────────────────────────────

    public abstract static class Opt {
        public final String id;
        public final String label;
        public final String desc;
        BooleanSupplier available = () -> true;
        final Field f;

        Opt(String id, String label, String desc) {
            this.id = id;
            this.f = field(id);
            this.label = tr("hitboxreveal.option." + id, label);
            this.desc = desc == null ? "" : tr("hitboxreveal.option." + id + ".desc", desc);
        }

        /** Server opt-out flag that switches this option off, or 0. */
        int limitBit = 0;

        public boolean isLimited() { return com.lwkslick.hitboxreveal.client.ServerLimits.has(limitBit); }

        public boolean isAvailable() { return !isLimited() && available.getAsBoolean(); }

        Opt when(BooleanSupplier s) { this.available = s; return this; }

        public void reset() {
            try {
                Object d = ModConfig.DEFAULTS.get(id);
                f.set(null, d instanceof List<?> l ? new ArrayList<>(l) : d);
            } catch (IllegalAccessException ignored) {}
        }

        Object raw() {
            try { return f.get(null); } catch (IllegalAccessException e) { return null; }
        }

        void put(Object v) {
            try { f.set(null, v); } catch (IllegalAccessException ignored) {}
        }

        public boolean matches(String q) {
            return label.toLowerCase().contains(q) || desc.toLowerCase().contains(q);
        }
    }

    public static final class Bool extends Opt {
        Bool(String id, String label, String desc) { super(id, label, desc); }
        public boolean get() { return (Boolean) raw(); }
        public void toggle() { put(!get()); }
    }

    public static final class Num extends Opt {
        final double min, max, step;
        final DoubleFunction<String> fmt;
        final boolean integer;

        Num(String id, String label, String desc, double min, double max, double step, DoubleFunction<String> fmt) {
            super(id, label, desc);
            this.min = min; this.max = max; this.step = step; this.fmt = fmt;
            this.integer = f.getType() == int.class;
        }

        public double get() {
            Object v = raw();
            return v instanceof Integer i ? i : ((Float) v).doubleValue();
        }

        public double fraction() { return Math.max(0, Math.min(1, (get() - min) / (max - min))); }

        public void setFraction(double t) {
            t = Math.max(0, Math.min(1, t));
            double v = min + t * (max - min);
            v = Math.round(v / step) * step;
            v = Math.max(min, Math.min(max, v));
            if (integer) put((int) Math.round(v)); else put((float) v);
        }

        public String text() { return fmt.apply(get()); }

        /** Typed values use the unit shown on screen: seconds for tick settings, percent for 0..1 settings. */
        private double factor() {
            if (fmt.apply(20).endsWith(" s")) return 1 / 20.0;
            if (fmt.apply(1).equals("100%")) return 100;
            return 1;
        }

        /** The current value as you'd type it. */
        public String editText() {
            double d = get() * factor();
            if (Math.abs(d - Math.rint(d)) < 1e-6) return String.valueOf((long) Math.rint(d));
            String s = String.format(java.util.Locale.ROOT, "%.2f", d);
            return s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }

        /** Sets the value from typed text, clamped to the slider's range. Returns false if it isn't a number. */
        public boolean setFromText(String t) {
            try {
                double v = Double.parseDouble(t.trim().replace(',', '.').replaceAll("[^0-9.+-]", "")) / factor();
                v = Math.max(min, Math.min(max, v));
                if (integer) put((int) Math.round(v)); else put((float) v);
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }

    public static final class Color extends Opt {
        public static final int[] SWATCHES = {
                0xFFFFFF00, 0xFFF5C542, 0xFFFF8A3D, 0xFFFF4D4D, 0xFFFF4FD8,
                0xFFB78CFF, 0xFF6F8CFF, 0xFF6FD3FF, 0xFF4FD1A5, 0xFFFFFFFF };
        Color(String id, String label, String desc) { super(id, label, desc); }
        public int get() { return (Integer) raw(); }
        public void set(int argb) { put(argb); }
    }

    public static final class Choice extends Opt {
        public final String[] options;
        Choice(String id, String label, String desc, String... options) {
            super(id, label, desc);
            this.options = new String[options.length];
            for (int i = 0; i < options.length; i++)
                this.options[i] = tr("hitboxreveal.option." + id + "." + i, options[i]);
        }
        public int get() { return (Integer) raw(); }
        public void set(int i) { put(i); }
    }

    // ── Groups and tabs ──────────────────────────────────────────────────

    public static final class Group {
        public final String title;
        public final List<Opt> opts = new ArrayList<>();
        public final boolean collapsible;
        public boolean collapsed;
        public Supplier<String> summary = () -> "";
        public IntSupplier dot = () -> 0;
        public final String key;

        Group(String key, String title, boolean collapsible) {
            this.key = key;
            this.title = tr("hitboxreveal.group." + key, title);
            this.collapsible = collapsible;
            this.collapsed = collapsible;
        }

        Group add(Opt o) { opts.add(o); return this; }
    }

    public static final class Tab {
        public final String id;
        public final String title;
        public final String sub;
        public final List<Group> groups = new ArrayList<>();
        public final boolean friends;
        public boolean presets;

        Tab(String id, String title, String sub, boolean friends) {
            this.id = id;
            this.title = tr("hitboxreveal.tab." + id, title);
            this.sub = tr("hitboxreveal.tab." + id + ".desc", sub);
            this.friends = friends;
        }

        Group group(String key, String title) { Group g = new Group(key, title, false); groups.add(g); return g; }

        public void reset() {
            for (Group g : groups) for (Opt o : g.opts) o.reset();
            if (friends) { ModConfig.friends = new ArrayList<>(); ModConfig.pinnedColors = new java.util.HashMap<>(); }
        }
    }

    // ── Formatters ───────────────────────────────────────────────────────

    static String seconds(double ticks) { return String.format("%.2f s", ticks / 20.0); }
    static String pct(double v) { return Math.round(v * 100) + "%"; }
    static String px(double v) { return String.format("%.1f px", v); }
    static String blocks(double v) { return String.format("%.0f m", v); }
    static String times(double v) { return String.format("%.2fx", v); }
    static String plain(double v) { return String.format("%.2f", v); }
    static String whole(double v) { return String.valueOf((int) Math.round(v)); }

    // ── Content ──────────────────────────────────────────────────────────

    private static boolean b(String name) {
        try { return field(name).getBoolean(null); } catch (IllegalAccessException e) { return false; }
    }

    public record Preset(String id, String name, String desc, java.util.Map<String, Object> values) {
        public String title() { return tr("hitboxreveal.preset." + id, name); }
        public String sub() { return tr("hitboxreveal.preset." + id + ".desc", desc); }
    }

    public static final List<Preset> PRESETS = List.of(
            new Preset("default", "Default", "The look the mod ships with", lookDefaults()),
            new Preset("minimal", "Minimal outline", "Thin white edges, no fill", java.util.Map.of(
                    "outline", true, "cornerOnly", false, "lineWidth", 1.5f, "fillOpacity", 0f,
                    "gradientEnabled", false, "pulse", false, "colorDefault", 0xFFE7E9EE)),
            new Preset("bright", "Bright PvP", "Thick lines, yellow to red gradient, pink target", java.util.Map.of(
                    "outline", true, "cornerOnly", false, "lineWidth", 3f, "fillOpacity", 0.3f, "gradientEnabled", true,
                    "colorDefault", 0xFFFFFF00, "colorGradientTop", 0xFFFF4D4D, "closeColorEnabled", true, "colorClose", 0xFFFF4FD8)),
            new Preset("corners", "Corners only", "Corner brackets and a light fill", java.util.Map.of(
                    "outline", true, "cornerOnly", true, "cornerLength", 0.3f, "lineWidth", 3f, "fillOpacity", 0.1f,
                    "gradientEnabled", false)),
            new Preset("colorblind", "Colorblind safe", "Okabe-Ito colors that stay distinct for all common color blindness", colorblind()),
            new Preset("contrast", "High contrast", "Thick white glowing lines, no fill", java.util.Map.of(
                    "outline", true, "cornerOnly", false, "lineWidth", 5f, "fillOpacity", 0f, "gradientEnabled", false,
                    "colorDefault", 0xFFFFFFFF, "closeColorEnabled", true, "colorClose", 0xFFFFFF00, "styleLine", 3, "stylePerFace", false)));

    private static java.util.Map<String, Object> colorblind() {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        m.put("gradientEnabled", false);
        m.put("colorDefault", 0xFF56B4E9);     // sky blue
        m.put("colorClose", 0xFFE69F00);       // orange
        m.put("colorFriend", 0xFF009E73);      // bluish green
        m.put("cueColorReachIn", 0xFF009E73);
        m.put("cueColorReachOut", 0xFFD55E00); // vermillion
        m.put("cueColorThreat", 0xFFD55E00);
        m.put("cueColorCrit", 0xFFF0E442);     // yellow
        m.put("cueColorShield", 0xFF0072B2);   // blue
        m.put("cueColorHealing", 0xFFCC79A7);  // reddish purple
        m.put("cueColorIncoming", 0xFFD55E00);
        m.put("mobColorHostile", 0xFFD55E00);
        m.put("mobColorPassive", 0xFF009E73);
        return m;
    }

    private static java.util.Map<String, Object> lookDefaults() {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        for (String k : new String[]{"outline", "cornerOnly", "cornerLength", "lineWidth", "fillOpacity", "gradientEnabled",
                "gradientFlip", "colorDefault", "colorGradientTop", "closeColorEnabled", "colorClose", "pulse", "pulseSpeed",
                "eyeHeightBox", "lookVector", "styleTheme", "styleLine", "stylePerFace"})
            m.put(k, ModConfig.DEFAULTS.get(k));
        return m;
    }

    public static List<Tab> build() {
        List<Tab> tabs = new ArrayList<>();

        Tab general = new Tab("general", "General", "When hitboxes are revealed", false);
        general.group("reveal", "Reveal")
                .add(new Bool("enabled", "Mod enabled", "Master switch. G toggles it in game, H opens the quick menu."))
                .add(new Num("revealTicks", "Reveal time", "How long a box stays after your hit lands", 5, 2400, 5, Model::seconds).when(() -> !ModConfig.permanent))
                .add(new Bool("permanent", "Never expire", "Keep revealed boxes until you leave the world"))
                .add(new Bool("fadeOut", "Fade out", "Fade the box as the reveal ends").when(() -> !ModConfig.permanent))
                .add(new Bool("revealAll", "Reveal all players", "Show every visible player's box, no hit needed"))
                .add(new Bool("hudStatus", "Status on HUD", "Small corner label with on/off and the current mode"));
        general.group("solo", "Solo auto-reveal")
                .add(new Bool("soloAutoReveal", "Solo auto-reveal", "Reveal players automatically when only a few are in sight"))
                .add(new Num("soloAutoRange", "Range", "Never reaches past your render distance", 5, 300, 5, Model::blocks).when(() -> ModConfig.soloAutoReveal))
                .add(new Num("soloAutoMaxPlayers", "Max players", "Turns off when more players than this are in sight", 1, 100, 1, Model::whole).when(() -> ModConfig.soloAutoReveal))
                .add(new Num("soloAutoLinger", "Linger", "Keep boxes this long after a player leaves", 0, 200, 5, Model::seconds).when(() -> ModConfig.soloAutoReveal))
                .add(new Bool("soloAutoActionBar", "Action bar messages", "Show when solo mode turns on and off").when(() -> ModConfig.soloAutoReveal));
        general.group("other", "Other")
                .add(new Bool("perServerProfiles", "Settings per server", "Each server remembers its own settings. Singleplayer uses your main settings."))
                .add(new Bool("updateCheck", "Update notice", "Tell me once when a new version is out"))
                .add(new Choice("styleCompat", "Compatibility rendering", "Draw with vanilla render layers. Auto turns it on with an Iris shader pack or VulkanMod.", "Auto", "Always", "Never"))
                .add(new Bool("styleStreamer", "Streamer mode", "Hides every box, the HUD label and the mod's messages. Also in the quick menu (H)."));
        general.group("self", "Your own box")
                .add(new Bool("selfReveal", "Show my box", "Your own box, in third person only"))
                .add(new Bool("selfRevealPermanent", "Always show my box", "Not only after hits").when(() -> ModConfig.selfReveal));
        tabs.add(general);

        Tab boxes = new Tab("boxes", "Player boxes", "How revealed player hitboxes look", false);
        boxes.group("outline", "Outline")
                .add(new Bool("outline", "Outline", "Draw the box edges"))
                .add(new Num("lineWidth", "Line width", "Scales down with distance", 0.5, 8, 0.5, Model::px).when(() -> ModConfig.outline))
                .add(new Bool("cornerOnly", "Corners only", "Corner brackets instead of full edges").when(() -> ModConfig.outline))
                .add(new Num("cornerLength", "Corner length", null, 0.05, 1, 0.05, Model::plain).when(() -> ModConfig.outline && ModConfig.cornerOnly));
        boxes.group("colors", "Colors")
                .add(new Color("colorDefault", "Box color", "Default color for revealed players"))
                .add(new Bool("closeColorEnabled", "Target color", "Different color for the player under your crosshair"))
                .add(new Color("colorClose", "Target color", null).when(() -> ModConfig.closeColorEnabled))
                .add(new Num("fillOpacity", "Fill opacity", "Transparency of the box faces", 0, 1, 0.05, Model::pct));
        boxes.group("gradient", "Gradient")
                .add(new Bool("gradientEnabled", "Gradient", "Blend to a second color at the top"))
                .add(new Color("colorGradientTop", "Top color", null).when(() -> ModConfig.gradientEnabled))
                .add(new Bool("gradientFlip", "Flip direction", null).when(() -> ModConfig.gradientEnabled))
                .add(new Bool("perStateGradient", "Separate target gradient", "Use another top color for your crosshair target").when(() -> ModConfig.gradientEnabled && ModConfig.closeColorEnabled))
                .add(new Color("colorGradientTopClose", "Target top color", null).when(() -> ModConfig.gradientEnabled && ModConfig.closeColorEnabled && ModConfig.perStateGradient));
        boxes.group("effects", "Effects")
                .add(new Bool("pulse", "Pulse", "Box brightness breathes in and out"))
                .add(new Num("pulseSpeed", "Pulse speed", null, 0.2, 5, 0.1, Model::times).when(() -> ModConfig.pulse))
                .add(new Bool("eyeHeightBox", "Eye-height line", "Mark where the player's eyes are"))
                .add(new Bool("distanceLabel", "Distance label", "Distance above revealed players, green when in reach"))
                .add(new Bool("lookVector", "Look vector", "Arrow showing where the player is looking"))
                .add(new Num("lookVectorLength", "Arrow length", null, 0.5, 10, 0.5, Model::blocks).when(() -> ModConfig.lookVector))
                .add(new Num("lookVectorWidth", "Arrow width", null, 0.5, 8, 0.5, Model::px).when(() -> ModConfig.lookVector));
        boxes.group("size", "Size")
                .add(new Choice("playerSizePreset", "Box size", "For servers that scale players", "Default", "Minimum", "Maximum"))
                .add(new Num("playerSizeMin", "Minimum scale", null, 0.1, 1, 0.05, Model::times).when(() -> ModConfig.playerSizePreset == 1))
                .add(new Num("playerSizeMax", "Maximum scale", null, 1, 3, 0.1, Model::times).when(() -> ModConfig.playerSizePreset == 2));
        boxes.group("style", "Style")
                .add(new Choice("styleTheme", "Theme", "Animated look for the box color and lines", "None", "Rainbow", "Breathing glow", "Scanline", "Team colors"))
                .add(new Num("styleThemeSpeed", "Theme speed", null, 0.2, 4, 0.1, Model::times).when(() -> ModConfig.styleTheme > 0 && ModConfig.styleTheme < 4))
                .add(new Choice("styleLine", "Line style", null, "Solid", "Dashed", "Double", "Glowing").when(() -> ModConfig.outline))
                .add(new Bool("stylePerFace", "Per-face fill", "Set the top, sides and bottom fill separately"))
                .add(new Num("styleFillTop", "Top fill", null, 0, 1, 0.05, Model::pct).when(() -> ModConfig.stylePerFace))
                .add(new Num("styleFillSide", "Side fill", null, 0, 1, 0.05, Model::pct).when(() -> ModConfig.stylePerFace))
                .add(new Num("styleFillBottom", "Bottom fill", null, 0, 1, 0.05, Model::pct).when(() -> ModConfig.stylePerFace));
        boxes.group("motion", "Fade and animation")
                .add(new Bool("styleDistanceFade", "Distance fade", "Far boxes fade out smoothly"))
                .add(new Num("styleFadeStart", "Fade starts at", null, 4, 128, 4, Model::blocks).when(() -> ModConfig.styleDistanceFade))
                .add(new Num("styleFadeEnd", "Gone at", null, 8, 256, 4, Model::blocks).when(() -> ModConfig.styleDistanceFade))
                .add(new Choice("styleRevealAnim", "Reveal animation", "How a box appears when a reveal starts", "None", "Fade in", "Grow"));
        tabs.add(boxes);

        Tab pvp = new Tab("pvp", "PvP cues", "Combat cues on revealed boxes. All start off.", false);
        pvp.group("cueAll", "All cues")
                .add(new Bool("cueMaster", "PvP cues", "Master switch for every cue below. Also in the quick menu (H)."));
        pvp.group("cueHits", "Your hits")
                .add(new Bool("cueHitFlash", "Hit flash", "The box flashes when your hit lands"))
                .add(new Color("cueColorFlash", "Flash color", null).when(() -> ModConfig.cueHitFlash))
                .add(new Bool("cueHitDrain", "Hit-frame drain", "After a hit the fill drains. When it's empty your next hit can land."))
                .add(new Bool("cueCombo", "Combo color", "Yellow, orange, red, pink as you land hits in a row"))
                .add(new Bool("cueComboCount", "Combo count", "Show x2, x3 above the box").when(() -> ModConfig.cueCombo))
                .add(new Bool("cueGhosts", "Hit ghosts", "A faint box stays for a second where each hit landed"))
                .add(new Bool("cueSparks", "Crit and sprint sparks", "A spark where a crit or sprint hit lands"))
                .add(new Color("cueColorCritSpark", "Crit spark", null).when(() -> ModConfig.cueSparks))
                .add(new Color("cueColorSprintSpark", "Sprint spark", null).when(() -> ModConfig.cueSparks));
        pvp.group("cueTiming", "Your timing")
                .add(new Bool("cueReach", "Reach color", "One color in reach, another out of it"))
                .add(new Color("cueColorReachIn", "In reach", null).when(() -> ModConfig.cueReach))
                .add(new Color("cueColorReachOut", "Out of reach", null).when(() -> ModConfig.cueReach))
                .add(new Bool("cueCooldown", "Cooldown dim", "Boxes dim until your weapon is fully charged"))
                .add(new Bool("cueCritReady", "Crit ready", "Color while falling, when your next hit would crit"))
                .add(new Color("cueColorCrit", "Crit color", null).when(() -> ModConfig.cueCritReady))
                .add(new Bool("cueKnockback", "Knockback ready", "Color while sprinting with a full charge, for W-taps"))
                .add(new Color("cueColorKnockback", "Knockback color", null).when(() -> ModConfig.cueKnockback))
                .add(new Bool("cueMace", "Mace smash ready", "Color once you've fallen far enough for a smash"))
                .add(new Color("cueColorMace", "Mace color", null).when(() -> ModConfig.cueMace));
        pvp.group("cueOpponent", "Reading the opponent")
                .add(new Bool("cueShield", "Shield", "Tint while they block, flash when your axe disables it"))
                .add(new Color("cueColorShield", "Blocking color", null).when(() -> ModConfig.cueShield))
                .add(new Color("cueColorShieldBreak", "Shield break color", null).when(() -> ModConfig.cueShield))
                .add(new Bool("cueTotem", "Totem pop", "The box blinks when they pop a totem"))
                .add(new Color("cueColorTotem", "Totem color", null).when(() -> ModConfig.cueTotem))
                .add(new Bool("cueThreat", "Threat tint", "Charged crossbow, drawn bow or mace in hand"))
                .add(new Color("cueColorThreat", "Threat color", null).when(() -> ModConfig.cueThreat))
                .add(new Bool("cueHealing", "Healing window", "While they eat a golden apple or drink a potion"))
                .add(new Color("cueColorHealing", "Healing color", null).when(() -> ModConfig.cueHealing))
                .add(new Bool("cueStates", "Movement states", "Tints for sneaking, elytra and riptide"))
                .add(new Color("cueColorSneak", "Sneaking", null).when(() -> ModConfig.cueStates))
                .add(new Color("cueColorGlide", "Elytra", null).when(() -> ModConfig.cueStates))
                .add(new Color("cueColorRiptide", "Riptide", null).when(() -> ModConfig.cueStates));
        pvp.group("cueTeam", "Team fights")
                .add(new Bool("cueFocus", "Focus target", "The last player you hit stays bright, others dim"))
                .add(new Bool("cueAttackers", "Reveal attackers", "Whoever hits you gets a box, if you can see them"))
                .add(new Num("cueAttackerTicks", "Attacker box time", null, 20, 200, 10, Model::seconds).when(() -> ModConfig.cueAttackers))
                .add(new Bool("cueIncoming", "Incoming projectiles", "Arrows, tridents and wind charges heading at you change color"))
                .add(new Color("cueColorIncoming", "Incoming color", null).when(() -> ModConfig.cueIncoming));
        tabs.add(pvp);

        Tab entities = new Tab("entities", "Entities", "Projectiles and other entity hitboxes", false);
        entities.group("filter", "Filter")
                .add(new Bool("entityBoxes", "Entity boxes", "Master switch for every entity type below. Also in the quick menu (H)."))
                .add(new Bool("entityOnlyEnemy", "Hide my projectiles", "Your own arrows, pearls and so on get no box").when(() -> ModConfig.entityBoxes));
        String[][] ents = {
                {"pearl", "Ender pearl", "Pearl"}, {"arrow", "Arrow", "Arrow"}, {"spectralArrow", "Spectral arrow", "SpectralArrow"},
                {"trident", "Trident", "Trident"}, {"windCharge", "Wind charge", "WindCharge"}, {"fireball", "Fireball", "Fireball"},
                {"witherSkull", "Wither skull", "WitherSkull"}, {"shulkerBullet", "Shulker bullet", "ShulkerBullet"},
                {"snowball", "Snowball", "Snowball"}, {"egg", "Egg", "Egg"}, {"potion", "Splash potion", "Potion"},
                {"firework", "Firework rocket", "Firework"}, {"fishingBobber", "Fishing bobber", "FishingBobber"},
                {"eyeOfEnder", "Eye of ender", "EyeOfEnder"}, {"tnt", "TNT", "Tnt"}, {"tntMinecart", "TNT minecart", "TntMinecart"},
                {"endCrystal", "End crystal", "EndCrystal"}, {"areaEffectCloud", "Effect cloud", "AreaEffectCloud"},
                {"evokerFangs", "Evoker fangs", "EvokerFangs"}, {"boat", "Boat", "Boat"}};
        for (String[] e : ents) {
            String key = e[0];
            String on = key + "Enabled", color = "color" + e[2];
            String size = key.equals("windCharge") ? "windChargesSizeMulti" : key + "SizeMulti";
            Group g = new Group("entity." + key, e[1], true);
            Bool enabled = new Bool(on, "Show box", null);
            Color c = new Color(color, "Color", null);
            enabled.when(() -> ModConfig.entityBoxes);
            g.add(enabled)
                    .add(c.when(() -> b(on)))
                    .add(new Num(size, "Size", null, 0.25, 3, 0.05, Model::times).when(() -> b(on)))
                    .add(new Bool(key + "OutlineOnly", "Outline only", "No fill").when(() -> b(on)));
            String onTxt = tr("hitboxreveal.state.on", "On"), offTxt = tr("hitboxreveal.state.off", "Off");
            g.summary = () -> enabled.get() ? onTxt : offTxt;
            g.dot = () -> enabled.get() ? c.get() : 0xFF3A3D45;
            entities.groups.add(g);
        }
        Group mobs = new Group("mobs", "Mobs", false);
        mobs.add(new Bool("mobBoxes", "Mob boxes", "Boxes on mobs, for non-PvP play"))
                .add(new Bool("mobHostile", "Hostile mobs", null).when(() -> ModConfig.mobBoxes))
                .add(new Color("mobColorHostile", "Hostile color", null).when(() -> ModConfig.mobBoxes && ModConfig.mobHostile))
                .add(new Bool("mobPassive", "Passive mobs", null).when(() -> ModConfig.mobBoxes))
                .add(new Color("mobColorPassive", "Passive color", null).when(() -> ModConfig.mobBoxes && ModConfig.mobPassive))
                .add(new Bool("mobOutlineOnly", "Outline only", "No fill").when(() -> ModConfig.mobBoxes));
        entities.groups.add(1, mobs);
        tabs.add(entities);

        Tab friends = new Tab("friends", "Friends", "Friends and players with their own color", true);
        friends.group("friendRules", "Friends")
                .add(new Choice("friendsMode", "Friends are", "Hidden: never boxed. Own color: boxed in their own color.", "Hidden", "Own color"))
                .add(new Color("colorFriend", "Friend color", null).when(() -> ModConfig.friendsMode == 1))
                .add(new Bool("friendsIncludeTeam", "Teammates are friends", "Players on your scoreboard team count as friends"));
        tabs.add(friends);

        Tab presets = new Tab("presets", "Presets", "Start from a look, or share yours with a code", false);
        presets.presets = true;
        tabs.add(presets);

        // Options a server can switch off (see ServerLimits)
        for (Tab t : tabs) for (Group g : t.groups) for (Opt o : g.opts) {
            if (o.id.equals("enabled")) o.limitBit = com.lwkslick.hitboxreveal.client.ServerLimits.MOD;
            else if (o.id.equals("revealAll")) o.limitBit = com.lwkslick.hitboxreveal.client.ServerLimits.REVEAL_ALL;
            else if (o.id.equals("soloAutoReveal")) o.limitBit = com.lwkslick.hitboxreveal.client.ServerLimits.SOLO;
            else if (o.id.equals("entityBoxes") || o.id.equals("mobBoxes")) o.limitBit = com.lwkslick.hitboxreveal.client.ServerLimits.ENTITIES;
            else if (o.id.startsWith("cue") && o instanceof Bool) o.limitBit = com.lwkslick.hitboxreveal.client.ServerLimits.CUES;
        }
        return tabs;
    }
}
