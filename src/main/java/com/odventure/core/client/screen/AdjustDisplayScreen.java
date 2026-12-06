package com.odventure.core.client.screen;

import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import com.odventure.core.data.TrophyData;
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
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Trophy display editor. The NBT box holds the trophy's full data NBT and is the single source of truth:
 * the shortcut fields write straight into it, and "Done" applies whatever the NBT box contains.
 */
public class AdjustDisplayScreen extends Screen {
    private static final int LABEL_W = 56;
    private static final int LABEL_GAP = 6;
    private static final int FIELD_W = 82;
    private static final int COL_GAP = 18;
    private static final int ROW_H = 26;
    private static final int BOX_H = 20;
    private static final int TITLE_H = 24;
    private static final int NBT_H = 100;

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

    // Centered 2x2 grid layout (computed in init()).
    private int gridLeft;
    private int gridW;
    private int cellW;
    private int fieldW;
    private int cell0FieldX;
    private int cell1Left;
    private int cell1FieldX;
    private int titleY;
    private int row1Y;
    private int row2Y;
    private int nbtLabelY;
    private int nbtY;

    private boolean refreshing;
    private boolean refreshPending;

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
        int margin = 14;
        int desiredW = (LABEL_W + LABEL_GAP + FIELD_W) * 2 + COL_GAP;
        gridW = Math.min(desiredW, this.width - margin * 2);
        cellW = (gridW - COL_GAP) / 2;
        fieldW = Math.max(40, cellW - LABEL_W - LABEL_GAP);
        gridLeft = (this.width - gridW) / 2;
        cell0FieldX = gridLeft + LABEL_W + LABEL_GAP;
        cell1Left = gridLeft + cellW + COL_GAP;
        cell1FieldX = cell1Left + LABEL_W + LABEL_GAP;

        int optionCount = (hasVariant ? 1 : 0) + (ageable ? 1 : 0);
        int nh = showNbt ? NBT_H : 0;
        int totalH = TITLE_H + ROW_H * 2 + (showNbt ? 16 + nh : 0)
                + 8 + (optionCount > 0 ? BOX_H + 6 : 0) + BOX_H;
        // Shrink the NBT box rather than pushing the buttons off a short screen.
        if (showNbt && totalH > this.height - 8) {
            nh = Math.max(44, nh - (totalH - (this.height - 8)));
            totalH = TITLE_H + ROW_H * 2 + 16 + nh + 8 + (optionCount > 0 ? BOX_H + 6 : 0) + BOX_H;
        }
        int top = Math.max(10, (this.height - totalH) / 2);
        titleY = top;

        int y = top + TITLE_H;
        row1Y = y;
        row2Y = y + ROW_H;
        y += ROW_H * 2;

        scaleBox = field(cell0FieldX, row1Y, fieldW, Float.toString(getFloat("DisplayScale", 1f)));
        yawBox = field(cell1FieldX, row1Y, fieldW, Float.toString(getFloat("DisplayYaw", 0f)));
        yBox = field(cell0FieldX, row2Y, fieldW, Float.toString(getFloat("DisplayY", 0f)));
        nameBox = field(cell1FieldX, row2Y, fieldW, editing.getString("CustomName"));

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

        scaleBox.setResponder(s -> {
            if (!refreshing) syncFromFields();
        });
        yawBox.setResponder(s -> {
            if (!refreshing) syncFromFields();
        });
        yBox.setResponder(s -> {
            if (!refreshing) syncFromFields();
        });
        nameBox.setResponder(s -> {
            if (!refreshing) syncFromFields();
        });

        int by = y + 8;
        if (optionCount > 0) {
            int ox = gridLeft;
            if (hasVariant) {
                if (optionCount == 1) ox = gridLeft + (gridW - cellW) / 2;
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.variant"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new VariantSwitchPacket(pos, 1))))
                        .bounds(ox, by, cellW, BOX_H).build());
                ox += cellW + COL_GAP;
            }
            if (ageable) {
                if (optionCount == 1) ox = gridLeft + (gridW - cellW) / 2;
                addRenderableWidget(Button.builder(Component.translatable("screen.odventure_core.baby"),
                                b -> applyThenToggle(() -> ModNetwork.CHANNEL.sendToServer(new BabyTogglePacket(pos))))
                        .bounds(ox, by, cellW, BOX_H).build());
            }
            by += BOX_H + 6;
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            if (applyCurrent()) onClose();
        }).bounds(gridLeft, by, cellW, BOX_H).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(cell1Left, by, cellW, BOX_H).build());

        setInitialFocus(scaleBox);
    }

    private EditBox field(int x, int rowY, int width, String value) {
        EditBox box = new EditBox(this.font, x, rowY, width, BOX_H, Component.empty());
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

    /** Toggle actions keep the screen open; the refreshed block data is pulled in by {@link #tick()}. */
    private void applyThenToggle(Runnable toggle) {
        if (!applyCurrent()) return;
        toggle.run();
        refreshPending = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!refreshPending || this.minecraft == null || this.minecraft.level == null) return;
        BlockEntity be = this.minecraft.level.getBlockEntity(this.pos);
        if (!(be instanceof TrophyBaseBlockEntity trophy)) {
            refreshPending = false;
            return;
        }
        CompoundTag current = trophy.getData().save(new CompoundTag());
        if (!current.equals(this.editing)) {
            applyDataToFields(trophy.getData());
            refreshPending = false;
        }
    }

    private void applyDataToFields(TrophyData data) {
        this.editing = data.save(new CompoundTag());
        this.refreshing = true;
        try {
            scaleBox.setValue(Float.toString(getFloat("DisplayScale", 1f)));
            yawBox.setValue(Float.toString(getFloat("DisplayYaw", 0f)));
            yBox.setValue(Float.toString(getFloat("DisplayY", 0f)));
            nameBox.setValue(this.editing.getString("CustomName"));
            if (nbtBox != null) nbtBox.setValue(this.editing.toString());
        } finally {
            this.refreshing = false;
        }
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
        g.drawCenteredString(this.font, this.title, cx, titleY, 0xFFFFFF);
        int textOffset = (BOX_H - this.font.lineHeight) / 2;
        labelRight(g, "screen.odventure_core.scale", row1Y + textOffset, cell0FieldX - LABEL_GAP);
        labelRight(g, "screen.odventure_core.yaw", row1Y + textOffset, cell1FieldX - LABEL_GAP);
        labelRight(g, "screen.odventure_core.yoff", row2Y + textOffset, cell0FieldX - LABEL_GAP);
        labelRight(g, "screen.odventure_core.name", row2Y + textOffset, cell1FieldX - LABEL_GAP);
        if (showNbt && nbtBox != null) {
            int color = nbtValid(nbtBox.getValue()) ? 0xFFFFFF : 0xFF5555;
            g.drawString(this.font, Component.translatable("screen.odventure_core.nbt"), gridLeft, nbtLabelY, color);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void labelRight(GuiGraphics g, String key, int textY, int endX) {
        Component c = Component.translatable(key);
        g.drawString(this.font, c, endX - this.font.width(c), textY, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
