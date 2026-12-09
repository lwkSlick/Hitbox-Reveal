package com.lwkslick.hitboxreveal.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return com.lwkslick.hitboxreveal.client.gui.HitboxConfigScreen::new;
    }
}