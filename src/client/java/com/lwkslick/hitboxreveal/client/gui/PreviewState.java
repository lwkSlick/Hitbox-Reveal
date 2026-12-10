package com.lwkslick.hitboxreveal.client.gui;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * One frame of the settings screen's 3D preview: your player model and its hitbox, drawn by {@link PreviewRenderer}.
 *
 * @param yaw     turn around the vertical axis, degrees
 * @param pitch   tilt toward the viewer, degrees
 * @param stance  0 stand, 1 walk, 2 sneak
 * @param mode    0 just hit, 1 aimed at, 2 friend, 3 fading out, 4 your own box
 * @param seconds animation clock
 */
public record PreviewState(PlayerEntityModel model, Identifier texture, float yaw, float pitch, int stance, int mode, float seconds, @Nullable Ent entity,
                           int x1, int y1, int x2, int y2, float scale,
                           @Nullable ScreenRect scissorArea, @Nullable ScreenRect bounds) implements SpecialGuiElementRenderState {

    public PreviewState(PlayerEntityModel model, Identifier texture, float yaw, float pitch, int stance, int mode, float seconds, @Nullable Ent entity,
                        int x1, int y1, int x2, int y2, float scale, @Nullable ScreenRect scissorArea) {
        this(model, texture, yaw, pitch, stance, mode, seconds, entity, x1, y1, x2, y2, scale, scissorArea,
                SpecialGuiElementRenderState.createBounds(x1, y1, x2, y2, scissorArea));
    }

    /** An entity box shown next to the player while you edit that entity type. Sizes in blocks. */
    public record Ent(float width, float height, int color, boolean outlineOnly) {}
}
