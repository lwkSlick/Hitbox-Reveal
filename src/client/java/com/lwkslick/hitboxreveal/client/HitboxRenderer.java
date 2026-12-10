package com.lwkslick.hitboxreveal.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class HitboxRenderer {

    private static final RenderPipeline FILL_PIPELINE = RenderPipeline
            .builder(RenderPipelines.POSITION_COLOR_SNIPPET)
            .withLocation("pipeline/hitboxreveal_fill")
            .withDepthWrite(false)
            .withCull(false)
            .build();

    private static final RenderLayer FILL_LAYER = RenderLayer.of(
            "hitboxreveal_fill",
            RenderSetup.builder(FILL_PIPELINE).translucent().build()
    );

    private static final boolean VULKAN_MOD = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("vulkanmod");
    private static final boolean IRIS = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");

    // ── Draw passes ──────────────────────────────────────────────────────
    // The world draw runs once per pass, so all fills go out in one batch, then all lines, then all labels.
    // Switching render layer for every box would flush a batch each time.
    public static final int PASS_ALL = -1, PASS_FILL = 0, PASS_LINES = 1, PASS_LABELS = 2;
    public static int pass = PASS_ALL;
    private static boolean fills()  { return pass == PASS_ALL || pass == PASS_FILL; }
    private static boolean lines()  { return pass == PASS_ALL || pass == PASS_LINES; }
    private static boolean labels() { return pass == PASS_ALL || pass == PASS_LABELS; }

    /** Time of this frame, shared by every pass so animated colors match between fill and outline. */
    public static long frameMs = System.currentTimeMillis();
    private static boolean compatThisFrame = false;

    /** Called once per frame before the passes. */
    public static void beginFrame() {
        frameMs = System.currentTimeMillis();
        compatThisFrame = ModConfig.styleCompat == 1 || (ModConfig.styleCompat == 0 && (VULKAN_MOD || irisShadersOn()));
    }

    private static java.lang.reflect.Method irisInUse;
    private static Object irisApi;
    private static boolean irisLookupFailed = false;

    /** True when Iris is installed and a shader pack is actually running. Without a pack Iris draws like vanilla. */
    private static boolean irisShadersOn() {
        if (!IRIS) return false;
        if (irisLookupFailed) return true; // can't ask: play safe
        try {
            if (irisInUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                irisInUse = api.getMethod("isShaderPackInUse");
            }
            return (Boolean) irisInUse.invoke(irisApi);
        } catch (Throwable t) {
            irisLookupFailed = true;
            return true;
        }
    }

    /**
     * Box faces. The default layer is our own see-through pipeline (no depth write). Iris shader packs and VulkanMod
     * only know vanilla pipelines, so with them (or when chosen) faces go through vanilla's debug quads layer instead.
     */
    private static RenderLayer fillLayer() {
        return compatThisFrame ? RenderLayers.debugQuads() : FILL_LAYER;
    }

    public static void renderBox(WorldRenderContext context, PlayerEntity target, int argbColor, float alpha) {
        renderBox(context, target, argbColor, alpha, -1f);
    }

    /** @param fillLevel 0..1 to fill only the bottom part of the box (hit-frame drain), or -1 for a normal fill. */
    public static void renderBox(WorldRenderContext context, PlayerEntity target, int argbColor, float alpha, float fillLevel) {
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null || !(fills() || lines())) return;

        MinecraftClient client = MinecraftClient.getInstance();
        MatrixStack matrices = context.matrices();
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();

        float tickProgress = client.getRenderTickCounter().getTickProgress(false);
        Vec3d lerpedPos = target.getLerpedPos(tickProgress);
        Vec3d entityPos = target.getEntityPos();
        Vec3d offset = lerpedPos.subtract(entityPos);
        Box rawBox = target.getBoundingBox().offset(offset).offset(-cam.x, -cam.y, -cam.z);
        Box box;
        if (ModConfig.playerSizePreset == 1) { // Minimum
            double cx2 = (rawBox.minX + rawBox.maxX) / 2.0;
            double cy2 = (rawBox.minY + rawBox.maxY) / 2.0;
            double cz2 = (rawBox.minZ + rawBox.maxZ) / 2.0;
            double hw2 = (rawBox.maxX - rawBox.minX) / 2.0 * ModConfig.playerSizeMin;
            double hh2 = (rawBox.maxY - rawBox.minY) / 2.0 * ModConfig.playerSizeMin;
            double hd2 = (rawBox.maxZ - rawBox.minZ) / 2.0 * ModConfig.playerSizeMin;
            box = new Box(cx2 - hw2, cy2 - hh2, cz2 - hd2, cx2 + hw2, cy2 + hh2, cz2 + hd2);
        } else if (ModConfig.playerSizePreset == 2) { // Maximum
            double cx2 = (rawBox.minX + rawBox.maxX) / 2.0;
            double cy2 = (rawBox.minY + rawBox.maxY) / 2.0;
            double cz2 = (rawBox.minZ + rawBox.maxZ) / 2.0;
            double hw2 = (rawBox.maxX - rawBox.minX) / 2.0 * ModConfig.playerSizeMax;
            double hh2 = (rawBox.maxY - rawBox.minY) / 2.0 * ModConfig.playerSizeMax;
            double hd2 = (rawBox.maxZ - rawBox.minZ) / 2.0 * ModConfig.playerSizeMax;
            box = new Box(cx2 - hw2, cy2 - hh2, cz2 - hd2, cx2 + hw2, cy2 + hh2, cz2 + hd2);
        } else {
            box = rawBox;
        }
        if (scale != 1f) box = scaleBox(box, scale);

        double dist = Math.sqrt(
                (box.minX + box.maxX) * 0.5 * (box.minX + box.maxX) * 0.5 +
                        (box.minY + box.maxY) * 0.5 * (box.minY + box.maxY) * 0.5 +
                        (box.minZ + box.maxZ) * 0.5 * (box.minZ + box.maxZ) * 0.5
        );
        float scaledLw = Math.max(1.0f, ModConfig.lineWidth / (float)(dist * 0.3));

        alpha *= distanceFade(dist);
        float fa = ModConfig.fillOpacity * alpha;

        int topArgb = ModConfig.gradientEnabled
                ? (ModConfig.perStateGradient ? resolveGradientTop(argbColor) : ModConfig.colorGradientTop)
                : argbColor;
        // gradientFlip: swap which end gets the "top" color
        int bottomArgbRaw = argbColor;
        int topArgbRaw    = topArgb;
        if (ModConfig.gradientFlip) { int tmp = topArgbRaw; topArgbRaw = bottomArgbRaw; bottomArgbRaw = tmp; }
        float r  = ((bottomArgbRaw >> 16) & 0xFF) / 255f;
        float g  = ((bottomArgbRaw >> 8)  & 0xFF) / 255f;
        float b  = ((bottomArgbRaw)       & 0xFF) / 255f;
        float r2 = ((topArgbRaw >> 16) & 0xFF) / 255f;
        float g2 = ((topArgbRaw >> 8)  & 0xFF) / 255f;
        float b2 = ((topArgbRaw)       & 0xFF) / 255f;

        matrices.push();
        Matrix4f mat = matrices.peek().getPositionMatrix();

        drawShape(consumers, mat, box, r, g, b, r2, g2, b2, alpha, scaledLw, fillLevel, target.getStandingEyeHeight());
        if (!lines()) { matrices.pop(); return; }

        // Look vector
        if (ModConfig.lookVector) {
            Vec3d eyePos = lerpedPos.add(0, target.getStandingEyeHeight(), 0).subtract(cam);
            drawArrow(consumers, mat, eyePos, target.getRotationVec(tickProgress), r, g, b, alpha);
        }

        matrices.pop();
    }

    /** The look arrow: a line from the eyes plus four fins at its tip. */
    public static void drawArrow(VertexConsumerProvider consumers, Matrix4f mat, Vec3d eyePos, Vec3d lookDir,
                                 float r, float g, float b, float alpha) {
            Vec3d arrowEnd = eyePos.add(lookDir.multiply(ModConfig.lookVectorLength));
            VertexConsumer buf = consumers.getBuffer(RenderLayers.LINES);
            float lw = ModConfig.lookVectorWidth;
            drawLine(buf, mat,
                    (float)eyePos.x, (float)eyePos.y, (float)eyePos.z,
                    (float)arrowEnd.x, (float)arrowEnd.y, (float)arrowEnd.z,
                    r, g, b, alpha, lw);
            Vec3d dir = lookDir.normalize();
            Quaternionf rot = new Quaternionf().rotationTo(new Vector3f(1, 0, 0), dir.toVector3f());
            float size = 0.2f;
            Vector3f[] fins = {
                    rot.transform(new Vector3f(-size, size, 0)),
                    rot.transform(new Vector3f(-size, 0, size)),
                    rot.transform(new Vector3f(-size, -size, 0)),
                    rot.transform(new Vector3f(-size, 0, -size))
            };
            for (Vector3f fin : fins) {
                drawLine(buf, mat,
                        (float)arrowEnd.x + fin.x, (float)arrowEnd.y + fin.y, (float)arrowEnd.z + fin.z,
                        (float)arrowEnd.x, (float)arrowEnd.y, (float)arrowEnd.z,
                        r, g, b, alpha, lw);
            }
    }

    /**
     * Fill, outline in the chosen style, scanline and eye line of one box. Shared by the world renderer and the
     * settings screen preview, so the preview always matches the game.
     */
    public static void drawShape(VertexConsumerProvider consumers, Matrix4f mat, Box box,
                                 float r, float g, float b, float r2, float g2, float b2,
                                 float alpha, float scaledLw, float fillLevel, double eyeHeight) {
        float fa = ModConfig.fillOpacity * alpha;
        // Fill (with the hit-frame drain it covers only the bottom part, and is a bit stronger so it reads)
        float fillTop = fillLevel >= 0 ? (float) (box.minY + (box.maxY - box.minY) * fillLevel) : (float) box.maxY;
        float fillA = fillLevel >= 0 ? Math.max(fa, 0.35f * alpha) : fa;
        if (fills() && fillTop > box.minY + 0.001) {
            VertexConsumer fill = null;
            for (Direction dir : Direction.values()) {
                float faceA = fillLevel >= 0 ? fillA : faceAlpha(dir, alpha);
                if (faceA <= 0.01f) continue;
                if (fill == null) fill = consumers.getBuffer(fillLayer());
                boolean isTop = (dir == Direction.UP);
                float cr = isTop ? r2 : r;
                float cg = isTop ? g2 : g;
                float cb = isTop ? b2 : b;
                drawSide(mat, fill, dir,
                        (float)box.minX, (float)box.minY, (float)box.minZ,
                        (float)box.maxX, fillTop, (float)box.maxZ,
                        r, g, b, faceA,
                        cr, cg, cb, faceA);
            }
        }

        if (!lines()) return;

        // Outline, in the chosen line style
        if (ModConfig.outline) {
            VertexConsumer buf = consumers.getBuffer(RenderLayers.LINES);
            styledOutline(buf, mat, box, r, g, b, r2, g2, b2, alpha, scaledLw, ModConfig.cornerOnly);
        }

        // Scanline theme: a bright ring sweeping up the box
        if (ModConfig.styleTheme == 3) {
            double t = (System.currentTimeMillis() / 1000.0 * ModConfig.styleThemeSpeed * 0.6) % 1.0;
            float y = (float) (box.minY + (box.maxY - box.minY) * t);
            VertexConsumer buf = consumers.getBuffer(RenderLayers.LINES);
            float e = 0.002f;
            drawEdges(buf, mat, (float) box.minX - e, y, (float) box.minZ - e, (float) box.maxX + e, y, (float) box.maxZ + e,
                    r2, g2, b2, alpha, r2, g2, b2, alpha, scaledLw * 1.5f);
        }

        // Eye height box
        if (ModConfig.eyeHeightBox && eyeHeight >= 0) {
            double eyeY = box.minY + eyeHeight;
            double expand = 1.0E-4;
            Box eyeBox = new Box(
                    box.minX - expand, eyeY - 0.01, box.minZ - expand,
                    box.maxX + expand, eyeY + 0.01, box.maxZ + expand);
            VertexConsumer buf = consumers.getBuffer(RenderLayers.LINES);
            drawEdges(buf, mat,
                    (float)eyeBox.minX, (float)eyeBox.minY, (float)eyeBox.minZ,
                    (float)eyeBox.maxX, (float)eyeBox.maxY, (float)eyeBox.maxZ,
                    r, g, b, alpha, r, g, b, alpha, scaledLw);
        }

    }

    private static void drawSide(Matrix4f mat, VertexConsumer buf, Direction side,
                                 float minX, float minY, float minZ,
                                 float maxX, float maxY, float maxZ,
                                 float r, float g, float b, float a,
                                 float r2, float g2, float b2, float a2) {
        switch (side) {
            case DOWN  -> { buf.vertex(mat,minX,minY,minZ).color(r,g,b,a);     buf.vertex(mat,maxX,minY,minZ).color(r,g,b,a);     buf.vertex(mat,maxX,minY,maxZ).color(r,g,b,a);     buf.vertex(mat,minX,minY,maxZ).color(r,g,b,a);     }
            case UP    -> { buf.vertex(mat,minX,maxY,minZ).color(r2,g2,b2,a2); buf.vertex(mat,minX,maxY,maxZ).color(r2,g2,b2,a2); buf.vertex(mat,maxX,maxY,maxZ).color(r2,g2,b2,a2); buf.vertex(mat,maxX,maxY,minZ).color(r2,g2,b2,a2); }
            case NORTH -> { buf.vertex(mat,minX,minY,minZ).color(r,g,b,a);     buf.vertex(mat,minX,maxY,minZ).color(r2,g2,b2,a2); buf.vertex(mat,maxX,maxY,minZ).color(r2,g2,b2,a2); buf.vertex(mat,maxX,minY,minZ).color(r,g,b,a);     }
            case SOUTH -> { buf.vertex(mat,minX,minY,maxZ).color(r,g,b,a);     buf.vertex(mat,maxX,minY,maxZ).color(r,g,b,a);     buf.vertex(mat,maxX,maxY,maxZ).color(r2,g2,b2,a2); buf.vertex(mat,minX,maxY,maxZ).color(r2,g2,b2,a2); }
            case WEST  -> { buf.vertex(mat,minX,minY,minZ).color(r,g,b,a);     buf.vertex(mat,minX,minY,maxZ).color(r,g,b,a);     buf.vertex(mat,minX,maxY,maxZ).color(r2,g2,b2,a2); buf.vertex(mat,minX,maxY,minZ).color(r2,g2,b2,a2); }
            case EAST  -> { buf.vertex(mat,maxX,minY,minZ).color(r,g,b,a);     buf.vertex(mat,maxX,maxY,minZ).color(r2,g2,b2,a2); buf.vertex(mat,maxX,maxY,maxZ).color(r2,g2,b2,a2); buf.vertex(mat,maxX,minY,maxZ).color(r,g,b,a);     }
        }
    }

    private static void drawEdges(VertexConsumer buf, Matrix4f mat,
                                  float minX, float minY, float minZ,
                                  float maxX, float maxY, float maxZ,
                                  float r, float g, float b, float a,
                                  float r2, float g2, float b2, float a2,
                                  float lw) {
        line(buf,mat, minX,minY,minZ, maxX,minY,minZ, r,g,b,a, r,g,b,a, lw);
        line(buf,mat, maxX,minY,minZ, maxX,minY,maxZ, r,g,b,a, r,g,b,a, lw);
        line(buf,mat, maxX,minY,maxZ, minX,minY,maxZ, r,g,b,a, r,g,b,a, lw);
        line(buf,mat, minX,minY,maxZ, minX,minY,minZ, r,g,b,a, r,g,b,a, lw);
        line(buf,mat, minX,maxY,minZ, maxX,maxY,minZ, r2,g2,b2,a2, r2,g2,b2,a2, lw);
        line(buf,mat, maxX,maxY,minZ, maxX,maxY,maxZ, r2,g2,b2,a2, r2,g2,b2,a2, lw);
        line(buf,mat, maxX,maxY,maxZ, minX,maxY,maxZ, r2,g2,b2,a2, r2,g2,b2,a2, lw);
        line(buf,mat, minX,maxY,maxZ, minX,maxY,minZ, r2,g2,b2,a2, r2,g2,b2,a2, lw);
        line(buf,mat, minX,minY,minZ, minX,maxY,minZ, r,g,b,a, r2,g2,b2,a2, lw);
        line(buf,mat, maxX,minY,minZ, maxX,maxY,minZ, r,g,b,a, r2,g2,b2,a2, lw);
        line(buf,mat, maxX,minY,maxZ, maxX,maxY,maxZ, r,g,b,a, r2,g2,b2,a2, lw);
        line(buf,mat, minX,minY,maxZ, minX,maxY,maxZ, r,g,b,a, r2,g2,b2,a2, lw);
    }

    private static void drawCorners(VertexConsumer buf, Matrix4f mat,
                                    float minX, float minY, float minZ,
                                    float maxX, float maxY, float maxZ,
                                    float r, float g, float b, float a,
                                    float r2, float g2, float b2, float a2,
                                    float lw) {
        float cl = ModConfig.cornerLength;
        float xLen = Math.min(cl, (maxX - minX) / 2f);
        float yLen = Math.min(cl, (maxY - minY) / 2f);
        float zLen = Math.min(cl, (maxZ - minZ) / 2f);

        // 8 corners — each has 3 lines (x, y, z axis)
        float[][] corners = {
                {minX, minY, minZ},
                {maxX, minY, minZ},
                {minX, maxY, minZ},
                {maxX, maxY, minZ},
                {minX, minY, maxZ},
                {maxX, minY, maxZ},
                {minX, maxY, maxZ},
                {maxX, maxY, maxZ},
        };
        float[] xDirs = { 1, -1,  1, -1,  1, -1,  1, -1};
        float[] yDirs = { 1,  1, -1, -1,  1,  1, -1, -1};
        float[] zDirs = { 1,  1,  1,  1, -1, -1, -1, -1};

        for (int i = 0; i < 8; i++) {
            float cx = corners[i][0];
            float cy = corners[i][1];
            float cz = corners[i][2];
            boolean isTop = (cy == maxY);
            float cr = isTop ? r2 : r;
            float cg = isTop ? g2 : g;
            float cb = isTop ? b2 : b;
            float ca = isTop ? a2 : a;

            line(buf, mat, cx, cy, cz, cx + xDirs[i]*xLen, cy, cz, cr,cg,cb,ca, cr,cg,cb,ca, lw);
            line(buf, mat, cx, cy, cz, cx, cy + yDirs[i]*yLen, cz, r,g,b,a, r2,g2,b2,a2, lw);
            line(buf, mat, cx, cy, cz, cx, cy, cz + zDirs[i]*zLen, cr,cg,cb,ca, cr,cg,cb,ca, lw);
        }
    }

    private static void line(VertexConsumer buf, Matrix4f mat,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r1, float g1, float b1, float a1,
                             float r2, float g2, float b2, float a2,
                             float lw) {
        if (dashed) {
            float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            final float dash = 0.12f, gap = 0.08f;
            if (len > dash + gap) {
                dashed = false;
                for (float s = 0; s < len; s += dash + gap) {
                    float t1 = s / len, t2 = Math.min(len, s + dash) / len;
                    line(buf, mat,
                            x1 + dx * t1, y1 + dy * t1, z1 + dz * t1,
                            x1 + dx * t2, y1 + dy * t2, z1 + dz * t2,
                            lerp(r1, r2, t1), lerp(g1, g2, t1), lerp(b1, b2, t1), lerp(a1, a2, t1),
                            lerp(r1, r2, t2), lerp(g1, g2, t2), lerp(b1, b2, t2), lerp(a1, a2, t2), lw);
                }
                dashed = true;
                return;
            }
        }
        float nx = x2-x1, ny = y2-y1, nz = z2-z1;
        float len = (float)Math.sqrt(nx*nx + ny*ny + nz*nz);
        if (len == 0) len = 1;
        nx/=len; ny/=len; nz/=len;
        buf.vertex(mat,x1,y1,z1).color(r1,g1,b1,a1).lineWidth(lw).normal(nx,ny,nz);
        buf.vertex(mat,x2,y2,z2).color(r2,g2,b2,a2).lineWidth(lw).normal(nx,ny,nz);
    }

    private static void drawLine(VertexConsumer buf, Matrix4f mat,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float r, float g, float b, float a, float lw) {
        line(buf, mat, x1,y1,z1, x2,y2,z2, r,g,b,a, r,g,b,a, lw);
    }

    private static int resolveGradientTop(int argbColor) {
        if ((argbColor & 0x00FFFFFF) == (ModConfig.colorClose & 0x00FFFFFF)) return ModConfig.colorGradientTopClose;
        return ModConfig.colorGradientTop;
    }

    public static void renderEntityBox(WorldRenderContext context, net.minecraft.entity.Entity entity, int argbColor, float sizeMulti, boolean outlineOnly) {
        float alpha = 1.0f;
        if (ModConfig.pulse) {
            alpha = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * ModConfig.pulseSpeed * Math.PI * 2);
        }
        renderEntityBox(context, entity, argbColor, sizeMulti, outlineOnly, alpha);
    }

    public static void renderEntityBox(WorldRenderContext context, net.minecraft.entity.Entity entity, int argbColor, float sizeMulti, boolean outlineOnly, float alpha) {
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null || (outlineOnly ? !lines() : !(fills() || lines()))) return;

        MinecraftClient client = MinecraftClient.getInstance();
        MatrixStack matrices = context.matrices();
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();

        float tickProgress = client.getRenderTickCounter().getTickProgress(false);
        Vec3d lerpedPos = entity.getLerpedPos(tickProgress);
        Vec3d entityPos = entity.getEntityPos();
        Vec3d offset = lerpedPos.subtract(entityPos);
        Box raw = entity.getBoundingBox().offset(offset).offset(-cam.x, -cam.y, -cam.z);

        // Apply size multiplier from center
        double cx = (raw.minX + raw.maxX) / 2.0;
        double cy = (raw.minY + raw.maxY) / 2.0;
        double cz = (raw.minZ + raw.maxZ) / 2.0;
        double hw = (raw.maxX - raw.minX) / 2.0 * sizeMulti;
        double hh = (raw.maxY - raw.minY) / 2.0 * sizeMulti;
        double hd = (raw.maxZ - raw.minZ) / 2.0 * sizeMulti;
        Box box = new Box(cx - hw, cy - hh, cz - hd, cx + hw, cy + hh, cz + hd);

        float r = ((argbColor >> 16) & 0xFF) / 255f;
        float g = ((argbColor >> 8)  & 0xFF) / 255f;
        float b = ((argbColor)       & 0xFF) / 255f;

        matrices.push();
        Matrix4f mat = matrices.peek().getPositionMatrix();

        double edist = Math.sqrt(cx * cx + cy * cy + cz * cz);
        float entityLw = Math.max(1.0f, ModConfig.lineWidth / (float) (Math.max(edist, 0.1) * 0.3));
        alpha *= distanceFade(edist);
        if (alpha <= 0.01f) { matrices.pop(); return; }

        if (!outlineOnly && fills()) {
            float fa = ModConfig.fillOpacity * alpha;
            int topArgb = ModConfig.gradientEnabled ? ModConfig.colorGradientTop : argbColor;
            int bottomArgbRaw = argbColor;
            int topArgbRaw = topArgb;
            if (ModConfig.gradientFlip) { int tmp = topArgbRaw; topArgbRaw = bottomArgbRaw; bottomArgbRaw = tmp; }
            float fr = ((bottomArgbRaw >> 16) & 0xFF) / 255f;
            float fg = ((bottomArgbRaw >> 8)  & 0xFF) / 255f;
            float fb = ((bottomArgbRaw)       & 0xFF) / 255f;
            float r2 = ((topArgbRaw >> 16) & 0xFF) / 255f;
            float g2 = ((topArgbRaw >> 8)  & 0xFF) / 255f;
            float b2 = ((topArgbRaw)       & 0xFF) / 255f;
            VertexConsumer fill = consumers.getBuffer(fillLayer());
            for (Direction dir : Direction.values()) {
                drawSide(mat, fill, dir,
                        (float)box.minX, (float)box.minY, (float)box.minZ,
                        (float)box.maxX, (float)box.maxY, (float)box.maxZ,
                        fr, fg, fb, fa, r2, g2, b2, fa);
            }
        }

        if (lines()) {
            VertexConsumer buf = consumers.getBuffer(RenderLayers.LINES);
            styledOutline(buf, mat, box, r, g, b, r, g, b, alpha, entityLw, false);
        }

        matrices.pop();
    }

    /** Distance from your eyes to the nearest point of the target's box, drawn above their name. Green when in reach. */
    public static void renderDistanceLabel(WorldRenderContext context, PlayerEntity target, float alpha) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !labels()) return;
        double dist = PvpCues.boxDistance(client.player, target);
        boolean inReach = dist <= client.player.getEntityInteractionRange();
        renderLabel(context, target, String.format("%.1f m", dist), inReach ? 0x4FD1A5 : 0xFF6A6A, alpha, 0.75);
    }

    /** A short billboarded text above a player. {@code rgb} has no alpha; {@code above} is blocks over the head. */
    public static void renderLabel(WorldRenderContext context, PlayerEntity target, String text, int rgb, float alpha, double above) {
        VertexConsumerProvider consumers = context.consumers();
        MinecraftClient client = MinecraftClient.getInstance();
        if (consumers == null || client.player == null || !labels()) return;
        MatrixStack matrices = context.matrices();
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        float tickProgress = client.getRenderTickCounter().getTickProgress(false);
        Vec3d pos = target.getLerpedPos(tickProgress);
        int a = Math.max(0x20, Math.round(alpha * 255)) << 24;
        int color = a | (rgb & 0xFFFFFF);

        matrices.push();
        matrices.translate(pos.x - cam.x, pos.y + target.getHeight() + above - cam.y, pos.z - cam.z);
        matrices.multiply(client.gameRenderer.getCamera().getRotation());
        matrices.scale(0.025f, -0.025f, 0.025f);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        net.minecraft.client.font.TextRenderer tr = client.textRenderer;
        tr.draw(text, -tr.getWidth(text) / 2f, 0, color, false, mat, consumers,
                net.minecraft.client.font.TextRenderer.TextLayerType.NORMAL, 0x40000000, 0xF000F0);
        matrices.pop();
    }

    /** Outline of a box in world coordinates (hit ghosts). */
    public static void renderWorldBoxOutline(WorldRenderContext context, Box world, int argb, float alpha) {
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null || alpha <= 0.01f || !lines()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        Box box = world.offset(-cam.x, -cam.y, -cam.z);
        float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        double d = Math.sqrt(box.getCenter().lengthSquared());
        float lw = Math.max(1.0f, ModConfig.lineWidth / (float) (Math.max(d, 0.1) * 0.3));
        MatrixStack matrices = context.matrices();
        matrices.push();
        Matrix4f mat = matrices.peek().getPositionMatrix();
        drawEdges(consumers.getBuffer(RenderLayers.LINES), mat,
                (float) box.minX, (float) box.minY, (float) box.minZ,
                (float) box.maxX, (float) box.maxY, (float) box.maxZ,
                r, g, b, alpha, r, g, b, alpha, lw);
        matrices.pop();
    }

    /** A small burst of lines at a world point (crit and sprint-hit sparks). {@code age} runs 0..1. */
    public static void renderSpark(WorldRenderContext context, Vec3d world, int argb, float age) {
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null || !lines()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        Vec3d c = world.subtract(cam);
        float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        float a = 1f - age;
        float inner = 0.05f + 0.25f * age, outer = 0.15f + 0.35f * age;
        MatrixStack matrices = context.matrices();
        matrices.push();
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer buf = consumers.getBuffer(RenderLayers.LINES);
        // 14 rays: the 6 axis directions and the 8 diagonals
        for (int i = 0; i < 14; i++) {
            float dx, dy, dz;
            if (i < 6) { dx = i == 0 ? 1 : i == 1 ? -1 : 0; dy = i == 2 ? 1 : i == 3 ? -1 : 0; dz = i == 4 ? 1 : i == 5 ? -1 : 0; }
            else { int k = i - 6; dx = (k & 1) == 0 ? 0.577f : -0.577f; dy = (k & 2) == 0 ? 0.577f : -0.577f; dz = (k & 4) == 0 ? 0.577f : -0.577f; }
            drawLine(buf, mat,
                    (float) c.x + dx * inner, (float) c.y + dy * inner, (float) c.z + dz * inner,
                    (float) c.x + dx * outer, (float) c.y + dy * outer, (float) c.z + dz * outer,
                    r, g, b, a, 2.5f);
        }
        matrices.pop();
    }

    // ── Styles ───────────────────────────────────────────────────────────

    /** Scale applied to the next player box (reveal grow animation). The caller resets it to 1. */
    public static float scale = 1f;
    private static boolean dashed = false;

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static Box scaleBox(Box b, double s) {
        double cx = (b.minX + b.maxX) / 2, cy = (b.minY + b.maxY) / 2, cz = (b.minZ + b.maxZ) / 2;
        double hw = (b.maxX - b.minX) / 2 * s, hh = (b.maxY - b.minY) / 2 * s, hd = (b.maxZ - b.minZ) / 2 * s;
        return new Box(cx - hw, cy - hh, cz - hd, cx + hw, cy + hh, cz + hd);
    }

    /** 1 up close, fading to 0 between the start and end distance. */
    static float distanceFade(double dist) {
        if (!ModConfig.styleDistanceFade) return 1f;
        float start = ModConfig.styleFadeStart, end = Math.max(start + 1, ModConfig.styleFadeEnd);
        if (dist <= start) return 1f;
        if (dist >= end) return 0f;
        return (float) (1 - (dist - start) / (end - start));
    }

    private static float faceAlpha(Direction dir, float alpha) {
        if (!ModConfig.stylePerFace) return ModConfig.fillOpacity * alpha;
        return alpha * switch (dir) {
            case UP -> ModConfig.styleFillTop;
            case DOWN -> ModConfig.styleFillBottom;
            default -> ModConfig.styleFillSide;
        };
    }

    /** Edges or corners in the chosen line style: 0 solid, 1 dashed, 2 double, 3 glowing. The breathing glow theme adds a halo too. */
    private static void styledOutline(VertexConsumer buf, Matrix4f mat, Box box,
                                      float r, float g, float b, float r2, float g2, float b2,
                                      float alpha, float lw, boolean corners) {
        int style = ModConfig.styleLine;
        if (style == 3 || ModConfig.styleTheme == 2) {
            edgesOrCorners(buf, mat, box, r, g, b, r2, g2, b2, alpha * 0.22f, lw * 3.5f, corners);
        }
        dashed = style == 1;
        edgesOrCorners(buf, mat, box, r, g, b, r2, g2, b2, alpha, lw, corners);
        dashed = false;
        if (style == 2) {
            double in = Math.min(0.06, (box.maxX - box.minX) * 0.15);
            Box inner = box.contract(in);
            edgesOrCorners(buf, mat, inner, r, g, b, r2, g2, b2, alpha * 0.8f, Math.max(1f, lw * 0.6f), corners);
        }
    }

    private static void edgesOrCorners(VertexConsumer buf, Matrix4f mat, Box box,
                                       float r, float g, float b, float r2, float g2, float b2,
                                       float alpha, float lw, boolean corners) {
        if (corners) drawCorners(buf, mat, (float) box.minX, (float) box.minY, (float) box.minZ,
                (float) box.maxX, (float) box.maxY, (float) box.maxZ, r, g, b, alpha, r2, g2, b2, alpha, lw);
        else drawEdges(buf, mat, (float) box.minX, (float) box.minY, (float) box.minZ,
                (float) box.maxX, (float) box.maxY, (float) box.maxZ, r, g, b, alpha, r2, g2, b2, alpha, lw);
    }
}
