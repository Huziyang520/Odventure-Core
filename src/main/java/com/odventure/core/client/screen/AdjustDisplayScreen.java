package com.odventure.core.client.screen;

import com.odventure.core.network.AdjustDisplayPacket;
import com.odventure.core.network.BabyTogglePacket;
import com.odventure.core.network.ModNetwork;
import com.odventure.core.network.VariantSwitchPacket;
import com.odventure.core.util.VariantKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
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
    private MultiLineEditBox nbtBox;

    // Grid layout (computed in init()).
    private final int labelW = 96;
    private final int gap = 12;
    private final int boxH = 20;
    private final int rowH = 26;
    private final int numW = 90;
    private final int nameW = 200;
    private final int nbtH = 96;
    private final int btnW = 140;
    private int contentLeft;
    private int contentW;
    private int fieldX;
    private int startY;
    private int scaleY;
    private int yawY;
    private int yBiY;
    private int nameY;
    private int nbtY;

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
                    variantDetected = VariantKeys.hasNumeric(content);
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
        contentW = Math.min(560, this.width - 60);
        contentLeft = cx - contentW / 2;
        fieldX = contentLeft + labelW + gap;
        int nbtW = contentLeft + contentW - fieldX;

        int totalH = 4 * rowH + (showNbt ? nbtH + 8 : 0) + 10 + boxH;
        startY = Math.max(24, (this.height - totalH) / 2);

        int y = startY;
        scaleY = y;
        scaleBox = numField(y, Float.toString(getFloat("DisplayScale", 1f)));
        y += rowH;
        yawY = y;
        yawBox = numField(y, Float.toString(getFloat("DisplayYaw", 0f)));
        y += rowH;
        yBiY = y;
        yBox = numField(y, Float.toString(getFloat("DisplayY", 0f)));
        y += rowH;
        nameY = y;
        nameBox = nameField(y, editing.getString("CustomName"));
        y += rowH;

        if (showNbt) {
            nbtY = y;
            nbtBox = new MultiLineEditBox(this.font, fieldX, nbtY, nbtW, nbtH, Component.empty(), Component.empty());
            nbtBox.setValue(editing.toString());
            addRenderableWidget(nbtBox);
            y += nbtH + 8;
        }

        scaleBox.setResponder(s -> syncFromFields());
        yawBox.setResponder(s -> syncFromFields());
        yBox.setResponder(s -> syncFromFields());
        nameBox.setResponder(s -> syncFromFields());

        int by = y + 2;
        int optionCount = (hasVariant ? 1 : 0) + (ageable ? 1 : 0);
        if (optionCount > 0) {
            int ox = fieldX;
            if (hasVariant) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.variant"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new VariantSwitchPacket(pos, 1))))
                        .bounds(ox, by, btnW, boxH).build());
                ox += btnW + gap;
            }
            if (ageable) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.baby"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new BabyTogglePacket(pos))))
                        .bounds(ox, by, btnW, boxH).build());
            }
            by += boxH + 8;
        }

        int pairW = btnW * 2 + gap;
        int px = contentLeft + (contentW - pairW) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            if (applyCurrent()) onClose();
        }).bounds(px, by, btnW, boxH).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(px + btnW + gap, by, btnW, boxH).build());

        setInitialFocus(scaleBox);
    }

    private EditBox numField(int rowY, String value) {
        return textField(rowY, numW, value);
    }

    private EditBox nameField(int rowY, String value) {
        return textField(rowY, nameW, value);
    }

    private EditBox textField(int rowY, int width, String value) {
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
        int cx = this.width / 2;
        g.drawCenteredString(this.font, this.title, cx, startY - 16, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.scale", scaleY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.yaw", yawY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.yoff", yBiY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        labelRight(g, "screen.odventure_core.name", nameY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
        if (showNbt && nbtBox != null) {
            int color = nbtValid(nbtBox.getValue()) ? 0xFFFFFF : 0xFF5555;
            labelRight(g, "screen.odventure_core.nbt", nbtY + (boxH - this.font.lineHeight) / 2, color);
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
