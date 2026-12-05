package com.odventure.core.client.screen;

import com.odventure.core.network.AdjustDisplayPacket;
import com.odventure.core.network.ModNetwork;
import com.odventure.core.network.VariantSwitchPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;

public class AdjustDisplayScreen extends Screen {
    private final BlockPos pos;
    private final float initScale;
    private final float initYaw;
    private final float initY;
    private final String initName;
    private final String initNbt;

    private EditBox scaleBox;
    private EditBox yawBox;
    private EditBox yBox;
    private EditBox nameBox;
    private EditBox nbtBox;

    private int boxW;
    private int boxH = 18;
    private int rowH = 32;
    private int startY;
    private int leftX;

    public AdjustDisplayScreen(BlockPos pos, float scale, float yaw, float y, String name, String nbt) {
        super(Component.translatable("screen.odventure_core.adjust"));
        this.pos = pos;
        this.initScale = scale;
        this.initYaw = yaw;
        this.initY = y;
        this.initName = name == null ? "" : name;
        this.initNbt = nbt == null ? "" : nbt;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        boxW = Math.min(300, this.width - 40);
        leftX = cx - boxW / 2;
        int totalH = 5 * rowH;
        startY = Math.max(24, (this.height - totalH) / 2 - 14);

        scaleBox = field(0, Float.toString(initScale));
        yawBox = field(1, Float.toString(initYaw));
        yBox = field(2, Float.toString(initY));
        nameBox = field(3, initName);
        nbtBox = field(4, initNbt);
        nbtBox.setMaxLength(4096);

        int y = startY + 5 * rowH + 6;
        addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.variant"), b -> {
            ModNetwork.CHANNEL.sendToServer(new VariantSwitchPacket(pos, 1));
        }).bounds(leftX, y, boxW, 20).build());

        int btnW = (boxW - 10) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> apply())
                .bounds(leftX, y + 24, btnW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(leftX + btnW + 10, y + 24, btnW, 20).build());

        setInitialFocus(scaleBox);
    }

    private EditBox field(int row, String value) {
        EditBox box = new EditBox(this.font, leftX, startY + row * rowH + 11, boxW, boxH, Component.empty());
        box.setValue(value);
        addRenderableWidget(box);
        return box;
    }

    private boolean nbtValid(String s) {
        String t = s.trim();
        if (t.isEmpty()) return true;
        try {
            TagParser.parseTag(t);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void apply() {
        if (!nbtValid(nbtBox.getValue())) {
            nbtBox.setTextColor(0xFF5555);
            return;
        }
        float scale = parse(scaleBox.getValue(), initScale);
        float yaw = parse(yawBox.getValue(), initYaw);
        float y = parse(yBox.getValue(), initY);
        ModNetwork.CHANNEL.sendToServer(new AdjustDisplayPacket(pos, scale, yaw, y,
                nameBox.getValue(), nbtBox.getValue()));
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
        int labelX = leftX;
        g.drawCenteredString(this.font, this.title, cx, startY - 13, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.scale"), labelX, startY + 0 * rowH, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.yaw"), labelX, startY + 1 * rowH, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.yoff"), labelX, startY + 2 * rowH, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.name"), labelX, startY + 3 * rowH, 0xFFFFFF);
        g.drawString(this.font, Component.translatable("screen.odventure_core.nbt"), labelX, startY + 4 * rowH, 0xFFFFFF);

        nbtBox.setTextColor(nbtValid(nbtBox.getValue()) ? 0xE0E0E0 : 0xFF5555);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
