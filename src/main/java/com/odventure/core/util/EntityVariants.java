package com.odventure.core.util;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Generic variant cycling for the trophy display. Instead of listing mobs one by one it inspects the
 * entity's own variant data:
 * <ul>
 *   <li>String values that are registry ids (e.g. a cat's {@code variant}) are cycled through the
 *       registry that owns them.</li>
 *   <li>String values that are enum names (e.g. a panda's {@code MainGene}, a fox's {@code Type}) are
 *       cycled through the nested enum's constants, matched by their serialized name.</li>
 *   <li>Numeric values (sheep {@code Color}, rabbit {@code RabbitType}, ...) are cycled as counters.</li>
 * </ul>
 * Any mob with one of the known variant keys is therefore supported automatically.
 */
public final class EntityVariants {
    private static final List<String> KEYS = VariantKeys.KEYS;

    private EntityVariants() {
    }

    /** Whether this entity exposes any switchable variant value in the given content NBT. */
    public static boolean hasSwitchable(Entity entity, CompoundTag tag) {
        if (entity == null || tag == null) return false;
        for (String key : KEYS) {
            int type = tag.getTagType(key);
            if (type >= 1 && type <= 4) return true;
            if (type == 8 && resolveStringNext(tag.getString(key), entity, 1) != null) return true;
        }
        return false;
    }

    /** Cycles the first resolvable variant value. Returns false when nothing was changed. */
    public static boolean cycle(Entity entity, CompoundTag tag, int direction) {
        if (entity == null || tag == null) return false;
        // String-based variants first: registry ids (cat) and enum names (panda/fox/...).
        for (String key : KEYS) {
            if (tag.getTagType(key) != 8) continue;
            String next = resolveStringNext(tag.getString(key), entity, direction);
            if (next != null) {
                tag.putString(key, next);
                // A panda's look is main+hidden gene; keep them equal so every click visibly changes it.
                if ("MainGene".equals(key) && tag.getTagType("HiddenGene") == 8) {
                    tag.putString("HiddenGene", next);
                }
                return true;
            }
        }
        // Numeric variants.
        for (String key : KEYS) {
            int type = tag.getTagType(key);
            if (type == 1) {
                tag.putByte(key, (byte) wrap(tag.getByte(key), direction, 16));
                return true;
            } else if (type == 2) {
                tag.putShort(key, (short) wrap(tag.getShort(key), direction, 16));
                return true;
            } else if (type == 3) {
                tag.putInt(key, (int) wrap(tag.getInt(key), direction, 16));
                return true;
            } else if (type == 4) {
                tag.putLong(key, wrap(tag.getLong(key), direction, 16));
                return true;
            }
        }
        return false;
    }

    private static long wrap(long value, int direction, int size) {
        return (((value + direction) % size) + size) % size;
    }

    private static String resolveStringNext(String current, Entity entity, int direction) {
        if (current == null || current.isEmpty()) return null;
        // Registry ids, e.g. a cat's "variant" = "minecraft:tabby".
        if (current.indexOf(':') >= 0) {
            ResourceLocation id = ResourceLocation.tryParse(current);
            if (id != null) {
                Registry<?> registry = findVariantRegistry(id);
                if (registry != null) {
                    List<ResourceLocation> keys = new ArrayList<>(registry.keySet());
                    keys.sort(Comparator.comparing(ResourceLocation::toString));
                    int index = keys.indexOf(id);
                    if (index >= 0 && keys.size() > 1) {
                        int step = direction == 0 ? 1 : direction;
                        int next = ((index + step) % keys.size() + keys.size()) % keys.size();
                        return keys.get(next).toString();
                    }
                }
            }
        }
        // Enum names, e.g. a panda's "MainGene" = "lazy".
        return cycleEnum(entity.getClass(), current, direction == 0 ? 1 : direction);
    }

    /** Finds the registry that owns {@code id}, preferring one whose name mentions "variant". */
    private static Registry<?> findVariantRegistry(ResourceLocation id) {
        Registry<?> fallback = null;
        try {
            for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
                if (!registry.containsKey(id)) continue;
                ResourceLocation name = registry.key().location();
                if (name.getPath().contains("variant")) return registry;
                if (fallback == null) fallback = registry;
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    /** Walks the entity class hierarchy looking for a nested enum whose serialized name matches. */
    private static String cycleEnum(Class<?> entityClass, String current, int direction) {
        try {
            for (Class<?> c = entityClass; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Class<?> nested : c.getDeclaredClasses()) {
                    if (!nested.isEnum()) continue;
                    Object[] constants = nested.getEnumConstants();
                    if (constants == null || constants.length < 2) continue;
                    for (int i = 0; i < constants.length; i++) {
                        if (!current.equals(serializedName(constants[i]))) continue;
                        int next = ((i + direction) % constants.length + constants.length) % constants.length;
                        return serializedName(constants[next]);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String serializedName(Object constant) {
        if (constant instanceof StringRepresentable representable) {
            return representable.getSerializedName();
        }
        return constant instanceof Enum<?> e ? e.name() : String.valueOf(constant);
    }
}
