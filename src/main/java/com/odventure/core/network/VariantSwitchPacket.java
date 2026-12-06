package com.odventure.core.network;

import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import com.odventure.core.data.TrophyData;
import com.odventure.core.util.QuarkVariantSupport;
import com.odventure.core.util.VariantKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Cycles the displayed entity's visual variant. Three strategies share the same button:
 * <ul>
 *   <li>Tropical fish: {@code Variant} is a packed shape/colour int, so it is cycled through the game's
 *       predefined variants instead of being treated as a small counter.</li>
 *   <li>Quark variant mobs (cow/pig/chicken): the skin is derived from the entity UUID, so the UUID is
 *       rewritten to the next skin.</li>
 *   <li>Everything else: a common integer/byte variant field in the entity NBT is incremented.</li>
 * </ul>
 */
public class VariantSwitchPacket {
    private static final List<String> INT_KEYS = VariantKeys.KEYS;

    private final BlockPos pos;
    private final int direction;

    public VariantSwitchPacket(BlockPos pos, int direction) {
        this.pos = pos;
        this.direction = direction;
    }

    public static void encode(VariantSwitchPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.direction);
    }

    public static VariantSwitchPacket decode(FriendlyByteBuf buf) {
        return new VariantSwitchPacket(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(VariantSwitchPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isCreative()) return;
            Level level = player.level();
            if (!level.isLoaded(msg.pos)) return;
            if (player.distanceToSqr(Vec3.atCenterOf(msg.pos)) > 64.0) return;

            BlockEntity be = level.getBlockEntity(msg.pos);
            if (!(be instanceof TrophyBaseBlockEntity trophy)) return;
            TrophyData d = trophy.getData();
            if (d.getContentType() != TrophyData.ContentType.ENTITY || d.getContentId() == null) return;

            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(d.getContentId());
            Entity entity = type.create(level);
            if (entity == null) return;

            CompoundTag tag = d.getContentNbt() != null ? d.getContentNbt().copy() : entity.saveWithoutId(new CompoundTag());

            boolean changed;
            if (entity instanceof TropicalFish) {
                changed = cycleTropicalFish(tag, msg.direction);
            } else {
                changed = cycleQuarkSkin(type, tag, msg.direction);
                if (!changed) {
                    changed = cycleNumericKey(tag, msg.direction);
                }
            }
            if (!changed) return;
            d.setContentNbt(tag);
            trophy.setData(d);
        });
        ctx.get().setPacketHandled(true);
    }

    /** Cycles through the natural tropical fish variants, keeping the packed shape/colour consistent. */
    private static boolean cycleTropicalFish(CompoundTag tag, int direction) {
        List<TropicalFish.Variant> common = TropicalFish.COMMON_VARIANTS;
        if (common.isEmpty()) return false;
        int current = tag.getInt("Variant");
        int index = -1;
        for (int i = 0; i < common.size(); i++) {
            if (common.get(i).getPackedId() == current) {
                index = i;
                break;
            }
        }
        int next;
        if (index < 0) {
            next = direction >= 0 ? 0 : common.size() - 1;
        } else {
            next = (((index + direction) % common.size()) + common.size()) % common.size();
        }
        tag.putInt("Variant", common.get(next).getPackedId());
        return true;
    }

    /** Rewrites the stored UUID so Quark shows the next/previous skin; false if not a Quark mob. */
    private static boolean cycleQuarkSkin(EntityType<?> type, CompoundTag tag, int direction) {
        Integer n = QuarkVariantSupport.skinCount(type);
        if (n == null || n <= 1 || !tag.hasUUID("UUID")) return false;
        UUID next = QuarkVariantSupport.cycle(tag.getUUID("UUID"), type, direction);
        if (next == null) return false;
        tag.putUUID("UUID", next);
        return true;
    }

    /** Cycles the first common numeric variant field (sheep colour, cat/rabbit type, ...). */
    private static boolean cycleNumericKey(CompoundTag tag, int direction) {
        for (String key : INT_KEYS) {
            int tid = tag.getTagType(key);
            if (tid == 1) {                       // byte
                int v = tag.getByte(key);
                tag.putByte(key, (byte) ((((v + direction) % 16) + 16) % 16));
                return true;
            } else if (tid == 2) {                // short
                int v = tag.getShort(key);
                tag.putShort(key, (short) ((((v + direction) % 16) + 16) % 16));
                return true;
            } else if (tid == 3) {                // int
                int v = tag.getInt(key);
                tag.putInt(key, (((v + direction) % 16) + 16) % 16);
                return true;
            } else if (tid == 4) {                // long
                long v = tag.getLong(key);
                tag.putLong(key, (((v + direction) % 16) + 16) % 16);
                return true;
            }
        }
        return false;
    }
}
