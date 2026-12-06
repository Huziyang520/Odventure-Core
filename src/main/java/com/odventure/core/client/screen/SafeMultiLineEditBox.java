package com.odventure.core.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Method;

/**
 * MultiLineEditBox with two client-side fixes:
 * <ul>
 *   <li>Guards the {@code AbstractScrollWidget} mouse-drag/scroll division by zero that crashes when
 *       the wrapped text fits inside the box.</li>
 *   <li>Restores click-to-place-cursor. Vanilla 1.20.1's {@code AbstractScrollWidget.mouseClicked}
 *       returns {@code true} for any click inside the content area, so {@code MultiLineEditBox}'s
 *       cursor-seeking branch is never reached and the caret never moves. We bypass that by seeking
 *       the cursor ourselves on a plain left click.</li>
 * </ul>
 */
public class SafeMultiLineEditBox extends MultiLineEditBox {

    /** Vanilla's private {@code seekCursorScreen(double,double)}; resolved once by signature. */
    private static final Method SEEK_CURSOR = resolveSeekCursor();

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
        // A left click on the scrollbar must keep vanilla's drag behaviour (it sets an internal flag).
        boolean onScrollbar = this.scrollbarVisible()
                && mouseX >= (double) (this.getX() + this.width)
                && mouseX <= (double) (this.getX() + this.width + 8)
                && mouseY >= (double) this.getY()
                && mouseY < (double) (this.getY() + this.height);
        if (onScrollbar && button == 0) {
            return super.mouseClicked(mouseX, mouseY, button);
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
