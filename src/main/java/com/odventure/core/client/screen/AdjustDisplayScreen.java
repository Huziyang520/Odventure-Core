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

import java.util.List;

/**
 * Trophy display editor. The NBT box holds the trophy's full data NBT and is the single source of truth:
 * the shortcut fields write straight into it, and "Done" applies whatever the NBT box contains.
 */
public class AdjustDisplayScreen extends Screen {
    private static final List<String> VARIANT_KEYS = List.of(
            "Variant", "variant", "Color", "color", "Type", "type", "Pattern", "pattern", "Coat", "coat");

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
    private EditBox nbtBox;

    // Grid layout (computed in init()).
    private final int labelW = 96;
    private final int gap = 12;
    private final int boxH = 20;
    private final int rowH = 28;
    private int contentLeft;
    private int contentW;
    private int fieldX;
    private int fieldW;
    private int startY;
    private int scaleY;
    private int yawY;
    private int yBiY;
    private int nameY;
    private int nbtLabelY;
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
                if (e instanceof AgeableMob) ageableDetected = true;
                CompoundTag content = editing.contains("ContentNbt", 10)
                        ? editing.getCompound("ContentNbt")
                        : (e != null ? e.saveWithoutId(new CompoundTag()) : new CompoundTag());
                variantDetected = hasNumericVariant(content);
            } catch (Exception ignored) {
            }
        }
        this.ageable = ageableDetected;
        this.hasVariant = variantDetected;
    }

    private static boolean hasNumericVariant(CompoundTag tag) {
        if (tag == null) return false;
        for (String key : VARIANT_KEYS) {
            int t = tag.getTagType(key);
            if (t >= 1 && t <= 4) return true;
        }
        return false;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        contentW = Math.min(560, this.width - 60);
        contentLeft = cx - contentW / 2;
        fieldX = contentLeft + labelW + gap;
        fieldW = Math.min(240, contentW - labelW - gap);

        int totalH = 4 * rowH + (showNbt ? 16 + rowH : 0) + 12 + boxH;
        startY = Math.max(24, (this.height - totalH) / 2);

        int y = startY;
        scaleY = y;
        scaleBox = field(y, Float.toString(getFloat("DisplayScale", 1f)));
        y += rowH;
        yawY = y;
        yawBox = field(y, Float.toString(getFloat("DisplayYaw", 0f)));
        y += rowH;
        yBiY = y;
        yBox = field(y, Float.toString(getFloat("DisplayY", 0f)));
        y += rowH;
        nameY = y;
        nameBox = field(y, editing.getString("CustomName"));
        y += rowH;

        if (showNbt) {
            nbtLabelY = y;
            y += 16;
            nbtY = y;
            nbtBox = new EditBox(this.font, contentLeft, nbtY, contentW, boxH, Component.empty());
            nbtBox.setMaxLength(16384);
            nbtBox.setValue(editing.toString());
            addRenderableWidget(nbtBox);
            y += rowH;
        }

        scaleBox.setResponder(s -> syncFromFields());
        yawBox.setResponder(s -> syncFromFields());
        yBox.setResponder(s -> syncFromFields());
        nameBox.setResponder(s -> syncFromFields());

        int by = y + 2;

        int optionCount = (hasVariant ? 1 : 0) + (ageable ? 1 : 0);
        if (optionCount > 0) {
            int bw = (contentW - (optionCount - 1) * gap) / optionCount;
            int ox = contentLeft;
            if (hasVariant) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.variant"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new VariantSwitchPacket(pos, 1))))
                        .bounds(ox, by, bw, boxH).build());
                ox += bw + gap;
            }
            if (ageable) {
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.baby"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new BabyTogglePacket(pos))))
                        .bounds(ox, by, bw, boxH).build());
            }
            by += boxH + 8;
        }

        int btnW = (contentW - gap) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            if (applyCurrent()) onClose();
        }).bounds(contentLeft, by, btnW, boxH).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(contentLeft + btnW + gap, by, btnW, boxH).build());

        setInitialFocus(scaleBox);
    }

    private EditBox field(int rowY, String value) {
        EditBox box = new EditBox(this.font, fieldX, rowY, fieldW, boxH, Component.empty());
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

    /** Validate the NBT box and send it to the server. Returns false (and marks red) when invalid. */
    private boolean applyCurrent() {
        if (nbtBox != null) {
            String txt = nbtBox.getValue().trim();
            if (!txt.isEmpty()) {
                try {
                    editing = TagParser.parseTag(txt);
                } catch (Exception e) {
                    nbtBox.setTextColor(0xFF5555);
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
        label(g, "screen.odventure_core.scale", scaleY);
        label(g, "screen.odventure_core.yaw", yawY);
        label(g, "screen.odventure_core.yoff", yBiY);
        label(g, "screen.odventure_core.name", nameY);
        if (showNbt && nbtBox != null) {
            g.drawString(this.font, Component.translatable("screen.odventure_core.nbt"), contentLeft, nbtLabelY, 0xFFFFFF);
            nbtBox.setTextColor(nbtValid(nbtBox.getValue()) ? 0xE0E0E0 : 0xFF5555);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void label(GuiGraphics g, String key, int rowY) {
        g.drawString(this.font, Component.translatable(key), contentLeft,
                rowY + (boxH - this.font.lineHeight) / 2, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
