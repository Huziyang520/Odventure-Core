package com.odventure.core.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

/**
 * MultiLineEditBox that cannot crash on mouse drag. Vanilla {@code AbstractScrollWidget.mouseDragged}
 * divides by {@code height - scrollbarHeight}, which is zero when the wrapped text fits the box;
 * this guards that path (the only fix without touching vanilla).
 */
public class SafeMultiLineEditBox extends MultiLineEditBox {

    public SafeMultiLineEditBox(Font font, int x, int y, int width, int height,
                                Component message, Component narration) {
        super(font, x, y, width, height, message, narration);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        try {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        } catch (ArithmeticException e) {
            return false;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        try {
            return super.mouseScrolled(mouseX, mouseY, delta);
        } catch (ArithmeticException e) {
            return false;
        }
    }
}
