package com.lwkslick.hitboxreveal.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * PvP cues: colors and small effects on revealed boxes. Everything here reads state
 * that vanilla already shows (hurt animation, held items, shields, totem particles).
 * All cues are off by default.
 */
public final class PvpCues {
    private PvpCues() {}

    /** Client tick counter, used for every timer below. */
    static int ticks = 0;

    // Per target timers (UUID -> tick the event happened)
    private static final Map<UUID, Integer> flashAt = new HashMap<>();
    private static final Map<UUID, Integer> totemAt = new HashMap<>();
    private static final Map<UUID, Integer> shieldBreakAt = new HashMap<>();

    // Combo: hits in a row on one target
    private static final Map<UUID, int[]> combo = new HashMap<>(); // {count, lastHitTick}
    private static final int COMBO_TIMEOUT = 60;

    // Focus target: the last player you landed a hit on
    static UUID focus = null;
    private static int focusAt = 0;
    private static final int FOCUS_TIMEOUT = 200;

    // Attack-time flags, read when the hit is confirmed
    private static final Map<UUID, int[]> attackFlags = new HashMap<>(); // {crit, sprint}

    record Ghost(Box box, int at, int color) {}
    record Spark(Vec3d pos, int at, int color) {}
    static final List<Ghost> ghosts = new ArrayList<>();
    static final List<Spark> sparks = new ArrayList<>();
    static final int GHOST_LIFE = 20, SPARK_LIFE = 8, FLASH_LIFE = 3, TOTEM_LIFE = 30, SHIELD_BREAK_LIFE = 20;

    private static int lastSelfHurt = 0;

    /** False while the server has turned PvP cues off. */
    static boolean on() { return ModConfig.cueMaster && !ServerLimits.has(ServerLimits.CUES); }

    public static void clear() {
        flashAt.clear(); totemAt.clear(); shieldBreakAt.clear(); combo.clear();
        attackFlags.clear(); ghosts.clear(); sparks.clear(); focus = null;
    }

    // ── Events ───────────────────────────────────────────────────────────

    /** Your attack was sent. Records whether it would crit or sprint-hit, and axe-on-shield. */
    static void onAttack(PlayerEntity me, PlayerEntity target) {
        attackFlags.put(target.getUuid(), new int[]{wouldCrit(me) ? 1 : 0, wouldSprintHit(me) ? 1 : 0});
        if (ModConfig.cueShield && target.isBlocking() && me.getMainHandStack().isIn(ItemTags.AXES)
                && me.getAttackCooldownProgress(0.5f) > 0.9f) {
            shieldBreakAt.put(target.getUuid(), ticks);
        }
    }

    /** The server confirmed your hit landed. */
    static void onHitLanded(PlayerEntity me, PlayerEntity target) {
        UUID id = target.getUuid();
        flashAt.put(id, ticks);

        int[] c = combo.get(id);
        if (c == null || ticks - c[1] > COMBO_TIMEOUT) c = new int[]{0, 0};
        c[0]++; c[1] = ticks;
        combo.put(id, c);

        focus = id; focusAt = ticks;

        if (ModConfig.cueGhosts) ghosts.add(new Ghost(target.getBoundingBox(), ticks, ModConfig.colorDefault));

        int[] f = attackFlags.remove(id);
        if (ModConfig.cueSparks && f != null && (f[0] == 1 || f[1] == 1)) {
            Vec3d eye = me.getEyePos();
            Vec3d end = eye.add(me.getRotationVector().multiply(me.getEntityInteractionRange() + 1));
            Box bb = target.getBoundingBox();
            Vec3d at = bb.raycast(eye, end).orElse(bb.getCenter());
            sparks.add(new Spark(at, ticks, f[0] == 1 ? ModConfig.cueColorCritSpark : ModConfig.cueColorSprintSpark));
        }
    }

    /** A player near you used a Totem of Undying (vanilla shows the particles). */
    public static void onTotem(Entity e) {
        if (ModConfig.cueTotem && e instanceof PlayerEntity p) totemAt.put(p.getUuid(), ticks);
    }

    /** You took damage. Reveals the attacker when they are a visible player. */
    public static void onSelfDamaged(Entity attacker) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!ModConfig.enabled || !ModConfig.cueAttackers || !on() || ServerLimits.has(ServerLimits.MOD) || client.player == null) return;
        if (!(attacker instanceof PlayerEntity p) || p == client.player) return;
        if (HitboxRevealClient.isHidden(p, client)) return;
        if (ModConfig.friendsMode == 0 && HitboxRevealClient.isFriend(p, client)) return;
        if (!client.player.canSee(p)) return;
        int now = HitboxRevealClient.revealedPlayers.getOrDefault(p.getUuid(), 0);
        HitboxRevealClient.revealedPlayers.put(p.getUuid(), Math.max(now, ModConfig.cueAttackerTicks));
    }

    static void tick(MinecraftClient client) {
        ticks++;
        if (client.player != null) {
            // Getting hit ends your combos.
            if (client.player.hurtTime > 0 && client.player.hurtTime >= client.player.maxHurtTime - 1 && ticks - lastSelfHurt > 5) {
                combo.clear();
                lastSelfHurt = ticks;
            }
        }
        combo.values().removeIf(c -> ticks - c[1] > COMBO_TIMEOUT);
        if (focus != null && ticks - focusAt > FOCUS_TIMEOUT) focus = null;
        flashAt.values().removeIf(t -> ticks - t > FLASH_LIFE);
        totemAt.values().removeIf(t -> ticks - t > TOTEM_LIFE);
        shieldBreakAt.values().removeIf(t -> ticks - t > SHIELD_BREAK_LIFE);
        ghosts.removeIf(g -> ticks - g.at() > GHOST_LIFE);
        sparks.removeIf(s -> ticks - s.at() > SPARK_LIFE);
        if (attackFlags.size() > 32) attackFlags.clear();
    }

    // ── Your own state ───────────────────────────────────────────────────

    static float cooldown(PlayerEntity me) { return me.getAttackCooldownProgress(0.5f); }

    /** Vanilla's critical hit rule, minus the target check. */
    static boolean wouldCrit(PlayerEntity me) {
        return me.fallDistance > 0 && !me.isOnGround() && !me.isClimbing() && !me.isTouchingWater()
                && !me.hasStatusEffect(StatusEffects.BLINDNESS) && !me.hasVehicle() && !me.isSprinting()
                && cooldown(me) > 0.9f;
    }

    static boolean wouldSprintHit(PlayerEntity me) {
        return me.isSprinting() && cooldown(me) > 0.9f;
    }

    static boolean maceReady(PlayerEntity me) {
        return me.getMainHandStack().isOf(Items.MACE) && me.fallDistance > 1.5 && !me.isGliding();
    }

    // ── The opponent ─────────────────────────────────────────────────────

    static boolean isThreat(PlayerEntity p) {
        ItemStack main = p.getMainHandStack(), off = p.getOffHandStack();
        if (main.isOf(Items.MACE)) return true;
        if (main.isOf(Items.CROSSBOW) && CrossbowItem.isCharged(main)) return true;
        if (off.isOf(Items.CROSSBOW) && CrossbowItem.isCharged(off)) return true;
        return p.isUsingItem() && (p.getActiveItem().isOf(Items.BOW) || p.getActiveItem().isOf(Items.CROSSBOW));
    }

    static boolean isHealing(PlayerEntity p) {
        if (!p.isUsingItem()) return false;
        ItemStack s = p.getActiveItem();
        return s.isOf(Items.GOLDEN_APPLE) || s.isOf(Items.ENCHANTED_GOLDEN_APPLE) || s.isOf(Items.POTION);
    }

    /** Distance from your eyes to the nearest point of the target's box. */
    static double boxDistance(PlayerEntity me, Entity target) {
        Vec3d eye = me.getEyePos();
        Box bb = target.getBoundingBox();
        double nx = Math.max(bb.minX, Math.min(eye.x, bb.maxX));
        double ny = Math.max(bb.minY, Math.min(eye.y, bb.maxY));
        double nz = Math.max(bb.minZ, Math.min(eye.z, bb.maxZ));
        return eye.distanceTo(new Vec3d(nx, ny, nz));
    }

    // ── Color and alpha for a revealed player ────────────────────────────

    /** Returns the cue color for this player, or {@code base} when no cue applies. Highest priority first. */
    static int color(PlayerEntity me, PlayerEntity p, int base) {
        if (!on()) return base;
        UUID id = p.getUuid();
        if (ModConfig.cueHitFlash && flashAt.containsKey(id)) return ModConfig.cueColorFlash;
        if (ModConfig.cueTotem && totemAt.containsKey(id)) {
            // Blink while the totem cue lasts.
            return ((ticks - totemAt.get(id)) / 3) % 2 == 0 ? ModConfig.cueColorTotem : base;
        }
        if (ModConfig.cueShield && shieldBreakAt.containsKey(id)) return ModConfig.cueColorShieldBreak;
        if (ModConfig.cueShield && p.isBlocking()) return ModConfig.cueColorShield;
        if (ModConfig.cueThreat && isThreat(p)) return ModConfig.cueColorThreat;
        if (ModConfig.cueHealing && isHealing(p)) return ModConfig.cueColorHealing;
        if (ModConfig.cueStates) {
            if (p.isUsingRiptide()) return ModConfig.cueColorRiptide;
            if (p.isGliding()) return ModConfig.cueColorGlide;
            if (p.isInSneakingPose()) return ModConfig.cueColorSneak;
        }
        if (ModConfig.cueMace && maceReady(me)) return ModConfig.cueColorMace;
        if (ModConfig.cueCritReady && wouldCrit(me)) return ModConfig.cueColorCrit;
        if (ModConfig.cueKnockback && wouldSprintHit(me)) return ModConfig.cueColorKnockback;
        if (ModConfig.cueCombo) {
            int n = comboCount(id);
            if (n >= 2) return COMBO_COLORS[Math.min(n - 2, COMBO_COLORS.length - 1)];
        }
        if (ModConfig.cueReach) {
            return boxDistance(me, p) <= me.getEntityInteractionRange() ? ModConfig.cueColorReachIn : ModConfig.cueColorReachOut;
        }
        return base;
    }

    /** Yellow, orange, red, pink as the combo grows. */
    static final int[] COMBO_COLORS = {0xFFFFFF00, 0xFFFF8A3D, 0xFFFF4D4D, 0xFFFF4FD8};

    static int comboCount(UUID id) {
        int[] c = combo.get(id);
        return c == null ? 0 : c[0];
    }

    /** Alpha multiplier from timing cues: dim while your weapon recharges, dim non-focus players. */
    static float alpha(PlayerEntity me, PlayerEntity p) {
        float a = 1f;
        if (!on()) return a;
        if (ModConfig.cueCooldown && cooldown(me) < 1f) a *= 0.4f;
        if (ModConfig.cueFocus && focus != null && !focus.equals(p.getUuid())) a *= 0.35f;
        return a;
    }

    /** Fill height for the hit-frame drain: full right after a hit, empty when the next hit can land. -1 means normal fill. */
    static float fillLevel(PlayerEntity p) {
        if (!ModConfig.cueHitDrain || !on() || p.hurtTime <= 0 || p.maxHurtTime <= 0) return -1f;
        return (float) p.hurtTime / p.maxHurtTime;
    }

    // ── Incoming projectiles ─────────────────────────────────────────────

    /** True when an arrow, trident or wind charge is on course to pass within about a block of you. */
    static boolean isIncoming(PlayerEntity me, Entity e) {
        if (!(e instanceof PersistentProjectileEntity || e instanceof WindChargeEntity)) return false;
        if (e instanceof net.minecraft.entity.projectile.ProjectileEntity proj && proj.getOwner() == me) return false;
        Vec3d v = e.getVelocity();
        double speed2 = v.lengthSquared();
        if (speed2 < 0.01) return false;
        Vec3d target = me.getBoundingBox().getCenter();
        Vec3d rel = target.subtract(e.getEntityPos());
        double t = rel.dotProduct(v) / speed2; // ticks until closest approach
        if (t < 0 || t > 40) return false;
        Vec3d closest = e.getEntityPos().add(v.multiply(t));
        return closest.distanceTo(target) < 1.5;
    }
}
