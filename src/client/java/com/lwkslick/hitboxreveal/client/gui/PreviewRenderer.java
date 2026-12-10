package com.lwkslick.hitboxreveal.client.gui;

import com.lwkslick.hitboxreveal.client.HitboxRenderer;
import com.lwkslick.hitboxreveal.client.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Draws the settings preview into its own little 3D picture: the player model and, in the same space,
 * the hitbox drawn by the same code the game uses. Because both share one set of matrices they always line up.
 */
public class PreviewRenderer extends SpecialGuiElementRenderer<PreviewState> {

    public PreviewRenderer(VertexConsumerProvider.Immediate vertexConsumers) {
        super(vertexConsumers);
    }

    @Override
    public Class<PreviewState> getElementClass() {
        return PreviewState.class;
    }

    @Override
    public String getName() {
        return "hitboxreveal preview";
    }

    @Override
    public void render(PreviewState s, MatrixStack m) {
        setLighting();
        float t = s.seconds();
        boolean sneak = s.pose() == 2, walk = s.pose() == 1;

        m.push();
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(s.pitch()));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(s.yaw()));
        // Model space points down with the feet at y = 1.5. Put the middle of the box on the picture's centre.
        m.translate(0f, -0.6f, 0f);

        // ── The player model ──
        PlayerEntityModel model = s.model();
        if (model != null && s.texture() != null) {
            pose(model, t, walk, sneak);
            m.push();
            m.translate(0f, 1.5f, 0f);
            m.scale(0.9375f, 0.9375f, 0.9375f); // players are drawn at 15/16 size
            m.translate(0f, -1.5f + (sneak ? 0.125f : 0f), 0f);
            model.render(m, vertexConsumers.getBuffer(model.getLayer(s.texture())),
                    LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
            m.pop();
            model.resetTransforms();
        }

        // ── The box, in world-like space: y up, feet at 0 ──
        m.translate(0f, 1.5f, 0f);
        m.scale(1f, -1f, 1f);
        Matrix4f mat = m.peek().getPositionMatrix();
        drawBox(mat, s.mode(), t, sneak, model == null ? 0f : model.head.yaw, model == null ? 0f : model.head.pitch);
        if (s.entity() != null) drawEntity(mat, s.entity(), t);
        m.pop();
        vertexConsumers.draw();
    }

    /** Uses the same lighting as the game's own skin preview. */
    private static void setLighting() {
        try {
            DiffuseLighting.Type[] types = DiffuseLighting.Type.values();
            MinecraftClient.getInstance().gameRenderer.getDiffuseLighting().setShaderLights(types[Math.min(4, types.length - 1)]);
        } catch (Throwable ignored) {}
    }

    private static void pose(PlayerEntityModel model, float t, boolean walk, boolean sneak) {
        model.resetTransforms();
        float swing = walk ? MathHelper.sin(t * 6f) * 0.7f : MathHelper.sin(t * 1.5f) * 0.03f;
        model.rightLeg.pitch = swing;
        model.leftLeg.pitch = -swing;
        model.rightArm.pitch = -swing * 0.8f;
        model.leftArm.pitch = swing * 0.8f;
        model.head.yaw = MathHelper.sin(t * 0.7f) * 0.35f;
        model.head.pitch = MathHelper.sin(t * 0.5f) * 0.12f;
        if (sneak) {
            // Vanilla's crouch pose
            model.body.pitch = 0.5f;
            model.rightArm.pitch += 0.4f;
            model.leftArm.pitch += 0.4f;
            model.rightLeg.originZ = 4.0f;
            model.leftLeg.originZ = 4.0f;
            model.rightLeg.originY = 12.2f;
            model.leftLeg.originY = 12.2f;
            model.head.originY = 4.2f;
            model.body.originY = 3.2f;
            model.leftArm.originY = 5.2f;
            model.rightArm.originY = 5.2f;
        }
        model.hat.copyTransform(model.head);
    }

    private void drawBox(Matrix4f mat, int mode, float t, boolean sneak, float headYaw, float headPitch) {
        if (!ModConfig.enabled || ModConfig.styleStreamer) return;
        if (mode == 4 && !ModConfig.selfReveal) return;
        if (mode == 2 && ModConfig.friendsMode == 0) return; // friends are hidden

        boolean cues = ModConfig.cueMaster;
        int base = ModConfig.colorDefault;
        int top = ModConfig.gradientEnabled ? ModConfig.colorGradientTop : base;
        if (mode == 1 && ModConfig.closeColorEnabled) {
            base = ModConfig.colorClose;
            top = ModConfig.gradientEnabled ? (ModConfig.perStateGradient ? ModConfig.colorGradientTopClose : ModConfig.colorGradientTop) : base;
        } else if (mode == 2) {
            base = ModConfig.colorFriend;
            top = base;
        }
        if (mode == 0 && cues && ModConfig.cueHitFlash && (t % 2f) < 0.15f) { base = ModConfig.cueColorFlash; top = base; }
        if (ModConfig.styleTheme == 1) {
            float hue = (t * ModConfig.styleThemeSpeed * 0.25f) % 1f;
            base = MathHelper.hsvToArgb(hue, 0.7f, 1f, 255);
            if (ModConfig.gradientEnabled) top = MathHelper.hsvToArgb((hue + 0.17f) % 1f, 0.7f, 1f, 255); else top = base;
        }
        if (ModConfig.gradientFlip && ModConfig.gradientEnabled) { int x = base; base = top; top = x; }

        float alpha = 1f;
        if (mode == 3) alpha = 0.35f + 0.3f * (MathHelper.sin(t * 2f) + 1f) / 2f;
        if (ModConfig.pulse) alpha *= 0.6f + 0.4f * MathHelper.sin(t * ModConfig.pulseSpeed * MathHelper.PI * 2f);
        if (ModConfig.styleTheme == 2) alpha *= 0.65f + 0.35f * MathHelper.sin(t * ModConfig.styleThemeSpeed * MathHelper.PI);

        double h = sneak ? 1.5 : 1.8, w = 0.6;
        double sc = ModConfig.playerSizePreset == 1 ? ModConfig.playerSizeMin : ModConfig.playerSizePreset == 2 ? ModConfig.playerSizeMax : 1.0;
        double cy = h / 2;
        Box box = new Box(-w / 2 * sc, cy - h / 2 * sc, -w / 2 * sc, w / 2 * sc, cy + h / 2 * sc, w / 2 * sc);

        float fill = mode == 0 && cues && ModConfig.cueHitDrain ? 1f - (t % 1f) : -1f;
        float lw = Math.max(1f, ModConfig.lineWidth * 1.5f);
        float r = (base >> 16 & 0xFF) / 255f, g = (base >> 8 & 0xFF) / 255f, b = (base & 0xFF) / 255f;
        float r2 = (top >> 16 & 0xFF) / 255f, g2 = (top >> 8 & 0xFF) / 255f, b2 = (top & 0xFF) / 255f;
        double eye = sneak ? 1.27 : 1.62;
        HitboxRenderer.drawShape(vertexConsumers, mat, box, r, g, b, r2, g2, b2, alpha, lw, fill, eye * sc);
        if (ModConfig.lookVector) {
            Vec3d dir = new Vec3d(-MathHelper.sin(headYaw) * MathHelper.cos(headPitch), -MathHelper.sin(headPitch),
                    -MathHelper.cos(headYaw) * MathHelper.cos(headPitch));
            HitboxRenderer.drawArrow(vertexConsumers, mat, new Vec3d(0, eye, 0), dir, r, g, b, alpha);
        }
    }

    /** The entity type you are editing, floating beside the player at its real size (capped so it fits). */
    private void drawEntity(Matrix4f mat, PreviewState.Ent e, float t) {
        float w = Math.min(e.width(), 1.6f), h = Math.min(e.height(), 1.6f);
        double cx = 0.55 + w / 2, cy = 1.1 + 0.05 * MathHelper.sin(t * 2f);
        Box box = new Box(cx - w / 2, cy - h / 2, -w / 2, cx + w / 2, cy + h / 2, w / 2);
        int c = e.color();
        float r = (c >> 16 & 0xFF) / 255f, g = (c >> 8 & 0xFF) / 255f, b = (c & 0xFF) / 255f;
        float fill = ModConfig.fillOpacity;
        boolean perFace = ModConfig.stylePerFace;
        try {
            if (e.outlineOnly()) { ModConfig.fillOpacity = 0f; ModConfig.stylePerFace = false; }
            HitboxRenderer.drawShape(vertexConsumers, mat, box, r, g, b, r, g, b, 1f, Math.max(1f, ModConfig.lineWidth * 1.5f), -1f, -1);
        } finally {
            ModConfig.fillOpacity = fill;
            ModConfig.stylePerFace = perFace;
        }
    }
}
