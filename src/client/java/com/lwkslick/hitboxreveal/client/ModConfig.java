package com.lwkslick.hitboxreveal.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;

public class ModConfig {
    public static boolean enabled     = true;
    public static int colorDefault    = 0xFFFFFF00;
    public static int colorClose      = 0xFFFF0000;
    public static int revealTicks     = 60;
    public static boolean outline     = true;
    public static float lineWidth     = 2.0f;
    public static float fillOpacity   = 0.25f;
    public static boolean permanent       = false;
    public static boolean eyeHeightBox    = false;
    public static boolean lookVector      = false;
    public static int     colorGradientTop = 0xFF00FFFF;   // top gradient color (ARGB)
    public static float   lookVectorLength = 2.0f;
    public static float   lookVectorWidth  = 2.0f;
    public static boolean closeColorEnabled   = true;
    public static boolean gradientEnabled     = true;
    public static boolean perStateGradient    = false;
    public static int     colorGradientTopClose = 0xFF00FFFF;
    public static boolean fadeOut           = true;
    public static boolean pulse             = false;
    public static float   pulseSpeed        = 1.0f;
    public static boolean cornerOnly        = false;
    public static float   cornerLength      = 0.25f;
    public static boolean selfReveal        = false;
    public static boolean selfRevealPermanent = false;
    // Entities tab
    public static boolean entityOnlyEnemy     = true;
    public static boolean pearlEnabled        = true;
    public static int     colorPearl          = 0xFF00FF00;
    public static float   pearlSizeMulti      = 1.0f;
    public static boolean pearlOutlineOnly    = false;
    public static boolean arrowEnabled        = true;
    public static int     colorArrow          = 0xFFFF0000;
    public static float   arrowSizeMulti      = 1.0f;
    public static boolean arrowOutlineOnly    = false;
    public static boolean windChargeEnabled   = true;
    public static int     colorWindCharge     = 0xFF00CCFF;
    public static float   windChargesSizeMulti = 1.0f;
    public static boolean windChargeOutlineOnly = false;
    public static boolean tntMinecartEnabled    = true;
    public static int     colorTntMinecart      = 0xFFFF6600;
    public static float   tntMinecartSizeMulti  = 1.0f;
    public static boolean tntMinecartOutlineOnly = false;
    public static boolean fireballEnabled       = true;
    public static int     colorFireball         = 0xFFFF4400;
    public static float   fireballSizeMulti     = 1.0f;
    public static boolean fireballOutlineOnly   = false;
    public static boolean gradientFlip          = false;
    // Box size preset (0=Default, 1=Minimum, 2=Maximum)
    public static int     playerSizePreset    = 0;
    public static float   playerSizeMin       = 0.6f;
    public static float   playerSizeMax       = 1.5f;
    // Boat hitboxes
    public static boolean boatEnabled         = true;
    public static int     colorBoat           = 0xFF8B4513;
    public static float   boatSizeMulti       = 1.0f;
    public static boolean boatOutlineOnly     = false;
    // Spectral Arrow
    public static boolean spectralArrowEnabled     = false;
    public static int     colorSpectralArrow       = 0xFFFFFF00;
    public static float   spectralArrowSizeMulti   = 1.0f;
    public static boolean spectralArrowOutlineOnly = false;
    // Trident
    public static boolean tridentEnabled           = true;
    public static int     colorTrident             = 0xFF00AAFF;
    public static float   tridentSizeMulti         = 1.0f;
    public static boolean tridentOutlineOnly       = false;
    // Snowball
    public static boolean snowballEnabled          = false;
    public static int     colorSnowball            = 0xFFAAFFFF;
    public static float   snowballSizeMulti        = 1.0f;
    public static boolean snowballOutlineOnly      = false;
    // Egg
    public static boolean eggEnabled               = false;
    public static int     colorEgg                 = 0xFFFFF0AA;
    public static float   eggSizeMulti             = 1.0f;
    public static boolean eggOutlineOnly           = false;
    // Potion
    public static boolean potionEnabled            = true;
    public static int     colorPotion              = 0xFFAA00FF;
    public static float   potionSizeMulti          = 1.0f;
    public static boolean potionOutlineOnly        = false;
    // Wither Skull
    public static boolean witherSkullEnabled       = true;
    public static int     colorWitherSkull         = 0xFF444444;
    public static float   witherSkullSizeMulti     = 1.0f;
    public static boolean witherSkullOutlineOnly   = false;
    // Shulker Bullet
    public static boolean shulkerBulletEnabled     = true;
    public static int     colorShulkerBullet       = 0xFFFF88FF;
    public static float   shulkerBulletSizeMulti   = 1.0f;
    public static boolean shulkerBulletOutlineOnly = false;
    // End Crystal
    public static boolean endCrystalEnabled        = true;
    public static int     colorEndCrystal          = 0xFFFF0088;
    public static float   endCrystalSizeMulti      = 1.0f;
    public static boolean endCrystalOutlineOnly    = false;
    // TNT
    public static boolean tntEnabled               = true;
    public static int     colorTnt                 = 0xFFFF2200;
    public static float   tntSizeMulti             = 1.0f;
    public static boolean tntOutlineOnly           = false;
    // Firework
    public static boolean fireworkEnabled          = false;
    public static int     colorFirework            = 0xFFFF88AA;
    public static float   fireworkSizeMulti        = 1.0f;
    public static boolean fireworkOutlineOnly      = false;
    // Area Effect Cloud
    public static boolean areaEffectCloudEnabled       = false;
    public static int     colorAreaEffectCloud         = 0xFFCCAAFF;
    public static float   areaEffectCloudSizeMulti     = 1.0f;
    public static boolean areaEffectCloudOutlineOnly   = false;
    // Evoker Fangs
    public static boolean evokerFangsEnabled       = false;
    public static int     colorEvokerFangs         = 0xFFFF4400;
    public static float   evokerFangsSizeMulti     = 1.0f;
    public static boolean evokerFangsOutlineOnly   = false;
    // Eye of Ender
    public static boolean eyeOfEnderEnabled        = false;
    public static int     colorEyeOfEnder          = 0xFF00FF88;
    public static float   eyeOfEnderSizeMulti      = 1.0f;
    public static boolean eyeOfEnderOutlineOnly    = false;
    // Fishing Bobber
    public static boolean fishingBobberEnabled     = false;
    public static int     colorFishingBobber       = 0xFF88CCFF;
    public static float   fishingBobberSizeMulti   = 1.0f;
    public static boolean fishingBobberOutlineOnly = false;
    // Solo auto-reveal max players
    public static boolean revealAll           = false;
    public static int     soloAutoMaxPlayers  = 1;
    // Friends (ignore list)
    public static java.util.List<String> friends = new java.util.ArrayList<>();
    public static boolean soloAutoReveal        = false;
    public static float   soloAutoRange         = 150.0f;
    public static int     soloAutoLinger        = 40;
    public static boolean soloAutoActionBar     = true;

    // 1.1.0: friends, profiles, HUD, keys, updates
    public static int     friendsMode           = 0;      // 0 = hidden, 1 = own color
    public static int     colorFriend           = 0xFF4FD1A5;
    public static boolean friendsIncludeTeam    = false;
    public static java.util.Map<String, Integer> pinnedColors = new java.util.HashMap<>();
    public static boolean perServerProfiles     = false;
    public static boolean distanceLabel         = false;
    public static boolean hudStatus             = false;
    public static boolean entityBoxes           = true;
    public static boolean updateCheck           = true;
    public static String  lastNotifiedVersion   = "";

    // 1.1.0: PvP cues (all off by default). Every field starting with "cue" is saved automatically.
    public static boolean cueMaster             = true;   // quick menu switch for every cue
    public static boolean cueHitFlash           = false;
    public static int     cueColorFlash         = 0xFFFFFFFF;
    public static boolean cueHitDrain           = false;
    public static boolean cueCombo              = false;
    public static boolean cueComboCount         = true;
    public static boolean cueGhosts             = false;
    public static boolean cueSparks             = false;
    public static int     cueColorCritSpark     = 0xFFF5C542;
    public static int     cueColorSprintSpark   = 0xFF6FD3FF;
    public static boolean cueReach              = false;
    public static int     cueColorReachIn       = 0xFF4FD1A5;
    public static int     cueColorReachOut      = 0xFFFF4D4D;
    public static boolean cueCooldown           = false;
    public static boolean cueCritReady          = false;
    public static int     cueColorCrit          = 0xFFF5C542;
    public static boolean cueKnockback          = false;
    public static int     cueColorKnockback     = 0xFF6FD3FF;
    public static boolean cueMace               = false;
    public static int     cueColorMace          = 0xFFB78CFF;
    public static boolean cueShield             = false;
    public static int     cueColorShield        = 0xFF6F8CFF;
    public static int     cueColorShieldBreak   = 0xFFFFFFFF;
    public static boolean cueTotem              = false;
    public static int     cueColorTotem         = 0xFFF5C542;
    public static boolean cueThreat             = false;
    public static int     cueColorThreat        = 0xFFFF4D4D;
    public static boolean cueHealing            = false;
    public static int     cueColorHealing       = 0xFFFF4FD8;
    public static boolean cueStates             = false;
    public static int     cueColorSneak         = 0xFFB78CFF;
    public static int     cueColorGlide         = 0xFF6FD3FF;
    public static int     cueColorRiptide       = 0xFF4FD1A5;
    public static boolean cueFocus              = false;
    public static boolean cueAttackers          = false;
    public static int     cueAttackerTicks      = 60;
    public static boolean cueIncoming           = false;
    public static int     cueColorIncoming      = 0xFFFF4D4D;

    // 1.1.0: styles and themes. Fields starting with "style" or "mob" are saved automatically too.
    public static int     styleTheme            = 0;      // 0 none, 1 rainbow, 2 breathing glow, 3 scanline, 4 team colors
    public static float   styleThemeSpeed       = 1.0f;
    public static int     styleLine             = 0;      // 0 solid, 1 dashed, 2 double, 3 glowing
    public static boolean stylePerFace          = false;
    public static float   styleFillTop          = 0.4f;
    public static float   styleFillSide         = 0.1f;
    public static float   styleFillBottom       = 0.0f;
    public static boolean styleDistanceFade     = false;
    public static float   styleFadeStart        = 32f;
    public static float   styleFadeEnd          = 96f;
    public static int     styleRevealAnim       = 0;      // 0 none, 1 fade in, 2 grow
    public static boolean styleStreamer         = false;
    public static java.util.List<String> styleQuickHidden = new java.util.ArrayList<>(java.util.List.of("mobBoxes", "distanceLabel", "selfReveal"));
    public static int     styleCompat           = 0;      // 0 auto, 1 always, 2 never: vanilla render layers for Iris/VulkanMod
    public static boolean mobBoxes              = false;
    public static boolean mobHostile            = true;
    public static boolean mobPassive            = false;
    public static int     mobColorHostile       = 0xFFFF4D4D;
    public static int     mobColorPassive       = 0xFF4FD1A5;
    public static boolean mobOutlineOnly        = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DEFAULT_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("hitboxreveal.json");
    private static final Path PROFILE_DIR =
            FabricLoader.getInstance().getConfigDir().resolve("hitboxreveal-servers");
    private static Path CONFIG_PATH = DEFAULT_PATH;
    private static String activeServer = null;

    // Internal data class for serialization
    private static class Data {
        boolean enabled;
        int colorDefault, colorClose, revealTicks;
        boolean outline;
        float lineWidth;
        float fillOpacity;
        boolean permanent;
        boolean eyeHeightBox;
        boolean lookVector;
        int colorGradientTop;
        float lookVectorLength;
        float lookVectorWidth;
        boolean closeColorEnabled;
        boolean gradientEnabled;
        boolean perStateGradient;
        int colorGradientTopClose;
        boolean fadeOut;
        boolean pulse;
        float pulseSpeed;
        boolean cornerOnly;
        float cornerLength;
        boolean selfReveal;
        boolean selfRevealPermanent;
        boolean entityOnlyEnemy;
        boolean pearlEnabled;        int colorPearl;        float pearlSizeMulti;        boolean pearlOutlineOnly;
        boolean arrowEnabled;        int colorArrow;        float arrowSizeMulti;        boolean arrowOutlineOnly;
        boolean windChargeEnabled;   int colorWindCharge;   float windChargesSizeMulti;  boolean windChargeOutlineOnly;
        boolean tntMinecartEnabled;  int colorTntMinecart;  float tntMinecartSizeMulti;  boolean tntMinecartOutlineOnly;
        boolean fireballEnabled;     int colorFireball;     float fireballSizeMulti;     boolean fireballOutlineOnly;
        boolean gradientFlip;
        int playerSizePreset; float playerSizeMin; float playerSizeMax;
        boolean boatEnabled; int colorBoat; float boatSizeMulti; boolean boatOutlineOnly;
        boolean spectralArrowEnabled; int colorSpectralArrow; float spectralArrowSizeMulti; boolean spectralArrowOutlineOnly;
        boolean tridentEnabled; int colorTrident; float tridentSizeMulti; boolean tridentOutlineOnly;
        boolean snowballEnabled; int colorSnowball; float snowballSizeMulti; boolean snowballOutlineOnly;
        boolean eggEnabled; int colorEgg; float eggSizeMulti; boolean eggOutlineOnly;
        boolean potionEnabled; int colorPotion; float potionSizeMulti; boolean potionOutlineOnly;
        boolean witherSkullEnabled; int colorWitherSkull; float witherSkullSizeMulti; boolean witherSkullOutlineOnly;
        boolean shulkerBulletEnabled; int colorShulkerBullet; float shulkerBulletSizeMulti; boolean shulkerBulletOutlineOnly;
        boolean endCrystalEnabled; int colorEndCrystal; float endCrystalSizeMulti; boolean endCrystalOutlineOnly;
        boolean tntEnabled; int colorTnt; float tntSizeMulti; boolean tntOutlineOnly;
        boolean fireworkEnabled; int colorFirework; float fireworkSizeMulti; boolean fireworkOutlineOnly;
        boolean areaEffectCloudEnabled; int colorAreaEffectCloud; float areaEffectCloudSizeMulti; boolean areaEffectCloudOutlineOnly;
        boolean evokerFangsEnabled; int colorEvokerFangs; float evokerFangsSizeMulti; boolean evokerFangsOutlineOnly;
        boolean eyeOfEnderEnabled; int colorEyeOfEnder; float eyeOfEnderSizeMulti; boolean eyeOfEnderOutlineOnly;
        boolean fishingBobberEnabled; int colorFishingBobber; float fishingBobberSizeMulti; boolean fishingBobberOutlineOnly;
        boolean revealAll; int soloAutoMaxPlayers;
        java.util.List<String> friends;
        boolean soloAutoReveal;
        float   soloAutoRange;
        int     soloAutoLinger;
        boolean soloAutoActionBar;
        int friendsMode; int colorFriend; boolean friendsIncludeTeam;
        java.util.Map<String, Integer> pinnedColors;
        boolean perServerProfiles; boolean distanceLabel; boolean hudStatus; boolean entityBoxes;
        boolean updateCheck; String lastNotifiedVersion;
        java.util.Map<String, com.google.gson.JsonElement> extra;

        // Start from the current values, so a setting missing from an older
        // config file keeps its default instead of loading as false/0.
        Data() {
            enabled = ModConfig.enabled;
            colorDefault = ModConfig.colorDefault;
            colorClose = ModConfig.colorClose;
            revealTicks = ModConfig.revealTicks;
            outline = ModConfig.outline;
            lineWidth = ModConfig.lineWidth;
            fillOpacity = ModConfig.fillOpacity;
            permanent = ModConfig.permanent;
            eyeHeightBox = ModConfig.eyeHeightBox;
            lookVector = ModConfig.lookVector;
            colorGradientTop = ModConfig.colorGradientTop;
            lookVectorLength = ModConfig.lookVectorLength;
            lookVectorWidth = ModConfig.lookVectorWidth;
            closeColorEnabled = ModConfig.closeColorEnabled;
            gradientEnabled = ModConfig.gradientEnabled;
            perStateGradient = ModConfig.perStateGradient;
            colorGradientTopClose = ModConfig.colorGradientTopClose;
            fadeOut = ModConfig.fadeOut;
            pulse = ModConfig.pulse;
            pulseSpeed = ModConfig.pulseSpeed;
            cornerOnly = ModConfig.cornerOnly;
            cornerLength = ModConfig.cornerLength;
            selfReveal = ModConfig.selfReveal;
            selfRevealPermanent = ModConfig.selfRevealPermanent;
            entityOnlyEnemy = ModConfig.entityOnlyEnemy;
            pearlEnabled = ModConfig.pearlEnabled;
            colorPearl = ModConfig.colorPearl;
            pearlSizeMulti = ModConfig.pearlSizeMulti;
            pearlOutlineOnly = ModConfig.pearlOutlineOnly;
            arrowEnabled = ModConfig.arrowEnabled;
            colorArrow = ModConfig.colorArrow;
            arrowSizeMulti = ModConfig.arrowSizeMulti;
            arrowOutlineOnly = ModConfig.arrowOutlineOnly;
            windChargeEnabled = ModConfig.windChargeEnabled;
            colorWindCharge = ModConfig.colorWindCharge;
            windChargesSizeMulti = ModConfig.windChargesSizeMulti;
            windChargeOutlineOnly = ModConfig.windChargeOutlineOnly;
            tntMinecartEnabled = ModConfig.tntMinecartEnabled;
            colorTntMinecart = ModConfig.colorTntMinecart;
            tntMinecartSizeMulti = ModConfig.tntMinecartSizeMulti;
            tntMinecartOutlineOnly = ModConfig.tntMinecartOutlineOnly;
            fireballEnabled = ModConfig.fireballEnabled;
            colorFireball = ModConfig.colorFireball;
            fireballSizeMulti = ModConfig.fireballSizeMulti;
            fireballOutlineOnly = ModConfig.fireballOutlineOnly;
            gradientFlip = ModConfig.gradientFlip;
            playerSizePreset = ModConfig.playerSizePreset;
            playerSizeMin = ModConfig.playerSizeMin;
            playerSizeMax = ModConfig.playerSizeMax;
            boatEnabled = ModConfig.boatEnabled;
            colorBoat = ModConfig.colorBoat;
            boatSizeMulti = ModConfig.boatSizeMulti;
            boatOutlineOnly = ModConfig.boatOutlineOnly;
            spectralArrowEnabled = ModConfig.spectralArrowEnabled;
            colorSpectralArrow = ModConfig.colorSpectralArrow;
            spectralArrowSizeMulti = ModConfig.spectralArrowSizeMulti;
            spectralArrowOutlineOnly = ModConfig.spectralArrowOutlineOnly;
            tridentEnabled = ModConfig.tridentEnabled;
            colorTrident = ModConfig.colorTrident;
            tridentSizeMulti = ModConfig.tridentSizeMulti;
            tridentOutlineOnly = ModConfig.tridentOutlineOnly;
            snowballEnabled = ModConfig.snowballEnabled;
            colorSnowball = ModConfig.colorSnowball;
            snowballSizeMulti = ModConfig.snowballSizeMulti;
            snowballOutlineOnly = ModConfig.snowballOutlineOnly;
            eggEnabled = ModConfig.eggEnabled;
            colorEgg = ModConfig.colorEgg;
            eggSizeMulti = ModConfig.eggSizeMulti;
            eggOutlineOnly = ModConfig.eggOutlineOnly;
            potionEnabled = ModConfig.potionEnabled;
            colorPotion = ModConfig.colorPotion;
            potionSizeMulti = ModConfig.potionSizeMulti;
            potionOutlineOnly = ModConfig.potionOutlineOnly;
            witherSkullEnabled = ModConfig.witherSkullEnabled;
            colorWitherSkull = ModConfig.colorWitherSkull;
            witherSkullSizeMulti = ModConfig.witherSkullSizeMulti;
            witherSkullOutlineOnly = ModConfig.witherSkullOutlineOnly;
            shulkerBulletEnabled = ModConfig.shulkerBulletEnabled;
            colorShulkerBullet = ModConfig.colorShulkerBullet;
            shulkerBulletSizeMulti = ModConfig.shulkerBulletSizeMulti;
            shulkerBulletOutlineOnly = ModConfig.shulkerBulletOutlineOnly;
            endCrystalEnabled = ModConfig.endCrystalEnabled;
            colorEndCrystal = ModConfig.colorEndCrystal;
            endCrystalSizeMulti = ModConfig.endCrystalSizeMulti;
            endCrystalOutlineOnly = ModConfig.endCrystalOutlineOnly;
            tntEnabled = ModConfig.tntEnabled;
            colorTnt = ModConfig.colorTnt;
            tntSizeMulti = ModConfig.tntSizeMulti;
            tntOutlineOnly = ModConfig.tntOutlineOnly;
            fireworkEnabled = ModConfig.fireworkEnabled;
            colorFirework = ModConfig.colorFirework;
            fireworkSizeMulti = ModConfig.fireworkSizeMulti;
            fireworkOutlineOnly = ModConfig.fireworkOutlineOnly;
            areaEffectCloudEnabled = ModConfig.areaEffectCloudEnabled;
            colorAreaEffectCloud = ModConfig.colorAreaEffectCloud;
            areaEffectCloudSizeMulti = ModConfig.areaEffectCloudSizeMulti;
            areaEffectCloudOutlineOnly = ModConfig.areaEffectCloudOutlineOnly;
            evokerFangsEnabled = ModConfig.evokerFangsEnabled;
            colorEvokerFangs = ModConfig.colorEvokerFangs;
            evokerFangsSizeMulti = ModConfig.evokerFangsSizeMulti;
            evokerFangsOutlineOnly = ModConfig.evokerFangsOutlineOnly;
            eyeOfEnderEnabled = ModConfig.eyeOfEnderEnabled;
            colorEyeOfEnder = ModConfig.colorEyeOfEnder;
            eyeOfEnderSizeMulti = ModConfig.eyeOfEnderSizeMulti;
            eyeOfEnderOutlineOnly = ModConfig.eyeOfEnderOutlineOnly;
            fishingBobberEnabled = ModConfig.fishingBobberEnabled;
            colorFishingBobber = ModConfig.colorFishingBobber;
            fishingBobberSizeMulti = ModConfig.fishingBobberSizeMulti;
            fishingBobberOutlineOnly = ModConfig.fishingBobberOutlineOnly;
            revealAll = ModConfig.revealAll;
            soloAutoMaxPlayers = ModConfig.soloAutoMaxPlayers;
            friends = new java.util.ArrayList<>(ModConfig.friends);
            soloAutoReveal = ModConfig.soloAutoReveal;
            soloAutoRange = ModConfig.soloAutoRange;
            soloAutoLinger = ModConfig.soloAutoLinger;
            soloAutoActionBar = ModConfig.soloAutoActionBar;
            friendsMode = ModConfig.friendsMode;
            colorFriend = ModConfig.colorFriend;
            friendsIncludeTeam = ModConfig.friendsIncludeTeam;
            pinnedColors = new java.util.HashMap<>(ModConfig.pinnedColors);
            perServerProfiles = ModConfig.perServerProfiles;
            distanceLabel = ModConfig.distanceLabel;
            hudStatus = ModConfig.hudStatus;
            entityBoxes = ModConfig.entityBoxes;
            updateCheck = ModConfig.updateCheck;
            lastNotifiedVersion = ModConfig.lastNotifiedVersion;
            extra = new java.util.TreeMap<>();
            for (java.lang.reflect.Field f : extraFields()) {
                try { extra.put(f.getName(), GSON.toJsonTree(f.get(null))); } catch (IllegalAccessException ignored) {}
            }
        }
    }

    public static void load() {
        load(DEFAULT_PATH);
    }

    private static void load(Path path) {
        CONFIG_PATH = path;
        File file = path.toFile();
        if (!file.exists()) { save(); return; }
        try (Reader r = java.nio.file.Files.newBufferedReader(path, java.nio.charset.StandardCharsets.UTF_8)) {
            Data d = GSON.fromJson(r, Data.class);
            if (d != null) apply(d);
        } catch (Exception e) {
            // Keep the broken file next to it instead of letting the next save overwrite it with defaults.
            System.err.println("[HitboxReveal] Could not read " + path + ", keeping a copy as .broken: " + e);
            try {
                java.nio.file.Files.copy(path, path.resolveSibling(path.getFileName() + ".broken"),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {}
        }
    }

    private static void apply(Data d) {
        enabled      = d.enabled;
        colorDefault = d.colorDefault;
        colorClose   = d.colorClose;
        revealTicks  = d.revealTicks > 0 ? d.revealTicks : 60;
        outline      = d.outline;
        lineWidth    = d.lineWidth;
        fillOpacity  = d.fillOpacity;
        permanent         = d.permanent;
        eyeHeightBox      = d.eyeHeightBox;
        lookVector        = d.lookVector;
        colorGradientTop  = d.colorGradientTop != 0 ? d.colorGradientTop : 0xFF00FFFF;
        lookVectorLength  = d.lookVectorLength != 0 ? d.lookVectorLength : 2.0f;
        lookVectorWidth   = d.lookVectorWidth  != 0 ? d.lookVectorWidth  : 2.0f;
        closeColorEnabled = d.closeColorEnabled;
        gradientEnabled      = d.gradientEnabled;
        perStateGradient     = d.perStateGradient;
        colorGradientTopClose = d.colorGradientTopClose != 0 ? d.colorGradientTopClose : 0xFF00FFFF;
        fadeOut              = d.fadeOut;
        pulse                = d.pulse;
        pulseSpeed           = d.pulseSpeed != 0 ? d.pulseSpeed : 1.0f;
        cornerOnly           = d.cornerOnly;
        cornerLength         = d.cornerLength != 0 ? d.cornerLength : 0.25f;
        selfReveal           = d.selfReveal;
        selfRevealPermanent  = d.selfRevealPermanent;
        entityOnlyEnemy       = d.entityOnlyEnemy;
        pearlEnabled          = d.pearlEnabled;
        colorPearl            = d.colorPearl != 0 ? d.colorPearl : 0xFF00FF00;
        pearlSizeMulti        = d.pearlSizeMulti != 0 ? d.pearlSizeMulti : 1.0f;
        pearlOutlineOnly      = d.pearlOutlineOnly;
        arrowEnabled          = d.arrowEnabled;
        colorArrow            = d.colorArrow != 0 ? d.colorArrow : 0xFFFF0000;
        arrowSizeMulti        = d.arrowSizeMulti != 0 ? d.arrowSizeMulti : 1.0f;
        arrowOutlineOnly      = d.arrowOutlineOnly;
        windChargeEnabled     = d.windChargeEnabled;
        colorWindCharge       = d.colorWindCharge != 0 ? d.colorWindCharge : 0xFF00CCFF;
        windChargesSizeMulti  = d.windChargesSizeMulti != 0 ? d.windChargesSizeMulti : 1.0f;
        windChargeOutlineOnly = d.windChargeOutlineOnly;
        tntMinecartEnabled    = d.tntMinecartEnabled;
        colorTntMinecart      = d.colorTntMinecart != 0 ? d.colorTntMinecart : 0xFFFF6600;
        tntMinecartSizeMulti  = d.tntMinecartSizeMulti != 0 ? d.tntMinecartSizeMulti : 1.0f;
        tntMinecartOutlineOnly = d.tntMinecartOutlineOnly;
        fireballEnabled       = d.fireballEnabled;
        colorFireball         = d.colorFireball != 0 ? d.colorFireball : 0xFFFF4400;
        fireballSizeMulti     = d.fireballSizeMulti != 0 ? d.fireballSizeMulti : 1.0f;
        fireballOutlineOnly   = d.fireballOutlineOnly;
        gradientFlip          = d.gradientFlip;
        playerSizePreset    = d.playerSizePreset;
        playerSizeMin       = d.playerSizeMin != 0 ? d.playerSizeMin : 0.6f;
        playerSizeMax       = d.playerSizeMax != 0 ? d.playerSizeMax : 1.5f;
        boatEnabled         = d.boatEnabled;
        colorBoat           = d.colorBoat != 0 ? d.colorBoat : 0xFF8B4513;
        boatSizeMulti       = d.boatSizeMulti != 0 ? d.boatSizeMulti : 1.0f;
        boatOutlineOnly     = d.boatOutlineOnly;
        spectralArrowEnabled     = d.spectralArrowEnabled;
        colorSpectralArrow       = d.colorSpectralArrow != 0 ? d.colorSpectralArrow : 0xFFFFFF00;
        spectralArrowSizeMulti   = d.spectralArrowSizeMulti != 0 ? d.spectralArrowSizeMulti : 1.0f;
        spectralArrowOutlineOnly = d.spectralArrowOutlineOnly;
        tridentEnabled           = d.tridentEnabled;
        colorTrident             = d.colorTrident != 0 ? d.colorTrident : 0xFF00AAFF;
        tridentSizeMulti         = d.tridentSizeMulti != 0 ? d.tridentSizeMulti : 1.0f;
        tridentOutlineOnly       = d.tridentOutlineOnly;
        snowballEnabled          = d.snowballEnabled;
        colorSnowball            = d.colorSnowball != 0 ? d.colorSnowball : 0xFFAAFFFF;
        snowballSizeMulti        = d.snowballSizeMulti != 0 ? d.snowballSizeMulti : 1.0f;
        snowballOutlineOnly      = d.snowballOutlineOnly;
        eggEnabled               = d.eggEnabled;
        colorEgg                 = d.colorEgg != 0 ? d.colorEgg : 0xFFFFF0AA;
        eggSizeMulti             = d.eggSizeMulti != 0 ? d.eggSizeMulti : 1.0f;
        eggOutlineOnly           = d.eggOutlineOnly;
        potionEnabled            = d.potionEnabled;
        colorPotion              = d.colorPotion != 0 ? d.colorPotion : 0xFFAA00FF;
        potionSizeMulti          = d.potionSizeMulti != 0 ? d.potionSizeMulti : 1.0f;
        potionOutlineOnly        = d.potionOutlineOnly;
        witherSkullEnabled       = d.witherSkullEnabled;
        colorWitherSkull         = d.colorWitherSkull != 0 ? d.colorWitherSkull : 0xFF444444;
        witherSkullSizeMulti     = d.witherSkullSizeMulti != 0 ? d.witherSkullSizeMulti : 1.0f;
        witherSkullOutlineOnly   = d.witherSkullOutlineOnly;
        shulkerBulletEnabled     = d.shulkerBulletEnabled;
        colorShulkerBullet       = d.colorShulkerBullet != 0 ? d.colorShulkerBullet : 0xFFFF88FF;
        shulkerBulletSizeMulti   = d.shulkerBulletSizeMulti != 0 ? d.shulkerBulletSizeMulti : 1.0f;
        shulkerBulletOutlineOnly = d.shulkerBulletOutlineOnly;
        endCrystalEnabled        = d.endCrystalEnabled;
        colorEndCrystal          = d.colorEndCrystal != 0 ? d.colorEndCrystal : 0xFFFF0088;
        endCrystalSizeMulti      = d.endCrystalSizeMulti != 0 ? d.endCrystalSizeMulti : 1.0f;
        endCrystalOutlineOnly    = d.endCrystalOutlineOnly;
        tntEnabled               = d.tntEnabled;
        colorTnt                 = d.colorTnt != 0 ? d.colorTnt : 0xFFFF2200;
        tntSizeMulti             = d.tntSizeMulti != 0 ? d.tntSizeMulti : 1.0f;
        tntOutlineOnly           = d.tntOutlineOnly;
        fireworkEnabled          = d.fireworkEnabled;
        colorFirework            = d.colorFirework != 0 ? d.colorFirework : 0xFFFF88AA;
        fireworkSizeMulti        = d.fireworkSizeMulti != 0 ? d.fireworkSizeMulti : 1.0f;
        fireworkOutlineOnly      = d.fireworkOutlineOnly;
        areaEffectCloudEnabled   = d.areaEffectCloudEnabled;
        colorAreaEffectCloud     = d.colorAreaEffectCloud != 0 ? d.colorAreaEffectCloud : 0xFFCCAAFF;
        areaEffectCloudSizeMulti = d.areaEffectCloudSizeMulti != 0 ? d.areaEffectCloudSizeMulti : 1.0f;
        areaEffectCloudOutlineOnly = d.areaEffectCloudOutlineOnly;
        evokerFangsEnabled       = d.evokerFangsEnabled;
        colorEvokerFangs         = d.colorEvokerFangs != 0 ? d.colorEvokerFangs : 0xFFFF4400;
        evokerFangsSizeMulti     = d.evokerFangsSizeMulti != 0 ? d.evokerFangsSizeMulti : 1.0f;
        evokerFangsOutlineOnly   = d.evokerFangsOutlineOnly;
        eyeOfEnderEnabled        = d.eyeOfEnderEnabled;
        colorEyeOfEnder          = d.colorEyeOfEnder != 0 ? d.colorEyeOfEnder : 0xFF00FF88;
        eyeOfEnderSizeMulti      = d.eyeOfEnderSizeMulti != 0 ? d.eyeOfEnderSizeMulti : 1.0f;
        eyeOfEnderOutlineOnly    = d.eyeOfEnderOutlineOnly;
        fishingBobberEnabled     = d.fishingBobberEnabled;
        colorFishingBobber       = d.colorFishingBobber != 0 ? d.colorFishingBobber : 0xFF88CCFF;
        fishingBobberSizeMulti   = d.fishingBobberSizeMulti != 0 ? d.fishingBobberSizeMulti : 1.0f;
        fishingBobberOutlineOnly = d.fishingBobberOutlineOnly; revealAll           = d.revealAll;
        soloAutoMaxPlayers  = d.soloAutoMaxPlayers != 0 ? d.soloAutoMaxPlayers : 1;
        friends             = d.friends != null ? d.friends : new java.util.ArrayList<>();
        soloAutoReveal               = d.soloAutoReveal;
        soloAutoRange                = d.soloAutoRange != 0 ? d.soloAutoRange : 150.0f;
        soloAutoLinger               = d.soloAutoLinger; // 0 is a real choice (no linger); a missing key keeps the default
        soloAutoActionBar            = d.soloAutoActionBar;
        friendsMode         = d.friendsMode;
        colorFriend         = d.colorFriend;
        friendsIncludeTeam  = d.friendsIncludeTeam;
        pinnedColors        = d.pinnedColors != null ? new java.util.HashMap<>(d.pinnedColors) : new java.util.HashMap<>();
        perServerProfiles   = d.perServerProfiles;
        distanceLabel       = d.distanceLabel;
        hudStatus           = d.hudStatus;
        entityBoxes         = d.entityBoxes;
        updateCheck         = d.updateCheck;
        lastNotifiedVersion = d.lastNotifiedVersion != null ? d.lastNotifiedVersion : "";
        if (d.extra != null) {
            for (java.lang.reflect.Field f : extraFields()) {
                com.google.gson.JsonElement v = d.extra.get(f.getName());
                if (v == null) continue;
                try { f.set(null, GSON.fromJson(v, f.getType())); } catch (Exception ignored) {}
            }
        }
        sanitize();
    }

    /** Keeps every number inside the range the settings screen allows, so a hand-edited file or share code can't break rendering. */
    public static void sanitize() {
        revealTicks        = clamp(revealTicks, 5, 2400);
        soloAutoRange      = clamp(soloAutoRange, 5, 300);
        soloAutoMaxPlayers = clamp(soloAutoMaxPlayers, 1, 10);
        soloAutoLinger     = clamp(soloAutoLinger, 0, 200);
        lineWidth          = clamp(lineWidth, 0.5f, 8);
        fillOpacity        = clamp(fillOpacity, 0, 1);
        cornerLength       = clamp(cornerLength, 0.05f, 1);
        pulseSpeed         = clamp(pulseSpeed, 0.2f, 5);
        lookVectorLength   = clamp(lookVectorLength, 0.5f, 10);
        lookVectorWidth    = clamp(lookVectorWidth, 0.5f, 8);
        playerSizePreset   = clamp(playerSizePreset, 0, 2);
        playerSizeMin      = clamp(playerSizeMin, 0.1f, 1);
        playerSizeMax      = clamp(playerSizeMax, 1, 3);
        friendsMode        = clamp(friendsMode, 0, 1);
        styleTheme         = clamp(styleTheme, 0, 4);
        styleThemeSpeed    = clamp(styleThemeSpeed, 0.2f, 4);
        styleLine          = clamp(styleLine, 0, 3);
        styleFillTop       = clamp(styleFillTop, 0, 1);
        styleFillSide      = clamp(styleFillSide, 0, 1);
        styleFillBottom    = clamp(styleFillBottom, 0, 1);
        styleFadeStart     = clamp(styleFadeStart, 4, 128);
        styleFadeEnd       = clamp(styleFadeEnd, 8, 256);
        styleRevealAnim    = clamp(styleRevealAnim, 0, 2);
        styleCompat        = clamp(styleCompat, 0, 2);
        cueAttackerTicks   = clamp(cueAttackerTicks, 20, 200);
        for (java.lang.reflect.Field f : ModConfig.class.getFields()) {
            if (f.getType() != float.class || !f.getName().endsWith("SizeMulti")) continue;
            try { f.setFloat(null, clamp(f.getFloat(null), 0.25f, 3)); } catch (IllegalAccessException ignored) {}
        }
        if (friends == null) friends = new java.util.ArrayList<>();
        if (pinnedColors == null) pinnedColors = new java.util.HashMap<>();
        if (styleQuickHidden == null) styleQuickHidden = new java.util.ArrayList<>();
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    private static float clamp(float v, float lo, float hi) { return Float.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v)); }

    /** True when at least one entity type has its box turned on. */
    public static boolean anyEntityEnabled() {
        return pearlEnabled || arrowEnabled || windChargeEnabled || tntMinecartEnabled || fireballEnabled || boatEnabled
                || spectralArrowEnabled || tridentEnabled || snowballEnabled || eggEnabled || potionEnabled || witherSkullEnabled
                || shulkerBulletEnabled || endCrystalEnabled || tntEnabled || fireworkEnabled || areaEffectCloudEnabled
                || evokerFangsEnabled || eyeOfEnderEnabled || fishingBobberEnabled;
    }

    // ── Friends (names match whatever their case) ───────────────────────

    public static boolean isFriendName(String name) {
        for (String f : friends) if (f.equalsIgnoreCase(name)) return true;
        return false;
    }

    /** Adds the name, or removes it (in any case) when it's already a friend. Returns true when it's a friend now. */
    public static boolean toggleFriend(String name) {
        if (friends.removeIf(f -> f.equalsIgnoreCase(name))) return false;
        friends.add(name);
        return true;
    }

    /** Pinned color for this name, matching whatever its case, or null. */
    public static Integer pinnedColor(String name) {
        if (pinnedColors.isEmpty()) return null;
        Integer c = pinnedColors.get(name);
        if (c != null) return c;
        for (var e : pinnedColors.entrySet()) if (e.getKey().equalsIgnoreCase(name)) return e.getValue();
        return null;
    }

    /** Settings saved by name: public static fields starting with "cue", "style" or "mob". */
    private static java.util.List<java.lang.reflect.Field> extraFields() {
        java.util.List<java.lang.reflect.Field> out = new java.util.ArrayList<>();
        for (java.lang.reflect.Field f : ModConfig.class.getFields()) {
            int m = f.getModifiers();
            String n = f.getName();
            if ((n.startsWith("cue") || n.startsWith("style") || n.startsWith("mob")) && java.lang.reflect.Modifier.isStatic(m) && !java.lang.reflect.Modifier.isFinal(m)) out.add(f);
        }
        return out;
    }

    // ── Per-server profiles ──────────────────────────────────────────────

    /** Called on join. With profiles on, switches to this server's settings file (a copy of the current settings the first time). */
    public static void onJoinServer(String address) {
        if (address == null || !perServerProfiles) return;
        save();
        activeServer = address;
        Path p = PROFILE_DIR.resolve(address.toLowerCase().replaceAll("[^a-z0-9._-]", "_") + ".json");
        try { java.nio.file.Files.createDirectories(PROFILE_DIR); } catch (IOException ignored) {}
        java.util.List<String> keepFriends = new java.util.ArrayList<>(friends);
        java.util.Map<String, Integer> keepPinned = new java.util.HashMap<>(pinnedColors);
        if (p.toFile().exists()) load(p); else CONFIG_PATH = p;
        // Friends and pinned players are about people, not servers: they follow you everywhere.
        friends = keepFriends;
        pinnedColors = keepPinned;
        perServerProfiles = true;
        save();
    }

    /** Called on leave: back to the main settings file. */
    public static void onLeaveServer() {
        if (activeServer == null) return;
        save();
        activeServer = null;
        java.util.List<String> keepFriends = new java.util.ArrayList<>(friends);
        java.util.Map<String, Integer> keepPinned = new java.util.HashMap<>(pinnedColors);
        load(DEFAULT_PATH);
        friends = keepFriends;
        pinnedColors = keepPinned;
        save();
    }

    public static String activeServer() { return activeServer; }

    // ── Share codes ──────────────────────────────────────────────────────

    private static final String CODE_PREFIX = "HR1:";

    /** The current look and behavior as a short code. Friends, pinned players and profiles are left out. */
    public static String exportCode() {
        com.google.gson.JsonObject o = new Gson().toJsonTree(new Data()).getAsJsonObject();
        for (String k : new String[]{"friends", "pinnedColors", "lastNotifiedVersion", "perServerProfiles", "updateCheck"}) o.remove(k);
        if (o.has("extra")) o.getAsJsonObject("extra").remove("styleStreamer");
        byte[] raw = o.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        try (java.util.zip.DeflaterOutputStream z = new java.util.zip.DeflaterOutputStream(bos)) { z.write(raw); } catch (IOException e) { return ""; }
        return CODE_PREFIX + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bos.toByteArray());
    }

    /** Applies a share code. Returns false if the code is not valid. */
    public static boolean importCode(String code) {
        if (code == null) return false;
        code = code.trim();
        if (!code.startsWith(CODE_PREFIX)) return false;
        try {
            byte[] packed = java.util.Base64.getUrlDecoder().decode(code.substring(CODE_PREFIX.length()));
            String json;
            try (java.util.zip.InflaterInputStream z = new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(packed))) {
                json = new String(z.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
            Data d = GSON.fromJson(json, Data.class);
            if (d == null) return false;
            d.friends = new java.util.ArrayList<>(friends);
            d.pinnedColors = new java.util.HashMap<>(pinnedColors);
            d.lastNotifiedVersion = lastNotifiedVersion;
            d.perServerProfiles = perServerProfiles;
            d.updateCheck = updateCheck;
            apply(d);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Applies a named set of values on top of the current settings. */
    public static void applyPreset(java.util.Map<String, Object> values) {
        for (var e : values.entrySet()) {
            try {
                java.lang.reflect.Field f = ModConfig.class.getField(e.getKey());
                Object v = e.getValue();
                if (f.getType() == float.class && v instanceof Number n) f.setFloat(null, n.floatValue());
                else if (f.getType() == int.class && v instanceof Number n) f.setInt(null, n.intValue());
                else f.set(null, v);
            } catch (ReflectiveOperationException ignored) {}
        }
    }

    /** Writes to a temporary file first and then swaps it in, so a crash mid-save can't leave a half-written config. */
    public static void save() {
        Data d = new Data();
        Path target = CONFIG_PATH;
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            java.nio.file.Files.createDirectories(target.getParent());
            try (Writer w = java.nio.file.Files.newBufferedWriter(tmp, java.nio.charset.StandardCharsets.UTF_8)) {
                GSON.toJson(d, w);
            }
            try {
                java.nio.file.Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                java.nio.file.Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Default value of every setting, captured before the config file is loaded. Used by the reset buttons. */
    public static final java.util.Map<String, Object> DEFAULTS = new java.util.HashMap<>();
    static {
        for (java.lang.reflect.Field f : ModConfig.class.getFields()) {
            int m = f.getModifiers();
            if (!java.lang.reflect.Modifier.isStatic(m) || java.lang.reflect.Modifier.isFinal(m)) continue;
            try {
                Object v = f.get(null);
                DEFAULTS.put(f.getName(), v instanceof java.util.List<?> l ? new java.util.ArrayList<>(l) : v);
            } catch (IllegalAccessException ignored) {}
        }
    }
}
