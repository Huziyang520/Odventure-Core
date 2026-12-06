package com.odventure.core.client.screen;

import com.odventure.core.network.AdjustDisplayPacket;
import com.odventure.core.network.BabyTogglePacket;
import com.odventure.core.network.ModNetwork;
import com.odventure.core.network.VariantSwitchPacket;
import com.odventure.core.util.QuarkVariantSupport;
import com.odventure.core.util.VariantKeys;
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

/**
 * Trophy display editor. The NBT box holds the trophy's full data NBT and is the single source of truth:
 * the shortcut fields write straight into it, and "Done" applies whatever the NBT box contains.
 */
public class AdjustDisplayScreen extends Screen {
    private final BlockPos pos;
    private final boolean isEntity;
    private final boolean isItem;
    private final boolean ageable;
    private final boolean hasVariant;
    private final boolean showNbt;
    private final String contentType;
    private final String contentId;

    private CompoundTag editing;

    private EditBox scaleBox;
    private EditBox yawBox;
    private EditBox yBox;
    private EditBox nameBox;
    private SafeMultiLineEditBox nbtBox;

    // Centered grid layout (computed in init()).
    private final int labelW = 84;
    private final int gap = 10;
    private final int boxH = 20;
    private final int rowH = 26;
    private final int contentW = 180;
    private final int nbtH = 92;
    private final int titleH = 22;
    private int gridLeft;
    private int gridW;
    private int fieldX;
    private int fieldW;
    private int titleY;
    private int scaleY;
    private int yawY;
    private int yBiY;
    private int nameY;
    private int nbtLabelY;
    private int nbtY;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public AdjustDisplayScreen(BlockPos pos, String dataNbt, String contentType, String contentId) {
        super(Component.translatable("screen.odventure_core.adjust"));
        this.pos = pos;
        this.contentType = contentType == null ? "" : contentType;
        this.contentId = contentId == null ? "" : contentId;
        this.isEntity = "ENTITY".equals(contentType);
        this.isItem = "ITEM".equals(contentType);
        this.showNbt = isEntity || isItem;

        CompoundTag parsed = null;
        if (dataNbt != null && !dataNbt.isEmpty()) {
            try {
                parsed = TagParser.parseTag(dataNbt);
            } catch (Exception ignored) {
            }
        }
        this.editing = parsed != null ? parsed : new CompoundTag();

        boolean ageableDetected = false;
        boolean variantDetected = false;
        if (isEntity && !this.contentId.isEmpty()) {
            try {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(this.contentId));
                Entity e = type.create(Minecraft.getInstance().level);
                if (e != null) {
                    ageableDetected = e instanceof AgeableMob
                            || e.saveWithoutId(new CompoundTag()).contains("IsBaby");
                    CompoundTag content = editing.contains("ContentNbt", 10)
                            ? editing.getCompound("ContentNbt")
                            : e.saveWithoutId(new CompoundTag());
                    variantDetected = VariantKeys.hasNumeric(content) || QuarkVariantSupport.canSwitch(type);
                }
            } catch (Exception ignored) {
            }
        }
        this.ageable = ageableDetected;
        this.hasVariant = variantDetected;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int margin = 20;
        gridW = Math.min(labelW + gap + contentW, this.width - margin * 2);
        fieldW = gridW - labelW - gap;
        gridLeft = cx - gridW / 2;
        fieldX = gridLeft + labelW + gap;

        int optionCount = (hasVariant ? 1 : 0) + (ageable ? 1 : 0);
        int nh = showNbt ? nbtH : 0;
        int fixedH = titleH + 4 * rowH + (optionCount > 0 ? boxH + 8 : 0) + 10 + boxH;
        int totalH = fixedH + (showNbt ? 6 + 10 + nh : 0);
        // Shrink the NBT box rather than pushing the buttons off a short screen.
        if (showNbt && totalH > this.height - 8) {
            nh = Math.max(44, nh - (totalH - (this.height - 8)));
            totalH = fixedH + 6 + 10 + nh;
        }
        int top = Math.max(14, (this.height - totalH) / 2);
        titleY = top;

        int y = top + titleH;
        scaleY = y;
        scaleBox = field(y, fieldW, Float.toString(getFloat("DisplayScale", 1f)));
        y += rowH;
        yawY = y;
        yawBox = field(y, fieldW, Float.toString(getFloat("DisplayYaw", 0f)));
        y += rowH;
        yBiY = y;
        yBox = field(y, fieldW, Float.toString(getFloat("DisplayY", 0f)));
        y += rowH;
        nameY = y;
        nameBox = field(y, fieldW, editing.getString("CustomName"));
        y += rowH;

        if (showNbt) {
            y += 6;
            nbtLabelY = y;
            y += 10;
            nbtY = y;
            nbtBox = new SafeMultiLineEditBox(this.font, gridLeft, nbtY, gridW, nh, Component.empty(), Component.empty());
            nbtBox.setValue(editing.toString());
            addRenderableWidget(nbtBox);
            y += nh;
        }

        scaleBox.setResponder(s -> syncFromFields());
        yawBox.setResponder(s -> syncFromFields());
        yBox.setResponder(s -> syncFromFields());
        nameBox.setResponder(s -> syncFromFields());

        int by = y + 10;
        if (optionCount > 0) {
            int obw = optionCount == 1 ? Math.min(200, gridW) : Math.min(130, (gridW - gap) / 2);
            int ototal = obw * optionCount + gap * (optionCount - 1);
            int ox = cx - ototal / 2;
            if (hasVariant) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.variant"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new VariantSwitchPacket(pos, 1))))
                        .bounds(ox, by, obw, boxH).build());
                ox += obw + gap;
            }
            if (ageable) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.baby"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new BabyTogglePacket(pos))))
                        .bounds(ox, by, obw, boxH).build());
            }
            by += boxH + 8;
        }

        int btnW = Math.min(100, (gridW - gap) / 2);
        int btotal = btnW * 2 + gap;
        int bx = cx - btotal / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            if (applyCurrent()) onClose();
        }).bounds(bx, by, btnW, boxH).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(bx + btnW + gap, by, btnW, boxH).build());

        panelX = gridLeft - 10;
        panelY = top - 8;
        panelW = gridW + 20;
        panelH = (by + boxH) - panelY + 8;

        setInitialFocus(scaleBox);
    }

    private EditBox field(int rowY, int width, String value) {
        EditBox box = new EditBox(this.font, fieldX, rowY, width, boxH, Component.empty());
        box.setMaxLength(256);
        box.setValue(value == null ? "" : value);
        addRenderableWidget(box);
        return box;
    }

    private float getFloat(String key, float def) {
        return editing.contains(key, 99) ? editing.getFloat(key) : def;
    }

    /** Reflect the shortcut fields into the NBT compound, keeping any other NBT edits intact. */
    private void syncFromFields() {
        CompoundTag base = editing.copy();
        boolean nbtParsed = true;
        if (nbtBox != null && !nbtBox.getValue().trim().isEmpty()) {
            try {
                base = TagParser.parseTag(nbtBox.getValue().trim());
            } catch (Exception e) {
                nbtParsed = false;
            }
        }
        putFloat(base, "DisplayScale", scaleBox.getValue());
        putFloat(base, "DisplayYaw", yawBox.getValue());
        putFloat(base, "DisplayY", yBox.getValue());
        base.putString("CustomName", nameBox.getValue());
        ensureIdentity(base);
        editing = base;
        if (nbtBox != null && nbtParsed && !nbtBox.isFocused()) {
            nbtBox.setValue(base.toString());
        }
    }

    private void putFloat(CompoundTag tag, String key, String raw) {
        try {
            tag.putFloat(key, Float.parseFloat(raw.trim()));
        } catch (NumberFormatException ignored) {
        }
    }

    /** Keep the identity keys so the server can verify the displayed content is unchanged. */
    private void ensureIdentity(CompoundTag tag) {
        if (!tag.contains("ContentType", 8)) tag.putString("ContentType", contentType);
        if (!tag.contains("ContentId", 8) && !contentId.isEmpty()) tag.putString("ContentId", contentId);
    }

    /** Validate the NBT box and send it to the server. Returns false when invalid. */
    private boolean applyCurrent() {
        if (nbtBox != null) {
            String txt = nbtBox.getValue().trim();
            if (!txt.isEmpty()) {
                try {
                    editing = TagParser.parseTag(txt);
                } catch (Exception e) {
                    return false;
                }
            }
            ensureIdentity(editing);
        } else {
            syncFromFields();
        }
        ModNetwork.CHANNEL.sendToServer(new AdjustDisplayPacket(pos, editing.toString()));
        return true;
    }

    private void applyThenToggle(Runnable toggle) {
        if (!applyCurrent()) return;
        toggle.run();
        onClose();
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

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        if (panelW > 0) {
            g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x70000000);
        }
        int cx = this.width / 2;
        g.drawCenteredString(this.font, this.title, cx, titleY, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.scale", scaleY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.yaw", yawY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.yoff", yBiY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.name", nameY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        if (showNbt && nbtBox != null) {
            int color = nbtValid(nbtBox.getValue()) ? 0xFFFFFF : 0xFF5555;
            g.drawString(this.font, Component.translatable("screen.odventure_core.nbt"), gridLeft, nbtLabelY, color);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void labelRight(GuiGraphics g, String key, int textY, int color) {
        Component c = Component.translatable(key);
        g.drawString(this.font, c, fieldX - gap - this.font.width(c), textY, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
