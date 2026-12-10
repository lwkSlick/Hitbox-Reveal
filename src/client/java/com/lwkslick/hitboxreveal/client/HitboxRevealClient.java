package com.lwkslick.hitboxreveal.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.vehicle.ChestBoatEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.projectile.SpectralArrowEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.entity.projectile.ShulkerBulletEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.mob.EvokerFangsEntity;
import net.minecraft.entity.EyeOfEnderEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;

public class HitboxRevealClient implements ClientModInitializer {

	public static final Map<UUID, Integer> revealedPlayers = new HashMap<>();

	// Tracks all UUIDs currently being auto-revealed by solo auto-reveal
	public static final Set<UUID> soloAutoTargets = new HashSet<>();
	public static final Set<UUID> revealAllTargets = new HashSet<>();
	private static int soloAutoLingerTimer = 0;

	// Attacks sent to the server that have not been confirmed as landed yet (target UUID -> ticks left to confirm)
	private static final Map<UUID, Integer> pendingHits = new HashMap<>();
	private static final int HIT_CONFIRM_WINDOW = 8;

	/** Timed reveals from hits and attackers, kept apart so ending solo or reveal-all doesn't wipe them. */
	private static final Map<UUID, Integer> hitTimers = new HashMap<>();

	/** Reveals a player for at least {@code ticks} (a landed hit or an attacker). */
	public static void revealFor(UUID id, int ticks) {
		hitTimers.merge(id, ticks, Math::max);
		revealedPlayers.merge(id, ticks, Math::max);
	}

	/** Ends an automatic (solo or reveal-all) reveal, falling back to any hit reveal still running. */
	private static void dropAuto(UUID id) {
		Integer left = hitTimers.get(id);
		if (left != null && left > 0 && !soloAutoTargets.contains(id) && !revealAllTargets.contains(id)) revealedPlayers.put(id, left);
		else if (!soloAutoTargets.contains(id) && !revealAllTargets.contains(id)) revealedPlayers.remove(id);
	}

	/** Ticks to wait for the server to confirm a hit: the base window plus your round trip, capped at 2 seconds. */
	private static int confirmWindow(MinecraftClient client) {
		int ping = 0;
		if (client.getNetworkHandler() != null && client.player != null) {
			net.minecraft.client.network.PlayerListEntry e = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
			if (e != null) ping = Math.max(0, e.getLatency());
		}
		return Math.min(40, HIT_CONFIRM_WINDOW + (ping + 49) / 50);
	}

	/** True when vanilla would not let you see this player, so the mod must not reveal them either. */
	public static boolean isHidden(PlayerEntity p, MinecraftClient client) {
		if (client.player == null || p == client.player) return false;
		return p.isSpectator() || p.isInvisibleTo(client.player);
	}

	/** Solo auto-reveal never reaches past render distance. */
	private static double soloRange(MinecraftClient client) {
		double renderBlocks = client.options.getClampedViewDistance() * 16.0;
		return Math.min(ModConfig.soloAutoRange, renderBlocks);
	}

	private static KeyBinding toggleKey;
	/** H: opens the quick menu, which links to the full settings. */
	public static KeyBinding menuKey;

	/** Non-player entities within 64 blocks, gathered once per tick instead of once per frame. */
	private static final List<net.minecraft.entity.Entity> nearbyEntities = new ArrayList<>();

	/** When each revealed player's reveal started, for the fade-in and grow animations. */
	private static final Map<UUID, Long> revealStart = new HashMap<>();
	private static final long REVEAL_ANIM_MS = 220;

	/** Base box color from the animated theme, or {@code base} when no theme applies. */
	private static int themeColor(PlayerEntity p, int base, long now) {
		switch (ModConfig.styleTheme) {
			case 1 -> {
				float hue = (float) ((now / 1000.0 * ModConfig.styleThemeSpeed * 0.25 + (p.getUuid().hashCode() & 0xFF) / 255.0) % 1.0);
				return net.minecraft.util.math.MathHelper.hsvToArgb(hue, 0.7f, 1f, 255);
			}
			case 4 -> {
				int tc = p.getTeamColorValue();
				return p.getScoreboardTeam() != null && (tc & 0xFFFFFF) != 0xFFFFFF ? 0xFF000000 | tc : base;
			}
			default -> { return base; }
		}
	}

	/** Friends: named in the list, or a scoreboard teammate when that option is on. */
	public static boolean isFriend(PlayerEntity p, MinecraftClient client) {
		if (ModConfig.isFriendName(p.getName().getString())) return true;
		return ModConfig.friendsIncludeTeam && client.player != null && p != client.player && p.isTeammate(client.player);
	}

	/** True when this player must never get a box (friends in "hidden" mode). */
	private static boolean skipFriend(PlayerEntity p, MinecraftClient client) {
		return ModConfig.friendsMode == 0 && isFriend(p, client);
	}

	private static int inc(boolean incoming, int color) {
		return incoming ? ModConfig.cueColorIncoming : color;
	}

	/** On hit -> Solo auto-reveal -> Reveal all -> On hit, skipping modes the server has turned off. */
	public static void cycleMode() {
		int mode = ModConfig.revealAll ? 2 : ModConfig.soloAutoReveal ? 1 : 0;
		for (int i = 0; i < 3; i++) {
			mode = (mode + 1) % 3;
			if (mode == 1 && ServerLimits.has(ServerLimits.SOLO)) continue;
			if (mode == 2 && ServerLimits.has(ServerLimits.REVEAL_ALL)) continue;
			break;
		}
		ModConfig.soloAutoReveal = mode == 1;
		ModConfig.revealAll = mode == 2;
	}

	private static void actionBar(MinecraftClient client, String msg) {
		if (client.player != null && !ModConfig.styleStreamer) client.player.sendMessage(Text.literal(msg), true);
	}

	/**
	 * Everything the mod draws in the world. Runs three times a frame (fills, then lines, then labels) so each
	 * render layer is drawn in one batch instead of switching layers for every box.
	 */
	private static void drawWorld(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!ModConfig.enabled || ModConfig.styleStreamer || ServerLimits.has(ServerLimits.MOD)) return;
		if (client.world == null || client.player == null) return;
		if (HitboxRenderer.pass == HitboxRenderer.PASS_FILL) revealStart.keySet().removeIf(id -> !revealedPlayers.containsKey(id));

		long now = HitboxRenderer.frameMs;

		boolean isThirdPerson = !client.options.getPerspective().isFirstPerson();
		net.minecraft.entity.Entity crosshairEntity = client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult ehr
				? ehr.getEntity() : null;

		for (PlayerEntity player : client.world.getPlayers()) {
			boolean isSelf = player == client.player;
			if (isHidden(player, client)) continue;

			if (isSelf && ModConfig.selfReveal && ModConfig.selfRevealPermanent) {
				if (!isThirdPerson) continue;
				HitboxRenderer.renderBox(context, player, ModConfig.colorDefault, 1.0f);
				continue;
			}

			if (isSelf && (!ModConfig.selfReveal || !isThirdPerson || !revealedPlayers.containsKey(player.getUuid()))) continue;
			if (!revealedPlayers.containsKey(player.getUuid())) continue;

			boolean justHit = player.hurtTime > 0;
			boolean smartTargeted = crosshairEntity == player;

			int color;
			Integer pinned = ModConfig.pinnedColor(player.getName().getString());
			if (isSelf) color = ModConfig.colorDefault;
			else if (pinned != null) color = pinned;
			else if (ModConfig.friendsMode == 1 && isFriend(player, client)) color = ModConfig.colorFriend;
			else if (justHit) color = themeColor(player, ModConfig.colorDefault, now);
			else if (ModConfig.closeColorEnabled && smartTargeted) color = ModConfig.colorClose;
			else color = themeColor(player, ModConfig.colorDefault, now);
			if (!isSelf) color = PvpCues.color(client.player, player, color);

			float alpha = 1.0f;
			if (ModConfig.fadeOut && !ModConfig.permanent) {
				int remaining = revealedPlayers.getOrDefault(player.getUuid(), 0);
				int fadeZone = Math.min(ModConfig.revealTicks, 40);
				if (remaining < fadeZone) alpha = (float) remaining / fadeZone;
			}
			if (ModConfig.pulse) {
				float pulse = 0.6f + 0.4f * (float) Math.sin(now / 1000.0 * ModConfig.pulseSpeed * Math.PI * 2);
				alpha *= pulse;
			}

			if (!isSelf) alpha *= PvpCues.alpha(client.player, player);
			if (ModConfig.styleTheme == 2) alpha *= 0.65f + 0.35f * (float) Math.sin(now / 1000.0 * ModConfig.styleThemeSpeed * Math.PI);
			if (ModConfig.styleRevealAnim != 0 && !isSelf) {
				long start = revealStart.computeIfAbsent(player.getUuid(), k -> now);
				float t = Math.min(1f, (now - start) / (float) REVEAL_ANIM_MS);
				float ease = 1f - (1f - t) * (1f - t);
				if (ModConfig.styleRevealAnim == 1) alpha *= ease;
				else HitboxRenderer.scale = 0.4f + 0.6f * ease;
			}

			HitboxRenderer.renderBox(context, player, color, alpha, isSelf ? -1f : PvpCues.fillLevel(player));
			HitboxRenderer.scale = 1f;
			if (HitboxRenderer.pass != HitboxRenderer.PASS_LABELS) continue;
			if (ModConfig.distanceLabel && !isSelf) HitboxRenderer.renderDistanceLabel(context, player, alpha);
			if (ModConfig.cueCombo && ModConfig.cueComboCount && !isSelf && PvpCues.on()) {
				int n = PvpCues.comboCount(player.getUuid());
				if (n >= 2) HitboxRenderer.renderLabel(context, player, "x" + n, PvpCues.color(client.player, player, ModConfig.colorDefault),
						Math.max(alpha, 0.6f), ModConfig.distanceLabel ? 1.05 : 0.75);
			}
		}

		// Hit ghosts and sparks
		float tp = client.getRenderTickCounter().getTickProgress(false);
		if (PvpCues.on()) for (PvpCues.Ghost g : PvpCues.ghosts) {
			float age = (PvpCues.ticks - g.at() + tp) / PvpCues.GHOST_LIFE;
			HitboxRenderer.renderWorldBoxOutline(context, g.box(), g.color(), 0.5f * (1f - Math.min(1f, age)));
		}
		if (PvpCues.on()) for (PvpCues.Spark sp : PvpCues.sparks) {
			float age = Math.min(1f, (PvpCues.ticks - sp.at() + tp) / PvpCues.SPARK_LIFE);
			HitboxRenderer.renderSpark(context, sp.pos(), sp.color(), age);
		}

		// Mob hitboxes (off by default)
		boolean entitiesAllowed = !ServerLimits.has(ServerLimits.ENTITIES) && HitboxRenderer.pass != HitboxRenderer.PASS_LABELS;
		if (entitiesAllowed && ModConfig.mobBoxes && (ModConfig.mobHostile || ModConfig.mobPassive)) {
			for (net.minecraft.entity.Entity ent : nearbyEntities) {
				if (!(ent instanceof net.minecraft.entity.mob.MobEntity mob) || mob.isRemoved() || mob.isInvisibleTo(client.player)) continue;
				if (mob.squaredDistanceTo(client.player) > 48 * 48) continue;
				boolean hostile = mob instanceof net.minecraft.entity.mob.Monster;
				if (hostile ? !ModConfig.mobHostile : !ModConfig.mobPassive) continue;
				HitboxRenderer.renderEntityBox(context, mob, hostile ? ModConfig.mobColorHostile : ModConfig.mobColorPassive,
						1f, ModConfig.mobOutlineOnly, 1f);
			}
		}

		// Entity hitboxes
		if (entitiesAllowed && ModConfig.entityBoxes && ModConfig.anyEntityEnabled()) {
			for (net.minecraft.entity.Entity entity : nearbyEntities) {
			if (entity.isRemoved()) continue;
			// Arrows and tridents stuck in the ground don't move: skip them, they're clutter in a fight.
			if (entity instanceof net.minecraft.entity.projectile.PersistentProjectileEntity
					&& entity.getEntityPos().squaredDistanceTo(entity.getLerpedPos(0f)) < 1.0E-6) continue;
			boolean incoming = ModConfig.cueIncoming && PvpCues.on() && PvpCues.isIncoming(client.player, entity);
			if (entity instanceof net.minecraft.entity.projectile.ProjectileEntity proj) {
				net.minecraft.entity.Entity owner = proj.getOwner();
				// Never reveal projectiles thrown by players you can't see.
				if (owner instanceof PlayerEntity ownerPlayer && isHidden(ownerPlayer, client)) continue;
				// "Only enemy" hides your own projectiles; non-projectiles (TNT, crystals, clouds...) always pass.
				if (ModConfig.entityOnlyEnemy && owner == client.player) continue;
			}

			if (ModConfig.pearlEnabled && entity instanceof EnderPearlEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorPearl), ModConfig.pearlSizeMulti, ModConfig.pearlOutlineOnly);
			} else if (ModConfig.arrowEnabled && entity instanceof ArrowEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorArrow), ModConfig.arrowSizeMulti, ModConfig.arrowOutlineOnly);
			} else if (ModConfig.windChargeEnabled && entity instanceof WindChargeEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorWindCharge), ModConfig.windChargesSizeMulti, ModConfig.windChargeOutlineOnly);
			} else if (ModConfig.tntMinecartEnabled && entity instanceof TntMinecartEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorTntMinecart), ModConfig.tntMinecartSizeMulti, ModConfig.tntMinecartOutlineOnly);
			} else if (ModConfig.fireballEnabled && entity instanceof FireballEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorFireball), ModConfig.fireballSizeMulti, ModConfig.fireballOutlineOnly);
			} else if (ModConfig.boatEnabled && (entity instanceof BoatEntity || entity instanceof ChestBoatEntity)) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorBoat), ModConfig.boatSizeMulti, ModConfig.boatOutlineOnly);
			} else if (ModConfig.spectralArrowEnabled && entity instanceof SpectralArrowEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorSpectralArrow), ModConfig.spectralArrowSizeMulti, ModConfig.spectralArrowOutlineOnly);
			} else if (ModConfig.tridentEnabled && entity instanceof TridentEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorTrident), ModConfig.tridentSizeMulti, ModConfig.tridentOutlineOnly);
			} else if (ModConfig.snowballEnabled && entity instanceof SnowballEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorSnowball), ModConfig.snowballSizeMulti, ModConfig.snowballOutlineOnly);
			} else if (ModConfig.eggEnabled && entity instanceof EggEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorEgg), ModConfig.eggSizeMulti, ModConfig.eggOutlineOnly);
			} else if (ModConfig.potionEnabled && entity instanceof PotionEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorPotion), ModConfig.potionSizeMulti, ModConfig.potionOutlineOnly);
			} else if (ModConfig.witherSkullEnabled && entity instanceof WitherSkullEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorWitherSkull), ModConfig.witherSkullSizeMulti, ModConfig.witherSkullOutlineOnly);
			} else if (ModConfig.shulkerBulletEnabled && entity instanceof ShulkerBulletEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorShulkerBullet), ModConfig.shulkerBulletSizeMulti, ModConfig.shulkerBulletOutlineOnly);
			} else if (ModConfig.endCrystalEnabled && entity instanceof EndCrystalEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorEndCrystal), ModConfig.endCrystalSizeMulti, ModConfig.endCrystalOutlineOnly);
			} else if (ModConfig.tntEnabled && entity instanceof TntEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorTnt), ModConfig.tntSizeMulti, ModConfig.tntOutlineOnly);
			} else if (ModConfig.fireworkEnabled && entity instanceof FireworkRocketEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorFirework), ModConfig.fireworkSizeMulti, ModConfig.fireworkOutlineOnly);
			} else if (ModConfig.areaEffectCloudEnabled && entity instanceof AreaEffectCloudEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorAreaEffectCloud), ModConfig.areaEffectCloudSizeMulti, ModConfig.areaEffectCloudOutlineOnly);
			} else if (ModConfig.evokerFangsEnabled && entity instanceof EvokerFangsEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorEvokerFangs), ModConfig.evokerFangsSizeMulti, ModConfig.evokerFangsOutlineOnly);
			} else if (ModConfig.eyeOfEnderEnabled && entity instanceof EyeOfEnderEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorEyeOfEnder), ModConfig.eyeOfEnderSizeMulti, ModConfig.eyeOfEnderOutlineOnly);
			} else if (ModConfig.fishingBobberEnabled && entity instanceof FishingBobberEntity) {
				HitboxRenderer.renderEntityBox(context, entity, inc(incoming, ModConfig.colorFishingBobber), ModConfig.fishingBobberSizeMulti, ModConfig.fishingBobberOutlineOnly);
			}
		}
		}
	}

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		ServerLimits.register();
		net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(
				ctx -> new com.lwkslick.hitboxreveal.client.gui.PreviewRenderer(ctx.vertexConsumers()));

		KeyBinding.Category hitboxCategory = new KeyBinding.Category(net.minecraft.util.Identifier.of("hitboxreveal", "keycategory"));
		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.hitboxreveal.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, hitboxCategory
		));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.hitboxreveal.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, hitboxCategory
		));

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!(world instanceof net.minecraft.client.world.ClientWorld)) return ActionResult.PASS;
			if (!ModConfig.enabled || ServerLimits.has(ServerLimits.MOD)) return ActionResult.PASS;
			if (entity instanceof PlayerEntity target) {
				if (skipFriend(target, MinecraftClient.getInstance())) return ActionResult.PASS;
				if (isHidden(target, MinecraftClient.getInstance())) return ActionResult.PASS;
				// Only reveal once the server confirms the hit (the target starts its hurt animation).
				pendingHits.put(target.getUuid(), confirmWindow(MinecraftClient.getInstance()));
				PvpCues.onAttack(player, target);
			}
			return ActionResult.PASS;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			PvpCues.tick(client);
			nearbyEntities.clear();
			boolean wantEntities = (ModConfig.entityBoxes && ModConfig.anyEntityEnabled()) || (ModConfig.mobBoxes && (ModConfig.mobHostile || ModConfig.mobPassive));
			if (client.world != null && client.player != null && wantEntities && ModConfig.enabled && !ModConfig.styleStreamer
					&& !ServerLimits.has(ServerLimits.ENTITIES) && !ServerLimits.has(ServerLimits.MOD)) {
				Box near = client.player.getBoundingBox().expand(64);
				nearbyEntities.addAll(client.world.getOtherEntities(client.player, near, e -> !(e instanceof PlayerEntity)));
			}
			while (toggleKey.wasPressed()) {
				ModConfig.enabled = !ModConfig.enabled;
				actionBar(client, "HitboxReveal: " + (ModConfig.enabled ? "§aON" : "§cOFF"));
				ModConfig.save();
			}
			while (menuKey.wasPressed()) {
				if (client.currentScreen == null) client.setScreen(new com.lwkslick.hitboxreveal.client.gui.QuickMenuScreen());
			}

			// ── Confirm landed hits ───────────────────────────────────────
			if (!pendingHits.isEmpty()) {
				if (client.world == null || client.player == null) {
					pendingHits.clear();
				} else {
					Iterator<Map.Entry<UUID, Integer>> pit = pendingHits.entrySet().iterator();
					while (pit.hasNext()) {
						Map.Entry<UUID, Integer> e = pit.next();
						PlayerEntity target = client.world.getPlayerByUuid(e.getKey());
						if (target != null && !isHidden(target, client)
								&& target.hurtTime > 0 && target.hurtTime >= target.maxHurtTime - 1) {
							revealFor(target.getUuid(), ModConfig.revealTicks);
							PvpCues.onHitLanded(client.player, target);
							if (ModConfig.selfReveal && !ModConfig.selfRevealPermanent) {
								revealedPlayers.put(client.player.getUuid(), ModConfig.revealTicks);
							}
							pit.remove();
						} else if (target == null || e.getValue() <= 1) {
							pit.remove();
						} else {
							e.setValue(e.getValue() - 1);
						}
					}
				}
			}

			// ── Solo auto-reveal ──────────────────────────────────────────
			if (ModConfig.soloAutoReveal && ModConfig.enabled && !ServerLimits.has(ServerLimits.SOLO) && !ServerLimits.has(ServerLimits.MOD)
					&& client.world != null && client.player != null) {
				java.util.List<PlayerEntity> nearby = new java.util.ArrayList<>();
				for (PlayerEntity p : client.world.getPlayers()) {
					if (p == client.player) continue;
					if (skipFriend(p, client)) continue;
					if (isHidden(p, client)) continue;
					if (client.player.distanceTo(p) > soloRange(client)) continue;
					if (!client.player.canSee(p)) continue;
					nearby.add(p);
				}

				if (nearby.size() >= 1 && nearby.size() <= ModConfig.soloAutoMaxPlayers) {
					Set<UUID> newTargets = new HashSet<>();
					for (PlayerEntity p : nearby) newTargets.add(p.getUuid());

					if (!newTargets.equals(soloAutoTargets)) {
						List<UUID> gone = new ArrayList<>(soloAutoTargets);
						gone.removeAll(newTargets);
						soloAutoTargets.clear();
						soloAutoTargets.addAll(newTargets);
						for (UUID id : gone) dropAuto(id);
						if (ModConfig.soloAutoActionBar && client.player != null)
							actionBar(client, "§eSolo mode: §aON (" + nearby.size() + ")");
					}
					soloAutoLingerTimer = ModConfig.soloAutoLinger;
					for (UUID id : soloAutoTargets) revealedPlayers.put(id, Integer.MAX_VALUE);
				} else {
					if (!soloAutoTargets.isEmpty()) {
						if (soloAutoLingerTimer > 0) {
							soloAutoLingerTimer--;
							for (UUID id : soloAutoTargets) revealedPlayers.put(id, Integer.MAX_VALUE);
						} else {
							List<UUID> gone = new ArrayList<>(soloAutoTargets);
							soloAutoTargets.clear();
							for (UUID id : gone) dropAuto(id);
							if (ModConfig.soloAutoActionBar && client.player != null)
								actionBar(client, "§eSolo mode: §cLOST");
						}
					}
				}
			} else if (!soloAutoTargets.isEmpty()) {
				List<UUID> gone = new ArrayList<>(soloAutoTargets);
				soloAutoTargets.clear();
				for (UUID id : gone) dropAuto(id);
			}

			if (ModConfig.revealAll && ModConfig.enabled && !ServerLimits.has(ServerLimits.REVEAL_ALL) && !ServerLimits.has(ServerLimits.MOD)
					&& client.world != null) {
				Set<UUID> now = new HashSet<>();
				for (net.minecraft.entity.player.PlayerEntity p : client.world.getPlayers()) {
					if (p != client.player && !skipFriend(p, client) && !isHidden(p, client)) {
						revealedPlayers.put(p.getUuid(), Integer.MAX_VALUE);
						now.add(p.getUuid());
					}
				}
				// Players who left, turned invisible or became friends drop out instead of piling up.
				if (!now.equals(revealAllTargets)) {
					List<UUID> gone = new ArrayList<>(revealAllTargets);
					gone.removeAll(now);
					revealAllTargets.clear();
					revealAllTargets.addAll(now);
					for (UUID id : gone) dropAuto(id);
				}
			} else if (!revealAllTargets.isEmpty()) {
				List<UUID> gone = new ArrayList<>(revealAllTargets);
				revealAllTargets.clear();
				for (UUID id : gone) dropAuto(id);
			}

			if (!ModConfig.permanent) {
				hitTimers.values().removeIf(t -> t <= 0);
				hitTimers.replaceAll((k, t) -> t - 1);
				Iterator<Map.Entry<UUID, Integer>> it = revealedPlayers.entrySet().iterator();
				while (it.hasNext()) {
					Map.Entry<UUID, Integer> entry = it.next();
					if (entry.getValue() <= 0) it.remove();
					else entry.setValue(entry.getValue() - 1);
				}
			}
		});

		WorldRenderEvents.AFTER_ENTITIES.register(context -> {
			HitboxRenderer.beginFrame();
			for (int pass = HitboxRenderer.PASS_FILL; pass <= HitboxRenderer.PASS_LABELS; pass++) {
				HitboxRenderer.pass = pass;
				drawWorld(context);
			}
			HitboxRenderer.pass = HitboxRenderer.PASS_ALL;
		});

		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client2) -> {
			net.minecraft.client.network.ServerInfo info = client2.getCurrentServerEntry();
			if (info != null && !client2.isInSingleplayer()) ModConfig.onJoinServer(info.address);
		});

		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
				net.minecraft.util.Identifier.of("hitboxreveal", "status"), StatusHud::render);

		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client2) -> {
			ModConfig.onLeaveServer();
			ServerLimits.clear();
			revealedPlayers.clear();
			hitTimers.clear();
			soloAutoTargets.clear();
			revealAllTargets.clear();
			pendingHits.clear();
			PvpCues.clear();
			revealStart.clear();
			nearbyEntities.clear();
		});

		UpdateChecker.checkAsync();
	}
}