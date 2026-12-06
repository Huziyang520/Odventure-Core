package com.odventure.core.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Method;

/**
 * MultiLineEditBox with three client-side fixes:
 * <ul>
 *   <li>Guards the {@code AbstractScrollWidget} mouse-drag/scroll division by zero that crashes when
 *       the wrapped text fits inside the box.</li>
 *   <li>Restores click-to-place-cursor. Vanilla 1.20.1's {@code AbstractScrollWidget.mouseClicked}
 *       returns {@code true} for any click inside the content area, so {@code MultiLineEditBox}'s
 *       cursor-seeking branch is never reached and the caret never moves. We bypass that by seeking
 *       the cursor ourselves on a plain left click.</li>
 *   <li>Replaces the wide vanilla scrollbar with a slim bar drawn inside the box.</li>
 * </ul>
 */
public class SafeMultiLineEditBox extends MultiLineEditBox {

    /** Vanilla's private {@code seekCursorScreen(double,double)}; resolved once by signature. */
    private static final Method SEEK_CURSOR = resolveSeekCursor();

    private boolean draggingScrollbar;

    public SafeMultiLineEditBox(Font font, int x, int y, int width, int height,
                                Component message, Component narration) {
        super(font, x, y, width, height, message, narration);
    }

    private static Method resolveSeekCursor() {
        try {
            for (Method m : MultiLineEditBox.class.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getReturnType() == void.class && p.length == 2
                        && p[0] == double.class && p[1] == double.class && !m.isSynthetic()) {
                    m.setAccessible(true);
                    return m;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.visible) {
            return false;
        }
        if (isOnScrollbar(mouseX, mouseY) && button == 0) {
            draggingScrollbar = true;
            scrollToMouse(mouseY);
            return true;
        }
        boolean withinContent = mouseX >= (double) this.getX() && mouseX < (double) (this.getX() + this.width)
                && mouseY >= (double) this.getY() && mouseY < (double) (this.getY() + this.height);
        if (withinContent && button == 0) {
            this.setFocused(true);
            if (SEEK_CURSOR != null) {
                try {
                    SEEK_CURSOR.invoke(this, mouseX, mouseY);
                } catch (Throwable ignored) {
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar && button == 0) {
            scrollToMouse(mouseY);
            return true;
        }
        try {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        } catch (ArithmeticException e) {
            return false;
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        try {
            return super.mouseScrolled(mouseX, mouseY, delta);
        } catch (ArithmeticException e) {
            return false;
        }
    }

    @Override
    protected void renderDecorations(GuiGraphics g) {
        if (!this.scrollbarVisible()) return;
        int trackX = this.getX() + this.width - 5;
        int trackTop = this.getY() + 2;
        int trackBottom = this.getY() + this.height - 2;
        int trackH = trackBottom - trackTop;
        if (trackH <= 2) return;
        int thumbH = thumbHeight(trackH);
        int thumbY = trackTop + (int) Math.round((trackH - thumbH) * scrollFraction());
        g.fill(trackX, trackTop, trackX + 2, trackBottom, 0x30FFFFFF);
        g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xFFB8B8B8);
    }

    private boolean isOnScrollbar(double mouseX, double mouseY) {
        return this.scrollbarVisible()
                && mouseX >= (double) (this.getX() + this.width - 6) && mouseX <= (double) (this.getX() + this.width)
                && mouseY >= (double) this.getY() && mouseY < (double) (this.getY() + this.height);
    }

    private void scrollToMouse(double mouseY) {
        int trackTop = this.getY() + 2;
        int trackH = this.getY() + this.height - 2 - trackTop;
        int thumbH = thumbHeight(trackH);
        double frac = (mouseY - trackTop - thumbH / 2.0) / Math.max(1, trackH - thumbH);
        frac = Math.max(0.0, Math.min(1.0, frac));
        this.setScrollAmount(frac * this.getMaxScrollAmount());
    }

    private int thumbHeight(int trackH) {
        int contentH = Math.max(1, this.getInnerHeight());
        int visibleH = Math.max(1, this.height - 8);
        return Math.max(10, Math.min(trackH, trackH * visibleH / contentH));
    }

    private double scrollFraction() {
        int max = this.getMaxScrollAmount();
        return max <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, this.scrollAmount() / max));
    }
}
