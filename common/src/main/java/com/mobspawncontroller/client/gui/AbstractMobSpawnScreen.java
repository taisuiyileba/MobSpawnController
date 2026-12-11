package com.mobspawncontroller.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Draws the shared transparent background without the vanilla menu blur. */
abstract class AbstractMobSpawnScreen extends Screen {

    protected AbstractMobSpawnScreen(Component title) {
        super(title);
    }

    protected AbstractMobSpawnScreen(net.minecraft.client.Minecraft client, net.minecraft.client.gui.Font font, Component title) {
        super(client,font,title);
    }

    @Override
    public final void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        extractTransparentBackground(graphics);
    }
}
