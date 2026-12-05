package com.odventure.core.client.screen;

import com.odventure.core.network.AdjustDisplayPacket;
import com.odventure.core.network.BabyTogglePacket;
import com.odventure.core.network.ModNetwork;
import com.odventure.core.network.VariantSwitchPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class AdjustDisplayScreen extends Screen {
    private final BlockPos pos;
    private final float initScale;
    private final float initYaw;
    private final float initY;
    private final String initName;
    private final String initNbt;
    private final boolean isEntity;
    private final boolean isItem;
    private final boolean ageable;

    private EditBox scaleBox;
    private EditBox yawBox;
    private EditBox yBox;
    private EditBox nameBox;
    private EditBox nbtBox;

    private int leftX;
    private int nbtW;
    private int labelW = 92;
    private int numW = 110;
    private int nameW;
    private int rowH = 30;
    private int startY;
    private boolean showNbt;
    private int btnTopY;

    public AdjustDisplayScreen(BlockPos pos, float scale, float yaw, float y, String name, String nbt,
                               String contentType, String contentId) {
        super(Component.translatable("screen.odventure_core.adjust"));
        this.pos = pos;
        this.initScale = scale;
        this.initYaw = yaw;
        this.initY = y;
        this.initName = name == null ? "" : name;
        this.isEntity = "ENTITY".equals(contentType);
        this.isItem = "ITEM".equals(contentType);

        boolean ageableDetected = false;
        String nbtValue = nbt == null ? "" : nbt;
        if (isEntity && contentId != null && !contentId.isEmpty()) {
            try {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(contentId));
                Entity e = type.create(Minecraft.getInstance().level);
                if (e instanceof AgeableMob) ageableDetected = true;
                if (nbtValue.trim().isEmpty() && e != null) {
                    nbtValue = e.saveWithoutId(new CompoundTag()).toString();
                }
            } catch (Exception ignored) {
            }
        }
        this.ageable = ageableDetected;
        this.initNbt = nbtValue;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        nbtW = Math.min(430, this.width - 40);
        leftX = cx - nbtW / 2;
        nameW = Math.min(220, nbtW - labelW);
        showNbt = isEntity || isItem;

        int rows = 4 + (showNbt ? 1 : 0);
        boolean optionRow = isEntity || ageable;
        int totalH = rows * rowH + (optionRow ? 28 : 0) + 28;
        startY = Math.max(16, (this.height - totalH) / 2);

        int y = startY;
        scaleBox = row(y, "num", Float.toString(initScale)); y += rowH;
        yawBox = row(y, "num", Float.toString(initYaw)); y += rowH;
        yBox = row(y, "num", Float.toString(initY)); y += rowH;
        nameBox = row(y, "name", initName); y += rowH;
        if (showNbt) {
            nbtBox = row(y, "nbt", initNbt);
            nbtBox.setMaxLength(8192);
            y += rowH;
        }

        int by = y + 4;
        btnTopY = by;
        if (isEntity) {
            int bw = ageable ? (nbtW - 10) / 2 : nbtW;
            addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.variant"), b ->
                    ModNetwork.CHANNEL.sendToServer(new VariantSwitchPacket(pos, 1)))
                    .bounds(leftX, by, bw, 20).build());
            if (ageable) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.baby"), b ->
                        ModNetwork.CHANNEL.sendToServer(new BabyTogglePacket(pos)))
                        .bounds(leftX + bw + 10, by, bw, 20).build());
            }
            by += 26;
        }

        int btnW = (nbtW - 10) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> apply())
                .bounds(leftX, by, btnW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(leftX + btnW + 10, by, btnW, 20).build());

        setInitialFocus(scaleBox);
    }

    private EditBox row(int y, String kind, String value) {
        int bw = switch (kind) {
            case "num" -> numW;
            case "name" -> nameW;
            default -> nbtW;
        };
        int bx = "nbt".equals(kind) ? leftX : leftX + labelW;
        EditBox box = new EditBox(this.font, bx, y + 11, bw, 18, Component.empty());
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
        if (nbtBox != null && !nbtValid(nbtBox.getValue())) {
            nbtBox.setTextColor(0xFF5555);
            return;
        }
        float scale = parse(scaleBox.getValue(), initScale);
        float yaw = parse(yawBox.getValue(), initYaw);
        float yy = parse(yBox.getValue(), initY);
        String nbt = nbtBox != null ? nbtBox.getValue() : "";
        ModNetwork.CHANNEL.sendToServer(new AdjustDisplayPacket(pos, scale, yaw, yy, nameBox.getValue(), nbt));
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
        g.drawCenteredString(this.font, this.title, cx, startY - 13, 0xFFFFFF);
        int y = startY;
        label(g, "screen.odventure_core.scale", y); y += rowH;
        label(g, "screen.odventure_core.yaw", y); y += rowH;
        label(g, "screen.odventure_core.yoff", y); y += rowH;
        label(g, "screen.odventure_core.name", y); y += rowH;
        if (showNbt) {
            label(g, "screen.odventure_core.nbt", y);
            nbtBox.setTextColor(nbtValid(nbtBox.getValue()) ? 0xE0E0E0 : 0xFF5555);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void label(GuiGraphics g, String key, int y) {
        g.drawString(this.font, Component.translatable(key), leftX, y, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
