package com.odventure.core.util;

import net.minecraft.nbt.CompoundTag;

import java.util.List;

/**
 * Keys that many entities use for a switchable variant/colour. Numeric types only — those are the ones we
 * can cycle and re-render. Kept in one place so the editor (whether to show the button) and the switch
 * packet (what to cycle) always agree.
 */
public final class VariantKeys {
    public static final List<String> KEYS = List.of(
            "Variant", "variant",
            "Color", "color",
            "CollarColor",
            "RabbitType",
            "Type", "type",
            "Pattern", "pattern",
            "Coat", "coat",
            "Marking", "marking",
            "MainGene", "HiddenGene",
            "Size", "size");

    private VariantKeys() {
    }

    public static boolean hasNumeric(CompoundTag tag) {
        if (tag == null) return false;
        for (String key : KEYS) {
            int t = tag.getTagType(key);
            if (t >= 1 && t <= 4) return true;
        }
        return false;
    }
}
