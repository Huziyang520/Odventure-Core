package com.odventure.core.client.screen;

import com.odventure.core.network.AdjustDisplayPacket;
import com.odventure.core.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class AdjustDisplayScreen extends Screen {
    private final BlockPos pos;
    private final float initScale;
    private final float initYaw;
    private final float initY;

    private EditBox scaleBox;
    private EditBox yawBox;
    private EditBox yBox;

    private static final int BOX_W = 150;
    private static final int BOX_H = 20;

    public AdjustDisplayScreen(BlockPos pos, float scale, float yaw, float y) {
        super(Component.translatable("screen.odventure_core.adjust"));
        this.pos = pos;
        this.initScale = scale;
        this.initYaw = yaw;
        this.initY = y;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int x = cx - BOX_W / 2;

        scaleBox = new EditBox(this.font, x, cy - 70, BOX_W, BOX_H, Component.empty());
        scaleBox.setValue(Float.toString(initScale));
        addRenderableWidget(scaleBox);

        yawBox = new EditBox(this.font, x, cy - 30, BOX_W, BOX_H, Component.empty());
        yawBox.setValue(Float.toString(initYaw));
        addRenderableWidget(yawBox);

        yBox = new EditBox(this.font, x, cy + 10, BOX_W, BOX_H, Component.empty());
        yBox.setValue(Float.toString(initY));
        addRenderableWidget(yBox);

        int btnW = (BOX_W - 10) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> apply())
                .bounds(x, cy + 44, btnW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(x + btnW + 10, cy + 44, btnW, 20).build());

        setInitialFocus(scaleBox);
    }

    private void apply() {
        float scale = parse(scaleBox.getValue(), initScale);
        float yaw = parse(yawBox.getValue(), initYaw);
        float y = parse(yBox.getValue(), initY);
        ModNetwork.CHANNEL.sendToServer(new AdjustDisplayPacket(pos, scale, yaw, y));
        onClose();
    }

    private float parse(String s, float fallback) {
        try {
            return Float.parseFloat(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int labelX = cx - BOX_W / 2;
        g.drawCenteredString(this.font, this.title, cx, cy - 110, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.scale"), labelX, cy - 84, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.yaw"), labelX, cy - 44, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.yoff"), labelX, cy - 4, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
