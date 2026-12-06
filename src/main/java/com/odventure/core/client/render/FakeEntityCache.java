package com.odventure.core.client.render;

import com.odventure.core.config.ConfigCache;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-trophy fake entity cache. Keyed by an opaque slot (the block position for world rendering) so two
 * trophies of the same creature never share one mutable entity instance. A null key means "not cached".
 */
public class FakeEntityCache {
    private static final Map<Object, Entity> CACHE = new HashMap<>();
    private static final Map<EntityType<?>, float[]> ADULT_SIZE = new HashMap<>();
    private static Level cachedLevel;

    public static boolean isBlacklisted(EntityType<?> type) {
        return ConfigCache.isBlacklisted(type);
    }

    public static Entity get(Level level, EntityType<?> type, Object key) {
        if (level == null || isBlacklisted(type)) return null;
        if (level != cachedLevel) {
            CACHE.clear();
            cachedLevel = level;
        }
        if (key == null) {
            return create(level, type);
        }
        Entity e = CACHE.get(key);
        // The key is the block position, which outlives the trophy that filled it. When a different
        // creature is placed at the same spot the cached entity keeps the old type (so the old model
        // rendered). Recreate whenever the cached entity's type no longer matches what is displayed.
        if (e == null || e.level() != level || e.getType() != type) {
            e = create(level, type);
            if (e == null) return null;
            CACHE.put(key, e);
        }
        return e;
    }

    /** Reference (adult) bounding box, cached per type; babies render smaller against this. */
    public static float[] adultSize(Level level, EntityType<?> type) {
        float[] cached = ADULT_SIZE.get(type);
        if (cached != null) return cached;
        float h = 0.8f;
        float w = 0.8f;
        try {
            Entity e = type.create(level);
            if (e instanceof AgeableMob ageable) ageable.setBaby(false);
            if (e != null) {
                h = Math.max(e.getBbHeight(), 0.1f);
                w = Math.max(e.getBbWidth(), 0.1f);
            }
        } catch (Exception ignored) {
        }
        float[] result = new float[]{h, w};
        ADULT_SIZE.put(type, result);
        return result;
    }

    private static Entity create(Level level, EntityType<?> type) {
        try {
            Entity e = type.create(level);
            if (e instanceof AgeableMob ageable) {
                ageable.setBaby(false);
            }
            return e;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void clear() {
        CACHE.clear();
        ADULT_SIZE.clear();
        cachedLevel = null;
    }
}
