package com.yungnickyoung.minecraft.travelerstitles;

import com.yungnickyoung.minecraft.travelerstitles.render.TitleRenderManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public class TravelersTitlesFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TravelersTitlesCommon.init();

        // Since Minecraft 26.3, vanilla's Gui no longer receives a GuiGraphicsExtractor in extractRenderState,
        // so titles are rendered via the Fabric HUD element API instead of a Gui mixin.
        Identifier id = Identifier.fromNamespaceAndPath("travelerstitles", "titles");
        HudElementRegistry.attachElementBefore(VanillaHudElements.TITLE_AND_SUBTITLE, id,
                (guiGraphics, deltaTracker) -> {
                    TitleRenderManager titleManager = TravelersTitlesCommon.titleManager;
                    if (titleManager != null) {
                        titleManager.renderTitles(guiGraphics, deltaTracker.getGameTimeDeltaPartialTick(false));
                    }
                });
    }
}
