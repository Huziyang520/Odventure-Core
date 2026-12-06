package com.odventure.core.util;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.ModList;

import java.util.UUID;

/**
 * Soft integration with Quark's "variant animal textures" feature. Quark chooses a vanilla mob's skin
 * from the entity UUID (most-significant bits modulo the skin count), so switching the skin means
 * rewriting the stored UUID — there is no NBT variant field to cycle. Quark is optional; every method
 * degrades to "unavailable" when it is absent, and nothing here references a Quark class at compile time.
 */
public final class QuarkVariantSupport {
    private static final String QUARK_ID = "quark";
    private static final String MODULE = "org.violetmoon.quark.content.client.module.VariantAnimalTexturesModule";
    private static final long DEFAULT_SHINY_CHANCE = 2048L;

    private static Boolean loaded;

    private QuarkVariantSupport() {
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            try {
                loaded = ModList.get().isLoaded(QUARK_ID);
            } catch (Throwable t) {
                loaded = Boolean.FALSE;
            }
        }
        return loaded;
    }

    /** Number of ordinary skins Quark offers for this mob (vanilla skin counted as one), or null. */
    public static Integer skinCount(EntityType<?> type) {
        if (type == null) return null;
        if (type == EntityType.COW) return 5;       // cow1..4 + vanilla
        if (type == EntityType.PIG) return 4;       // pig1..3 + vanilla
        if (type == EntityType.CHICKEN) return 7;   // chicken1..6 + vanilla
        return null;
    }

    /** Whether the client should offer the variant button: a supported mob with Quark's module on. */
    public static boolean canSwitch(EntityType<?> type) {
        Integer n = skinCount(type);
        return isLoaded() && n != null && n > 1 && moduleEnabled(type);
    }

    /** Quark's own fields keep their source names at runtime (mod classes are not obfuscated). */
    private static boolean moduleEnabled(EntityType<?> type) {
        try {
            Class<?> c = Class.forName(MODULE);
            return typeEnabled(c, type);
        } catch (Throwable t) {
            return true;
        }
    }

    private static boolean typeEnabled(Class<?> moduleClass, EntityType<?> type) {
        try {
            Object staticEnabled = moduleClass.getField("staticEnabled").get(null);
            if (staticEnabled instanceof Boolean b && !b) return false;
            String flag = type == EntityType.COW ? "enableCow"
                    : type == EntityType.PIG ? "enablePig"
                    : type == EntityType.CHICKEN ? "enableChicken" : null;
            if (flag != null) {
                Object v = moduleClass.getField(flag).get(null);
                return !(v instanceof Boolean bb) || bb;
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    private static long shinyChance() {
        try {
            Object v = Class.forName(MODULE).getField("shinyAnimalChance").get(null);
            if (v instanceof Number num) return num.longValue();
        } catch (Throwable ignored) {
        }
        return DEFAULT_SHINY_CHANCE;
    }

    /**
     * Returns a UUID whose Quark-selected skin is the next/previous one for this mob, or null when the
     * type has no Quark skins. The least-significant bits are preserved; only the high bits — which
     * decide the skin — are nudged, skipping values that would accidentally roll the rare "shiny" skin.
     */
    public static UUID cycle(UUID current, EntityType<?> type, int direction) {
        Integer nObj = skinCount(type);
        if (current == null || nObj == null || nObj <= 1) return null;
        int n = nObj;
        long most = current.getMostSignificantBits();
        long least = current.getLeastSignificantBits();
        int currentIndex = Math.abs((int) (most % (long) n));
        int target = (((currentIndex + direction) % n) + n) % n;
        long shiny = shinyChance();

        long candidate = most;
        for (int guard = 0; guard < 4096; guard++) {
            candidate++;
            if (Math.abs((int) (candidate % (long) n)) != target) continue;
            if (shiny > 0 && candidate % shiny == 0L) continue;
            return new UUID(candidate, least);
        }
        return null;
    }
}
